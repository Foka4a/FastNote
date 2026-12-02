package com.quicknotes.app.ui.folders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.quicknotes.app.domain.model.Folder
import com.quicknotes.app.ui.components.EmptyHint
import com.quicknotes.app.ui.components.SelectionHost
import com.quicknotes.app.ui.components.NoteListRow
import com.quicknotes.app.ui.components.noteMeta

@Composable
fun FolderNotesScreen(viewModel: FolderNotesViewModel, onNoteClick: (Long) -> Unit = {}, folders: List<Folder> = emptyList()) {
    val notes by viewModel.notes.collectAsState()
    val selection = viewModel.selection
    val selected by selection.selected.collectAsState()
    Column(Modifier.fillMaxSize()) {
    SelectionHost(selection, folders, notes.map { it.id })
    LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("folder_notes_list")) {
        items(notes, key = { it.id }) { note ->
            // ponytail: NoteListRow requires an action; the chevron just opens the note too.
            NoteListRow(
                title = note.title, content = note.content, meta = noteMeta(note.captureSource, note.updatedAt),
                actionIcon = Icons.Filled.ChevronRight, actionDescription = "Abrir",
                onClick = { if (selection.active) selection.toggle(note.id) else onNoteClick(note.id) },
                onAction = { if (selection.active) selection.toggle(note.id) else onNoteClick(note.id) },
                selected = note.id in selected, onLongClick = { selection.toggle(note.id) }
            )
        }
        if (notes.isEmpty()) {
            item { EmptyHint("Pasta vazia. Mova notas para cá pelo editor.") }
        }
    }
    }
}
