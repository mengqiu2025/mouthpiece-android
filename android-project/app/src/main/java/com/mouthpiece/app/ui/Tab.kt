package com.mouthpiece.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 底部导航的 4 个 Tab。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/Tab.java`：
 * 文案与图标一一对应，顺序即底部栏顺序。
 */
enum class Tab(val label: String, val icon: ImageVector) {
    GENERATE("生成", Icons.Filled.Home),
    HISTORY("历史", Icons.AutoMirrored.Filled.List),
    PERSONA("对象", Icons.Filled.Person),
    SETTINGS("设置", Icons.Filled.Settings),
}
