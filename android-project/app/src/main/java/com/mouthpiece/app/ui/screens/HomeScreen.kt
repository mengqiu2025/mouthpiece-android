package com.mouthpiece.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.ui.components.AiFallbackNotice
import com.mouthpiece.app.ui.components.AppHeader
import com.mouthpiece.app.ui.components.IntentSuggestionBar
import com.mouthpiece.app.ui.components.PillToggle
import com.mouthpiece.app.ui.components.SectionLabel
import com.mouthpiece.app.ui.components.StyleChip
import com.mouthpiece.app.ui.components.TagPill
import com.mouthpiece.app.ui.state.HomeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 表达强度 1–5 的五个刻度文案（顺序固定）。
 *
 * 对应 source：`HomeScreenKt.java:95` 的 `strengthLabels`。
 */
private val strengthLabels: List<String> =
    listOf("很含蓄", "偏含蓄", "刚刚好", "偏直接", "很直接")

/**
 * 生成页（首页「生成」Tab）。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/screens/HomeScreenKt.java`：
 * - 顶部 `AppHeader`「嘴替」+ 副标题，右侧动作区是配额胶囊 `TagPill(state.quotaText)`；
 * - 未配置 AI 时显示「还没配置 API Key…」提示条，已配置但上次 AI 失败时显示 `AiFallbackNotice`；
 * - 原话输入框（`OutlinedTextField`：多行、label/placeholder、末尾「粘贴」按钮、超长提示）；
 * - 补充要求输入框（单行，VM 侧截到 60 字）；
 * - 场景切换 + 风格多选网格 + 表达强度滑杆（[StylePickerSection]）；
 * - 说话对象选择（[PersonaSection]）；
 * - 「生成回复」按钮（`state.canGenerate` 为 false 时禁用）。
 *
 * 入参是页面级不可变状态 [HomeUiState]（由 `ui/routes/HomeRoute` 从 MainUiState 收窄），
 * 与首页无关的全局字段变化不会触发本屏重组；文案、布局与拆分前逐字一致。
 * 安全提示等全局消息由组合根用 Snackbar 统一展示，本屏不弹。
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    personas: List<Persona>,
    onIncomingChange: (String) -> Unit,
    onSceneChange: (Scene) -> Unit,
    onToggleStyle: (String) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onExtraHintChange: (String) -> Unit,
    onPersonaChange: (String?) -> Unit,
    onGenerate: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 输入框底部提示：硬截断优先于软上限提示（文案逐字照抄 source）
    val inputHintText: String? = when {
        state.inputTruncated -> "内容过长，已截断到 6000 字；建议精简到 600 字以内效果更好"
        state.inputOverLimit -> "已超出 600 字上限，请精简到 600 字以内再生成"
        else -> null
    }
    val supportingText: (@Composable () -> Unit)? = if (inputHintText != null) {
        { Text(text = inputHintText) }
    } else {
        null
    }
    // 末尾「粘贴」按钮：读取剪贴板，非空才写入输入框（与原实现一致）
    val pasteTrailingIcon: @Composable () -> Unit = {
        TextButton(
            onClick = {
                scope.launch {
                    val text = readClipboard(context)
                    if (text.isNotEmpty()) onIncomingChange(text)
                }
            },
        ) {
            Text(text = "粘贴")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        AppHeader(
            title = "嘴替",
            subtitle = "粘贴对方的话，挑几个风格，3 秒出回复",
            actions = { TagPill(text = state.quotaText) },
        )

        val aiError = state.aiError
        if (!state.aiReady) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = "还没配置 API Key，当前使用内置离线模板。到「设置」填入任意 OpenAI 兼容服务即可启用 AI。",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        } else if (aiError != null) {
            AiFallbackNotice(
                reason = aiError,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        OutlinedTextField(
            value = state.incoming,
            onValueChange = onIncomingChange,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth(),
            label = { Text(text = "对方说了什么") },
            placeholder = { Text(text = "例如：这个需求今晚能给我吗？") },
            trailingIcon = pasteTrailingIcon,
            supportingText = supportingText,
            isError = state.inputOverLimit && !state.inputTruncated,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            minLines = 4,
            maxLines = 8,
        )

        // 2026-11-28 新增：对方意图 + 按意图推荐的风格（点击只是"补选"，不自动改用户已选）
        IntentSuggestionBar(
            intentLabel = state.intentLabel,
            styles = state.recommendedStyles,
            onPickStyle = onToggleStyle,
            modifier = Modifier.padding(top = 4.dp),
        )

        OutlinedTextField(
            value = state.extraHint,
            onValueChange = onExtraHintChange,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth(),
            label = { Text(text = "补充要求（可选）") },
            placeholder = { Text(text = "例如：不要太软，我要保住立场") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
        )

        StylePickerSection(
            scene = state.scene,
            styles = StyleCatalog.ofScene(state.scene),
            selectedStyleIds = state.selectedStyleIds,
            strength = state.strength,
            onSceneChange = onSceneChange,
            onToggleStyle = onToggleStyle,
            onStrengthChange = onStrengthChange,
        )

        PersonaSection(
            personas = personas,
            selectedPersonaId = state.personaId,
            onPersonaChange = onPersonaChange,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onGenerate,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(56.dp),
            enabled = state.canGenerate,
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(text = "生成回复", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

/**
 * 场景 / 风格 / 表达强度三个分组。
 *
 * 对应 source：`HomeScreenKt.StylePickerSection`（`HomeScreen.kt:218`）。
 * 场景行与说话对象行都是横向滚动的一排 `PillToggle`。
 */
