package com.mouthpiece.app.data.update

import com.mouthpiece.app.domain.update.ReleaseInfo

/**
 * 把 GitHub `GET /repos/{owner}/{repo}/releases/latest` 的 JSON 转成 [ReleaseInfo]。
 *
 * 只关心检查更新需要的字段：`tag_name` / `html_url` / `body` / `assets[]`。
 * APK 附件优先取文件名含 `release` 的那个，否则取第一个 `.apk`；
 * 没有 APK 附件时 [ReleaseInfo.downloadUrl] 为 null，UI 会退回打开 Release 页面。
 */
object GitHubReleaseParser {

    private const val APK_SUFFIX = ".apk"
    private const val RELEASE_HINT = "release"

    fun parse(json: String): ReleaseInfo? {
        val root = MiniJson.parse(json) as? JsonValue.Obj ?: return null
        val tag = (root.fields["tag_name"] as? JsonValue.Str)?.value?.trim().orEmpty()
        if (tag.isEmpty()) return null

        val releaseUrl = (root.fields["html_url"] as? JsonValue.Str)?.value?.trim().orEmpty()
        val notes = (root.fields["body"] as? JsonValue.Str)?.value?.trim().orEmpty()

        val apkAssets = (root.fields["assets"] as? JsonValue.Arr)
            ?.items
            .orEmpty()
            .mapNotNull { it as? JsonValue.Obj }
            .mapNotNull { asset ->
                val name = (asset.fields["name"] as? JsonValue.Str)?.value.orEmpty()
                val url = (asset.fields["browser_download_url"] as? JsonValue.Str)?.value.orEmpty()
                if (!url.endsWith(APK_SUFFIX, ignoreCase = true)) null else name to url
            }

        val downloadUrl = apkAssets.firstOrNull { it.first.contains(RELEASE_HINT, ignoreCase = true) }?.second
            ?: apkAssets.firstOrNull()?.second

        return ReleaseInfo(
            tag = tag,
            versionName = normalizeTag(tag),
            releaseUrl = releaseUrl,
            downloadUrl = downloadUrl,
            notes = notes,
        )
    }

    /** `v0.1.7` → `0.1.7`（版本比较用；tag 本身保留原样作为「跳过本版本」的键）。 */
    fun normalizeTag(tag: String): String {
        val trimmed = tag.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) trimmed.substring(1) else trimmed
    }
}
