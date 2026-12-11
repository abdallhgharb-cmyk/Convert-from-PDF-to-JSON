package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
  @Query("SELECT * FROM books_meta ORDER BY updatedAt DESC")
  fun observeBooks(): Flow<List<BookEntity>>

  @Query("SELECT * FROM books_meta ORDER BY updatedAt DESC LIMIT 1")
  suspend fun getLatestBook(): BookEntity?

  @Query("SELECT * FROM books_meta WHERE bookId = :bookId LIMIT 1")
  suspend fun getBookById(bookId: String): BookEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBook(book: BookEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPages(pages: List<BookPageEntity>)

  @Query("SELECT * FROM book_pages WHERE bookId = :bookId AND pageIndex = :pageIndex LIMIT 1")
  suspend fun getPage(bookId: String, pageIndex: Int): BookPageEntity?

  @Query("SELECT * FROM book_pages WHERE bookId = :bookId ORDER BY pageIndex ASC")
  suspend fun getAllPagesForBook(bookId: String): List<BookPageEntity>

  @Query("DELETE FROM book_pages WHERE bookId = :bookId")
  suspend fun deletePagesForBook(bookId: String)

  @Query("DELETE FROM books_meta WHERE bookId = :bookId")
  suspend fun deleteBook(bookId: String)

  @Query("SELECT * FROM conversion_session WHERE id = 1 LIMIT 1")
  fun observeConversionSession(): Flow<ConversionSessionEntity?>

  @Query("SELECT * FROM conversion_session WHERE id = 1 LIMIT 1")
  suspend fun getConversionSession(): ConversionSessionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveConversionSession(session: ConversionSessionEntity)

  @Query("DELETE FROM conversion_session")
  suspend fun clearConversionSession()

  @Query("SELECT * FROM conversion_batches ORDER BY batchIndex ASC")
  fun observeConversionBatches(): Flow<List<ConversionBatchEntity>>

  @Query("SELECT * FROM conversion_batches ORDER BY batchIndex ASC")
  suspend fun getConversionBatches(): List<ConversionBatchEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertConversionBatches(batches: List<ConversionBatchEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConversionBatch(batch: ConversionBatchEntity)

  @Query("DELETE FROM conversion_batches")
  suspend fun clearConversionBatches()
}
