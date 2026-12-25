package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReadingStatus
import com.example.ui.BookBridgeUiState
import com.example.ui.components.AuthRequiredCard
import com.example.ui.components.BookCoverArt
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatShortDate
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily

@Composable
fun ReadingHistoryScreen(
    uiState: BookBridgeUiState,
    onOpenBook: (Long) -> Unit,
    onUpdateStatus: (Long, Int, String) -> Unit,
    onRemove: (Long) -> Unit,
    onNavigateToReading: () -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    var filter by remember { mutableStateOf("All") }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = if (maxWidth >= 900.dp) 2 else 1

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1240.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Reading History",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LoraFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Track currently reading books, progress percentages, and finished titles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.currentUser == null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AuthRequiredCard("your Reading History", onOpenAuth)
                }
                return@Column
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", ReadingStatus.CURRENTLY_READING, ReadingStatus.COMPLETED).forEach { label ->
                    FilterChip(
                        selected = filter == label,
                        onClick = { filter = label },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            val booksById = remember(uiState.allBooks) { uiState.allBooks.associateBy { it.id } }
            val entries = remember(uiState.historyEntries, filter) {
                if (filter == "All") uiState.historyEntries
                else uiState.historyEntries.filter { it.status == filter }
            }

            if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No reading history yet",
                        subtitle = "Open any book and save your progress or mark it as Completed to build your reading log.",
                        actionLabel = "Explore Reading",
                        onAction = onNavigateToReading
                    )
                }
            } else {
                val rows = entries.chunked(columns)
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows.size, key = { "hist_row_$it" }) { idx ->
                        val rowItems = rows[idx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { entry ->
                                val book = booksById[entry.bookId]
                                if (book != null) {
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenBook(book.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            BookCoverArt(
                                                title = book.title,
                                                author = book.author,
                                                genre = book.genre,
                                                colorHex = book.coverColorHex
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = if (entry.status == ReadingStatus.COMPLETED) {
                                                            extra.statusCompletedBg
                                                        } else {
                                                            extra.statusAcceptedBg
                                                        }
                                                    ) {
                                                        Text(
                                                            text = entry.status,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (entry.status == ReadingStatus.COMPLETED) {
                                                                extra.statusCompletedText
                                                            } else {
                                                                extra.statusAcceptedText
                                                            },
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    IconButton(onClick = { onRemove(book.id) }) {
                                                        Icon(
                                                            Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Remove from history",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = book.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = book.author,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = { (entry.progressPercent / 100f).coerceIn(0f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${entry.progressPercent}% read",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = formatShortDate(entry.updatedAt),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (entry.status != ReadingStatus.COMPLETED) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    OutlinedButton(
                                                        onClick = {
                                                            onUpdateStatus(book.id, 100, ReadingStatus.COMPLETED)
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Mark Completed")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