@Composable
private fun StylePickerSection(
    scene: Scene,
    styles: List<StylePreset>,
    selectedStyleIds: List<String>,
    strength: Int,
    onSceneChange: (Scene) -> Unit,
    onToggleStyle: (String) -> Unit,
    onStrengthChange: (Int) -> Unit,
) {
    SectionLabel(text = "场景", modifier = Modifier.padding(start = 20.dp))
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Scene.entries.forEach { entry ->
            PillToggle(
                text = entry.label,
                selected = entry == scene,
                onClick = { onSceneChange(entry) },
            )
        }
    }

    SectionLabel(text = "风格（最多 5 个横向对比）", modifier = Modifier.padding(start = 20.dp))
    StyleGrid(
        styles = styles,
        selectedStyleIds = selectedStyleIds,
        onToggleStyle = onToggleStyle,
    )

    SectionLabel(text = "表达强度", modifier = Modifier.padding(start = 20.dp))
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Slider(
            value = strength.toFloat(),
            onValueChange = { onStrengthChange(it.roundToInt()) },
            valueRange = 1f..5f,
            steps = 3,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strengthLabels.first(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = strengthLabels[(strength - 1).coerceIn(0, strengthLabels.lastIndex)],
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = strengthLabels.last(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/**
 * 风格多选网格：每行两个，选中态来自 `state.selectedStyleIds`。
 *
 * 对应 source：`HomeScreenKt.StyleGrid`（`HomeScreen.kt:300`）——`chunked(2)` 逐行布局，
 * 单数行补一个 `weight(1f)` 的占位 `Spacer` 保持左右列等宽。
 */
@Composable
private fun StyleGrid(
    styles: List<StylePreset>,
    selectedStyleIds: List<String>,
    onToggleStyle: (String) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        styles.chunked(2).forEach { rowStyles ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowStyles.forEach { style ->
                    StyleChip(
                        style = style,
                        selected = selectedStyleIds.contains(style.id),
                        onClick = { onToggleStyle(style.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowStyles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * 说话对象选择：首项为「不指定」（回调 `null`），其余按 `Persona.displayName` 展示。
 *
 * 对应 source：`HomeScreenKt.PersonaSection`（`HomeScreen.kt:272`）。
 */
@Composable
private fun PersonaSection(
    personas: List<Persona>,
    selectedPersonaId: String?,
    onPersonaChange: (String?) -> Unit,
) {
    SectionLabel(text = "说话对象（可选）", modifier = Modifier.padding(start = 20.dp))
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PillToggle(
            text = "不指定",
            selected = selectedPersonaId == null,
            onClick = { onPersonaChange(null) },
        )
        personas.forEach { persona ->
            PillToggle(
                text = persona.displayName,
                selected = persona.id == selectedPersonaId,
                onClick = { onPersonaChange(persona.id) },
            )
        }
    }
}

/**
 * 读取系统剪贴板文本。
 *
 * 对应 source：`HomeScreenKt.readClipboard`（`HomeScreen.kt:527` 附近）。
 * 原实现在 `Dispatchers.IO` 上取 `ClipboardManager.primaryClip`，再用 `coerceToText`
 * 转成字符串；空剪贴板返回空串。
 */
private suspend fun readClipboard(context: Context): String = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = manager?.primaryClip
    if (clip == null || clip.itemCount == 0) {
        ""
    } else {
        clip.getItemAt(0).coerceToText(context)?.toString() ?: ""
    }
}
