package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val selectedInterests: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val author: String,
    val genre: String,
    val description: String,
    val readingUrl: String,
    val sourceName: String,
    val yearPublished: Int,
    val isFeatured: Boolean,
    val isPopular: Boolean,
    val coverColorHex: Long,
    val excerpt: String,
    val isAuthorizedPreview: Boolean = false,
    val pagesEstimate: Int = 240
)

@Entity(
    tableName = "wishlist",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["userId", "bookId"], unique = true),
        Index(value = ["bookId"])
    ]
)
data class WishlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val bookId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reading_history",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["userId", "bookId"], unique = true),
        Index(value = ["bookId"])
    ]
)
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val bookId: Long,
    val status: String, // "Currently Reading" or "Completed"
    val progressPercent: Int = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exchange_listings")
data class ExchangeListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: Long,
    val ownerName: String,
    val title: String,
    val author: String,
    val genre: String,
    val condition: String, // "Like New", "Good", "Fair", "Well-Read"
    val description: String,
    val coverImagePath: String? = null,
    val status: String = ExchangeStatus.AVAILABLE,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exchange_requests",
    foreignKeys = [
        ForeignKey(
            entity = ExchangeListingEntity::class,
            parentColumns = ["id"],
            childColumns = ["listingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["listingId"]),
        Index(value = ["requesterUserId"]),
        Index(value = ["ownerUserId"])
    ]
)
data class ExchangeRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listingId: Long,
    val listingTitle: String,
    val requesterUserId: Long,
    val requesterName: String,
    val ownerUserId: Long,
    val ownerName: String,
    val offeredBookTitle: String,
    val message: String,
    val status: String = RequestStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object ExchangeStatus {
    const val AVAILABLE = "Available"
    const val REQUESTED = "Exchange Requested"
    const val ACCEPTED = "Accepted"
    const val COMPLETED = "Completed"
}

object RequestStatus {
    const val PENDING = "Pending"
    const val ACCEPTED = "Accepted"
    const val REJECTED = "Rejected"
    const val COMPLETED = "Completed"
}

object ReadingStatus {
    const val CURRENTLY_READING = "Currently Reading"
    const val COMPLETED = "Completed"
}

object BookGenres {
    val ALL = listOf(
        "Programming",
        "Computer Science",
        "Engineering",
        "Mathematics",
        "Science",
        "Literature",
        "Fiction",
        "Mystery",
        "Fantasy",
        "Self-development"
    )
}
