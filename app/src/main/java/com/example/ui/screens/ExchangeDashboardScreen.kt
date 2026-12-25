package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BookGenres
import com.example.data.ExchangeListingEntity
import com.example.data.ExchangeRequestEntity
import com.example.data.ExchangeStatus
import com.example.data.RequestStatus
import com.example.ui.BookBridgeUiState
import com.example.ui.components.AuthRequiredCard
import com.example.ui.components.BookCoverArt
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatShortDate
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily
import java.io.File

@Composable
fun ExchangeDashboardScreen(
    uiState: BookBridgeUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onAddListing: (String, String, String, String, String, Uri?, () -> Unit) -> Unit,
    onDeleteListing: (Long) -> Unit,
    onRequestExchange: (Long, String, String, () -> Unit) -> Unit,
    onRespondToRequest: (Long, Boolean) -> Unit,
    onCompleteExchange: (Long) -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBookBridgeColors.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var requestTarget by remember { mutableStateOf<ExchangeListingEntity?>(null) }

    val user = uiState.currentUser
    val myListings = remember(uiState.exchangeListings, user?.id) {
        if (user == null) emptyList()
        else uiState.exchangeListings.filter { it.ownerUserId == user.id }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1240.dp)
        ) {
            // Dashboard Header + Live Real DB Metrics
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Exchange Dashboard",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LoraFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Peer-to-peer book exchange only — swap books with readers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Swap Only",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                // 5 Real SQLite/Room Metric Cards
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { MetricCard("Total Listed", uiState.dashboardMetrics.totalListed) }
                    item { MetricCard("Available", uiState.dashboardMetrics.availableCount) }
                    item { MetricCard("Pending", uiState.dashboardMetrics.pendingRequestsCount) }
                    item { MetricCard("Accepted", uiState.dashboardMetrics.acceptedCount) }
                    item { MetricCard("Completed", uiState.dashboardMetrics.completedCount) }
                }
            }

            PrimaryTabRow(
                selectedTabIndex = activeTab,
                containerColor = extra.cardGlassSurface
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Browse", maxLines = 1) },
                    modifier = Modifier.testTag("exchange_tab_browse")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("My Books (${myListings.size})", maxLines = 1) },
                    modifier = Modifier.testTag("exchange_tab_my_books")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Requests (${uiState.userExchangeRequests.size})", maxLines = 1) },
                    modifier = Modifier.testTag("exchange_tab_requests")
                )
            }

            when (activeTab) {
                0 -> BrowseExchangeTab(
                    uiState = uiState,
                    onSearchChange = onSearchChange,
                    onStatusFilterChange = onStatusFilterChange,
                    onRequestClick = { listing ->
                        if (user == null) onOpenAuth() else requestTarget = listing
                    },
                    onDeleteClick = onDeleteListing,
                    onAddClick = {
                        if (user == null) onOpenAuth() else showAddDialog = true
                    }
                )
                1 -> {
                    if (user == null) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            AuthRequiredCard("My Listed Books", onOpenAuth)
                        }
                    } else if (myListings.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.SwapHoriz,
                                title = "You haven't listed any books yet",
                                subtitle = "Add a book from your shelf so fellow readers can request an exchange.",
                                actionLabel = "List a Book",
                                onAction = { showAddDialog = true }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(myListings, key = { it.id }) { listing ->
                                ExchangeListingCard(
                                    listing = listing,
                                    isOwner = true,
                                    onRequestClick = {},
                                    onDeleteClick = { onDeleteListing(listing.id) }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    if (user == null) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            AuthRequiredCard("Exchange Requests", onOpenAuth)
                        }
                    } else if (uiState.userExchangeRequests.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.SwapHoriz,
                                title = "No exchange requests yet",
                                subtitle = "When you request a book or another reader requests yours, status updates appear here."
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.userExchangeRequests, key = { it.id }) { request ->
                                ExchangeRequestCard(
                                    request = request,
                                    currentUserId = user.id,
                                    onAccept = { onRespondToRequest(request.id, true) },
                                    onReject = { onRespondToRequest(request.id, false) },
                                    onComplete = { onCompleteExchange(request.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (user == null) onOpenAuth() else showAddDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_exchange_book_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "List a book for exchange")
        }
    }

    if (showAddDialog) {
        AddExchangeListingDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { title, author, genre, condition, desc, coverUri ->
                onAddListing(title, author, genre, condition, desc, coverUri) {
                    showAddDialog = false
                }
            }
        )
    }

    requestTarget?.let { target ->
        RequestExchangeDialog(
            listing = target,
            onDismiss = { requestTarget = null },
            onSubmit = { offeredBook, message ->
                onRequestExchange(target.id, offeredBook, message) {
                    requestTarget = null
                    activeTab = 2
                }
            }
        )
    }
}

