package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books_meta")
data class BookEntity(
  @PrimaryKey val bookId: String,
  val title: String,
  val language: String,
  val direction: String,
  val themeColor: String,
  val totalPages: Int,
  val batchSize: Int,
  val lawsCount: Int,
  val mediaCount: Int,
  val tocJson: String,
  val updatedAt: Long,
)

@Entity(
  tableName = "book_pages",
  primaryKeys = ["bookId", "pageIndex"],
)
data class BookPageEntity(
  val bookId: String,
  val pageIndex: Int,
  val pageNumber: Int,
  val chapter: String,
  val title: String,
  val pageJson: String,
)

@Entity(tableName = "conversion_session")
data class ConversionSessionEntity(
  @PrimaryKey val id: Int = 1,
  val title: String,
  val language: String,
  val themeColor: String,
  val batchSize: Int,
  val totalPages: Int,
  val extractImages: Boolean,
  val sourceLabel: String,
  val updatedAt: Long,
)

@Entity(tableName = "conversion_batches")
data class ConversionBatchEntity(
  @PrimaryKey val batchIndex: Int,
  val startPage: Int,
  val endPage: Int,
  val status: String,
  val pagesJson: String,
)
