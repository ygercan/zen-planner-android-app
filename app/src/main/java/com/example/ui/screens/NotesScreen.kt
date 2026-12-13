package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteFontFamily
import com.example.ui.components.ZenCard
import com.example.ui.components.ZenEmptyState
import com.example.ui.components.ZenPillButton
import com.example.ui.theme.InterBodyFamily
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun NotesScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    selectedNoteId: String?,
    onSelectNoteId: (String?) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onCreateNote: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val notes = uiState.planner.notes
    val activeNote = notes.firstOrNull { it.id == selectedNoteId } ?: notes.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notes_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Horizontal Page Switcher Strip
        item(key = "notes_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                notes.forEach { note ->
                    ZenPillButton(
                        label = note.title.ifBlank { "Başlıksız Not" },
                        selected = activeNote?.id == note.id,
                        onClick = { onSelectNoteId(note.id) },
                        activeColor = colors.accentSelfCare,
                        activeTextColor = Color.White
                    )
                }
            }
        }

        if (activeNote == null) {
            item(key = "notes_empty") {
                ZenCard(accentGlow = colors.accentSelfCare) {
                    ZenEmptyState(
                        icon = Icons.Outlined.Description,
                        title = "Henüz not sayfası yok",
                        subtitle = "+ butonuna dokunarak ilk sayfanı oluştur",
                        accentColor = colors.accentSelfCare,
                        actionLabel = "Yeni Sayfa",
                        onAction = onCreateNote
                    )
                }
            }
        } else {
            item(key = "note_editor_${activeNote.id}") {
                val noteFont = when (activeNote.fontFamily) {
                    NoteFontFamily.SANS -> InterBodyFamily
                    NoteFontFamily.SERIF -> FontFamily.Serif
                    NoteFontFamily.MONO -> FontFamily.Monospace
                }

                ZenCard(accentGlow = colors.accentSelfCare, showDotGrid = true) {
                    // Font switcher & delete bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NoteFontFamily.entries.forEach { family ->
                                ZenPillButton(
                                    label = family.label,
                                    selected = activeNote.fontFamily == family,
                                    onClick = {
                                        viewModel.updateNote(activeNote.id, fontFamily = family)
                                    },
                                    activeColor = colors.accentSelfCare,
                                    activeTextColor = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.deleteNote(activeNote.id)
                                onSelectNoteId(null)
                                onDeletedWithUndo("Not silindi")
                            },
                            modifier = Modifier.testTag("delete_note_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, "Notu sil", tint = colors.accentPrivate)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Title Input
                    BasicTextField(
                        value = activeNote.title,
                        onValueChange = { viewModel.updateNote(activeNote.id, title = it) },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            color = colors.inkPrimary,
                            fontFamily = noteFont,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(colors.accentSelfCare),
                        modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
                        decorationBox = { inner ->
                            if (activeNote.title.isEmpty()) {
                                Text(
                                    "Not Başlığı...",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.inkMuted.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Son güncelleme: ${activeNote.updatedAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )

                    Spacer(Modifier.height(12.dp))

                    // Quick snippet helper pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("• Madde" to "\n• ", "☐ Yapılacak" to "\n☐ ", "— Ayraç" to "\n———\n").forEach { (lbl, snippet) ->
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.updateNote(activeNote.id, content = activeNote.content + snippet)
                                },
                                shape = CircleShape,
                                color = colors.pastelLavender
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentSelfCare,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Body Editor
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceSoft.copy(alpha = 0.7f))
                            .padding(14.dp)
                    ) {
                        BasicTextField(
                            value = activeNote.content,
                            onValueChange = { viewModel.updateNote(activeNote.id, content = it) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = colors.inkPrimary,
                                fontFamily = noteFont,
                                lineHeight = 24.sp
                            ),
                            cursorBrush = SolidColor(colors.accentSelfCare),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 250.dp).testTag("note_body_input"),
                            decorationBox = { inner ->
                                if (activeNote.content.isEmpty()) {
                                    Text(
                                        "Düşüncelerini, fikirlerini veya toplantı notlarını buraya yaz...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.inkMuted.copy(alpha = 0.55f)
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
            }
        }
    }
}
