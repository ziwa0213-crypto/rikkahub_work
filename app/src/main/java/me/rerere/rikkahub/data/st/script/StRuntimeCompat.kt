package me.rerere.rikkahub.data.st.script

import me.rerere.rikkahub.data.datastore.Settings

/** Work stores ST presets separately. Never repurpose assistant mode-injection IDs. */
internal fun Settings.selectTavernPreset(name: String): Settings =
    if (name.isEmpty() || name in tavernPresets) copy(tavernSelectedPreset = name) else this
