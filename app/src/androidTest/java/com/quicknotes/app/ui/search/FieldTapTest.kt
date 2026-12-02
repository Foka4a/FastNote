package com.quicknotes.app.ui.search

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.centerY
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quicknotes.app.domain.model.Folder
import com.quicknotes.app.domain.model.Tag
import com.quicknotes.app.domain.repository.TagRepository
import com.quicknotes.app.ui.tags.TagsScreen
import com.quicknotes.app.ui.tags.TagsViewModel
import com.quicknotes.app.domain.repository.FolderRepository
import com.quicknotes.app.domain.repository.NoteRepository
import com.quicknotes.app.domain.usecase.SearchNotesUseCase
import com.quicknotes.app.ui.folders.FoldersScreen
import com.quicknotes.app.ui.folders.FoldersViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Proxy

/** Regression: the whole search / new-folder box must take focus on touch, not only the text glyph area. */
@RunWith(AndroidJUnit4::class)
class FieldTapTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Nothing is typed, so no repository method is invoked.
    private val noteRepo = Proxy.newProxyInstance(
        NoteRepository::class.java.classLoader, arrayOf(NoteRepository::class.java)
    ) { _, _, _ -> null } as NoteRepository

    private val folderRepo = object : FolderRepository {
        override fun observeFolders(): Flow<List<Folder>> = flowOf(emptyList())
        override suspend fun createFolder(name: String, parentId: Long?): Long = 1L
        override suspend fun deleteFolder(id: Long) {}
    }

    private val tagRepo = object : TagRepository {
        override fun observeTags(): Flow<List<Tag>> = flowOf(emptyList())
        override suspend fun createTag(name: String): Long = 1L
        override suspend fun deleteTag(id: Long) {}
    }

    // Clicks the CONTAINER's left padding/icon area and right edge with the field empty: the whole box must focus the input.
    private fun checkBothEdges(tag: String) {
        composeRule.onNodeWithTag(tag + "_container").performTouchInput { click(Offset(4f, centerY)) }
        composeRule.onNodeWithTag(tag).assertIsFocused()
        composeRule.onNodeWithTag(tag + "_container").performTouchInput { click(Offset(width - 4f, centerY)) }
        composeRule.onNodeWithTag(tag).assertIsFocused()
    }

    @Test
    fun searchFieldContainerFocusesInput() {
        composeRule.setContent { SearchScreen(SearchViewModel(SearchNotesUseCase(noteRepo))) }
        checkBothEdges("search_field")
    }

    @Test
    fun newFolderContainerFocusesInput() {
        composeRule.setContent { FoldersScreen(FoldersViewModel(folderRepo)) }
        checkBothEdges("new_folder_field")
    }

    @Test
    fun newTagContainerFocusesInput() {
        composeRule.setContent { TagsScreen(TagsViewModel(tagRepo)) }
        checkBothEdges("new_tag_field")
    }
}
