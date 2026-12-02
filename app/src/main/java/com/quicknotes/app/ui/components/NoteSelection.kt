package com.quicknotes.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicknotes.app.domain.model.Folder
import com.quicknotes.app.domain.model.Note
import com.quicknotes.app.domain.repository.NoteRepository
import com.quicknotes.app.ui.theme.Nocturne
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One-shot snackbar event: a message and an optional undo. */
data class UiEvent(val message: String, val undo: (() -> Unit)? = null)

/** Multi-select state + batch actions shared by every note list. Batches just loop the per-note
 *  repository methods (no transaction: a failure midway leaves the earlier notes changed). */
class NoteSelection(
    private val repo: NoteRepository,
    private val scope: CoroutineScope,
    private val current: () -> List<Note>
) {
    private val _selected = MutableStateFlow<Set<Long>>(emptySet())
    val selected: StateFlow<Set<Long>> = _selected.asStateFlow()
    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val active get() = _selected.value.isNotEmpty()

    /** Long-press enters the mode; later taps toggle. Deselecting the last note leaves it. */
    fun toggle(id: Long) {
        _selected.value = if (id in _selected.value) _selected.value - id else _selected.value + id
    }

    fun selectAll() {
        _selected.value = if (active) emptySet() else current().map { it.id }.toSet()
    }

    fun clear() { _selected.value = emptySet() }

    /** Drops selected ids that are no longer in the visible list (archived, deleted, unfavorited...). */
    fun prune() {
        val visible = current().map { it.id }.toSet()
        _selected.value = _selected.value.filterTo(HashSet()) { it in visible }
    }

    fun anyNotFavorite() = current().any { it.id in _selected.value && !it.favorite }

    fun emit(message: String, undo: (() -> Unit)? = null) { _events.tryEmit(UiEvent(message, undo)) }

    fun favorite() {
        val target = anyNotFavorite()
        if (target) batch("favoritada", "favoritadas") { repo.setFavorite(it, true) }
        else batch("removida dos favoritos", "removidas dos favoritos") { repo.setFavorite(it, false) }
    }

    fun setArchived(archived: Boolean) =
        if (archived) batch("arquivada", "arquivadas") { repo.setArchived(it, true) }
        else batch("desarquivada", "desarquivadas") { repo.setArchived(it, false) }

    fun move(folderId: Long?) = batch("movida", "movidas") { id ->
        repo.getNote(id)?.let { repo.saveNote(it.copy(folderId = folderId)) }
    }

    fun delete() {
        val ids = takeIds()
        scope.launch {
            val notes = ids.mapNotNull { repo.getNote(it) }
            notes.forEach { repo.deleteNote(it.id) }
            emit(count(notes.size, "nota excluída", "notas excluídas")) {
                scope.launch { notes.forEach { repo.saveNote(it) } } // same ids: repository reinserts them
            }
        }
    }

    private fun takeIds(): Set<Long> {
        prune()
        return _selected.value.also { _selected.value = emptySet() }
    }

    private fun batch(one: String, many: String, action: suspend (Long) -> Unit) {
        val ids = takeIds()
        scope.launch {
            ids.forEach { action(it) }
            emit(count(ids.size, "nota $one", "notas $many"))
        }
    }

    private fun count(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"
}

/** Per-screen glue: system back / leaving the screen exits the mode, snackbar events, the
 *  contextual top bar and the move-to-folder dialog. Place it above the list. */
@Composable
fun SelectionHost(
    selection: NoteSelection,
    folders: List<Folder>,
    visibleIds: List<Long>,
    archive: Boolean = true
) {
    val selected by selection.selected.collectAsState()
    val snackbarHostState = LocalSnackbarHostState.current
    var pickFolder by remember { mutableStateOf(false) }

    LaunchedEffect(visibleIds) { selection.prune() }
    BackHandler(enabled = selected.isNotEmpty()) { selection.clear() }
    DisposableEffect(selection) { onDispose { selection.clear() } }
    LaunchedEffect(selection) {
        selection.events.collect { event ->
            val result = snackbarHostState.showSnackbar(event.message, if (event.undo != null) "DESFAZER" else null)
            if (result == SnackbarResult.ActionPerformed) event.undo?.invoke()
        }
    }

    if (selected.isNotEmpty()) {
        val n = selected.size
        val allFav = !selection.anyNotFavorite()
        Row(
            Modifier
                .fillMaxWidth()
                .testTag("selection_bar")
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .background(Nocturne.SurfaceElevated, RoundedCornerShape(14.dp))
                .border(1.dp, Nocturne.AccentBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarButton(Icons.Filled.Close, "Sair da seleção", selection::clear)
            Text(
                if (n == 1) "1 selecionada" else "$n selecionadas",
                color = Nocturne.AccentText, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
            )
            BarButton(Icons.Filled.Star, if (allFav) "Remover dos favoritos" else "Favoritar", selection::favorite)
            BarButton(
                if (archive) Icons.Filled.Archive else Icons.AutoMirrored.Filled.ArrowBack,
                if (archive) "Arquivar" else "Desarquivar"
            ) { selection.setArchived(archive) }
            BarButton(Icons.Filled.Folder, "Mover para pasta") { pickFolder = true }
            BarButton(Icons.Filled.Delete, "Excluir", selection::delete)
        }
    }

    if (pickFolder) {
        AlertDialog(
            onDismissRequest = { pickFolder = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickFolder = false }) { Text("Cancelar") } },
            title = { Text("Mover para") },
            text = {
                Column(Modifier.testTag("folder_picker")) {
                    (listOf<Folder?>(null) + folders).forEach { f ->
                        Text(
                            f?.name ?: "Sem pasta",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickFolder = false; selection.move(f?.id) }
                                .padding(vertical = 14.dp)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun BarButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = Nocturne.TextPrimary.copy(alpha = .85f), modifier = Modifier.size(21.dp))
    }
}
