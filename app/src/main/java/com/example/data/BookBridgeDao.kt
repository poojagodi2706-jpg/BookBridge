package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookBridgeDao {

    // Users
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("UPDATE users SET selectedInterests = :interests WHERE id = :userId")
    suspend fun updateUserInterests(userId: Long, interests: String)

    // Books
    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Query("SELECT * FROM books ORDER BY title ASC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    fun observeBookById(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getBookById(bookId: Long): BookEntity?

    // Wishlist
    @Query("SELECT * FROM wishlist WHERE userId = :userId ORDER BY addedAt DESC")
    fun observeWishlistForUser(userId: Long): Flow<List<WishlistEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWishlist(item: WishlistEntity)

    @Query("DELETE FROM wishlist WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteWishlist(userId: Long, bookId: Long)

    // Reading History
    @Query("SELECT * FROM reading_history WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeHistoryForUser(userId: Long): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    suspend fun getHistoryEntry(userId: Long, bookId: Long): ReadingHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteHistory(userId: Long, bookId: Long)

    // Exchange Listings
    @Query("SELECT * FROM exchange_listings ORDER BY createdAt DESC")
    fun observeAllListings(): Flow<List<ExchangeListingEntity>>

    @Query("SELECT * FROM exchange_listings WHERE id = :listingId LIMIT 1")
    suspend fun getListingById(listingId: Long): ExchangeListingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListing(listing: ExchangeListingEntity): Long

    @Update
    suspend fun updateListing(listing: ExchangeListingEntity)

    @Query("UPDATE exchange_listings SET status = :status WHERE id = :listingId")
    suspend fun updateListingStatus(listingId: Long, status: String)

    @Query("DELETE FROM exchange_listings WHERE id = :listingId AND ownerUserId = :ownerUserId")
    suspend fun deleteListingOwnedBy(listingId: Long, ownerUserId: Long)

    // Exchange Requests
    @Query(
        "SELECT * FROM exchange_requests " +
            "WHERE requesterUserId = :userId OR ownerUserId = :userId " +
            "ORDER BY updatedAt DESC"
    )
    fun observeRequestsForUser(userId: Long): Flow<List<ExchangeRequestEntity>>

    @Query("SELECT * FROM exchange_requests ORDER BY updatedAt DESC")
    fun observeAllRequests(): Flow<List<ExchangeRequestEntity>>

    @Query("SELECT * FROM exchange_requests WHERE id = :requestId LIMIT 1")
    suspend fun getRequestById(requestId: Long): ExchangeRequestEntity?

    @Query(
        "SELECT COUNT(*) FROM exchange_requests " +
            "WHERE listingId = :listingId AND requesterUserId = :requesterId AND status = 'Pending'"
    )
    suspend fun countActiveRequest(listingId: Long, requesterId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: ExchangeRequestEntity): Long

    @Query("UPDATE exchange_requests SET status = :status, updatedAt = :updatedAt WHERE id = :requestId")
    suspend fun updateRequestStatus(requestId: Long, status: String, updatedAt: Long)

    @Query(
        "UPDATE exchange_requests SET status = 'Rejected', updatedAt = :updatedAt " +
            "WHERE listingId = :listingId AND id != :acceptedRequestId AND status = 'Pending'"
    )
    suspend fun rejectOtherPendingRequests(listingId: Long, acceptedRequestId: Long, updatedAt: Long)
}
