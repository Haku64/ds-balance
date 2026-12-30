package io.github.haku64.dsbalance.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val amountFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).apply {
    roundingMode = RoundingMode.HALF_UP
}

private val axisFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US)).apply {
    roundingMode = RoundingMode.HALF_UP
}

private val dateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())
private val shortDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MM-dd", Locale.getDefault())
private val shortDateYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())
private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

fun currencySymbol(currency: String): String = when (currency.uppercase(Locale.ROOT)) {
    "CNY" -> "¥"
    "JPY" -> "¥"
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "HKD" -> "HK$"
    else -> currency.uppercase(Locale.ROOT) + " "
}

fun formatAmount(amount: BigDecimal, currency: String, withSymbol: Boolean = true): String {
    val number = amountFormat.format(amount.setScale(2, RoundingMode.HALF_UP))
    return if (withSymbol) currencySymbol(currency) + number else number
}

/** 坐标轴用的紧凑金额，去掉千分位以外的小数冗余。 */
fun formatAxisAmount(amount: BigDecimal, currency: String): String =
    currencySymbol(currency) + axisFormat.format(amount)

fun formatSignedDelta(delta: BigDecimal, currency: String): String {
    val sign = when {
        delta.signum() > 0 -> "+"
        delta.signum() < 0 -> "-"
        else -> ""
    }
    return sign + currencySymbol(currency) + amountFormat.format(delta.abs().setScale(2, RoundingMode.HALF_UP))
}

fun formatDateTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

fun formatShortDate(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(shortDateFormatter)

fun formatShortDateWithYear(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(shortDateYearFormatter)

fun formatTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(timeFormatter)

fun formatRelativeTime(epochMs: Long, now: Long = System.currentTimeMillis()): String {
    val diff = now - epochMs
    return when {
        diff < 0 -> "刚刚"
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000} 分钟前"
        diff < 86_400_000 -> "${diff / 3_600_000} 小时前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000} 天前"
        else -> formatDateTime(epochMs)
    }
}

fun formatPointTime(epochMs: Long): String = formatShortDate(epochMs) + " " + formatTime(epochMs)

fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private val markdownHeading = Regex("^#{1,6}\\s*", RegexOption.MULTILINE)
private val markdownLink = Regex("\\[([^]]+)]\\(([^)]+)\\)")

/** 把 GitHub Release 的简单 Markdown 转成纯文本，避免弹窗里出现 ##、**、反引号等标记。 */
fun plainReleaseNotes(raw: String): String = raw
    .replace("\r\n", "\n")
    .replace(markdownHeading, "")
    .replace(markdownLink, "$1")
    .replace("**", "")
    .replace("__", "")
    .replace("`", "")
    .trim()
