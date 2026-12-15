package me.rerere.rikkahub.ui.pages.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Edit03
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController

/** Only list content, never nest the classic pages' Scaffold in the IM home. */
@Composable
internal fun HomeOwnersTab(settings: Settings, contentPadding: PaddingValues,
    onCharacter: (Character) -> Unit, onGroup: (Group) -> Unit) {
    val nav = LocalNavController.current
    LazyColumn(contentPadding = contentPadding) {
        if (settings.uiMode == UiMode.ROLE) {
            items(settings.characters, key = { it.id }) { character ->
                ListItem(onClick = { onCharacter(character) },
                    leadingContent = { UIAvatar(character.name, character.avatar, modifier = Modifier.size(48.dp), onClick = { onCharacter(character) }) },
                    supportingContent = { Text(character.tags.joinToString(" · "), maxLines = 1) },
                    trailingContent = { IconButton(onClick = { nav.navigate(Screen.CharacterDetail(character.id.toString())) }) {
                        Icon(HugeIcons.Edit03, stringResource(R.string.edit))
                    } }) { Text(character.name, maxLines = 1) }
            }
        } else {
            items(settings.groups, key = { it.id }) { group ->
                ListItem(onClick = { onGroup(group) },
                    leadingContent = { UIAvatar(group.name, group.avatar, modifier = Modifier.size(48.dp), onClick = { onGroup(group) }) },
                    supportingContent = { Text(group.members.mapNotNull { ref -> settings.groupMembers.find { it.id == ref.memberId }?.name }.joinToString(" · "), maxLines = 1) },
                    trailingContent = { IconButton(onClick = { nav.navigate(Screen.GroupConfig(group.id.toString())) }) {
                        Icon(HugeIcons.Edit03, stringResource(R.string.edit))
                    } }) { Text(group.name, maxLines = 1) }
            }
        }
    }
}
