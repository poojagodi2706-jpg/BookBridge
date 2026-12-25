package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BookGenres
import com.example.ui.BookBridgeUiState
import com.example.ui.components.BookListCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestionsScreen(
    uiState: BookBridgeUiState,
    onToggleInterest: (String) -> Unit,
    onOpenBook: (Long) -> Unit,
    onToggleWishlist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    val selected = uiState.activeInterests

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 1060.dp -> 3
            maxWidth >= 680.dp -> 2
            else -> 1
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Book Suggestions",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LoraFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Smart local matching based on your chosen genres, wishlist categories, reading history, and popular classics — no external services used.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Choose Your Interests",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.currentUser != null) {
                                "Your selected genres are saved to your account."
                            } else {
                                "Pick genres below to instantly personalize your recommendations."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BookGenres.ALL.forEach { genre ->
                                val isSelected = genre in selected
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleInterest(genre) },
                                    label = { Text(genre) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("interest_chip_${genre.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Recommended For You (${uiState.suggestedBooks.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (uiState.suggestedBooks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Explore,
                        title = "You've read them all!",
                        subtitle = "Select new genres or clear reading history to explore fresh picks."
                    )
                }
            } else {
                val rows = uiState.suggestedBooks.chunked(columns)
                items(rows.size, key = { "rec_row_$it" }) { idx ->
                    val rowItems = rows[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { suggested ->
                            BookListCard(
                                book = suggested.book,
                                isWishlisted = suggested.book.id in uiState.wishlistBookIds,
                                isAvailableForExchange = uiState.isTitleAvailableForExchange(suggested.book.title),
                                reasonBadge = suggested.reason,
                                onClick = { onOpenBook(suggested.book.id) },
                                onToggleWishlist = { onToggleWishlist(suggested.book.id) },
                                onReadClick = { onOpenBook(suggested.book.id) },
                                modifier = Modifier.weight(1f)
                            )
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
