package me.rerere.rikkahub.data.st.runtime

import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.st.`import`.TavernCharacterData

/** Non-persisted view; edits to the character always take priority over its original import. */
internal fun cardView(c: Character) = TavernCharacterData(
    name = c.name, description = c.description, scenario = c.scenario, personality = c.personality,
    firstMessage = c.firstMessage, mesExample = c.exampleMessages, alternateGreetings = c.alternateGreetings,
    systemPrompt = c.characterSystemPrompt, postHistoryInstructions = c.postHistoryInstructions, creatorNotes = c.creatorNotes,
    tags = c.tags, nickname = c.nickname, characterVersion = c.characterVersion, extensionsRaw = c.rawExtensions,
    depthPrompt = c.depthPrompt, depthPromptRole = c.depthPromptRole, depthPromptDepth = c.depthPromptDepth,
)
