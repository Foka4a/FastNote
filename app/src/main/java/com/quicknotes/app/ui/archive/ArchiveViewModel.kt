package com.quicknotes.app.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quicknotes.app.domain.model.Note
import com.quicknotes.app.domain.repository.NoteRepository
import com.quicknotes.app.ui.components.NoteSelection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArchiveViewModel(private val noteRepository: NoteRepository) : ViewModel() {
    val notes: StateFlow<List<Note>> = noteRepository.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selection = NoteSelection(noteRepository, viewModelScope) { notes.value }

    fun unarchive(id: Long) { viewModelScope.launch { noteRepository.setArchived(id, false) } }
}
