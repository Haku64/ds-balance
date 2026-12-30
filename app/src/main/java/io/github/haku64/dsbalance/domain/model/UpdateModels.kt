package io.github.haku64.dsbalance.domain.model

/** 应用更新信息，来自 GitHub Releases 最新正式版。 */
data class UpdateInfo(
    val version: String,
    val tagName: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    val apkUrl: String?,
    val apkSize: Long?,
    val publishedAt: String?,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Failure(val message: String) : UpdateCheckResult
}

/** 语义化版本比较，容忍前导 v、段数不同与预发布后缀。 */
object VersionComparer {
    fun normalize(raw: String): String = raw.trim().removePrefix("v").removePrefix("V")

    fun isNewer(candidate: String, current: String): Boolean {
        val normalizedCandidate = normalize(candidate)
        // 预发布版本不作为更新推送给普通用户
        if (normalizedCandidate.contains('-')) return false
        val target = parse(normalizedCandidate) ?: return false
        val base = parse(current) ?: return false
        val size = maxOf(target.size, base.size)
        for (index in 0 until size) {
            val left = target.getOrElse(index) { 0 }
            val right = base.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun parse(raw: String): List<Int>? {
        val core = normalize(raw).substringBefore('-').substringBefore('+').substringBefore(' ').trim()
        if (core.isEmpty()) return null
        val parts = core.split('.').map { part -> part.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() }
    }
}