@Composable
private fun BrowseExchangeTab(
    uiState: BookBridgeUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onRequestClick: (ExchangeListingEntity) -> Unit,
    onDeleteClick: (Long) -> Unit,
    onAddClick: () -> Unit
) {
    val statuses = listOf(
        "All",
        ExchangeStatus.AVAILABLE,
        ExchangeStatus.REQUESTED,
        ExchangeStatus.ACCEPTED,
        ExchangeStatus.COMPLETED
    )
    val itemsList = uiState.filteredListings

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.exchangeSearchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search available exchange books...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("exchange_search_input")
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(statuses, key = { it }) { status ->
                FilterChip(
                    selected = uiState.exchangeStatusFilter == status,
                    onClick = { onStatusFilterChange(status) },
                    label = { Text(status) }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (itemsList.isEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val bannerPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_exchange_banner)
                    } else null
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = LocalBookBridgeColors.current.cardGlassSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column {
                            AsyncImage(
                                model = R.drawable.img_exchange_banner,
                                contentDescription = stringResource(R.string.cd_exchange_banner),
                                placeholder = bannerPreview,
                                error = bannerPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2.2f)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No exchange listings yet",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = LoraFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Be the first reader to list a physical book for exchange. All counts on this dashboard reflect real saved listings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(onClick = onAddClick) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("List First Book")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(itemsList, key = { it.id }) { listing ->
                    ExchangeListingCard(
                        listing = listing,
                        isOwner = uiState.currentUser?.id == listing.ownerUserId,
                        onRequestClick = { onRequestClick(listing) },
                        onDeleteClick = { onDeleteClick(listing.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, count: Int) {
    val extra = LocalBookBridgeColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extra.cardGlassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExchangeListingCard(
    listing: ExchangeListingEntity,
    isOwner: Boolean,
    onRequestClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                val localCoverFile = listing.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                if (localCoverFile != null) {
                    AsyncImage(
                        model = localCoverFile,
                        contentDescription = "Cover for ${listing.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(76.dp)
                            .height(110.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    BookCoverArt(
                        title = listing.title,
                        author = listing.author,
                        genre = listing.genre,
                        colorHex = 0xFF1E40AF
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(status = listing.status)
                        Text(
                            text = listing.condition,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "by ${listing.author} · ${listing.genre}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Listed by ${listing.ownerName} · ${formatShortDate(listing.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (isOwner) {
                    OutlinedButton(onClick = onDeleteClick) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Listing")
                    }
                } else if (listing.status == ExchangeStatus.AVAILABLE || listing.status == ExchangeStatus.REQUESTED) {
                    Button(onClick = onRequestClick) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Request Exchange")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExchangeRequestCard(
    request: ExchangeRequestEntity,
    currentUserId: Long,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onComplete: () -> Unit
) {
    val extra = LocalBookBridgeColors.current
    val isIncoming = request.ownerUserId == currentUserId

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isIncoming) "Incoming Request" else "Sent Request",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                StatusPill(status = request.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = request.listingTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Offered book: ${request.offeredBookTitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isIncoming) {
                    "From: ${request.requesterName}"
                } else {
                    "Owner: ${request.ownerName}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.message.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"${request.message}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Updated ${formatShortDate(request.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isIncoming && request.status == RequestStatus.PENDING) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Decline")
                    }
                    Button(onClick = onAccept, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Accept")
                    }
                }
            } else if (request.status == RequestStatus.ACCEPTED) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Exchange Completed")
                }
            }
        }
    }
}

@Composable
private fun AddExchangeListingDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, Uri?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(BookGenres.ALL.first()) }
    var condition by remember { mutableStateOf("Good") }
    var description by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    val conditions = listOf("Like New", "Good", "Fair", "Well-Read")

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coverUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Book for Exchange",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Book title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Genre", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BookGenres.ALL) { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { genre = g },
                            label = { Text(g) }
                        )
                    }
                }
                Text("Condition", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(conditions) { c ->
                        FilterChip(
                            selected = condition == c,
                            onClick = { condition = c },
                            label = { Text(c) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short description & exchange notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (coverUri != null) "Cover photo selected" else "Add Cover Photo (Optional)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, author, genre, condition, description, coverUri) }
            ) {
                Text("Publish Listing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RequestExchangeDialog(
    listing: ExchangeListingEntity,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var offeredBook by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Request Exchange",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Propose a swap for \"${listing.title}\" listed by ${listing.ownerName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = offeredBook,
                    onValueChange = { offeredBook = it },
                    label = { Text("Book you offer in exchange") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(offeredBook, message) }) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
