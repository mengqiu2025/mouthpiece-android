package com.mouthpiece.app.domain.update

/**
 * GitHub Release 中与「检查更新」相关的信息。
 *
 * @param tag Release 的 tag 名（如 `v0.1.7`），同时作为「跳过本版本」的持久化键。
 * @param versionName 规范化后的版本号（tag 去掉 `v` 前缀，如 `0.1.7`）。
 * @param releaseUrl Release 页面地址（无 APK 附件时作为兜底下载入口）。
 * @param downloadUrl APK 直链；Release 没有 APK 附件时为 null。
 * @param notes Release 说明正文（当前 UI 不展示，保留给后续「更新日志」使用）。
 */
data class ReleaseInfo(
    val tag: String,
    val versionName: String,
    val releaseUrl: String,
    val downloadUrl: String?,
    val notes: String = "",
)
