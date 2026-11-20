package com.mouthpiece.app

/**
 * 应用版本与渠道常量。
 *
 * 忠实还原自 `source/com/mouthpiece/app/AppInfo.java`：
 * 原实现是 Kotlin `object`，`versionLabel` 是**硬编码字符串**（不读 BuildConfig），
 * 这里保持一致，避免「关于」页文案与原版不一致。
 */
object AppInfo {

    /** 渠道名。原版为内测阶段产物。 */
    const val CHANNEL: String = "内测版"

    /** 设置页「关于」展示的版本标签。 */
    val versionLabel: String get() = "内测版 v0.1.4"

    /** 构建号，与 versionCode 对应。 */
    val buildNumber: Int get() = 5

    /** 形如 `v0.1.4 (5)`。 */
    val versionWithBuild: String get() = "v0.1.4 ($buildNumber)"
}
