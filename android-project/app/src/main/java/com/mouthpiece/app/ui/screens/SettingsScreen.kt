package com.mouthpiece.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mouthpiece.app.BuildConfig
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.ui.components.base.MpLargeTitleHeader
import com.mouthpiece.app.ui.components.base.mpBottomScrollFade
import com.mouthpiece.app.ui.components.settings.SettingsAboutGroup
import com.mouthpiece.app.ui.components.settings.SettingsAiServiceGroup
import com.mouthpiece.app.ui.components.settings.SettingsAiServiceSheet
import com.mouthpiece.app.ui.components.settings.SettingsDataGroup
import com.mouthpiece.app.ui.components.settings.SettingsMemberGroup
import com.mouthpiece.app.ui.components.settings.SettingsNotifyGroup
import com.mouthpiece.app.ui.components.settings.SettingsPrivacyGroup
import com.mouthpiece.app.ui.components.settings.SettingsQuotaGroup
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 设置页（DESIGN.md v3 §6.5，经典 iOS Settings 版式）。
 *
 * 结构：固定的 34sp 大标题「设置」+ `LazyColumn` 分组列表，自上而下 7 个分组
 * （今日额度 / 会员 / AI 服务 / 通知 / 隐私 / 数据 / 关于），每组 = 13sp 眉题 + 10dp 圆角白卡
 * + 可选 footer；卡片左右 16dp 页边距，行间 1px 分隔线缩进 16dp，设置行 52dp。
 *
 * 行为与旧实现完全一致（公开签名、参数顺序与类型都没有变，`SettingsRoute` 无需改动）：
 * - 额度：`QuotaState` 决定 FREE/PRO、已用次数与进度条；「模拟会员状态」仍是纯本地开关
 *   （无支付，`onProChange`），「升级 Pro 无限次」只是同一开关的快捷入口；
 * - AI 服务：页面上只放两行摘要，三项配置收进 [SettingsAiServiceSheet]；
 *   Sheet 用本地草稿，Done 一次性提交（只提交改动的字段）、Cancel 丢弃；
 *   其余旧行为（API Key 打码、实际请求地址预览、空值红字提醒、离线模板回退说明）都保留；
 * - 通知：Android 13+ 先申请 `POST_NOTIFICATIONS`，权限回调直接透传 `onNotifyChange`；
 *   开启后出现 8/9/12/20 点分段控件（`onNotifyHourChange`）、两段推送说明与「立即试一条」；
 * - 隐私：无痕模式、分享卡片水印两个开关与说明原样保留；
 * - 数据：清空历史 / 清空全部数据两行破坏性操作，各走 `MpDialog` 二次确认（「确认清除」）；
 * - 关于：版本读 `AppInfo.versionLabel` / `buildNumber`，自动检查更新开关与
 *   「检查更新」动作（checking 时禁用并显示「检查中…」）保持原样。
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    quota: QuotaState,
    /** 启动时是否自动检查更新。 */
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
    var showAiSettings by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 大标题固定在内容之上；下面的分组列表整页滚动。
        MpLargeTitleHeader(title = "设置")
        // v6.4：LazyColumn 只组合屏幕内可见的分组。
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .mpBottomScrollFade(MpSize.listBottomFade),
        ) {
            item(key = "quota") {
                SettingsQuotaGroup(
                    quota = quota,
                    onProChange = onProChange,
                    header = "使用",
                )
            }
            item(key = "notify") {
                SettingsNotifyGroup(
                    settings = settings,
                    onNotifyChange = onNotifyChange,
                    onNotifyHourChange = onNotifyHourChange,
                    onPreviewPush = onPreviewPush,
                    header = null,
                    modifier = Modifier.padding(top = MpSpace.sm),
                )
            }
            item(key = "ai") {
                SettingsAiServiceGroup(
                    settings = settings,
                    onOpen = { showAiSettings = true },
                    header = "服务",
                )
            }
            item(key = "privacy") {
                SettingsPrivacyGroup(
                    settings = settings,
                    onIncognitoChange = onIncognitoChange,
                    onWatermarkChange = onWatermarkChange,
                    header = "隐私",
                )
            }
            item(key = "data") {
                SettingsDataGroup(
                    onClearHistory = onClearHistory,
                    onClearEverything = onClearEverything,
                    header = null,
                    modifier = Modifier.padding(top = MpSpace.sm),
                )
            }
            item(key = "about") {
                SettingsAboutGroup(
                    autoCheckUpdate = autoCheckUpdate,
                    checkingUpdate = checkingUpdate,
                    onAutoCheckUpdateChange = onAutoCheckUpdateChange,
                    onCheckUpdate = onCheckUpdate,
                    header = "关于",
                )
            }
            // v8 B2：调试用的本地会员开关不进入普通用户的设置路径，仅 Debug 构建可见。
            if (BuildConfig.DEBUG) {
                item(key = "developer") {
                    SettingsMemberGroup(
                        quota = quota,
                        onProChange = onProChange,
                        header = "开发者",
                        modifier = Modifier.padding(top = MpSpace.sm),
                    )
                }
            }
            item(key = "bottom") {
                Spacer(modifier = Modifier.height(MpSpace.xxl + MpSize.navBarReserved))
            }
        }
    }

    if (showAiSettings) {
        SettingsAiServiceSheet(
            settings = settings,
            onBaseUrlChange = onBaseUrlChange,
            onApiKeyChange = onApiKeyChange,
            onModelChange = onModelChange,
            onDismiss = { showAiSettings = false },
        )
    }
}
