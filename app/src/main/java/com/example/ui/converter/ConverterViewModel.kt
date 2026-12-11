package com.example.ui.converter

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BookRepository
import com.example.data.ConversionSessionEntity
import com.example.model.BatchStatus
import com.example.model.BookDocument
import com.example.model.BookJsonCodec
import com.example.model.BookMeta
import com.example.model.BookPage
import com.example.model.ConversionBatch
import com.example.model.PageBlock
import com.example.model.SampleBooks
import com.example.model.TocItem
import com.example.pdf.PdfConverterEngine
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ConverterUiState(
  val title: String = "الفيزياء التفاعلية وقوانين الحركة",
  val language: String = "ar",
  val themeColor: String = "#d97706",
  val batchSizeText: String = "10",
  val extractImages: Boolean = true,
  val sourceLabel: String = "اضغط لاختيار ملف PDF من جهازك",
  val isDemoSource: Boolean = false,
  val totalPages: Int = 0,
  val batches: List<ConversionBatch> = emptyList(),
  val isRunning: Boolean = false,
  val isPaused: Boolean = false,
  val statusText: String = "بانتظار تحميل ملف PDF...",
  val finalBookDoc: BookDocument? = null,
  val finalJsonString: String = "",
  val finalSizeKb: String = "0 KB",
  val snackbarMessage: String? = null,
) {
  val donePagesCount: Int
    get() = batches.filter { it.status == BatchStatus.DONE }.sumOf { it.pages.size }

  val lawsCount: Int
    get() = batches.filter { it.status == BatchStatus.DONE }.sumOf { batch ->
      batch.pages.sumOf { page -> page.blocks.count { it is PageBlock.Law } }
    }

  val visualsCount: Int
    get() = batches.filter { it.status == BatchStatus.DONE }.sumOf { batch ->
      batch.pages.sumOf { page -> page.blocks.count { it is PageBlock.DrawingOrVideo } }
    }

  val doneBatchesCount: Int
    get() = batches.count { it.status == BatchStatus.DONE }

  val progressPercent: Int
    get() = if (totalPages > 0) ((donePagesCount.toFloat() / totalPages) * 100f).toInt().coerceIn(0, 100) else 0
}

class ConverterViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = BookRepository(AppDatabase.getInstance(application).bookDao())
  private val pdfEngine = PdfConverterEngine(application)

  private val _uiState = MutableStateFlow(ConverterUiState())
  val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

  private var demoPages: List<String>? = null
  private var workerJob: Job? = null

  init {
    viewModelScope.launch {
      val savedSession = repository.conversionSession.firstOrNull()
      val savedBatches = repository.getConversionBatchesSnapshot()
      if (savedSession != null && savedBatches.isNotEmpty()) {
        val hasLocalPdf = pdfEngine.cachedPdfFile().exists()
        val isDemo = savedSession.sourceLabel.contains("تجريبي")
        if (isDemo) {
          demoPages = pdfEngine.generateDemoPages(savedSession.totalPages.coerceAtLeast(1))
        }
        _uiState.update {
          it.copy(
            title = savedSession.title,
            language = savedSession.language,
            themeColor = savedSession.themeColor,
            batchSizeText = savedSession.batchSize.toString(),
            extractImages = savedSession.extractImages,
            sourceLabel = savedSession.sourceLabel,
            isDemoSource = isDemo,
            totalPages = savedSession.totalPages,
            batches = savedBatches,
            statusText = if (savedBatches.all { b -> b.status == BatchStatus.DONE }) {
              "تم استعادة تحويل مكتمل مسبقاً."
            } else if (hasLocalPdf || isDemo) {
              "تم استعادة الجلسة السابقة. اضغط بدء / استئناف."
            } else {
              "تم استعادة الدفعات المنجزة."
            },
          )
        }
        if (savedBatches.any { it.status == BatchStatus.DONE }) {
          mergeBatches(silent = true)
        }
      }
    }
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun updateTitle(value: String) {
    _uiState.update { it.copy(title = value) }
  }

  fun updateLanguage(lang: String) {
    _uiState.update { it.copy(language = lang) }
  }

  fun updateBatchSizeText(value: String) {
    val digits = value.filter { it.isDigit() }.take(2)
    _uiState.update { it.copy(batchSizeText = digits) }
  }

  fun updateThemeColor(hex: String) {
    _uiState.update { it.copy(themeColor = hex) }
  }

  fun updateExtractImages(enabled: Boolean) {
    _uiState.update { it.copy(extractImages = enabled) }
  }

  fun selectPdfUri(context: Context, uri: Uri) {
    if (_uiState.value.isRunning) {
      _uiState.update { it.copy(snackbarMessage = "أوقف التحويل الحالي مؤقتاً قبل اختيار ملف جديد.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(statusText = "جاري قراءة ملف PDF...") }
      try {
        val displayName = resolveFileName(context, uri)
        val info = pdfEngine.stagePdfFromUri(uri, displayName)
        demoPages = null
        val derivedTitle = displayName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
          .ifBlank { _uiState.value.title }
        _uiState.update {
          it.copy(
            title = derivedTitle,
            sourceLabel = "${info.fileName} (${info.totalPages} صفحة)",
            isDemoSource = false,
            statusText = "جاهز للتحويل. اضغط \"بدء / استئناف\".",
            finalBookDoc = null,
            finalJsonString = "",
            finalSizeKb = "0 KB",
          )
        }
        initBatches(info.totalPages)
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            sourceLabel = "تعذر قراءة ملف PDF",
            statusText = "ملف PDF غير صالح أو محمي.",
            snackbarMessage = "تعذر قراءة ملف PDF: ${e.message}",
          )
        }
      }
    }
  }

  fun loadDemo25Pages() {
    if (_uiState.value.isRunning) return
    viewModelScope.launch {
      pdfEngine.clearCachedPdf()
      val pages = pdfEngine.generateDemoPages(25)
      demoPages = pages
      _uiState.update {
        it.copy(
          sourceLabel = "كتاب تجريبي (25 صفحة)",
          isDemoSource = true,
          statusText = "تم تجهيز 25 صفحة تجريبية.",
          finalBookDoc = null,
          finalJsonString = "",
          finalSizeKb = "0 KB",
        )
      }
      initBatches(pages.size)
    }
  }

  private suspend fun initBatches(totalPages: Int) {
    val batchSize = (_uiState.value.batchSizeText.toIntOrNull() ?: 10).coerceIn(1, 50)
    val count = kotlin.math.ceil(totalPages.toDouble() / batchSize).toInt()
    val batches = (0 until count).map { i ->
      val start = i * batchSize + 1
      val end = minOf((i + 1) * batchSize, totalPages)
      ConversionBatch(
        index = i + 1,
        startPage = start,
        endPage = end,
        status = BatchStatus.PENDING,
        pages = emptyList(),
      )
    }
    val state = _uiState.value
    repository.saveConversionSetup(
      ConversionSessionEntity(
        title = state.title,
        language = state.language,
        themeColor = state.themeColor,
        batchSize = batchSize,
        totalPages = totalPages,
        extractImages = state.extractImages,
        sourceLabel = state.sourceLabel,
        updatedAt = System.currentTimeMillis(),
      ),
      batches,
    )
    _uiState.update {
      it.copy(
        batchSizeText = batchSize.toString(),
        totalPages = totalPages,
        batches = batches,
      )
    }
  }

  fun startOrResumeConversion() {
    val current = _uiState.value
    if (current.isRunning || current.batches.isEmpty()) return

    workerJob = viewModelScope.launch {
      _uiState.update { it.copy(isRunning = true, isPaused = false) }
      var lastChapter = "الفصل الأول"
      val workingBatches = _uiState.value.batches.toMutableList()

      for (i in workingBatches.indices) {
        if (_uiState.value.isPaused) {
          _uiState.update { it.copy(statusText = "تم الإيقاف المؤقت وحفظ التقدم.") }
          break
        }
        val batch = workingBatches[i]
        if (batch.status == BatchStatus.DONE) {
          batch.pages.lastOrNull()?.chapter?.let { lastChapter = it }
          continue
        }

        val processingBatch = batch.copy(status = BatchStatus.PROCESSING)
        workingBatches[i] = processingBatch
        _uiState.update {
          it.copy(
            batches = workingBatches.toList(),
            statusText = "جاري معالجة الدفعة ${batch.index} من ${workingBatches.size}...",
          )
        }

        try {
          val (pages, nextChapter) = pdfEngine.processBatchPages(
            startPage = batch.startPage,
            endPage = batch.endPage,
            extractImages = _uiState.value.extractImages,
            demoPages = demoPages,
            initialChapter = lastChapter,
          )
          lastChapter = nextChapter
          delay(120)

          val completedBatch = batch.copy(status = BatchStatus.DONE, pages = pages)
          workingBatches[i] = completedBatch
          repository.updateBatch(completedBatch)
          _uiState.update { it.copy(batches = workingBatches.toList()) }
        } catch (e: Exception) {
          val reverted = batch.copy(status = BatchStatus.PENDING)
          workingBatches[i] = reverted
          _uiState.update {
            it.copy(
              batches = workingBatches.toList(),
              isRunning = false,
              statusText = "تعذر إكمال الدفعة ${batch.index}.",
              snackbarMessage = "خطأ أثناء التحويل: ${e.message}",
            )
          }
          return@launch
        }
      }

      val allDone = workingBatches.all { it.status == BatchStatus.DONE }
      _uiState.update {
        it.copy(
          isRunning = false,
          statusText = if (allDone) "اكتمل التحويل والدمج النهائي بنجاح!" else "تم الإيقاف المؤقت وحفظ التقدم.",
        )
      }
      if (allDone) {
        mergeBatches(silent = false)
      }
    }
  }

  fun pauseConversion() {
    _uiState.update {
      it.copy(
        isPaused = true,
        statusText = "جاري الإيقاف المؤقت بعد انتهاء الدفعة الحالية...",
      )
    }
  }

  fun mergeBatches(silent: Boolean = false) {
    viewModelScope.launch {
      val state = _uiState.value
      val allPages = ArrayList<BookPage>()
      state.batches.forEach { b ->
        if (b.pages.isNotEmpty()) allPages.addAll(b.pages)
      }
      allPages.sortBy { it.pageNumber }

      if (allPages.isEmpty()) {
        if (!silent) {
          _uiState.update { it.copy(snackbarMessage = "لا توجد دفعات منجزة للدمج بعد.") }
        }
        return@launch
      }

      val (doc, jsonStr, kbStr) = withContext(Dispatchers.Default) {
        val lang = state.language
        val dir = if (lang == "ar") "rtl" else "ltr"
        val cleanTitle = state.title.trim().ifEmpty { "كتاب تفاعلي" }
        val batchSize = (state.batchSizeText.toIntOrNull() ?: 10).coerceIn(1, 50)
        var laws = 0
        var media = 0
        val toc = allPages.mapIndexed { idx, p ->
          p.blocks.forEach { block ->
            when (block) {
              is PageBlock.Law -> laws++
              is PageBlock.DrawingOrVideo -> media++
              is PageBlock.Paragraph -> Unit
            }
          }
          TocItem(
            pageIndex = idx,
            pageNumber = p.pageNumber,
            chapter = p.chapter,
            title = p.title,
          )
        }
        val bookDoc = BookDocument(
          meta = BookMeta(
            bookId = SampleBooks.computeBookId(cleanTitle, allPages.size),
            title = cleanTitle,
            language = lang,
            direction = dir,
            themeColor = state.themeColor,
            totalPages = allPages.size,
            batchSize = batchSize,
            lawsCount = laws,
            mediaCount = media,
            tocIndex = toc,
          ),
          pages = allPages,
        )
        val serialized = BookJsonCodec.serializeBookDocument(bookDoc, indentSpaces = 2)
        val kb = "%.1f KB".format(serialized.toByteArray(Charsets.UTF_8).size / 1024f)
        Triple(bookDoc, serialized, kb)
      }

      _uiState.update {
        it.copy(
          finalBookDoc = doc,
          finalJsonString = jsonStr,
          finalSizeKb = kbStr,
          snackbarMessage = if (!silent) "تم دمج الدفعات وتجهيز book_final.json!" else null,
        )
      }
    }
  }

  fun openFinalInReader(onReady: suspend (BookDocument) -> Unit) {
    viewModelScope.launch {
      if (_uiState.value.finalBookDoc == null) {
        mergeBatches(silent = true)
        delay(80)
      }
      val doc = _uiState.value.finalBookDoc
      if (doc != null) {
        onReady(doc)
      } else {
        _uiState.update { it.copy(snackbarMessage = "حوّل دفعة واحدة على الأقل أولاً.") }
      }
    }
  }

  fun copyJsonToClipboard(context: Context) {
    val json = _uiState.value.finalJsonString
    if (json.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("book_final.json", json))
    _uiState.update { it.copy(snackbarMessage = "تم نسخ كود JSON بنجاح!") }
  }

  fun saveJsonToUri(context: Context, uri: Uri) {
    val json = _uiState.value.finalJsonString
    if (json.isBlank()) return
    viewModelScope.launch {
      try {
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
            it.write(json)
          } ?: throw IllegalStateException("تعذر الحفظ.")
        }
        _uiState.update { it.copy(snackbarMessage = "تم حفظ ملف book_final.json بنجاح!") }
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "فشل حفظ الملف: ${e.message}") }
      }
    }
  }

  fun shareJsonFile(context: Context) {
    val json = _uiState.value.finalJsonString
    if (json.isBlank()) return
    viewModelScope.launch {
      try {
        val file = withContext(Dispatchers.IO) {
          val dir = File(context.cacheDir, "exports").apply { mkdirs() }
          File(dir, "book_final.json").apply { writeText(json) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "application/json"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "book_final.json")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملف book_final.json"))
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "تعذرت المشاركة: ${e.message}") }
      }
    }
  }

  fun clearProgress() {
    workerJob?.cancel()
    demoPages = null
    pdfEngine.clearCachedPdf()
    viewModelScope.launch {
      repository.clearConversionProgress()
      _uiState.update {
        ConverterUiState(
          statusText = "تم تصفير الذاكرة. اختر ملف PDF أو الكتاب التجريبي.",
          snackbarMessage = "تم مسح تقدم المحوّل.",
        )
      }
    }
  }

  private fun resolveFileName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (idx >= 0 && cursor.moveToFirst()) {
        val name = cursor.getString(idx)
        if (!name.isNullOrBlank()) return name
      }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "document.pdf"
  }
}
