package com.quicknotes.app.ui.components

import com.quicknotes.app.domain.FakeNoteRepository
import com.quicknotes.app.domain.model.CaptureSource
import com.quicknotes.app.domain.model.Note
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteSelectionTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = FakeNoteRepository()
    private lateinit var selection: NoteSelection
    private val events = mutableListOf<UiEvent>()
    private lateinit var collector: Job

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val scope = CoroutineScope(dispatcher + Job())
        selection = NoteSelection(repo, scope) { repo.notes.value }
        collector = scope.launch { selection.events.collect { events += it } }
    }

    @After
    fun tearDown() {
        collector.cancel()
        Dispatchers.resetMain()
    }

    private suspend fun note(title: String, favorite: Boolean = false) = repo.saveNote(
        Note(title = title, content = "", createdAt = 1, updatedAt = 1, folderId = null,
            favorite = favorite, archived = false, inbox = true, captureSource = CaptureSource.APP)
    )

    @Test
    fun togglesEnterAndLeaveSelectionMode() = runTest {
        val a = note("A"); val b = note("B")
        assertFalse(selection.active)
        selection.toggle(a)
        assertTrue(selection.active)
        selection.toggle(b)
        assertEquals(setOf(a, b), selection.selected.value)
        selection.toggle(a); selection.toggle(b)
        assertFalse(selection.active) // deselecting the last one leaves the mode
        selection.toggle(a)
        selection.clear()
        assertFalse(selection.active)
    }

    @Test
    fun batchArchiveAppliesToEveryIdAndLeavesMode() = runTest {
        val a = note("A"); val b = note("B"); val c = note("C")
        selection.toggle(a); selection.toggle(b)
        selection.setArchived(true)
        assertTrue(repo.getNote(a)!!.archived && repo.getNote(b)!!.archived)
        assertFalse(repo.getNote(c)!!.archived)
        assertFalse(selection.active)
    }

    @Test
    fun favoriteFavoritesAllIfAnyIsNotFavoriteElseUnfavorites() = runTest {
        val a = note("A", favorite = true); val b = note("B")
        selection.toggle(a); selection.toggle(b)
        selection.favorite()
        assertTrue(repo.getNote(a)!!.favorite && repo.getNote(b)!!.favorite)
        selection.toggle(a); selection.toggle(b)
        selection.favorite()
        assertFalse(repo.getNote(a)!!.favorite || repo.getNote(b)!!.favorite)
    }

    @Test
    fun moveSetsFolderOnAllAndNullMeansNoFolder() = runTest {
        val a = note("A"); val b = note("B")
        selection.toggle(a); selection.toggle(b)
        selection.move(7L)
        assertEquals(7L, repo.getNote(a)!!.folderId)
        assertEquals(7L, repo.getNote(b)!!.folderId)
        selection.toggle(a)
        selection.move(null)
        assertNull(repo.getNote(a)!!.folderId)
        assertEquals(7L, repo.getNote(b)!!.folderId)
    }

    @Test
    fun deleteRemovesAllAndUndoRestoresAll() = runTest {
        val a = note("A"); val b = note("B")
        selection.toggle(a); selection.toggle(b)
        selection.delete()
        assertTrue(repo.notes.value.isEmpty())
        assertEquals("2 notas excluídas", events.last().message)
        events.last().undo!!.invoke()
        assertEquals(setOf(a, b), repo.notes.value.map { it.id }.toSet())
        assertEquals("A", repo.getNote(a)!!.title)
    }

    @Test
    fun pruneDropsIdsThatLeftTheListAndExitsModeWhenEmpty() = runTest {
        val a = note("A"); val b = note("B")
        selection.toggle(a); selection.toggle(b)
        repo.deleteNote(a)
        selection.prune()
        assertEquals(setOf(b), selection.selected.value)
        repo.deleteNote(b)
        selection.prune()
        assertFalse(selection.active)
    }

    @Test
    fun batchIgnoresSelectedIdsNoLongerInTheList() = runTest {
        val a = note("A"); val b = note("B")
        selection.toggle(a); selection.toggle(b)
        repo.deleteNote(a)
        selection.delete() // no prune call in between
        assertEquals("1 nota excluída", events.last().message)
    }
}
