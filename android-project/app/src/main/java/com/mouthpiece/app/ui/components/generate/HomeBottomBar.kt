package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpButtonPrimary
import com.mouthpiece.app.ui.components.base.MpGlassKind
import com.mouthpiece.app.ui.components.base.MpGlassPanel
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 首页底部操作条（v6）：悬浮清玻璃胶囊，内部是唯一主按钮；
 * 不再用整宽不透明底栏，内容从玻璃下方透出。键盘弹出时随 `imePadding()` 上移。
 *
 * 生成中把 [generating] 交给主按钮：按钮自己从「生成回复 → 生成中 → 打勾」，
 * 所以这里不再需要任何额外的成功提示。
 */
@Composable
fun HomeBottomBar(
    canGenerate: Boolean,
    generating: Boolean,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH, vertical = 10.dp),
    ) {
        MpGlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            shape = MpRadius.floating,
            kind = MpGlassKind.Clear,
            elevated = true,
        ) {
            MpButtonPrimary(
                text = "生成回复",
                onClick = onGenerate,
                // 生成中按钮本身要变成「生成中」，所以此时虽然不可再点，仍按可用态配色。
                enabled = canGenerate || generating,
                busy = generating,
                clickEnabled = canGenerate,
            )
        }
    }
}
