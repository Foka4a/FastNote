package com.quicknotes.app.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quicknotes.app.domain.model.Note
import com.quicknotes.app.domain.repository.NoteRepository
import com.quicknotes.app.domain.repository.TagRepository
import com.quicknotes.app.ui.components.NoteSelection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InboxNoteUi(val note: Note, val tagNames: List<String>)

class InboxViewModel(
    private val noteRepository: NoteRepository,
    tagRepository: TagRepository
) : ViewModel() {
    val notes: StateFlow<List<InboxNoteUi>> = noteRepository.observeInbox()
        .combine(tagRepository.observeTags()) { notes, tags ->
            val names = tags.associate { it.id to it.name }
            notes.map { note -> InboxNoteUi(note, note.tagIds.mapNotNull { names[it] }) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selection = NoteSelection(noteRepository, viewModelScope) { notes.value.map { it.note } }

    fun setFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch {
            noteRepository.setFavorite(id, favorite)
            selection.emit(if (favorite) "Favoritado" else "Removido dos favoritos") { setFavorite(id, !favorite) }
        }
    }

    fun setArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            noteRepository.setArchived(id, archived)
            selection.emit(if (archived) "Arquivado" else "Desarquivado") { setArchived(id, !archived) }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            val note = noteRepository.getNote(id) ?: return@launch
            noteRepository.deleteNote(id)
            selection.emit("Nota excluída") { viewModelScope.launch { noteRepository.saveNote(note) } }
        }
    }
}
