package com.example.data

object SeedBooks {
    val all: List<BookEntity> = SeedBooksAcademic.books + SeedBooksGeneral.books
}
