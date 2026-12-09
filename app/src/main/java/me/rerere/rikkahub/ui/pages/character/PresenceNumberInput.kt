package me.rerere.rikkahub.ui.pages.character

/** Accept pasted numbers without overflow; invalid/negative input becomes zero. */
internal fun parsePresenceNumber(input: String, maxValue: Int): Int {
    val number = input.trim()
    val parsed = number.toLongOrNull()
    if (parsed != null) return parsed.coerceIn(0L, maxValue.toLong()).toInt()
    return if (number.isNotEmpty() && number.all(Char::isDigit)) maxValue else 0
}
