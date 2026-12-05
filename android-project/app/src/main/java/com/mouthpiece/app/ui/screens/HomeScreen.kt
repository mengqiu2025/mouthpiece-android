package com.mouthpiece.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.ui.components.generate.AiFailureNotice
import com.mouthpiece.app.ui.components.generate.ComposerSection
import com.mouthpiece.app.ui.components.generate.HomeBottomBar
import com.mouthpiece.app.ui.components.generate.HomeHeader
import com.mouthpiece.app.ui.components.generate.IntentNotice
import com.mouthpiece.app.ui.components.generate.PersonaPickerSheet
import com.mouthpiece.app.ui.components.generate.SceneSection
import com.mouthpiece.app.ui.components.generate.StylePickerSheet
import com.mouthpiece.app.ui.components.generate.ToneSection
import com.mouthpiece.app.ui.state.HomeUiState
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 生成页（首页「生成」Tab）· DESIGN.md v3 §6.1「Quiet Conversation」。
 *
 * 结构（自上而下，全部在一个纵向滚动区内）：
 * 1. [HomeHeader]：品牌导航行（品牌标 + 嘴替 + 配额胶囊）+ 34sp 大标题 + 15sp 副标题；
 * 2. [SceneSection]：分组眉题「场景」+ 卡片内 5 段 iOS 分段控件；
 * 3. [ComposerSection]：白卡内「对方说了什么」+ 粘贴 + 多行输入 + 字数计数；
 *    卡外是 AI 状态 footer 与空输入示例；
 * 4. [IntentNotice]（有意图时）与 [AiFailureNotice]（上次 AI 失败时）；
 * 5. [ToneSection]：回复风格 / 表达强度 / 说话对象 / 补充要求 四行；
 * 6. [HomeBottomBar]：固定在滚动区之外、底部 Tab 栏之上的唯一主按钮。
 *
 * 布局契约：根 Column 用 `imePadding()` 把内容与 CTA 一起顶到键盘上方
 * （AppRoot 在 IME 可见时隐藏底部 Tab 栏）；中间滚动区 `weight(1f)`，CTA 不覆盖内容；
 * 页面左右 16dp、分组之间 20dp。
 *
 * 行为（与 v2 逐条一致，未改 ViewModel）：
 * - 「粘贴」在 `Dispatchers.IO` 读系统剪贴板，内容非空才写入（[readClipboard]）；
 * - 输入硬截断 / 600 字软上限提示的优先级与文案在 [ComposerSection] 内保持；
 * - 场景切换、风格多选（最多 5 个由 ViewModel 校验）、表达强度、说话对象全部原样转发；
 * - 意图标签 / 推荐风格由状态层算好；空输入或闲聊时 `intentLabel == null`，不渲染意图提示；
 * - 「采用」只把推荐列表第一个风格加入对比，且做一次「已选则忽略」防御；
 * - 主按钮可用性完全由 `state.canGenerate` 决定；
 * - 补充要求展开后保持展开，内容进入生成请求的 `extraHint`。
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
    val colors = MpTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val headerDivider by remember { derivedStateOf { scrollState.value > 2 } }
    var showStylePicker by rememberSaveable { mutableStateOf(false) }
    var showPersonaPicker by rememberSaveable { mutableStateOf(false) }
    var showExtraHint by rememberSaveable { mutableStateOf(false) }

    // 当前场景下可见的已选风格：场景切换即时过滤，跨场景已选项保留在 ViewModel 状态里
    val selectedStyles = StyleCatalog.selectedInScene(state.selectedStyleIds, state.scene)
    val selectedPersonaName = personas
        .firstOrNull { it.id == state.personaId }
        ?.displayName
        ?: "不指定"

    // 粘贴：读剪贴板是 Android 副作用，放在屏幕层；空剪贴板不覆盖已有输入（与旧版一致）
    val onPaste: () -> Unit = {
        scope.launch {
            val text = readClipboard(context)
            if (text.isNotEmpty()) onIncomingChange(text)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // 头部固定，不随表单滚动：键盘弹出时标题不会被滚出并裁掉半行；
        // 下方表单独立滚动，CTA 固定在滚动区与 Tab 栏之间。
        HomeHeader(quotaText = state.quotaText, showDivider = headerDivider)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
        ) {
            SceneSection(
                scene = state.scene,
                onSceneChange = onSceneChange,
            )
            Spacer(modifier = Modifier.height(MpSpace.group))
            ComposerSection(
                value = state.incoming,
                onValueChange = onIncomingChange,
                onPaste = onPaste,
                inputTruncated = state.inputTruncated,
                inputOverLimit = state.inputOverLimit,
                onExampleClick = { example -> onIncomingChange(example.text) },
            )
            // 意图推荐：空输入 / 闲聊时 intentLabel 为 null，不渲染
            state.intentLabel?.let { intentLabel ->
                Spacer(modifier = Modifier.height(MpSpace.lg))
                IntentNotice(
                    intentLabel = intentLabel,
                    recommendedStyles = state.recommendedStyles,
                    onAdoptStyle = { styleId ->
                        // 推荐列表已过滤已选风格；这里再防御一次，避免「采用」把已选风格取消
                        if (styleId !in state.selectedStyleIds) onToggleStyle(styleId)
                    },
                    modifier = Modifier.padding(horizontal = MpSpace.screenH),
                )
            }
            // 上次 AI 调用失败的离线回退提示：文案与旧版一致
            state.aiError?.let {
                Spacer(modifier = Modifier.height(MpSpace.lg))
                AiFailureNotice(
                    modifier = Modifier.padding(horizontal = MpSpace.screenH),
                )
            }
            ToneSection(
                selectedStyleNames = selectedStyles.map { it.name },
                selectedStyleCount = selectedStyles.size,
                strength = state.strength,
                onStrengthChange = onStrengthChange,
                personaName = selectedPersonaName,
                onOpenStylePicker = { showStylePicker = true },
                onOpenPersonaPicker = { showPersonaPicker = true },
                extraHint = state.extraHint,
                // 展开后保持展开；已有内容时也视为展开
                extraHintExpanded = showExtraHint || state.extraHint.isNotBlank(),
                onExtraHintExpand = { showExtraHint = true },
                onExtraHintChange = onExtraHintChange,
            )
            Spacer(modifier = Modifier.height(MpSpace.xxl))
        }
        HomeBottomBar(
            canGenerate = state.canGenerate,
            onGenerate = onGenerate,
        )
    }

    if (showStylePicker) {
        StylePickerSheet(
            selectedStyleIds = state.selectedStyleIds,
            onToggleStyle = onToggleStyle,
            onDismissRequest = { showStylePicker = false },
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
}

/**
 * 读取系统剪贴板文本。
 *
 * 与旧版实现一致：在 `Dispatchers.IO` 上取 `ClipboardManager.primaryClip`，
 * 再用 `coerceToText` 转字符串；空剪贴板 / 无条目返回空串（调用方据此跳过写入）。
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
