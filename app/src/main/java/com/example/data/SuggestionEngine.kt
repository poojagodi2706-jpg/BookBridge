package com.example.data

data class SuggestedBook(
    val book: BookEntity,
    val score: Int,
    val reason: String
)

/**
 * Pure deterministic rule-based recommendation engine.
 * Zero AI, zero external API calls — computes relevance strictly from user-selected genres,
 * reading history categories, wishlist categories, and curated popular books.
 */
object SuggestionEngine {

    fun computeSuggestions(
        allBooks: List<BookEntity>,
        selectedInterests: Set<String>,
        wishlistBooks: List<BookEntity>,
        historyEntries: List<ReadingHistoryEntity>,
        maxResults: Int = 18
    ): List<SuggestedBook> {
        val historyBookIds = historyEntries.map { it.bookId }.toSet()
        val wishlistBookIds = wishlistBooks.map { it.id }.toSet()
        val booksById = allBooks.associateBy { it.id }

        val historyGenreCounts = mutableMapOf<String, Int>()
        historyEntries.forEach { entry ->
            val genre = booksById[entry.bookId]?.genre ?: return@forEach
            historyGenreCounts[genre] = (historyGenreCounts[genre] ?: 0) + 1
        }

        val wishlistGenreCounts = mutableMapOf<String, Int>()
        wishlistBooks.forEach { book ->
            wishlistGenreCounts[book.genre] = (wishlistGenreCounts[book.genre] ?: 0) + 1
        }

        val hasPersonalSignals =
            selectedInterests.isNotEmpty() || historyGenreCounts.isNotEmpty() || wishlistGenreCounts.isNotEmpty()

        return allBooks
            .filter { it.id !in historyBookIds } // prioritize unread discoveries
            .map { book ->
                var score = 0
                val reasons = mutableListOf<String>()

                if (book.genre in selectedInterests) {
                    score += 50
                    reasons.add("Matches your interest in ${book.genre}")
                }
                val hCount = historyGenreCounts[book.genre] ?: 0
                if (hCount > 0) {
                    score += 35 + (hCount.coerceAtMost(3) * 5)
                    reasons.add("Because you read ${book.genre} books")
                }
                val wCount = wishlistGenreCounts[book.genre] ?: 0
                if (wCount > 0) {
                    score += 25 + (wCount.coerceAtMost(3) * 5)
                    reasons.add("Similar to your ${book.genre} wishlist")
                }
                if (book.id in wishlistBookIds) {
                    score += 8
                }
                if (book.isPopular) {
                    score += if (hasPersonalSignals) 12 else 40
                    if (reasons.isEmpty()) reasons.add("Popular in BookBridge")
                }
                if (book.isFeatured) {
                    score += if (hasPersonalSignals) 8 else 25
                    if (reasons.isEmpty()) reasons.add("Featured library classic")
                }
                if (reasons.isEmpty()) {
                    reasons.add("Recommended ${book.genre} pick")
                }

                SuggestedBook(
                    book = book,
                    score = score,
                    reason = reasons.first()
                )
            }
            .sortedWith(compareByDescending<SuggestedBook> { it.score }.thenBy { it.book.title })
            .take(maxResults)
    }
}
