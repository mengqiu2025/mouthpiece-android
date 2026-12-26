package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpColors
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * iOS 风格底部 Sheet（DESIGN.md v3）：
 * 顶部 36dp 圆角、38×5 拖拽条、44dp 头部（左 Cancel / 中标题 / 右 Done）、
 * 可滚动的内容；下滑关闭，避让手势区与输入法。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MpBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    cancelText: String? = null,
    onCancel: (() -> Unit)? = null,
    doneText: String? = null,
    onDone: (() -> Unit)? = null,
    doneEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors: MpColors = MpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val containerHeight = LocalWindowInfo.current.containerSize.height
    val maxSheetHeight = with(density) { (containerHeight * 0.9f).toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.sheetSurface,
        contentColor = colors.ink,
        shape = MpRadius.sheetTop,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 4.dp)
                    .size(width = 38.dp, height = 5.dp)
                    .background(colors.ink3.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
            )
        },
        modifier = modifier,
    ) {
        // Sheet 在独立窗口里，位置与页面环境光场不对应；这里屏蔽环境色采样，
        // 让 Sheet 内部的玻璃退化为「在实体 Sheet 面上做磨砂」，不会透出错位的色斑。
        CompositionLocalProvider(LocalMpAmbient provides MpAmbientSpec()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onCancel != null) {
                        MpTopBarAction(
                            text = cancelText ?: "取消",
                            onClick = onCancel,
                            tint = colors.ink2,
                        )
                    } else {
                        Spacer(modifier = Modifier.width(60.dp))
                    }
                    Text(
                        text = title,
                        color = colors.ink,
                        style = MpType.headline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    if (onDone != null) {
                        MpTopBarAction(
                            text = doneText ?: "完成",
                            onClick = onDone,
                            enabled = doneEnabled,
                        )
                    } else {
                        Spacer(modifier = Modifier.width(60.dp))
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = colors.ink2,
                        style = MpType.caption,
                        modifier = Modifier.padding(
                            start = MpSpace.screenH,
                            end = MpSpace.screenH,
                            bottom = 4.dp,
                        ),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = MpSpace.screenH)
                        .padding(top = 4.dp, bottom = MpSpace.sm),
                    content = content,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
