package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * iOS 轻提示（DESIGN.md v3）：反色胶囊、13sp、底部居中，1.8s 自动消失。
 *
 * 位置在底部导航上方（Scaffold 管理）；不加图标/操作。
 */
@Composable
fun MpSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MpSpace.screenH, vertical = MpSpace.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = data.visuals.message,
                color = colors.snackbarInk,
                style = MpType.caption,
                modifier = Modifier
                    .background(colors.snackbarBg, MpRadius.pill)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}
