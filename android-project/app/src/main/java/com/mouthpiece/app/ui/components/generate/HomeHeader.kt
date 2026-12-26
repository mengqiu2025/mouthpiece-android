package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpBrandMark
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLargeTitleHeader
import com.mouthpiece.app.ui.components.base.MpQuotaPill
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
import androidx.compose.foundation.layout.Column

/**
 * 首页头部（DESIGN.md v3 §6.1）：品牌导航行 + 34sp 大标题 + 15sp 副标题。
 *
 * [MpLargeTitleHeader] 的导航行只带「尾部操作」槽位；这里把一个占满剩余宽度的
 * 品牌行放进 `trailing`，于是导航行左侧是 [MpBrandMark] +「嘴替」，右侧是配额胶囊，
 * 与 iOS 的「导航行只放操作、标题属于内容层」一致。
 */
@Composable
fun HomeHeader(
    quotaText: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
) {
    val colors = MpTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        MpLargeTitleHeader(
            title = "不知道怎么回？",
            titleAlign = TextAlign.Center,
            trailing = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MpBrandMark()
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "嘴替", color = colors.ink, style = MpType.headline)
                    Spacer(modifier = Modifier.weight(1f))
                    MpQuotaPill(text = quotaText)
                }
            },
        )
        // 内容滚到头部下方时才显示分线，避免静止时给大标题加多余边框。
        if (showDivider) {
            MpHairline()
        }
    }
}
