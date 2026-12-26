package com.mouthpiece.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.base.mpBottomScrollFade
import com.mouthpiece.app.ui.components.generate.AiFailureNotice
import com.mouthpiece.app.ui.components.generate.ComposerExamplesRow
import com.mouthpiece.app.ui.components.generate.ComposerSection
import com.mouthpiece.app.ui.components.generate.ExtraHintSheet
import com.mouthpiece.app.ui.components.generate.GoalChooser
import com.mouthpiece.app.ui.components.generate.HomeBottomBar
import com.mouthpiece.app.ui.components.generate.HomeHeader
import com.mouthpiece.app.ui.components.generate.HomeMoreSheet
import com.mouthpiece.app.ui.components.generate.HomeSettingsBar
import com.mouthpiece.app.ui.components.generate.IntentChip
import com.mouthpiece.app.ui.components.generate.PersonaPickerSheet
import com.mouthpiece.app.ui.components.generate.StrengthLabels
import com.mouthpiece.app.ui.components.generate.StrengthPickerSheet
import com.mouthpiece.app.ui.components.generate.StylePickerSheet
import com.mouthpiece.app.ui.state.HomeUiState
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 生成页（首页「生成」Tab）· DESIGN.md v8。
 *
 * 结构（v8 的改动，来自三款手机 AI 的评审 + 用户确认的 A+B+C1）：
 * 1. [HomeHeader]：品牌行 + 配额胶囊 + 34sp 大标题；
 * 2. [ComposerSection]：输入卡；意图提示缩进底栏，与计数同一行；
 * 3. [GoalChooser]：先选「你希望怎么回应？」(6 个目标，AI 自动建议可改)；
 * 4. [HomeSettingsBar]：五个平级 Tone chip 收成「风格摘要 + 更多」两个入口；
 *    风格显示真实选中值（如「职场得体 +2」），更多里放强度 / 联系人 / 补充要求；
 * 5. 空输入时才显示 3 个示例；有输入后收起；[HomeBottomBar] 固定唯一主按钮。
 *
 * 输入 / 粘贴 / 截断 / 上限 / 人设 / 目标 / 风格 / 强度 / 补充要求全部仍由 MainViewModel 持有。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    personas: List<Persona>,
    onIncomingChange: (String) -> Unit,
    onGoalClick: (CommunicationGoal) -> Unit,
    onToggleStyle: (String) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onExtraHintChange: (String) -> Unit,
    onPersonaChange: (String?) -> Unit,
    onGenerate: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val headerDivider by remember { derivedStateOf { scrollState.value > 2 } }
    var showStylePicker by rememberSaveable { mutableStateOf(false) }
    var showPersonaPicker by rememberSaveable { mutableStateOf(false) }
    var showStrengthPicker by rememberSaveable { mutableStateOf(false) }
    var showExtraHintSheet by rememberSaveable { mutableStateOf(false) }
    var showMoreSheet by rememberSaveable { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible

    val selectedStyles = StyleCatalog.selectedInScene(state.selectedStyleIds, state.scene)
    val selectedPersonaName = personas
        .firstOrNull { it.id == state.personaId }
        ?.displayName
        ?: "不指定"
    val strengthLabel = StrengthLabels[state.strength.coerceIn(1, 5) - 1]
    val firstStyleName = selectedStyles.firstOrNull()?.name
    val styleSummary = when {
        firstStyleName == null -> "未选择"
        selectedStyles.size == 1 -> firstStyleName
        else -> "$firstStyleName +${selectedStyles.size - 1}"
    }

    // 粘贴：读剪贴板是 Android 副作用，放在屏幕层；空剪贴板不覆盖已有输入（与旧版一致）
    val onPaste: () -> Unit = {
        scope.launch {
            val text = readClipboard(context)
            if (text.isNotEmpty()) onIncomingChange(text)
        }
    }

    val intentLabel = state.intentLabel
    val primaryRecommended = state.recommendedStyles.firstOrNull()
    val recommendedApplied = primaryRecommended?.let { it.id in state.selectedStyleIds } == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        HomeHeader(quotaText = state.quotaText, showDivider = headerDivider)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .mpBottomScrollFade(ScrollEdgeFade)
                .verticalScroll(scrollState),
        ) {
            ComposerSection(
                value = state.incoming,
                onValueChange = onIncomingChange,
                onPaste = onPaste,
                inputTruncated = state.inputTruncated,
                inputOverLimit = state.inputOverLimit,
                footerLeading = if (intentLabel != null) {
                    {
                        IntentChip(
                            intentLabel = intentLabel,
                            recommendedStyleName = primaryRecommended?.name,
                            adoptApplied = recommendedApplied,
                            onAdopt = {
                                primaryRecommended?.let { style ->
                                    if (style.id !in state.selectedStyleIds) onToggleStyle(style.id)
                                }
                            },
                        )
                    }
                } else {
                    null
                },
            )
            if (state.incoming.isBlank()) {
                Spacer(modifier = Modifier.height(MpSpace.sm))
                ComposerExamplesRow(
                    onExampleClick = { example -> onIncomingChange(example.text) },
                )
            }
            Spacer(modifier = Modifier.height(MpSpace.md))
            GoalChooser(
                goal = state.goal,
                isSuggested = state.goalIsSuggested,
                onGoalClick = onGoalClick,
            )
            Spacer(modifier = Modifier.height(MpSpace.md))
            HomeSettingsBar(
                styleSummary = styleSummary,
                moreSummary = strengthLabel,
                onStyleClick = { showStylePicker = true },
                onMoreClick = { showMoreSheet = true },
            )
            // 上次 AI 调用失败的离线回退提示
            state.aiError?.let {
                Spacer(modifier = Modifier.height(MpSpace.lg))
                AiFailureNotice(
                    modifier = Modifier.padding(horizontal = MpSpace.screenH),
                )
            }
            Spacer(modifier = Modifier.height(MpSpace.xxl))
        }
        HomeBottomBar(
            canGenerate = state.canGenerate,
            generating = state.generating,
            onGenerate = onGenerate,
        )
        // 底部导航现在是 AppRoot 的浮层；这里留出它的总高度，让主按钮停在导航上方。
        // 键盘弹出时导航隐藏，spacer 也一起收起。
        if (!imeVisible) {
            Spacer(modifier = Modifier.height(MpSize.navBarReserved))
        }
    }

    if (showStylePicker) {
        StylePickerSheet(
            selectedStyleIds = state.selectedStyleIds,
            onToggleStyle = onToggleStyle,
            onDismissRequest = { showStylePicker = false },
        )
    }

    if (showMoreSheet) {
        HomeMoreSheet(
            strength = state.strength,
            personaName = selectedPersonaName,
            extraHintFilled = state.extraHint.isNotBlank(),
            onOpenStrength = {
                showMoreSheet = false
                showStrengthPicker = true
            },
            onOpenPersona = {
                showMoreSheet = false
                showPersonaPicker = true
            },
            onOpenExtraHint = {
                showMoreSheet = false
                showExtraHintSheet = true
            },
            onDismissRequest = { showMoreSheet = false },
        )
    }

    if (showPersonaPicker) {
        PersonaPickerSheet(
            personas = personas,
            selectedPersonaId = state.personaId,
            onPersonaChange = onPersonaChange,
            onDismissRequest = { showPersonaPicker = false },
        )
    }

    if (showStrengthPicker) {
        StrengthPickerSheet(
            strength = state.strength,
            onConfirm = onStrengthChange,
            onDismissRequest = { showStrengthPicker = false },
        )
    }

    if (showExtraHintSheet) {
        ExtraHintSheet(
            value = state.extraHint,
            onConfirm = onExtraHintChange,
            onDismissRequest = { showExtraHintSheet = false },
        )
    }
}

/**
 * 滚动视口底部渐隐高度。
 */
private val ScrollEdgeFade = 20.dp

/**
 * 读取系统剪贴板文本（在 IO 调度器上）。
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
