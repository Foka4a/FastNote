package com.quicknotes.app.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quicknotes.app.data.local.database.AppDatabase
import com.quicknotes.app.data.repository.NoteRepositoryImpl
import com.quicknotes.app.domain.model.CaptureSource
import com.quicknotes.app.domain.model.Note
import com.quicknotes.app.ui.favorites.FavoritesScreen
import com.quicknotes.app.ui.favorites.FavoritesViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Long-press -> "1 selecionada" -> tap another -> "2 selecionadas" -> system back leaves the mode. */
@RunWith(AndroidJUnit4::class)
class NoteSelectionUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = NoteRepositoryImpl(db)
        runBlocking {
            listOf("Alfa", "Beta").forEach {
                repo.saveNote(
                    Note(title = it, content = "", createdAt = 1, updatedAt = 1, folderId = null,
                        favorite = true, archived = false, inbox = false, captureSource = CaptureSource.APP)
                )
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                FavoritesScreen(FavoritesViewModel(repo))
            }
        }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun longPressSelectsTapAddsAndBackExits() {
        composeRule.onNodeWithText("Alfa").performTouchInput { longClick() }
        composeRule.onNodeWithText("1 selecionada").assertExists()

        composeRule.onNodeWithText("Beta").performClick()
        composeRule.onNodeWithText("2 selecionadas").assertExists()

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            // BackHandler listens on the activity's dispatcher
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.onNodeWithText("2 selecionadas").assertDoesNotExist()
    }
}
