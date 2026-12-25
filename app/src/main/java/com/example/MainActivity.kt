package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ui.BookBridgeViewModel
import com.example.ui.components.BookBridgeTopBar
import com.example.ui.components.ThemedLibraryBackdrop
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.ExchangeDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReadingHistoryScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.SuggestionsScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.BookBridgeTheme
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.launch

private enum class BookBridgeDestination(
    val route: String,
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val inPrimaryBottomBar: Boolean
) {
    HOME("home", "Home", "Home", Icons.Filled.Home, Icons.Outlined.Home, true),
    READING("reading", "Reading", "Reading", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, true),
    EXCHANGE("exchange", "Exchange Dashboard", "Exchange", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, true),
    WISHLIST("wishlist", "Wishlist", "Wishlist", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, true),
    SUGGESTIONS("suggestions", "Suggestions", "Picks", Icons.Filled.Explore, Icons.Outlined.Explore, true),
    HISTORY("history", "Reading History", "History", Icons.Filled.History, Icons.Outlined.History, false),
    ABOUT("about", "About Us", "About", Icons.Filled.Info, Icons.Outlined.Info, false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BookBridgeViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BookBridgeTheme(themeMode = uiState.themeMode) {
                BookBridgeApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BookBridgeApp(viewModel: BookBridgeViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentDestination by remember { mutableStateOf(BookBridgeDestination.HOME) }
    var activeBookId by remember { mutableStateOf<Long?>(null) }
    var showAuthScreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.authSuccessEvent.collect {
            showAuthScreen = false
        }
    }

    // Back handler for secondary destinations returning to Home
    if (activeBookId == null && !showAuthScreen && currentDestination != BookBridgeDestination.HOME) {
        BackHandler {
            currentDestination = BookBridgeDestination.HOME
        }
    }

    val navigateTo: (BookBridgeDestination) -> Unit = { dest ->
        activeBookId = null
        showAuthScreen = false
        currentDestination = dest
        scope.launch { drawerState.close() }
    }

    val activeBook = remember(activeBookId, uiState.allBooks) {
        activeBookId?.let { id -> uiState.allBooks.firstOrNull { it.id == id } }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeBook == null && !showAuthScreen,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "BookBridge",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Digital Library & Exchange",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Exact requested 7-item navigation order
                    BookBridgeDestination.entries.forEach { dest ->
                        val selected = !showAuthScreen && activeBook == null && currentDestination == dest
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            selected = selected,
                            onClick = { navigateTo(dest) },
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .testTag("drawer_nav_${dest.route}")
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        label = {
                            Text(
                                text = uiState.currentUser?.fullName ?: "Sign In / Register",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = showAuthScreen,
                        onClick = {
                            activeBookId = null
                            showAuthScreen = true
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.testTag("drawer_account_item")
                    )
                }
            }
        }
    ) {
        ThemedLibraryBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (activeBook == null) {
                            BookBridgeTopBar(
                                themeMode = uiState.themeMode,
                                userName = uiState.currentUser?.fullName,
                                onThemeChange = viewModel::setThemeMode,
                                onOpenMenu = { scope.launch { drawerState.open() } },
                                onOpenAuthOrProfile = {
                                    activeBookId = null
                                    showAuthScreen = true
                                },
                                modifier = Modifier.statusBarsPadding()
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && activeBook == null && !showAuthScreen) {
                            val extra = LocalBookBridgeColors.current
                            NavigationBar(
                                containerColor = extra.cardGlassSurface,
                                tonalElevation = 2.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                BookBridgeDestination.entries
                                    .filter { it.inPrimaryBottomBar }
                                    .forEach { dest ->
                                        val selected = currentDestination == dest
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTo(dest) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.shortLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                        )
                                    }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail && activeBook == null && !showAuthScreen) {
                            NavigationRail(
                                containerColor = LocalBookBridgeColors.current.cardGlassSurface,
                                modifier = Modifier.width(88.dp)
                            ) {
                                Spacer(modifier = Modifier.height(10.dp))
                                BookBridgeDestination.entries.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.shortLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("rail_nav_${dest.route}")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            when {
                                activeBook != null -> {
                                    BookReaderScreen(
                                        book = activeBook,
                                        uiState = uiState,
                                        onBack = { activeBookId = null },
                                        onToggleWishlist = viewModel::toggleWishlist,
                                        onSaveProgress = viewModel::saveReadingProgress,
                                        onAdjustFontSize = viewModel::adjustReaderFontSize,
                                        onAdjustLineSpacing = viewModel::adjustReaderLineSpacing,
                                        onToggleWideMargins = viewModel::toggleReaderWideMargins,
                                        onToggleWarmPaper = viewModel::toggleReaderWarmPaper,
                                        onOpenExchange = {
                                            activeBookId = null
                                            currentDestination = BookBridgeDestination.EXCHANGE
                                        }
                                    )
                                }
                                showAuthScreen -> {
                                    AuthScreen(
                                        uiState = uiState,
                                        onLogin = viewModel::login,
                                        onRegister = viewModel::register,
                                        onLogout = viewModel::logout,
                                        onClearError = viewModel::clearAuthError,
                                        onThemeChange = viewModel::setThemeMode,
                                        onBack = { showAuthScreen = false }
                                    )
                                }
                                else -> {
                                    when (currentDestination) {
                                        BookBridgeDestination.HOME -> HomeScreen(
                                            uiState = uiState,
                                            onNavigateToReading = { navigateTo(BookBridgeDestination.READING) },
                                            onSearchBooks = { q ->
                                                viewModel.updateSearchQuery(q)
                                                viewModel.selectGenre("All")
                                                navigateTo(BookBridgeDestination.READING)
                                            },
                                            onNavigateToExchange = { navigateTo(BookBridgeDestination.EXCHANGE) },
                                            onNavigateToWishlist = { navigateTo(BookBridgeDestination.WISHLIST) },
                                            onNavigateToSuggestions = { navigateTo(BookBridgeDestination.SUGGESTIONS) },
                                            onNavigateToAbout = { navigateTo(BookBridgeDestination.ABOUT) },
                                            onOpenBook = { id -> activeBookId = id },
                                            onToggleWishlist = viewModel::toggleWishlist
                                        )
                                        BookBridgeDestination.READING -> ReadingScreen(
                                            uiState = uiState,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onSelectGenre = viewModel::selectGenre,
                                            onOpenBook = { id -> activeBookId = id },
                                            onToggleWishlist = viewModel::toggleWishlist
                                        )
                                        BookBridgeDestination.EXCHANGE -> ExchangeDashboardScreen(
                                            uiState = uiState,
                                            onSearchChange = viewModel::updateExchangeSearchQuery,
                                            onStatusFilterChange = viewModel::selectExchangeStatusFilter,
                                            onAddListing = viewModel::addExchangeListing,
                                            onDeleteListing = viewModel::deleteListing,
                                            onRequestExchange = viewModel::submitExchangeRequest,
                                            onRespondToRequest = viewModel::respondToRequest,
                                            onCompleteExchange = viewModel::completeExchange,
                                            onOpenAuth = { showAuthScreen = true }
                                        )
                                        BookBridgeDestination.WISHLIST -> WishlistScreen(
                                            uiState = uiState,
                                            onOpenBook = { id -> activeBookId = id },
                                            onRemoveFromWishlist = viewModel::toggleWishlist,
                                            onNavigateToReading = { navigateTo(BookBridgeDestination.READING) },
                                            onOpenAuth = { showAuthScreen = true }
                                        )
                                        BookBridgeDestination.SUGGESTIONS -> SuggestionsScreen(
                                            uiState = uiState,
                                            onToggleInterest = viewModel::toggleInterest,
                                            onOpenBook = { id -> activeBookId = id },
                                            onToggleWishlist = viewModel::toggleWishlist
                                        )
                                        BookBridgeDestination.HISTORY -> ReadingHistoryScreen(
                                            uiState = uiState,
                                            onOpenBook = { id -> activeBookId = id },
                                            onUpdateStatus = viewModel::saveReadingProgress,
                                            onRemove = viewModel::removeFromHistory,
                                            onNavigateToReading = { navigateTo(BookBridgeDestination.READING) },
                                            onOpenAuth = { showAuthScreen = true }
                                        )
                                        BookBridgeDestination.ABOUT -> AboutUsScreen()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
