package me.rerere.rikkahub.data.model

import me.rerere.rikkahub.data.skills.SkillFrontmatterParser
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** A section is an event/topic/scene, not an individual chat message. */
data class ChronicleSection(
    val id: String,
    val title: String,
    val time: String,
    val links: String,
    val body: String,
) {
    val outlineLine: String get() = "- $id | $title | $time" +
        links.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
}

data class ChronicleOutline(val sections: List<ChronicleSection>) {
    val text: String get() = sections.joinToString("\n") { it.outlineLine }

    fun sectionOf(id: String): String? = sections.singleOrNull { it.id == id }?.body

    companion object {
        const val MAX_ENTRIES = 150
        const val MAX_CHARACTERS = 6_000
        private val outlineHeading = Regex("(?m)^##[ \\t]+大纲[ \\t]*\\r?$")
        private val heading = Regex("(?m)^##[ \\t]+([^\\r\\n]+)\\r?$")
        private val line = Regex("^- (e[0-9]{2,}) \\| ([^|]+) \\| (\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2})(?: \\| (.+))?$")
        private val dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)

        fun parseOutline(content: String): ChronicleOutline {
            val body = SkillFrontmatterParser.extractBody(content)
            val outlines = outlineHeading.findAll(body).toList()
            require(outlines.size == 1) { "A chronicle needs exactly one ## 大纲." }
            val outlineStart = outlines.single().range.last + 1
            val headings = heading.findAll(body, outlineStart).toList()
            require(headings.isNotEmpty()) { "A chronicle needs at least one content section." }
            val outline = body.substring(outlineStart, headings.first().range.first).trim()
            require(
                outline.codePointCount(0, outline.length) <= MAX_CHARACTERS
            ) { "Outline exceeds 6000 characters; merge related sections without losing details." }
            val lines = outline.lines().filter { it.isNotBlank() }
            require(
                lines.size in 1..MAX_ENTRIES
            ) { "Outline exceeds 150 entries; merge related sections without losing details." }
            require(lines.size == headings.size) { "Outline and content sections must correspond one-to-one." }
            val sections = lines.mapIndexed { index, text ->
                val match =
                    requireNotNull(
                        line.matchEntire(text.trim())
                    ) { "Invalid outline entry: expected - e01 | title | YYYY-MM-DD HH:mm [| links]." }
                val (id, title, time, links) = match.destructured
                require((id.drop(1).toIntOrNull() ?: 0) > 0) { "Section ids start at e01." }
                require(title == title.trim() && title.isNotBlank() && title.codePointCount(0, title.length) <= 24) {
                    "Section titles must summarize the content in at most 24 characters; rephrase, do not truncate."
                }
                require(
                    runCatching { LocalDateTime.parse(time, dateFormat) }.isSuccess
                ) { "Invalid section timestamp." }
                require(
                    headings[index].groupValues[1].trim() == "$id $title"
                ) { "Outline and section titles must match exactly." }
                val start = headings[index].range.first
                val end = headings.getOrNull(index + 1)?.range?.first ?: body.length
                val section = body.substring(start, end).trimEnd()
                require(
                    section.substringAfter('\n', "").isNotBlank()
                ) { "A section must contain details, not just a heading." }
                ChronicleSection(id, title, time, links, section)
            }
            require(sections.map { it.id }.distinct().size == sections.size) { "Duplicate chronicle section id." }
            return ChronicleOutline(sections)
        }

        fun validationError(content: String): String? = try {
            val metadata = SkillFrontmatterParser.parse(content)
            require(metadata["type"] == "chronicle") { "Chronicle frontmatter requires type: chronicle." }
            require(!metadata["summary"].isNullOrBlank() && !metadata["range"].isNullOrBlank()) {
                "Chronicle frontmatter requires a model-written summary and a time range."
            }
            parseOutline(content)
            null
        } catch (e: IllegalArgumentException) {
            e.message ?: "Invalid chronicle format."
        }
    }
}

/** Merge a complete, independently valid fragment without ever copying/losing old details. */
internal fun appendChronicleFragment(current: String, fragment: String): String {
    val old = ChronicleOutline.parseOutline(current)
    val next = ChronicleOutline.parseOutline(fragment)
    val highest = old.sections.maxOf { it.id.drop(1).toInt() }
    val added = next.sections.mapIndexed { index, section ->
        val id = "e${(highest + index + 1).toString().padStart(2, '0')}"
        section.copy(
            id = id,
            body = section.body.replaceFirst("## ${section.id} ${section.title}", "## $id ${section.title}")
        )
    }
    val metadata = SkillFrontmatterParser.parse(current).toMap().toMutableMap()
    val newMetadata = SkillFrontmatterParser.parse(fragment)
    metadata["summary"] = newMetadata["summary"]
    val sections = old.sections + added
    metadata["range"] = "${sections.minOf { it.time }} ~ ${sections.maxOf { it.time }}"
    return SkillFrontmatterParser.compose(metadata, buildString {
        appendLine("## 大纲")
        appendLine(ChronicleOutline(sections).text)
        appendLine()
        append(sections.joinToString("\n\n") { it.body })
    })
}

internal fun startChronicleVolume(fragment: String, number: Int): String {
    val parsed = ChronicleOutline.parseOutline(fragment)
    val sections = parsed.sections.mapIndexed { index, section ->
        val id = "e${(index + 1).toString().padStart(2, '0')}"
        section.copy(
            id = id,
            body = section.body.replaceFirst("## ${section.id} ${section.title}", "## $id ${section.title}")
        )
    }
    val metadata = SkillFrontmatterParser.parse(fragment).toMap().toMutableMap()
    metadata["name"] = "卷$number"
    return SkillFrontmatterParser.compose(
        metadata,
        "## 大纲\n${ChronicleOutline(sections).text}\n\n" +
            sections.joinToString("\n\n") { it.body }
    )
}
