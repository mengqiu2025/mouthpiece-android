package com.mouthpiece.app

/**
 * 应用版本与渠道常量。
 *
 * 来自 `source/com/mouthpiece/app/AppInfo.java`（原实现是 Kotlin `object`，
 * `versionLabel` 是**硬编码字符串**，不读 BuildConfig）。
 * 2026-11-28 起版本号随发版升到 0.1.6 / 构建号 6（与 `build.gradle.kts` 保持一致），
 * 其余渠道常量与原版一致。
 */
object AppInfo {

    /** 渠道名。原版为内测阶段产物。 */
    const val CHANNEL: String = "内测版"

    /** 设置页「关于」展示的版本标签。 */
    val versionLabel: String get() = "内测版 v0.2.0"

    /** 构建号，与 versionCode 对应。 */
    val buildNumber: Int get() = 8

    /** 形如 `v0.1.6 (6)`。 */
    val versionWithBuild: String get() = "v0.2.0 ($buildNumber)"
}
