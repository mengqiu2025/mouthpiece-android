package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 玻璃输入框（v4）：28dp 大圆角、更亮的玻璃面 + 高光边；不画焦点描边，
 * 错误时才显示 1dp 危险色边；label 13sp，正文 17sp。
 */
@Composable
fun MpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    supportingText: String? = null,
    counterText: String? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle? = null,
) {
    val colors = MpTheme.colors
    val bodyStyle = textStyle ?: MpType.body

    Column(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glassSurfaceStrong, MpRadius.card)
                .border(
                    width = 1.dp,
                    color = if (isError) colors.danger else colors.glassBorder,
                    shape = MpRadius.card,
                ),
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
                        .padding(horizontal = MpSpace.lg, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            color = if (isError) colors.danger else colors.ink2,
                            style = MpType.caption,
                            modifier = Modifier.weight(1f),
                        )
                        headerTrailing?.invoke()
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                color = colors.ink3,
                                style = bodyStyle,
                            )
                        }
                        innerTextField()
                    }
                    if (supportingText != null || counterText != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (supportingText != null) {
                                Text(
                                    text = supportingText,
                                    color = if (isError) colors.danger else colors.ink2,
                                    style = MpType.caption,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (counterText != null) {
                                Text(
                                    text = counterText,
                                    color = if (isError) colors.danger else colors.ink3,
                                    style = MpType.meta,
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

/** 玻璃搜索栏（v4）：42dp、20dp 圆角、放大镜 17dp、17sp 文本。 */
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
            .heightIn(min = MpSize.touch)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(MpSize.search)
                .background(colors.glassSurfaceStrong, MpRadius.card)
                .border(1.dp, colors.glassBorder, MpRadius.card)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colors.ink3,
                modifier = Modifier.size(17.dp),
            )
            Box(modifier = Modifier.weight(1f).padding(start = 7.dp)) {
                if (value.isEmpty()) {
                    Text(text = placeholder, color = colors.ink3, style = MpType.body)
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
