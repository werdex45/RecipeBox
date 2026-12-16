package ru.werdex.recipebox.domain.util

private const val NUMBER = """\d+(?:[.,]\d+)?"""
private const val SPACE = """[\p{Zs}\t]"""
private const val AMOUNT = """(?:от$SPACE+)?$NUMBER(?:$SPACE*(?:[-–—…]|до|или)$SPACE*$NUMBER)?"""
private const val UNIT = """минут[уы]?|мин\.?|час(?:а|ов)?|секунд[уы]?|сек\.?"""
private val durationPattern = Regex(
    """(?<![\p{L}\d.,/–—-])(?:($AMOUNT)$SPACE*($UNIT)(?![\p{L}\d])|($UNIT)$SPACE+($AMOUNT)(?![\p{L}\d]))""",
    RegexOption.IGNORE_CASE
)
private val relativeDurationPrefix = Regex("""(?<!\p{L})за$SPACE+$""", RegexOption.IGNORE_CASE)
private val relativeDurationSuffix = Regex("""^$SPACE+до(?!\p{L})""", RegexOption.IGNORE_CASE)

internal fun stepTimerSeconds(description: String, storedSeconds: Int?): Int? {
    if (storedSeconds != null && storedSeconds > 0) return storedSeconds

    val matches = durationPattern.findAll(description).iterator()
    if (!matches.hasNext()) return null
    val match = matches.next()
    if (matches.hasNext()) return null

    // "За 10 минут до окончания" is a point in another timer's countdown.
    if (relativeDurationPrefix.containsMatchIn(description.substring(0, match.range.first)) &&
        relativeDurationSuffix.containsMatchIn(description.substring(match.range.last + 1))
    ) return null

    val amount = match.groupValues[1].ifEmpty { match.groupValues[4] }.replace(',', '.')
    val value = amount.toBigDecimalOrNull() ?: return null
    val unit = match.groupValues[2].ifEmpty { match.groupValues[3] }.lowercase()
    val secondsPerUnit = when {
        unit.startsWith("мин") -> 60
        unit.startsWith("час") -> 3_600
        else -> 1
    }
    val seconds = value * secondsPerUnit.toBigDecimal()
    return runCatching { seconds.intValueExact() }.getOrNull()?.takeIf { it > 0 }
}
