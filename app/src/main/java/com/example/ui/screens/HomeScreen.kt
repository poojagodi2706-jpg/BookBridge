package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BookEntity
import com.example.ui.BookBridgeUiState
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BookListCard
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily

@Composable
fun HomeScreen(
    uiState: BookBridgeUiState,
    onNavigateToReading: () -> Unit,
    onSearchBooks: (String) -> Unit,
    onNavigateToExchange: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToSuggestions: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onOpenBook: (Long) -> Unit,
    onToggleWishlist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    var homeQuery by remember { mutableStateOf("") }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        val columns = if (maxWidth >= 1060.dp) 3 else if (maxWidth >= 680.dp) 2 else 1

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1240.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Welcome Hero (+ Exchange Preview side-by-side on wide PC/desktop screens)
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        WelcomeHeroCard(
                            uiState = uiState,
                            homeQuery = homeQuery,
                            onQueryChange = { homeQuery = it },
                            onSearchBooks = onSearchBooks,
                            onNavigateToReading = onNavigateToReading,
                            onNavigateToExchange = onNavigateToExchange,
                            modifier = Modifier.weight(1.35f)
                        )
                        ExchangePreviewCard(
                            uiState = uiState,
                            onNavigateToExchange = onNavigateToExchange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    WelcomeHeroCard(
                        uiState = uiState,
                        homeQuery = homeQuery,
                        onQueryChange = { homeQuery = it },
                        onSearchBooks = onSearchBooks,
                        onNavigateToReading = onNavigateToReading,
                        onNavigateToExchange = onNavigateToExchange,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Quick Access Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile(
                        icon = Icons.Outlined.Dashboard,
                        label = "Exchange",
                        meta = "${uiState.dashboardMetrics.availableCount} open",
                        onClick = onNavigateToExchange,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        icon = Icons.Outlined.BookmarkBorder,
                        label = "Wishlist",
                        meta = "${uiState.wishlistEntries.size} saved",
                        onClick = onNavigateToWishlist,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        icon = Icons.Outlined.Explore,
                        label = "Suggestions",
                        meta = "Rule-based",
                        onClick = onNavigateToSuggestions,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Featured Books Carousel
            item {
                SectionHeader(
                    title = "Featured Books",
                    subtitle = "Hand-picked classics & open textbooks",
                    actionLabel = "All ${uiState.allBooks.size}",
                    onAction = onNavigateToReading
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(uiState.featuredBooks, key = { it.id }) { book ->
                        FeaturedBookTile(
                            book = book,
                            onClick = { onOpenBook(book.id) }
                        )
                    }
                }
            }

            // Exchange Preview on compact screens (shown next to Hero on wide PC screens)
            if (!isWide) {
                item {
                    ExchangePreviewCard(
                        uiState = uiState,
                        onNavigateToExchange = onNavigateToExchange,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Suggestions Preview (Rule-based, zero AI)
            if (uiState.suggestedBooks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Picked for Your Interests",
                        subtitle = "Rule-based picks from genres, wishlist & history",
                        actionLabel = "Customize",
                        onAction = onNavigateToSuggestions
                    )
                }
                val sugRows = uiState.suggestedBooks.take(if (columns >= 2) columns else 2).chunked(columns)
                items(sugRows.size, key = { "sug_row_$it" }) { idx ->
                    val rowItems = sugRows[idx]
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

            // Popular Books Preview
            item {
                SectionHeader(
                    title = "Popular Books",
                    subtitle = "Most-read academic & classic titles",
                    actionLabel = "Browse all",
                    onAction = onNavigateToReading
                )
            }
            val popRows = uiState.popularBooks.take(if (columns >= 2) 6 else 4).chunked(columns)
            items(popRows.size, key = { "pop_row_$it" }) { idx ->
                val rowItems = popRows[idx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { book ->
                        BookListCard(
                            book = book,
                            isWishlisted = book.id in uiState.wishlistBookIds,
                            isAvailableForExchange = uiState.isTitleAvailableForExchange(book.title),
                            onClick = { onOpenBook(book.id) },
                            onToggleWishlist = { onToggleWishlist(book.id) },
                            onReadClick = { onOpenBook(book.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // About Us link footer
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = extra.cardGlassSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToAbout)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About BookBridge",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Built for phones, tablets, and desktop windows · Free public library & exchange",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun WelcomeHeroCard(
    uiState: BookBridgeUiState,
    homeQuery: String,
    onQueryChange: (String) -> Unit,
    onSearchBooks: (String) -> Unit,
    onNavigateToReading: () -> Unit,
    onNavigateToExchange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val logoPreview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.app_icon_bookbridge)
                } else null
                AsyncImage(
                    model = R.drawable.app_icon_bookbridge,
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    placeholder = logoPreview,
                    error = logoPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.currentUser != null) {
                            "Welcome back, ${uiState.currentUser.fullName.substringBefore(" ")}"
                        } else {
                            "Welcome to BookBridge"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Digital Public Library & Book Exchange",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Discover and read ${uiState.allBooks.size} real open-access books and trusted previews, track your reading comfort, and exchange physical books directly with fellow readers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = homeQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search by title, author, or genre...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchBooks(homeQuery) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (homeQuery.isNotBlank()) onSearchBooks(homeQuery) else onNavigateToReading()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_explore_reading_button")
                ) {
                    Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Reading", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNavigateToExchange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_exchange_dashboard_button")
                ) {
                    Icon(Icons.Outlined.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exchange", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ExchangePreviewCard(
    uiState: BookBridgeUiState,
    onNavigateToExchange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onNavigateToExchange)
    ) {
        Column {
            val bannerPreview = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_exchange_banner)
            } else null
            AsyncImage(
                model = R.drawable.img_exchange_banner,
                contentDescription = stringResource(R.string.cd_exchange_banner),
                placeholder = bannerPreview,
                error = bannerPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.6f)
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Book Exchange Dashboard",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Exchange only",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatBox("Listed", uiState.dashboardMetrics.totalListed.toString(), Modifier.weight(1f))
                    MiniStatBox("Available", uiState.dashboardMetrics.availableCount.toString(), Modifier.weight(1f))
                    MiniStatBox("Pending", uiState.dashboardMetrics.pendingRequestsCount.toString(), Modifier.weight(1f))
                    MiniStatBox("Done", uiState.dashboardMetrics.completedCount.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Open Exchange Dashboard",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    label: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeaturedBookTile(
    book: BookEntity,
    onClick: () -> Unit
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(142.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            BookCoverArt(
                title = book.title,
                author = book.author,
                genre = book.genre,
                colorHex = book.coverColorHex,
                width = 122.dp,
                height = 156.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = book.author,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
