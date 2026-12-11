package me.rerere.rikkahub.data.ai.prompts

/** 压缩指令，作为一条 user 消息追加在对话末尾。 */
internal fun buildCompressPrompt(
    additionalPrompt: String,
    locale: String,
    midTurn: Boolean = false,
    roleMode: Boolean = false,
): String = if (roleMode) {
    buildRoleCompressPrompt(additionalPrompt, locale, midTurn)
} else {
    buildWorkCompressPrompt(additionalPrompt, locale, midTurn)
}

private fun buildWorkCompressPrompt(
    additionalPrompt: String,
    locale: String,
    midTurn: Boolean,
): String = buildString {
    appendLine(
        """
        Write a summary of the conversation so far. It will replace the conversation history as the context for continuing it, so anything missing from the summary is lost.

        Do not call any tools. Output only the summary itself — no preamble, no explanation, no meta-commentary.

        The summary has to carry:
        - What the user wants, and how their requests changed over the conversation.
        - Facts, background, constraints and preferences that were stated or established.
        - Decisions that were made and the reasons behind them.
        - Concrete details needed to continue: names, numbers, file paths, commands, code, links, exact values. Quote them instead of describing them.
        - Problems that came up and whether they were resolved.
        - What is still unfinished, and what was being worked on right before this point.

        Write it as a few short paragraphs or a short list, whichever reads better. Do not force a fixed set of headings. Do not write a section for something that never came up, and never write “none”, “N/A” or a placeholder just to complete a structure.

        Requirements:
        - Write in the same language as the conversation; if unclear, use $locale
        - Be specific and concrete; prefer exact names and values over general descriptions
        - Do not add any explanation or commentary outside the summary
        """.trimIndent()
    )
    if (midTurn) {
        appendLine()
        appendLine(
            """
            This summary is being written in the middle of your work on the user's latest request, because the context is almost full. Right after it you will continue that work with only the summary as context, and the user will not see or answer anything in between. State exactly which steps are already done, which remain, and the very next action to take, so the work resumes without repeating finished steps.
            """.trimIndent()
        )
    }
    if (additionalPrompt.isNotBlank()) {
        appendLine()
        appendLine("Additional instructions from user: $additionalPrompt")
    }
}.trimEnd()

private fun buildRoleCompressPrompt(
    additionalPrompt: String,
    locale: String,
    midTurn: Boolean,
): String = buildString {
    appendLine(
        """
        Write a note to yourself about this conversation so far. It will replace the conversation history as the context for continuing it, so anything missing from the note is lost.

        Do not call any tools. Output only the note — no preamble, no headings, no engineering report.

        The note has to carry:
        - Who the user is to you, how you address each other, and how the relationship and mood have been in this conversation.
        - What you have talked about, what you agreed on or promised, and any plans you made together.
        - What was being discussed right before this point, and anything left hanging.
        - Concrete details that matter later: names, places, dates, things the user told you about themselves, running jokes or callbacks.
        - Your own way of speaking in this conversation, so you do not come back sounding like a different person.

        Write it as your own memory note: natural prose or a few short lines, in the same voice you use with the user. Do not turn it into a task list, do not use headings like “User Goals” or “Decisions”, and do not write “none” for anything that did not come up.

        Requirements:
        - Write in the same language as the conversation; if unclear, use $locale
        - Keep it concrete; do not invent events that did not happen
        """.trimIndent()
    )
    if (midTurn) {
        appendLine()
        appendLine(
            """
            This note is being written in the middle of your work on the user's latest request, because the context is almost full. Right after it you will continue that work with only the note as context, and the user will not see or answer anything in between. State exactly which steps are already done, which remain, and the very next action to take, without turning the note into an engineering report.
            """.trimIndent()
        )
    }
    if (additionalPrompt.isNotBlank()) {
        appendLine()
        appendLine("Additional instructions from user: $additionalPrompt")
    }
}.trimEnd()

internal val DEFAULT_COMPRESS_PROMPT = """
    Compress the following conversation into a summary that can serve as context for continuing it.

    Keep the facts, decisions and concrete details that are needed to continue: names, numbers, paths, commands and exact values. Leave out anything that did not come up rather than filling it with "none" or "N/A".
    Write in {locale}. Target approximately {target_tokens} tokens.
    Output the summary only, without explanation or meta-commentary.

    {additional_context}

    <conversation>
    {content}
    </conversation>
""".trimIndent()

internal val DEFAULT_GROUP_COMPRESS_PROMPT = """
    Compress this group conversation into a briefing for future context in {locale}.
    Preserve the owner's and deputy's requirements, decisions and conclusions in detail.
    Summarise other members by name with one or two sentences each. Do not invent facts.
    Preserve necessary filenames, identifiers and commands. Target {target_tokens} tokens.
    Start with a clear summary heading. Output only the briefing.
    {additional_context}
    <primary>
    {primary}
    </primary>
    <others>
    {others}
    </others>
""".trimIndent()
