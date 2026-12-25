package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActionResult
import com.example.data.AppThemeMode
import com.example.data.AuthResult
import com.example.data.BookBridgeDatabase
import com.example.data.BookBridgeRepository
import com.example.data.BookEntity
import com.example.data.ExchangeListingEntity
import com.example.data.ExchangeRequestEntity
import com.example.data.ExchangeStatus
import com.example.data.PreferencesManager
import com.example.data.ReaderComfortSettings
import com.example.data.ReadingHistoryEntity
import com.example.data.ReadingStatus
import com.example.data.RequestStatus
import com.example.data.SuggestedBook
import com.example.data.SuggestionEngine
import com.example.data.UserEntity
import com.example.data.WishlistEntity
import com.example.data.interestSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalListed: Int = 0,
    val availableCount: Int = 0,
    val pendingRequestsCount: Int = 0,
    val acceptedCount: Int = 0,
    val completedCount: Int = 0
)

data class BookBridgeUiState(
    val isReady: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val readerSettings: ReaderComfortSettings = ReaderComfortSettings(),
    val currentUser: UserEntity? = null,
    val allBooks: List<BookEntity> = emptyList(),
    val wishlistEntries: List<WishlistEntity> = emptyList(),
    val historyEntries: List<ReadingHistoryEntity> = emptyList(),
    val exchangeListings: List<ExchangeListingEntity> = emptyList(),
    val userExchangeRequests: List<ExchangeRequestEntity> = emptyList(),
    val allExchangeRequests: List<ExchangeRequestEntity> = emptyList(),
    val suggestedBooks: List<SuggestedBook> = emptyList(),
    val dashboardMetrics: DashboardMetrics = DashboardMetrics(),
    val guestInterests: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val exchangeSearchQuery: String = "",
    val exchangeStatusFilter: String = "All",
    val authError: String? = null,
    val isAuthLoading: Boolean = false
) {
    val wishlistBookIds: Set<Long>
        get() = wishlistEntries.map { it.bookId }.toSet()

    val activeInterests: Set<String>
        get() = if (currentUser != null) currentUser.interestSet() else guestInterests

    val featuredBooks: List<BookEntity>
        get() = allBooks.filter { it.isFeatured }

    val popularBooks: List<BookEntity>
        get() = allBooks.filter { it.isPopular }

    val filteredBooks: List<BookEntity>
        get() = allBooks.filter { book ->
            val genreOk = selectedGenre == "All" || book.genre == selectedGenre
            val q = searchQuery.trim()
            val queryOk = q.isEmpty() ||
                book.title.contains(q, ignoreCase = true) ||
                book.author.contains(q, ignoreCase = true) ||
                book.genre.contains(q, ignoreCase = true)
            genreOk && queryOk
        }

    val filteredListings: List<ExchangeListingEntity>
        get() = exchangeListings.filter { listing ->
            val statusOk = exchangeStatusFilter == "All" || listing.status == exchangeStatusFilter
            val q = exchangeSearchQuery.trim()
            val queryOk = q.isEmpty() ||
                listing.title.contains(q, ignoreCase = true) ||
                listing.author.contains(q, ignoreCase = true) ||
                listing.genre.contains(q, ignoreCase = true)
            statusOk && queryOk
        }

    fun isTitleAvailableForExchange(title: String): Boolean =
        exchangeListings.any {
            it.status == ExchangeStatus.AVAILABLE &&
                it.title.contains(title, ignoreCase = true)
        }
}

