package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.ui.components.base.MpSegmented
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 「场景」选择（v4.1）：与历史页「全部 / 只看收藏」一致的扁平结构——
 * 不再套分组标题 + 玻璃卡片 + 内层 Box，直接是一条分段控件；减少一层壳。
 */
@Composable
fun SceneSection(
    scene: Scene,
    onSceneChange: (Scene) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scenes = Scene.entries
    MpSegmented(
        options = scenes.map { it.label },
        selectedIndex = scenes.indexOf(scene).coerceAtLeast(0),
        onSelect = { index -> onSceneChange(scenes[index]) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH, vertical = 8.dp),
    )
}
