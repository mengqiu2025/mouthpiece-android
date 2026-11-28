package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Scene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 意图 → 风格推荐纯函数单测（无 Android 依赖）。
 *
 * 覆盖：所有意图都有推荐、场景过滤、已选过滤、数量上限、映射 id 有效。
 */
class StyleRecommenderTest {

    @Test
    fun `每个意图都能给出推荐且 id 均存在`() {
        for (intent in Intent.entries) {
            val recommendations = StyleRecommender.recommend(intent, Scene.ALL, emptyList(), limit = 3)
            assertTrue("意图 $intent 没有推荐", recommendations.isNotEmpty())
            for (preset in recommendations) {
                assertEquals(preset.id, StyleCatalog.byId(preset.id)?.id)
            }
        }
    }

    @Test
    fun `默认只推荐两个`() {
        for (intent in Intent.entries) {
            val recommendations = StyleRecommender.recommend(intent, Scene.ALL, emptyList())
            assertTrue("意图 $intent 推荐数量超过默认上限", recommendations.size <= StyleRecommender.DEFAULT_LIMIT)
        }
    }

    @Test
    fun `只推荐当前场景可见的风格`() {
        for (scene in Scene.entries) {
            for (intent in Intent.entries) {
                val recommendations = StyleRecommender.recommend(intent, scene, emptyList(), limit = 3)
                for (preset in recommendations) {
                    assertTrue(
                        "场景 $scene 下推荐了不可见风格 ${preset.id}（scene=${preset.scene}）",
                        scene == Scene.ALL || preset.scene == scene,
                    )
                }
            }
        }
    }

    @Test
    fun `已选风格不会重复推荐`() {
        // FLIRT 映射 flirty/coquettish/aloof；已选 flirty 时只剩后两个
        val recommendations = StyleRecommender.recommend(
            intent = Intent.FLIRT,
            scene = Scene.ALL,
            selectedStyleIds = listOf("flirty"),
            limit = 2,
        )
        assertEquals(listOf("coquettish", "aloof"), recommendations.map { it.id })
    }

    @Test
    fun `limit 为 0 或负数时返回空`() {
        assertTrue(StyleRecommender.recommend(Intent.BLAME, Scene.ALL, emptyList(), limit = 0).isEmpty())
        assertTrue(StyleRecommender.recommend(Intent.BLAME, Scene.ALL, emptyList(), limit = -1).isEmpty())
    }

    @Test
    fun `恋爱场景下职场请求没有可推荐风格`() {
        // REQUEST 映射 pro/high_eq/soft_no：pro 与 soft_no 是 WORKPLACE、high_eq 是 GENERAL，
        // 在 LOVE 场景下都不可见 → 空列表（UI 会因此隐藏推荐条）
        val recommendations = StyleRecommender.recommend(Intent.REQUEST, Scene.LOVE, emptyList(), limit = 3)
        assertTrue(recommendations.isEmpty())
    }

    @Test
    fun `闲聊也有可直接用的推荐`() {
        val recommendations = StyleRecommender.recommend(Intent.CHAT, Scene.ALL, emptyList())
        assertTrue(recommendations.isNotEmpty())
        assertTrue(recommendations.all { it.scene == Scene.ALL || it.scene == Scene.SOCIAL || it.scene == Scene.GENERAL })
    }
}
