package me.rerere.rikkahub.data.st.runtime

import me.rerere.rikkahub.data.st.macro.MacroVarKeyOps
import me.rerere.rikkahub.data.st.macro.MacroVariableStore

internal class TavernMacroStore(private val chatKey: String?) : MacroVariableStore {
    override fun get(name: String) = TavernVariableStore.macroGet(chatKey, name)
    override fun has(name: String) = TavernVariableStore.macroHas(chatKey, name)
    override fun set(name: String, value: String) = TavernVariableStore.macroSet(chatKey, name, value)
    override fun del(name: String) = TavernVariableStore.macroDelete(chatKey, name)
    override fun inc(name: String) = TavernVariableStore.macroInc(chatKey, name)
    override fun dec(name: String) = TavernVariableStore.macroDec(chatKey, name)
    override fun add(name: String, value: String) {
        TavernVariableStore.macroAdd(chatKey, name, value)
    }
    override fun getAtKey(name: String, key: String) = MacroVarKeyOps.getAtKey(get(name), key)
    override fun setAtKey(
        name: String,
        key: String,
        value: String
    ) = set(name, MacroVarKeyOps.setAtKey(get(name), key, value))
}
