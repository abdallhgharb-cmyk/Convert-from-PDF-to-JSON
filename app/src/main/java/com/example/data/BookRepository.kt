package com.example.data

import com.example.model.BatchStatus
import com.example.model.BookDocument
import com.example.model.BookJsonCodec
import com.example.model.BookMeta
import com.example.model.BookPage
import com.example.model.ConversionBatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

class BookRepository(private val dao: BookDao) {

  val savedBooks: Flow<List<BookMeta>> =
    dao.observeBooks().map { list -> list.map { it.toDomain() } }

  val conversionSession: Flow<ConversionSessionEntity?> = dao.observeConversionSession()

  val conversionBatches: Flow<List<ConversionBatch>> =
    dao.observeConversionBatches().map { entities ->
      entities.map { entity ->
        ConversionBatch(
          index = entity.batchIndex,
          startPage = entity.startPage,
          endPage = entity.endPage,
          status = runCatching { BatchStatus.valueOf(entity.status) }.getOrDefault(BatchStatus.PENDING),
          pages = if (entity.pagesJson.isBlank()) emptyList() else BookJsonCodec.parsePagesArray(entity.pagesJson),
        )
      }
    }

  suspend fun getLatestBook(): BookMeta? = withContext(Dispatchers.IO) {
    dao.getLatestBook()?.toDomain()
  }

  suspend fun getBookById(bookId: String): BookMeta? = withContext(Dispatchers.IO) {
    dao.getBookById(bookId)?.toDomain()
  }

  suspend fun saveBookInChunks(
    document: BookDocument,
    onProgress: suspend (percent: Int, done: Int, total: Int) -> Unit = { _, _, _ -> },
  ): BookMeta = withContext(Dispatchers.IO) {
    val pages = document.pages
    require(pages.isNotEmpty()) { "الكتاب لا يحتوي على صفحات." }

    val meta = document.meta.copy(
      totalPages = pages.size,
      updatedAt = System.currentTimeMillis(),
    )

    dao.deletePagesForBook(meta.bookId)
    dao.deleteBook(meta.bookId)

    dao.insertBook(
      BookEntity(
        bookId = meta.bookId,
        title = meta.title,
        language = meta.language,
        direction = meta.direction,
        themeColor = meta.themeColor,
        totalPages = meta.totalPages,
        batchSize = meta.batchSize,
        lawsCount = meta.lawsCount,
        mediaCount = meta.mediaCount,
        tocJson = BookJsonCodec.serializeToc(meta.tocIndex),
        updatedAt = meta.updatedAt,
      )
    )

    val chunkSize = 25
    for (start in pages.indices step chunkSize) {
      val end = minOf(start + chunkSize, pages.size)
      val entities = (start until end).map { idx ->
        val p = pages[idx]
        BookPageEntity(
          bookId = meta.bookId,
          pageIndex = idx,
          pageNumber = p.pageNumber,
          chapter = p.chapter,
          title = p.title,
          pageJson = BookJsonCodec.pageToJson(p).toString(),
        )
      }
      dao.insertPages(entities)
      val pct = ((end.toFloat() / pages.size) * 100f).toInt().coerceIn(0, 100)
      onProgress(pct, end, pages.size)
    }

    meta
  }

  suspend fun getPage(bookId: String, pageIndex: Int): BookPage? = withContext(Dispatchers.IO) {
    val entity = dao.getPage(bookId, pageIndex) ?: return@withContext null
    BookJsonCodec.parsePageObject(JSONObject(entity.pageJson), pageIndex)
  }

  suspend fun getFullBookDocument(bookId: String): BookDocument? = withContext(Dispatchers.IO) {
    val metaEntity = dao.getBookById(bookId) ?: return@withContext null
    val pageEntities = dao.getAllPagesForBook(bookId)
    val pages = pageEntities.mapIndexed { idx, entity ->
      BookJsonCodec.parsePageObject(JSONObject(entity.pageJson), idx)
    }
    BookDocument(meta = metaEntity.toDomain(), pages = pages)
  }

  suspend fun deleteBook(bookId: String) = withContext(Dispatchers.IO) {
    dao.deletePagesForBook(bookId)
    dao.deleteBook(bookId)
  }

  suspend fun saveConversionSetup(
    session: ConversionSessionEntity,
    batches: List<ConversionBatch>,
  ) = withContext(Dispatchers.IO) {
    dao.saveConversionSession(session)
    dao.clearConversionBatches()
    dao.insertConversionBatches(
      batches.map { b ->
        ConversionBatchEntity(
          batchIndex = b.index,
          startPage = b.startPage,
          endPage = b.endPage,
          status = b.status.name,
          pagesJson = if (b.pages.isEmpty()) "" else BookJsonCodec.serializePagesArray(b.pages),
        )
      }
    )
  }

  suspend fun updateBatch(batch: ConversionBatch) = withContext(Dispatchers.IO) {
    dao.upsertConversionBatch(
      ConversionBatchEntity(
        batchIndex = batch.index,
        startPage = batch.startPage,
        endPage = batch.endPage,
        status = batch.status.name,
        pagesJson = if (batch.pages.isEmpty()) "" else BookJsonCodec.serializePagesArray(batch.pages),
      )
    )
  }

  suspend fun getConversionBatchesSnapshot(): List<ConversionBatch> = withContext(Dispatchers.IO) {
    dao.getConversionBatches().map { entity ->
      ConversionBatch(
        index = entity.batchIndex,
        startPage = entity.startPage,
        endPage = entity.endPage,
        status = runCatching { BatchStatus.valueOf(entity.status) }.getOrDefault(BatchStatus.PENDING),
        pages = if (entity.pagesJson.isBlank()) emptyList() else BookJsonCodec.parsePagesArray(entity.pagesJson),
      )
    }
  }

  suspend fun clearConversionProgress() = withContext(Dispatchers.IO) {
    dao.clearConversionBatches()
    dao.clearConversionSession()
  }

  private fun BookEntity.toDomain(): BookMeta =
    BookMeta(
      bookId = bookId,
      title = title,
      language = language,
      direction = direction,
      themeColor = themeColor,
      totalPages = totalPages,
      batchSize = batchSize,
      lawsCount = lawsCount,
      mediaCount = mediaCount,
      tocIndex = BookJsonCodec.parseToc(tocJson),
      updatedAt = updatedAt,
    )
}
