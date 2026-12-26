package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 输入卡（v6，笔记 06 的判断「玻璃质感是靠按住时露出的底层建立的」）。
 *
 * 静置时它是一块磨砂玻璃卡；**获得焦点时**玻璃变透、边缘弯折加强（`mpGlass(focus = true)`），
 * 背后的色带在边沿露出来并拐一下——这时它才看得出是玻璃，而不是一块白底。
 *
 * 结构：标题行（label + 可选右侧动作）→ 正文（最少 [minLines] 行）→ 计数 / 极短错误。
 * 不写占位示例、不写解释小字（AGENTS.md「零解释小字」）。
 */
@Composable
fun MpComposerCard(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 4,
    maxLines: Int = 8,
    counterText: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    headerTrailing: (@Composable () -> Unit)? = null,
    footerLeading: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val colors = MpTheme.colors
    var focused by remember { mutableStateOf(false) }

    MpGlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = MpRadius.field,
        kind = MpGlassKind.Reading,
        focus = focused,
    ) {
        Column(modifier = Modifier.padding(horizontal = MpSpace.lg, vertical = 14.dp)) {
            // 标题水平居中；右侧动作是覆盖层，不把标题推离屏幕中心。输入正文仍左对齐，方便编辑。
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Text(
                    text = label,
                    color = if (isError) colors.danger else colors.ink2,
                    style = MpType.caption,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 56.dp),
                )
                headerTrailing?.let { trailing ->
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        trailing()
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
                textStyle = MpType.body.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
            )
            if (supportingText != null || counterText != null || footerLeading != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (footerLeading != null) {
                        Box(modifier = Modifier.weight(1f)) { footerLeading() }
                        if (supportingText != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            androidx.compose.material3.Text(
                                text = supportingText,
                                color = if (isError) colors.danger else colors.ink2,
                                style = MpType.caption,
                                maxLines = 1,
                            )
                        }
                    } else if (supportingText != null) {
                        androidx.compose.material3.Text(
                            text = supportingText,
                            color = if (isError) colors.danger else colors.ink2,
                            style = MpType.caption,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (counterText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        androidx.compose.material3.Text(
                            text = counterText,
                            color = if (isError) colors.danger else colors.ink3,
                            style = MpType.meta,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单行玻璃输入框（v6）：用于补充要求、Sheet 里的短字段。
 *
 * `filled = false` 时不再叠一层玻璃面，直接放在已有的玻璃卡片里，
 * 避免两层玻璃相叠导致颜色发脏。
 */
@Composable
fun MpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle? = null,
    filled: Boolean = true,
) {
    val colors = MpTheme.colors
    val bodyStyle = textStyle ?: MpType.body

    val field: @Composable () -> Unit = {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = bodyStyle.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            decorationBox = { innerTextField ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (filled) Modifier.padding(horizontal = MpSpace.lg, vertical = 12.dp) else Modifier),
                ) {
                    androidx.compose.material3.Text(
                        text = label,
                        color = if (isError) colors.danger else colors.ink2,
                        style = MpType.caption,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    innerTextField()
                }
            },
        )
    }

    if (filled) {
        MpGlassPanel(
            modifier = modifier.fillMaxWidth(),
            shape = MpRadius.field,
            kind = MpGlassKind.Reading,
        ) {
            field()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) { field() }
    }
}

/** 玻璃搜索栏（v6）：42dp、清玻璃面、放大镜 17dp、17sp 文本。 */
@Composable
fun MpSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(MpSize.search)
                .mpGlass(colors = colors, shape = MpRadius.pill, strong = true)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colors.ink3,
                modifier = Modifier.height(17.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 7.dp),
            ) {
                if (value.isEmpty()) {
                    androidx.compose.material3.Text(
                        text = placeholder,
                        color = colors.ink3,
                        style = MpType.body,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MpType.body.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.accent),
                )
            }
        }
    }
}
