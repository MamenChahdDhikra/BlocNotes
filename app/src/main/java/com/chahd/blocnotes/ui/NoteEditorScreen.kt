package com.chahd.blocnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chahd.blocnotes.bloc.EditorBloc
import com.chahd.blocnotes.bloc.EditorEvent
import com.chahd.blocnotes.bloc.EditorState
import com.chahd.blocnotes.di.AppContainer
import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import com.chahd.blocnotes.domain.model.NoteColor
import com.chahd.blocnotes.ui.components.noteColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: String?,
    container: AppContainer,
    onDone: () -> Unit
) {
    val isNew = noteId == "new" || noteId == null
    val id = noteId?.toLongOrNull() ?: 0L
    val scope = rememberCoroutineScope()

    val loadedNote by produceState<Note?>(initialValue = null, id, isNew) {
        value = if (isNew) null
        else withContext(Dispatchers.IO) { container.noteRepository.getNote(id) }
    }

    val loading = !isNew && loadedNote == null
    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    if (!isNew && loadedNote == null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }

    val note = loadedNote
    val bloc = remember(note?.id, isNew) {
        EditorBloc(container.noteRepository, note, scope)
    }
    val state by bloc.state.collectAsState()

    LaunchedEffect(state.isSaved, state.isDeleted, state.isDismissed) {
        if (state.isSaved || state.isDeleted || state.isDismissed) onDone()
    }

    EditorContent(state = state, bloc = bloc, isNew = isNew)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorContent(
    state: EditorState,
    bloc: EditorBloc,
    isNew: Boolean
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "New note" else "Edit note") },
                navigationIcon = {
                    IconButton(onClick = { bloc.add(EditorEvent.Dismissed) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { bloc.add(EditorEvent.Deleted) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                    IconButton(
                        onClick = { bloc.add(EditorEvent.Saved) },
                        enabled = state.canSave && !state.isLoading
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(4.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Save")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = { bloc.add(EditorEvent.TitleChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Title", style = MaterialTheme.typography.titleLarge)
                },
                textStyle = MaterialTheme.typography.titleLarge
                    .copy(fontWeight = FontWeight.SemiBold),
                singleLine = true
            )

            OutlinedTextField(
                value = state.content,
                onValueChange = { bloc.add(EditorEvent.ContentChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Start writing…") },
                minLines = 6
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                NoteCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.category == category,
                        onClick = { bloc.add(EditorEvent.CategorySelected(category)) },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }

            Text("Color", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NoteColor.all.forEach { color ->
                    val isSelected = state.color == color
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(noteColor(color))
                            .then(
                                if (isSelected) Modifier.border(
                                    3.dp, MaterialTheme.colorScheme.primary, CircleShape
                                ) else Modifier
                            )
                            .clickable { bloc.add(EditorEvent.ColorSelected(color)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Pin note", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.isPinned,
                    onCheckedChange = { bloc.add(EditorEvent.PinToggled(it)) }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Archive note", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.isArchived,
                    onCheckedChange = { bloc.add(EditorEvent.ArchivedToggled) }
                )
            }
        }
    }
}