private data class FilterAndAuthState(
    val searchQuery: String,
    val selectedGenre: String,
    val exchangeSearchQuery: String,
    val exchangeStatusFilter: String,
    val guestInterests: Set<String>,
    val authError: String?,
    val isAuthLoading: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class BookBridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BookBridgeDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = BookBridgeRepository(application, database.dao(), prefs)

    private val _searchQuery = MutableStateFlow("")
    private val _selectedGenre = MutableStateFlow("All")
    private val _exchangeSearchQuery = MutableStateFlow("")
    private val _exchangeStatusFilter = MutableStateFlow("All")
    private val _guestInterests = MutableStateFlow<Set<String>>(emptySet())
    private val _authError = MutableStateFlow<String?>(null)
    private val _isAuthLoading = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _authSuccessEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val authSuccessEvent: SharedFlow<Unit> = _authSuccessEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val currentUserFlow = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId != null) repository.observeUser(userId) else flowOf(null)
    }

    private val wishlistFlow = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId != null) repository.observeWishlist(userId) else flowOf(emptyList())
    }

    private val historyFlow = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId != null) repository.observeHistory(userId) else flowOf(emptyList())
    }

    private val userRequestsFlow = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId != null) repository.observeRequestsForUser(userId) else flowOf(emptyList())
    }

    private val filterAndAuthFlow = combine(
        _searchQuery,
        _selectedGenre,
        _exchangeSearchQuery,
        _exchangeStatusFilter,
        _guestInterests,
        _authError,
        _isAuthLoading
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        FilterAndAuthState(
            searchQuery = arr[0] as String,
            selectedGenre = arr[1] as String,
            exchangeSearchQuery = arr[2] as String,
            exchangeStatusFilter = arr[3] as String,
            guestInterests = arr[4] as Set<String>,
            authError = arr[5] as String?,
            isAuthLoading = arr[6] as Boolean
        )
    }

    val uiState: StateFlow<BookBridgeUiState> = combine(
        prefs.themeMode,
        prefs.readerSettings,
        currentUserFlow,
        repository.allBooks,
        wishlistFlow,
        historyFlow,
        repository.allListings,
        userRequestsFlow,
        repository.allRequests,
        filterAndAuthFlow
    ) { values ->
        val themeMode = values[0] as AppThemeMode
        val readerSettings = values[1] as ReaderComfortSettings
        val user = values[2] as UserEntity?
        @Suppress("UNCHECKED_CAST")
        val books = values[3] as List<BookEntity>
        @Suppress("UNCHECKED_CAST")
        val wishlist = values[4] as List<WishlistEntity>
        @Suppress("UNCHECKED_CAST")
        val history = values[5] as List<ReadingHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val listings = values[6] as List<ExchangeListingEntity>
        @Suppress("UNCHECKED_CAST")
        val userRequests = values[7] as List<ExchangeRequestEntity>
        @Suppress("UNCHECKED_CAST")
        val allRequests = values[8] as List<ExchangeRequestEntity>
        val ui = values[9] as FilterAndAuthState

        val booksById = books.associateBy { it.id }
        val wishlistBooks = wishlist.mapNotNull { booksById[it.bookId] }
        val interests = if (user != null) user.interestSet() else ui.guestInterests

        val suggestions = SuggestionEngine.computeSuggestions(
            allBooks = books,
            selectedInterests = interests,
            wishlistBooks = wishlistBooks,
            historyEntries = history
        )

        val metrics = DashboardMetrics(
            totalListed = listings.size,
            availableCount = listings.count { it.status == ExchangeStatus.AVAILABLE },
            pendingRequestsCount = if (user != null) {
                userRequests.count { it.status == RequestStatus.PENDING }
            } else {
                allRequests.count { it.status == RequestStatus.PENDING }
            },
            acceptedCount = if (user != null) {
                userRequests.count { it.status == RequestStatus.ACCEPTED }
            } else {
                listings.count { it.status == ExchangeStatus.ACCEPTED }
            },
            completedCount = if (user != null) {
                userRequests.count { it.status == RequestStatus.COMPLETED }
            } else {
                listings.count { it.status == ExchangeStatus.COMPLETED }
            }
        )

        BookBridgeUiState(
            isReady = books.isNotEmpty(),
            themeMode = themeMode,
            readerSettings = readerSettings,
            currentUser = user,
            allBooks = books,
            wishlistEntries = wishlist,
            historyEntries = history,
            exchangeListings = listings,
            userExchangeRequests = userRequests,
            allExchangeRequests = allRequests,
            suggestedBooks = suggestions,
            dashboardMetrics = metrics,
            guestInterests = ui.guestInterests,
            searchQuery = ui.searchQuery,
            selectedGenre = ui.selectedGenre,
            exchangeSearchQuery = ui.exchangeSearchQuery,
            exchangeStatusFilter = ui.exchangeStatusFilter,
            authError = ui.authError,
            isAuthLoading = ui.isAuthLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BookBridgeUiState()
    )

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun updateExchangeSearchQuery(query: String) {
        _exchangeSearchQuery.value = query
    }

    fun selectExchangeStatusFilter(status: String) {
        _exchangeStatusFilter.value = status
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun adjustReaderFontSize(deltaSp: Float) {
        viewModelScope.launch {
            prefs.updateReaderSettings { it.copy(fontSizeSp = it.fontSizeSp + deltaSp) }
        }
    }

    fun adjustReaderLineSpacing(delta: Float) {
        viewModelScope.launch {
            prefs.updateReaderSettings {
                it.copy(lineSpacingMultiplier = it.lineSpacingMultiplier + delta)
            }
        }
    }

    fun toggleReaderWideMargins() {
        viewModelScope.launch {
            prefs.updateReaderSettings { it.copy(wideMargins = !it.wideMargins) }
        }
    }

    fun toggleReaderWarmPaper() {
        viewModelScope.launch {
            prefs.updateReaderSettings { it.copy(forceWarmReadingPaper = !it.forceWarmReadingPaper) }
        }
    }

    fun register(fullName: String, email: String, password: String, confirmPassword: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            when (val result = repository.register(fullName, email, password, confirmPassword)) {
                is AuthResult.Success -> {
                    if (_guestInterests.value.isNotEmpty()) {
                        repository.updateInterests(result.user.id, _guestInterests.value)
                    }
                    _messages.emit("Welcome to BookBridge, ${result.user.fullName}!")
                    _authSuccessEvent.emit(Unit)
                }
                is AuthResult.Error -> _authError.value = result.message
            }
            _isAuthLoading.value = false
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            when (val result = repository.login(email, password)) {
                is AuthResult.Success -> {
                    _messages.emit("Signed in as ${result.user.fullName}")
                    _authSuccessEvent.emit(Unit)
                }
                is AuthResult.Error -> _authError.value = result.message
            }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _messages.emit("Signed out of BookBridge.")
        }
    }

    fun toggleInterest(genre: String) {
        val user = uiState.value.currentUser
        if (user != null) {
            val current = user.interestSet().toMutableSet()
            if (!current.add(genre)) current.remove(genre)
            viewModelScope.launch {
                repository.updateInterests(user.id, current)
            }
        } else {
            val current = _guestInterests.value.toMutableSet()
            if (!current.add(genre)) current.remove(genre)
            _guestInterests.value = current
        }
    }

    fun toggleWishlist(bookId: Long) {
        val user = uiState.value.currentUser
        if (user == null) {
            emitMessage("Please sign in to save books to your wishlist.")
            return
        }
        val exists = bookId in uiState.value.wishlistBookIds
        viewModelScope.launch {
            repository.toggleWishlist(user.id, bookId, exists)
            emitMessage(if (exists) "Removed from wishlist." else "Added to wishlist.")
        }
    }

    fun saveReadingProgress(bookId: Long, progressPercent: Int, explicitStatus: String? = null) {
        val user = uiState.value.currentUser
        if (user == null) {
            emitMessage("Please sign in to track your reading history.")
            return
        }
        viewModelScope.launch {
            repository.saveReadingProgress(user.id, bookId, progressPercent, explicitStatus)
            val label = when (explicitStatus) {
                ReadingStatus.COMPLETED -> "Marked as Completed!"
                ReadingStatus.CURRENTLY_READING -> "Added to Currently Reading."
                else -> "Reading progress saved (${progressPercent.coerceIn(0, 100)}%)."
            }
            emitMessage(label)
        }
    }

    fun removeFromHistory(bookId: Long) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.removeReadingHistory(user.id, bookId)
            emitMessage("Removed from reading history.")
        }
    }

    fun addExchangeListing(
        title: String,
        author: String,
        genre: String,
        condition: String,
        description: String,
        coverUri: Uri?,
        onSuccess: () -> Unit
    ) {
        val user = uiState.value.currentUser
        if (user == null) {
            emitMessage("Please sign in to list a book for exchange.")
            return
        }
        viewModelScope.launch {
            val savedPath = coverUri?.let { repository.copyCoverImageLocally(it) }
            when (val res = repository.addExchangeListing(user, title, author, genre, condition, description, savedPath)) {
                is ActionResult.Success -> {
                    emitMessage(res.message)
                    onSuccess()
                }
                is ActionResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun deleteListing(listingId: Long) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            when (val res = repository.deleteListing(listingId, user.id)) {
                is ActionResult.Success -> emitMessage(res.message)
                is ActionResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun submitExchangeRequest(
        listingId: Long,
        offeredBookTitle: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        val user = uiState.value.currentUser
        if (user == null) {
            emitMessage("Please sign in to request a book exchange.")
            return
        }
        viewModelScope.launch {
            when (val res = repository.requestExchange(user, listingId, offeredBookTitle, message)) {
                is ActionResult.Success -> {
                    emitMessage(res.message)
                    onSuccess()
                }
                is ActionResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun respondToRequest(requestId: Long, accept: Boolean) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            when (val res = repository.respondToExchangeRequest(user.id, requestId, accept)) {
                is ActionResult.Success -> emitMessage(res.message)
                is ActionResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun completeExchange(requestId: Long) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            when (val res = repository.completeExchange(user.id, requestId)) {
                is ActionResult.Success -> emitMessage(res.message)
                is ActionResult.Error -> emitMessage(res.message)
            }
        }
    }

    private fun emitMessage(text: String) {
        viewModelScope.launch {
            _messages.emit(text)
        }
    }
}
