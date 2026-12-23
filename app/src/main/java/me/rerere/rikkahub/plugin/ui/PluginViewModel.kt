package me.rerere.rikkahub.plugin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.plugin.manager.PluginManager

internal class PluginViewModel(val manager: PluginManager, store: SettingsStore) : ViewModel() {
    val settings = store.settingsFlow
    val entries = manager.entries
    val feedback = MutableStateFlow<Int?>(null)

    fun run(saved: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                feedback.value = null
                block()
                if (saved) feedback.value = R.string.plugin_manage_saved
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback.value = R.string.plugin_manage_error
            }
        }
    }

    init {
        if (manager.isEnabled()) run { manager.refresh() }
    }
}
