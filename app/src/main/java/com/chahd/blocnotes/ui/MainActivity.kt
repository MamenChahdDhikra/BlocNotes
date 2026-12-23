package com.chahd.blocnotes.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chahd.blocnotes.BlocNotesApp
import com.chahd.blocnotes.bloc.NotesViewModel
import com.chahd.blocnotes.ui.theme.BlocNotesTheme

class MainActivity : ComponentActivity() {

    private val notesViewModel: NotesViewModel by viewModels {
        val app = application as BlocNotesApp
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                app.container.notesViewModel() as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BlocNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "notes") {
                        composable("notes") {
                            NotesScreen(
                                viewModel = notesViewModel,
                                onNoteClick = { id -> navController.navigate("editor/$id") },
                                onCreateNote = { navController.navigate("editor/new") }
                            )
                        }
                        composable("editor/{noteId}") { backStackEntry ->
                            val arg = backStackEntry.arguments?.getString("noteId")
                            NoteEditorScreen(
                                noteId = arg,
                                container = (application as BlocNotesApp).container,
                                onDone = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
