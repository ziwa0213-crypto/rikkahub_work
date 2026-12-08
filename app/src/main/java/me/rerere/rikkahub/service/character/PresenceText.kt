package me.rerere.rikkahub.service.character

object PresenceText {
    private val longDigits = Regex("\\d{6,}")
    private val whitespace = Regex("\\s+")
    fun clean(
        text: String,
        max: Int
    ): String = text.replace(longDigits, "***").replace(whitespace, " ").trim().take(max)
    fun title(value: String?) = value?.let { clean(it, 40) }
    fun body(value: String?) = value?.let { clean(it, 80) }
    fun vision(value: String?) = value?.let { clean(it, 500) }
}
