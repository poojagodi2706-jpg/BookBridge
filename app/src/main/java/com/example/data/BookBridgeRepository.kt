package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Patterns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class ActionResult {
    data class Success(val message: String) : ActionResult()
    data class Error(val message: String) : ActionResult()
}

class BookBridgeRepository(
    private val context: Context,
    private val dao: BookBridgeDao,
    val prefs: PreferencesManager
) {
    val allBooks: Flow<List<BookEntity>> = dao.observeAllBooks()
    val allListings: Flow<List<ExchangeListingEntity>> = dao.observeAllListings()
    val allRequests: Flow<List<ExchangeRequestEntity>> = dao.observeAllRequests()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getBookCount() < SeedBooks.all.size) {
            dao.insertBooks(SeedBooks.all)
        }
    }

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)

    fun observeWishlist(userId: Long): Flow<List<WishlistEntity>> = dao.observeWishlistForUser(userId)

    fun observeHistory(userId: Long): Flow<List<ReadingHistoryEntity>> = dao.observeHistoryForUser(userId)

    fun observeRequestsForUser(userId: Long): Flow<List<ExchangeRequestEntity>> =
        dao.observeRequestsForUser(userId)

    fun observeBookById(bookId: Long): Flow<BookEntity?> = dao.observeBookById(bookId)

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()

        if (cleanName.length < 2) {
            return@withContext AuthResult.Error("Please enter your full name (at least 2 characters).")
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext AuthResult.Error("Please enter a valid email address.")
        }
        if (password.length < 8) {
            return@withContext AuthResult.Error("Password must be at least 8 characters long.")
        }
        if (!password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            return@withContext AuthResult.Error("Password must include both letters and numbers.")
        }
        if (password != confirmPassword) {
            return@withContext AuthResult.Error("Passwords do not match.")
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return@withContext AuthResult.Error("An account with this email already exists.")
        }

        val hashed = PasswordHasher.hashPassword(password)
        val user = UserEntity(
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hashed
        )
        val id = dao.insertUser(user)
        val saved = user.copy(id = id)
        prefs.setSessionUserId(id)
        AuthResult.Success(saved)
    }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext AuthResult.Error("Please enter a valid email address.")
        }
        if (password.isBlank()) {
            return@withContext AuthResult.Error("Please enter your password.")
        }

        val user = dao.getUserByEmail(cleanEmail)
            ?: return@withContext AuthResult.Error("Invalid email or password.")

        if (!PasswordHasher.verifyPassword(password, user.passwordHash)) {
            return@withContext AuthResult.Error("Invalid email or password.")
        }
        prefs.setSessionUserId(user.id)
        AuthResult.Success(user)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        prefs.setSessionUserId(null)
    }

    suspend fun updateInterests(userId: Long, interests: Set<String>) = withContext(Dispatchers.IO) {
        val valid = interests.filter { it in BookGenres.ALL }.sorted()
        dao.updateUserInterests(userId, valid.joinToString(","))
    }

    suspend fun toggleWishlist(userId: Long, bookId: Long, currentlyInWishlist: Boolean) =
        withContext(Dispatchers.IO) {
            if (currentlyInWishlist) {
                dao.deleteWishlist(userId, bookId)
            } else {
                dao.insertWishlist(WishlistEntity(userId = userId, bookId = bookId))
            }
        }

    suspend fun saveReadingProgress(
        userId: Long,
        bookId: Long,
        progressPercent: Int,
        explicitStatus: String? = null
    ) = withContext(Dispatchers.IO) {
        val safeProgress = progressPercent.coerceIn(0, 100)
        val existing = dao.getHistoryEntry(userId, bookId)
        val now = System.currentTimeMillis()
        val status = when {
            explicitStatus != null -> explicitStatus
            safeProgress >= 100 -> ReadingStatus.COMPLETED
            else -> ReadingStatus.CURRENTLY_READING
        }
        val finalProgress = if (status == ReadingStatus.COMPLETED) 100 else safeProgress
        val entry = ReadingHistoryEntity(
            id = existing?.id ?: 0,
            userId = userId,
            bookId = bookId,
            status = status,
            progressPercent = finalProgress,
            startedAt = existing?.startedAt ?: now,
            updatedAt = now
        )
        dao.upsertHistory(entry)
    }

    suspend fun removeReadingHistory(userId: Long, bookId: Long) = withContext(Dispatchers.IO) {
        dao.deleteHistory(userId, bookId)
    }

    suspend fun copyCoverImageLocally(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "exchange_covers").apply { mkdirs() }
            val dest = File(dir, "cover_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun addExchangeListing(
        owner: UserEntity,
        title: String,
        author: String,
        genre: String,
        condition: String,
        description: String,
        coverImagePath: String?
    ): ActionResult = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanAuthor = author.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.length < 2) return@withContext ActionResult.Error("Please enter the book title.")
        if (cleanAuthor.length < 2) return@withContext ActionResult.Error("Please enter the author name.")
        if (genre !in BookGenres.ALL) return@withContext ActionResult.Error("Please select a valid genre.")
        if (cleanDesc.length < 10) {
            return@withContext ActionResult.Error("Please add a short description (at least 10 characters).")
        }

        val listing = ExchangeListingEntity(
            ownerUserId = owner.id,
            ownerName = owner.fullName,
            title = cleanTitle,
            author = cleanAuthor,
            genre = genre,
            condition = condition,
            description = cleanDesc,
            coverImagePath = coverImagePath,
            status = ExchangeStatus.AVAILABLE
        )
        dao.insertListing(listing)
        ActionResult.Success("Listed \"$cleanTitle\" for book exchange.")
    }

    suspend fun deleteListing(listingId: Long, ownerUserId: Long): ActionResult =
        withContext(Dispatchers.IO) {
            val existing = dao.getListingById(listingId)
                ?: return@withContext ActionResult.Error("Listing not found.")
            if (existing.ownerUserId != ownerUserId) {
                return@withContext ActionResult.Error("You can only remove your own listings.")
            }
            dao.deleteListingOwnedBy(listingId, ownerUserId)
            ActionResult.Success("Listing removed.")
        }

    suspend fun requestExchange(
        requester: UserEntity,
        listingId: Long,
        offeredBookTitle: String,
        message: String
    ): ActionResult = withContext(Dispatchers.IO) {
        val listing = dao.getListingById(listingId)
            ?: return@withContext ActionResult.Error("This book listing is no longer available.")
        if (listing.ownerUserId == requester.id) {
            return@withContext ActionResult.Error("You cannot request an exchange on your own book.")
        }
        if (listing.status != ExchangeStatus.AVAILABLE && listing.status != ExchangeStatus.REQUESTED) {
            return@withContext ActionResult.Error("This book is no longer open for exchange requests.")
        }
        val cleanOffer = offeredBookTitle.trim()
        if (cleanOffer.length < 2) {
            return@withContext ActionResult.Error("Please enter the book you are offering in exchange.")
        }
        if (dao.countActiveRequest(listingId, requester.id) > 0) {
            return@withContext ActionResult.Error("You already have a pending request for this book.")
        }

        val now = System.currentTimeMillis()
        dao.insertRequest(
            ExchangeRequestEntity(
                listingId = listing.id,
                listingTitle = listing.title,
                requesterUserId = requester.id,
                requesterName = requester.fullName,
                ownerUserId = listing.ownerUserId,
                ownerName = listing.ownerName,
                offeredBookTitle = cleanOffer,
                message = message.trim(),
                status = RequestStatus.PENDING,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.updateListingStatus(listing.id, ExchangeStatus.REQUESTED)
        ActionResult.Success("Exchange request sent for \"${listing.title}\".")
    }

    suspend fun respondToExchangeRequest(
        ownerUserId: Long,
        requestId: Long,
        accept: Boolean
    ): ActionResult = withContext(Dispatchers.IO) {
        val req = dao.getRequestById(requestId)
            ?: return@withContext ActionResult.Error("Exchange request not found.")
        if (req.ownerUserId != ownerUserId) {
            return@withContext ActionResult.Error("Only the book owner can respond to this request.")
        }
        if (req.status != RequestStatus.PENDING) {
            return@withContext ActionResult.Error("This request has already been processed.")
        }

        val now = System.currentTimeMillis()
        if (accept) {
            dao.updateRequestStatus(requestId, RequestStatus.ACCEPTED, now)
            dao.rejectOtherPendingRequests(req.listingId, requestId, now)
            dao.updateListingStatus(req.listingId, ExchangeStatus.ACCEPTED)
            ActionResult.Success("Accepted exchange request from ${req.requesterName}.")
        } else {
            dao.updateRequestStatus(requestId, RequestStatus.REJECTED, now)
            val listing = dao.getListingById(req.listingId)
            if (listing != null && listing.status == ExchangeStatus.REQUESTED) {
                dao.updateListingStatus(req.listingId, ExchangeStatus.AVAILABLE)
            }
            ActionResult.Success("Declined exchange request.")
        }
    }

    suspend fun completeExchange(
        actingUserId: Long,
        requestId: Long
    ): ActionResult = withContext(Dispatchers.IO) {
        val req = dao.getRequestById(requestId)
            ?: return@withContext ActionResult.Error("Exchange request not found.")
        if (req.ownerUserId != actingUserId && req.requesterUserId != actingUserId) {
            return@withContext ActionResult.Error("Not authorized to update this exchange.")
        }
        if (req.status != RequestStatus.ACCEPTED) {
            return@withContext ActionResult.Error("Only accepted exchanges can be marked completed.")
        }

        val now = System.currentTimeMillis()
        dao.updateRequestStatus(requestId, RequestStatus.COMPLETED, now)
        dao.updateListingStatus(req.listingId, ExchangeStatus.COMPLETED)
        ActionResult.Success("Exchange marked as completed!")
    }
}

fun UserEntity?.interestSet(): Set<String> =
    this?.selectedInterests
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() && it in BookGenres.ALL }
        ?.toSet()
        ?: emptySet()
