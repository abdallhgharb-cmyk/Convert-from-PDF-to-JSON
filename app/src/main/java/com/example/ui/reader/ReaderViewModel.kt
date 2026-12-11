package com.example.ui.reader

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BookRepository
import com.example.model.BookDocument
import com.example.model.BookJsonCodec
import com.example.model.BookMeta
import com.example.model.BookPage
import com.example.model.SampleBooks
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUiState(
  val activeMeta: BookMeta? = null,
  val currentPageIndex: Int = 0,
  val currentPage: BookPage? = null,
  val cacheSourceLabel: String = "Room DB",
  val instantTextMode: Boolean = false,
  val replaySignal: Int = 0,
  val turnDirectionSignal: Int = 0,
  val tocVisibleLimit: Int = 60,
  val isIngesting: Boolean = false,
  val ingestPercent: Int = 0,
  val ingestLabel: String = "",
  val snackbarMessage: String? = null,
)

class ReaderViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = BookRepository(AppDatabase.getInstance(application).bookDao())

  val savedBooks: StateFlow<List<BookMeta>> =
    repository.savedBooks.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _uiState = MutableStateFlow(ReaderUiState())
  val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

  private val pageMemoryCache = object : LinkedHashMap<String, BookPage>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BookPage>?): Boolean {
      return size > 12
    }
  }

  init {
    viewModelScope.launch {
      val latest = repository.getLatestBook()
      if (latest != null) {
        activateBook(latest, 0)
      } else {
        ingestBookDocument(SampleBooks.interactivePhysicsSample, announce = false)
      }
    }
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun showMessage(msg: String) {
    _uiState.update { it.copy(snackbarMessage = msg) }
  }

  fun loadSampleBook() {
    viewModelScope.launch {
      ingestBookDocument(SampleBooks.interactivePhysicsSample, announce = true)
    }
  }

  fun importJsonString(rawJson: String) {
    viewModelScope.launch {
      try {
        val doc = withContext(Dispatchers.Default) {
          BookJsonCodec.parseBookDocument(rawJson)
        }
        ingestBookDocument(doc, announce = true)
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "JSON غير صالح: ${e.message}") }
      }
    }
  }

  fun importJsonFromUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      try {
        val raw = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalStateException("تعذر قراءة الملف.")
        }
        val doc = withContext(Dispatchers.Default) {
          BookJsonCodec.parseBookDocument(raw)
        }
        ingestBookDocument(doc, announce = true)
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "ملف JSON غير صالح: ${e.message}") }
      }
    }
  }

  suspend fun ingestBookDocument(document: BookDocument, announce: Boolean = true) {
    _uiState.update {
      it.copy(
        isIngesting = true,
        ingestPercent = 0,
        ingestLabel = "جاري حفظ الكتاب في قاعدة البيانات...",
      )
    }
    try {
      val meta = repository.saveBookInChunks(document) { pct, done, total ->
        _uiState.update {
          it.copy(
            ingestPercent = pct,
            ingestLabel = "جاري حفظ الصفحات ($done / $total)...",
          )
        }
      }
      clearCacheForBook(meta.bookId)
      activateBook(meta, 0)
      _uiState.update {
        it.copy(
          isIngesting = false,
          snackbarMessage = if (announce) "تم تشغيل \"${meta.title}\" في القارئ ثلاثي الأبعاد!" else null,
        )
      }
    } catch (e: Exception) {
      _uiState.update {
        it.copy(
          isIngesting = false,
          snackbarMessage = "تعذر حفظ الكتاب: ${e.message}",
        )
      }
    }
  }

  fun openSavedBook(bookId: String) {
    viewModelScope.launch {
      val meta = repository.getBookById(bookId)
      if (meta != null) {
        activateBook(meta, 0)
      }
    }
  }

  fun deleteSavedBook(bookId: String) {
    viewModelScope.launch {
      val wasActive = _uiState.value.activeMeta?.bookId == bookId
      repository.deleteBook(bookId)
      clearCacheForBook(bookId)
      if (wasActive) {
        val next = repository.getLatestBook()
        if (next != null) {
          activateBook(next, 0)
        } else {
          ingestBookDocument(SampleBooks.interactivePhysicsSample, announce = false)
        }
      }
      _uiState.update { it.copy(snackbarMessage = "تم حذف الكتاب من المكتبة.") }
    }
  }

  fun goToPage(index: Int) {
    val meta = _uiState.value.activeMeta ?: return
    if (index !in 0 until meta.totalPages) return
    val prevIdx = _uiState.value.currentPageIndex
    val dir = when {
      index > prevIdx -> 1
      index < prevIdx -> -1
      else -> 0
    }
    viewModelScope.launch {
      loadAndShowPage(meta, index, turnSignal = dir)
    }
  }

  fun nextPage() {
    val meta = _uiState.value.activeMeta ?: return
    val next = _uiState.value.currentPageIndex + 1
    if (next < meta.totalPages) goToPage(next)
  }

  fun prevPage() {
    val prev = _uiState.value.currentPageIndex - 1
    if (prev >= 0) goToPage(prev)
  }

  fun toggleInstantMode() {
    _uiState.update {
      it.copy(
        instantTextMode = !it.instantTextMode,
        replaySignal = it.replaySignal + 1,
      )
    }
  }

  fun replayAnimation() {
    _uiState.update {
      it.copy(
        instantTextMode = false,
        replaySignal = it.replaySignal + 1,
      )
    }
  }

  fun loadMoreToc() {
    val total = _uiState.value.activeMeta?.totalPages ?: return
    _uiState.update {
      it.copy(tocVisibleLimit = (it.tocVisibleLimit + 80).coerceAtMost(total))
    }
  }

  fun exportStandaloneHtmlToUri(context: Context, uri: Uri) {
    val meta = _uiState.value.activeMeta ?: return
    viewModelScope.launch {
      try {
        val doc = repository.getFullBookDocument(meta.bookId)
          ?: throw IllegalStateException("الكتاب غير متوفر.")
        val html = withContext(Dispatchers.Default) {
          BookJsonCodec.buildStandaloneHtml(doc)
        }
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
            it.write(html)
          } ?: throw IllegalStateException("تعذر الكتابة إلى الملف.")
        }
        _uiState.update { it.copy(snackbarMessage = "تم تصدير الكتاب كملف HTML مستقل بنجاح!") }
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "فشل التصدير: ${e.message}") }
      }
    }
  }

  fun shareStandaloneHtml(context: Context) {
    val meta = _uiState.value.activeMeta ?: return
    viewModelScope.launch {
      try {
        val doc = repository.getFullBookDocument(meta.bookId)
          ?: throw IllegalStateException("الكتاب غير متوفر.")
        val file = withContext(Dispatchers.IO) {
          val html = BookJsonCodec.buildStandaloneHtml(doc)
          val dir = File(context.cacheDir, "exports").apply { mkdirs() }
          val safeName = meta.title.replace(Regex("[^\\u0600-\\u06FFa-zA-Z0-9_-]+"), "_")
          File(dir, "${safeName}_3D_Book.html").apply { writeText(html) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "text/html"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, meta.title)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الكتاب التفاعلي HTML"))
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "تعذرت المشاركة: ${e.message}") }
      }
    }
  }

  private suspend fun activateBook(meta: BookMeta, startIndex: Int) {
    _uiState.update {
      it.copy(
        activeMeta = meta,
        tocVisibleLimit = minOf(60, meta.totalPages),
      )
    }
    loadAndShowPage(meta, startIndex.coerceIn(0, (meta.totalPages - 1).coerceAtLeast(0)), 0)
  }

  private suspend fun loadAndShowPage(meta: BookMeta, index: Int, turnSignal: Int) {
    val cacheKey = "${meta.bookId}_$index"
    val cached = synchronized(pageMemoryCache) { pageMemoryCache[cacheKey] }
    val page: BookPage?
    val sourceLabel: String

    if (cached != null) {
      page = cached
      sourceLabel = "Memory Cache"
    } else {
      page = repository.getPage(meta.bookId, index)
      if (page != null) {
        synchronized(pageMemoryCache) { pageMemoryCache[cacheKey] = page }
      }
      sourceLabel = "Room DB"
    }

    _uiState.update { state ->
      state.copy(
        currentPageIndex = index,
        currentPage = page,
        cacheSourceLabel = sourceLabel,
        turnDirectionSignal = if (turnSignal != 0) state.turnDirectionSignal + 1 else 0,
        tocVisibleLimit = if (index >= state.tocVisibleLimit) {
          minOf(meta.totalPages, index + 60)
        } else {
          state.tocVisibleLimit
        },
      )
    }

    // Prefetch adjacent pages silently
    listOf(index + 1, index - 1).forEach { adj ->
      if (adj in 0 until meta.totalPages) {
        val adjKey = "${meta.bookId}_$adj"
        val hasCached = synchronized(pageMemoryCache) { pageMemoryCache.containsKey(adjKey) }
        if (!hasCached) {
          viewModelScope.launch {
            val adjPage = repository.getPage(meta.bookId, adj)
            if (adjPage != null) {
              synchronized(pageMemoryCache) { pageMemoryCache[adjKey] = adjPage }
            }
          }
        }
      }
    }
  }

  private fun clearCacheForBook(bookId: String) {
    synchronized(pageMemoryCache) {
      val keys = pageMemoryCache.keys.filter { it.startsWith("${bookId}_") }
      keys.forEach { pageMemoryCache.remove(it) }
    }
  }
}
