package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppThemeMode
import com.example.data.BookEntity
import com.example.data.ReadingStatus
import com.example.ui.BookBridgeUiState
import com.example.ui.components.BookCoverArt
import com.example.ui.components.StatusPill
import com.example.ui.components.formatShortDate
import com.example.ui.components.safeOpenReadingUrl
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily
import kotlin.math.roundToInt

@Composable
fun BookReaderScreen(
    book: BookEntity,
    uiState: BookBridgeUiState,
    onBack: () -> Unit,
    onToggleWishlist: (Long) -> Unit,
    onSaveProgress: (Long, Int, String?) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onAdjustLineSpacing: (Float) -> Unit,
    onToggleWideMargins: () -> Unit,
    onToggleWarmPaper: () -> Unit,
    onOpenExchange: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extra = LocalBookBridgeColors.current
    val settings = uiState.readerSettings
    val historyEntry = uiState.historyEntries.firstOrNull { it.bookId == book.id }
    val isWishlisted = book.id in uiState.wishlistBookIds
    val isExchangeAvailable = uiState.isTitleAvailableForExchange(book.title)

    var showComfortControls by remember { mutableStateOf(false) }
    var distractionFree by remember { mutableStateOf(false) }
    var progressSlider by remember(historyEntry?.progressPercent) {
        mutableFloatStateOf((historyEntry?.progressPercent ?: 0).toFloat())
    }

    val useWarmPaper = settings.forceWarmReadingPaper || uiState.themeMode == AppThemeMode.EYE_PROTECT
    val paperBg = if (useWarmPaper) extra.readerPaperBg else MaterialTheme.colorScheme.surface
    val paperInk = if (useWarmPaper) extra.readerPaperText else MaterialTheme.colorScheme.onSurface
    val subtleInk = paperInk.copy(alpha = 0.72f)
    val horizontalReadingMargin = if (settings.wideMargins) 28.dp else 14.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (distractionFree) paperBg else MaterialTheme.colorScheme.background)
    ) {
        // Reader Top Toolbar
        Surface(
            color = if (distractionFree) paperBg else extra.cardGlassSurface,
            tonalElevation = if (distractionFree) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to library",
                        tint = if (distractionFree) paperInk else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (distractionFree) book.title else "Reader & Book Details",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                    color = if (distractionFree) paperInk else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showComfortControls = !showComfortControls },
                    modifier = Modifier.testTag("reader_comfort_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Reading comfort controls",
                        tint = if (showComfortControls) MaterialTheme.colorScheme.primary else paperInk
                    )
                }
                IconButton(
                    onClick = { distractionFree = !distractionFree },
                    modifier = Modifier.testTag("reader_fullscreen_toggle")
                ) {
                    Icon(
                        imageVector = if (distractionFree) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                        contentDescription = "Toggle distraction-free reading",
                        tint = paperInk
                    )
                }
                if (!distractionFree) {
                    IconButton(
                        onClick = { onToggleWishlist(book.id) },
                        modifier = Modifier.testTag("reader_wishlist_button")
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                            tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { (progressSlider / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant
        )

        AnimatedVisibility(visible = showComfortControls) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Reading Comfort Settings",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onAdjustFontSize(-1.5f) }) {
                                Icon(Icons.Outlined.TextDecrease, contentDescription = "Decrease font size")
                            }
                            Text("${settings.fontSizeSp.roundToInt()}sp", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { onAdjustFontSize(1.5f) }) {
                                Icon(Icons.Outlined.TextIncrease, contentDescription = "Increase font size")
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.FormatLineSpacing,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { onAdjustLineSpacing(-0.15f) }) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(String.format("%.1f×", settings.lineSpacingMultiplier), style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { onAdjustLineSpacing(0.15f) }) {
                                Text("+", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = useWarmPaper,
                            onClick = onToggleWarmPaper,
                            leadingIcon = { Icon(Icons.Outlined.Visibility, null, Modifier.size(16.dp)) },
                            label = { Text("Warm Eye Paper") },
                            modifier = Modifier.testTag("reader_warm_paper_chip")
                        )
                        FilterChip(
                            selected = settings.wideMargins,
                            onClick = onToggleWideMargins,
                            label = { Text("Wide Margins") }
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val sideBySide = maxWidth >= 900.dp && !distractionFree

            if (sideBySide) {
                // Desktop / Tablet Two-Pane Reader Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1280.dp)
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BookDetailsCard(
                            book = book,
                            isExchangeAvailable = isExchangeAvailable,
                            onOpenSource = { safeOpenReadingUrl(context, book.readingUrl) },
                            onOpenExchange = onOpenExchange
                        )
                        ProgressTrackerCard(
                            progressSlider = progressSlider,
                            onSliderChange = { progressSlider = it },
                            historyStatus = historyEntry?.status,
                            historyUpdatedAt = historyEntry?.updatedAt,
                            onSaveReading = {
                                val pct = progressSlider.roundToInt().coerceAtLeast(10)
                                progressSlider = pct.toFloat()
                                onSaveProgress(book.id, pct, ReadingStatus.CURRENTLY_READING)
                            },
                            onMarkCompleted = {
                                progressSlider = 100f
                                onSaveProgress(book.id, 100, ReadingStatus.COMPLETED)
                            }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ReaderPaperPane(
                            book = book,
                            paperBg = paperBg,
                            paperInk = paperInk,
                            subtleInk = subtleInk,
                            fontSizeSp = settings.fontSizeSp,
                            lineSpacingMultiplier = settings.lineSpacingMultiplier,
                            horizontalMargin = horizontalReadingMargin,
                            distractionFree = false
                        )
                    }
                }
            } else {
                // Compact Phone or Distraction-Free Fullscreen Reader
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!distractionFree) {
                        BookDetailsCard(
                            book = book,
                            isExchangeAvailable = isExchangeAvailable,
                            onOpenSource = { safeOpenReadingUrl(context, book.readingUrl) },
                            onOpenExchange = onOpenExchange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .padding(16.dp)
                        )
                    }

                    ReaderPaperPane(
                        book = book,
                        paperBg = paperBg,
                        paperInk = paperInk,
                        subtleInk = subtleInk,
                        fontSizeSp = settings.fontSizeSp,
                        lineSpacingMultiplier = settings.lineSpacingMultiplier,
                        horizontalMargin = horizontalReadingMargin,
                        distractionFree = distractionFree,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .padding(horizontal = if (distractionFree) 0.dp else 16.dp)
                    )

                    if (!distractionFree) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ProgressTrackerCard(
                            progressSlider = progressSlider,
                            onSliderChange = { progressSlider = it },
                            historyStatus = historyEntry?.status,
                            historyUpdatedAt = historyEntry?.updatedAt,
                            onSaveReading = {
                                val pct = progressSlider.roundToInt().coerceAtLeast(10)
                                progressSlider = pct.toFloat()
                                onSaveProgress(book.id, pct, ReadingStatus.CURRENTLY_READING)
                            },
                            onMarkCompleted = {
                                progressSlider = 100f
                                onSaveProgress(book.id, 100, ReadingStatus.COMPLETED)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookDetailsCard(
    book: BookEntity,
    isExchangeAvailable: Boolean,
    onOpenSource: () -> Unit,
    onOpenExchange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                BookCoverArt(
                    title = book.title,
                    author = book.author,
                    genre = book.genre,
                    colorHex = book.coverColorHex,
                    width = 94.dp,
                    height = 138.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = book.genre,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "by ${book.author}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val yearLabel = if (book.yearPublished < 0) "${-book.yearPublished} BCE" else "${book.yearPublished}"
                    Text(
                        text = "$yearLabel · ~${book.pagesEstimate} pages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = book.sourceName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (isExchangeAvailable) {
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(status = "Available", compactLabel = "Available to Exchange")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = book.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onOpenSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_external_source_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (book.isAuthorizedPreview) "Open Authorized Preview" else "Open Full Book Source")
            }
            if (isExchangeAvailable) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenExchange,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.SwapHoriz, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Exchange Listing")
                }
            }
        }
    }
}

@Composable
private fun ReaderPaperPane(
    book: BookEntity,
    paperBg: androidx.compose.ui.graphics.Color,
    paperInk: androidx.compose.ui.graphics.Color,
    subtleInk: androidx.compose.ui.graphics.Color,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    distractionFree: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = paperBg,
        shape = if (distractionFree) RoundedCornerShape(0.dp) else MaterialTheme.shapes.large,
        border = if (distractionFree) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin, vertical = 26.dp)
        ) {
            Text(
                text = if (book.isAuthorizedPreview) "READER OVERVIEW" else "COMFORTABLE READING EXCERPT",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = subtleInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = book.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (fontSizeSp + 5f).sp,
                lineHeight = ((fontSizeSp + 5f) * 1.28f).sp,
                color = paperInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = book.author,
                fontFamily = LoraFontFamily,
                fontSize = (fontSizeSp - 2f).coerceAtLeast(13f).sp,
                color = subtleInk
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = paperInk.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = book.excerpt,
                fontFamily = LoraFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                color = paperInk
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Continue reading the complete ${if (book.isAuthorizedPreview) "authorized edition preview" else "open-access text"} directly on ${book.sourceName}.",
                fontFamily = LoraFontFamily,
                fontSize = (fontSizeSp - 2f).coerceAtLeast(13f).sp,
                lineHeight = ((fontSizeSp - 2f) * lineSpacingMultiplier).sp,
                color = subtleInk
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = book.readingUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ProgressTrackerCard(
    progressSlider: Float,
    onSliderChange: (Float) -> Unit,
    historyStatus: String?,
    historyUpdatedAt: Long?,
    onSaveReading: () -> Unit,
    onMarkCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reading Progress",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${progressSlider.roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (historyStatus != null && historyUpdatedAt != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$historyStatus · Updated ${formatShortDate(historyUpdatedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Slider(
                value = progressSlider,
                onValueChange = onSliderChange,
                valueRange = 0f..100f,
                modifier = Modifier.testTag("reader_progress_slider")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveReading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_reading_button")
                ) {
                    Icon(Icons.Outlined.AutoStories, null, Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Progress", maxLines = 1)
                }
                Button(
                    onClick = onMarkCompleted,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_completed_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Completed", maxLines = 1)
                }
            }
        }
    }
}
