package com.mouthpiece.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 底部导航的 4 个 Tab（顺序即底部栏顺序）。
 *
 * v3 按 HIG `tab-bars.md`：选中态用实心图标，未选态用描边图标。
 */
enum class Tab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    GENERATE("生成", Icons.Outlined.Home, Icons.Filled.Home),
    HISTORY("历史", Icons.Outlined.Schedule, Icons.Filled.Schedule),
    PERSONA("联系人", Icons.Outlined.PersonOutline, Icons.Filled.Person),
    SETTINGS("设置", Icons.Outlined.Settings, Icons.Filled.Settings),
}
