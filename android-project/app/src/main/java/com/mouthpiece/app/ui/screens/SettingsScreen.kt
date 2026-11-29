package com.mouthpiece.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mouthpiece.app.AppInfo
import com.mouthpiece.app.data.ai.chatCompletionsEndpoint
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.ui.components.AppHeader
import com.mouthpiece.app.ui.components.ConfirmDialog
import com.mouthpiece.app.ui.components.PillToggle
import com.mouthpiece.app.ui.components.SectionLabel
import com.mouthpiece.app.ui.components.TagPill
import kotlinx.coroutines.delay

/**
 * 设置页。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/screens/SettingsScreenKt.java`，分组与顺序为：
 * 额度 → AI 服务 → 提醒 → 隐私与分享 → 数据 → 关于。
 *
 * 关键行为（均来自反编译实现）：
 * - 顶部两个二次确认弹窗：「清空历史？」与「清空全部数据？」，确认文案用 ConfirmDialog 默认的「确认清除」；
 * - 额度卡：会员态标题/说明 + PRO/FREE TagPill + 「模拟会员状态」开关（本地开关，无支付）；
 * - AI 服务卡：三个防抖输入框（[DebouncedSettingField]，400ms）+ 配置说明 + 实际请求地址 + 空值红字提醒；
 * - 提醒卡：「每日话术」开关（Android 13+ 会先申请 POST_NOTIFICATIONS 权限）、可选推送时间胶囊
 *   （8/9/12/20 点）、推送说明、「立即试一条」；
 * - 隐私与分享卡：水印开关、无痕模式开关、隐私说明；
 * - 数据卡：清空历史 / 清空全部数据两个按钮 + 本地数据说明；
 * - 关于卡：版本号（[AppInfo.versionLabel]）、构建号（[AppInfo.buildNumber]）、产品说明；
 *   底部留 36.dp。
 *
 * 说明：`SettingCard`、`SwitchRow`、`DebouncedSettingField` 在 source 中是本文件私有 Composable，
 * 组件层（ui/components）没有对应组件，故按反编译结构在本文件内实现（不新增公共组件、不改组件层）。
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    quota: QuotaState,
    /** 启动时是否自动检查更新（2026-11-29 新增）。 */
    autoCheckUpdate: Boolean,
    /** 手动检查是否进行中（按钮置灰 + 文案变化）。 */
    checkingUpdate: Boolean,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onWatermarkChange: (Boolean) -> Unit,
    onIncognitoChange: (Boolean) -> Unit,
    onProChange: (Boolean) -> Unit,
    onNotifyChange: (Boolean) -> Unit,
    onNotifyHourChange: (Int) -> Unit,
    onPreviewPush: () -> Unit,
    onClearHistory: () -> Unit,
    onClearEverything: () -> Unit,
    onAutoCheckUpdateChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // 原实现：权限回调直接透传给 onNotifyChange
        onNotifyChange(granted)
    }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = "设置",
            subtitle = "接上你自己的模型，数据留在本地",
        )

        if (confirmClearHistory) {
            ConfirmDialog(
                title = "清空历史？",
                message = "将删除本机保存的全部历史记录，且无法恢复。",
                onConfirm = onClearHistory,
                onDismiss = { confirmClearHistory = false },
            )
        }
        if (confirmClearAll) {
            ConfirmDialog(
                title = "清空全部数据？",
                message = "将删除历史、说话对象档案与全部设置（含已填写的 API Key），且无法恢复。",
                onConfirm = onClearEverything,
                onDismiss = { confirmClearAll = false },
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // ---- 额度 ----
            SectionLabel(
                text = "额度",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (quota.isPro) "会员 · 无限次" else "免费版",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (quota.isPro) {
                                "已解锁无限生成与无水印分享"
                            } else {
                                "今日已用 ${quota.used}/${quota.limit} 次"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    TagPill(text = if (quota.isPro) "PRO" else "FREE")
                }
                Spacer(modifier = Modifier.height(12.dp))
                SwitchRow(
                    title = "模拟会员状态",
                    subtitle = "接入支付后由订单回调控制，MVP 用开关演示",
                    checked = quota.isPro,
                    onCheckedChange = onProChange,
                )
            }

            // ---- AI 服务 ----
            SectionLabel(
                text = "AI 服务",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                DebouncedSettingField(
                    value = settings.baseUrl,
                    onCommit = onBaseUrlChange,
                    label = "接口地址（OpenAI 兼容）",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                DebouncedSettingField(
                    value = settings.apiKey,
                    onCommit = onApiKeyChange,
                    label = "API Key",
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                DebouncedSettingField(
                    value = settings.model,
                    onCommit = onModelChange,
                    label = "模型名",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (settings.aiReady) {
                        "已配置。若请求失败会自动回退到内置离线模板，不会中断使用。"
                    } else {
                        "未配置时全部走内置离线模板，功能可用但不够贴合语境。"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "实际请求地址：${chatCompletionsEndpoint(settings.baseUrl)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                if (settings.baseUrl.isBlank() || settings.model.isBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "接口地址与模型名都不能为空，否则请求会失败并直接回退到离线模板。",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            // ---- 提醒 ----
            SectionLabel(
                text = "提醒",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                SwitchRow(
                    title = "每日话术",
                    subtitle = "每天早上推一条能直接用的沟通技巧",
                    checked = settings.notifyEnabled,
                    onCheckedChange = { checked ->
                        if (!checked) {
                            onNotifyChange(false)
                        } else if (Build.VERSION.SDK_INT < 33 ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            onNotifyChange(true)
                        } else {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
                if (settings.notifyEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "推送时间",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        AppSettings.NOTIFY_HOURS.forEach { hour ->
                            PillToggle(
                                text = "%02d:00".format(hour),
                                selected = settings.notifyHour == hour,
                                onClick = { onNotifyHourChange(hour) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "约在所选时间推送；受系统省电策略影响可能延后几十分钟，属正常现象。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "晚上 21:00 还会有一条断签提醒——如果那天你一次都没用过，才会发。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onPreviewPush) {
                        Text(text = "立即试一条")
                    }
                }
            }

            // ---- 隐私与分享 ----
            SectionLabel(
                text = "隐私与分享",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                SwitchRow(
                    title = "分享卡片带水印",
                    subtitle = "关闭后分享图更干净（会员权益）",
                    checked = settings.watermark,
                    onCheckedChange = onWatermarkChange,
                )
                Spacer(modifier = Modifier.height(12.dp))
                SwitchRow(
                    title = "无痕模式",
                    subtitle = "开启后不写入任何本地历史",
                    checked = settings.incognito,
                    onCheckedChange = onIncognitoChange,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "嘴替不会读取你的通讯录、短信或相册；只有你主动粘贴的文本会被发送给所配置的模型服务。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            // ---- 数据 ----
            SectionLabel(
                text = "数据",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TextButton(onClick = { confirmClearHistory = true }) {
                        Text(text = "清空历史")
                    }
                    TextButton(onClick = { confirmClearAll = true }) {
                        Text(text = "清空全部数据")
                    }
                }
                Text(
                    text = "所有数据保存在本机，卸载即彻底删除。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            // ---- 关于 ----
            SectionLabel(
                text = "关于",
                modifier = Modifier.padding(start = 20.dp),
            )
            SettingCard {
                Text(
                    text = "嘴替 · ${AppInfo.versionLabel}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "构建号 ${AppInfo.buildNumber}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "一个帮你想「怎么回」的文案灵感工具。生成内容仅供参考，发送前请自行判断。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(modifier = Modifier.height(14.dp))
                SwitchRow(
                    title = "自动检查更新",
                    subtitle = "启动时向 GitHub 查询公开版本信息，不携带任何输入内容",
                    checked = autoCheckUpdate,
                    onCheckedChange = onAutoCheckUpdateChange,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onCheckUpdate,
                        enabled = !checkingUpdate,
                    ) {
                        Text(text = if (checkingUpdate) "检查中…" else "检查更新")
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

/**
 * 设置分组卡片：ElevatedCard(20.dp 圆角、surface 底色) + 18.dp 内边距，水平方向留 20.dp。
 * 对应 source 私有的 `SettingCard`（SettingsScreen.kt:377）。
 */
@Composable
private fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp), content = content)
    }
}

/**
 * 开关行：左侧标题（bodyLarge）+ 说明（labelSmall、onSurfaceVariant），右侧 [Switch]。
 * 对应 source 私有的 `SwitchRow`（SettingsScreen.kt:395）。
 */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/**
 * 防抖设置输入框。
 *
 * 对应 source 私有的 `DebouncedSettingField`（SettingsScreen.kt:326），行为逐条还原：
 * 1. 本地 `draft` 承接输入，外部 `value` 变化时仅在未聚焦且与 draft 不同时回填；
 * 2. `draft` 变化后 **400ms** 没有新输入才 `onCommit(draft)`（source 的实现是 400，不是 500）；
 * 3. 失焦时若 draft 与 value 不同立即提交；
 * 4. 离开组合时（DisposableEffect onDispose）若仍有未提交的修改，补一次提交，避免丢设置；
 * 5. 输入框 label 即传入的 label；单行；16.dp 圆角；API Key 通过 [visualTransformation] 打码。
 */
@Composable
private fun DebouncedSettingField(
    value: String,
    onCommit: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    var draft by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    val currentDraft by rememberUpdatedState(draft)
    val currentValue by rememberUpdatedState(value)
    val commit by rememberUpdatedState(onCommit)

    LaunchedEffect(value) {
        if (!focused && draft != value) {
            draft = value
        }
    }

    LaunchedEffect(draft) {
        if (draft == value) return@LaunchedEffect
        delay(400L)
        onCommit(draft)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (currentDraft != currentValue) {
                commit(currentDraft)
            }
        }
    }

    OutlinedTextField(
        value = draft,
        onValueChange = { draft = it },
        modifier = modifier.onFocusChanged { state ->
            val wasFocused = focused
            focused = state.isFocused
            if (wasFocused && !focused && draft != value) {
                onCommit(draft)
            }
        },
        label = { Text(text = label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        visualTransformation = visualTransformation,
    )
}
