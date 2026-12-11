package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import com.example.model.AnimationConfig
import com.example.model.BookPage
import com.example.model.PageBlock
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PdfSourceInfo(
  val fileName: String,
  val totalPages: Int,
  val cachedFilePath: String,
)

class PdfConverterEngine(private val context: Context) {

  @Volatile private var pdfBoxInitialized = false

  private fun ensurePdfBox() {
    if (!pdfBoxInitialized) {
      synchronized(this) {
        if (!pdfBoxInitialized) {
          PDFBoxResourceLoader.init(context.applicationContext)
          pdfBoxInitialized = true
        }
      }
    }
  }

  fun cachedPdfFile(): File = File(context.cacheDir, "converter_active.pdf")

  fun clearCachedPdf() {
    runCatching {
      val f = cachedPdfFile()
      if (f.exists()) f.delete()
    }
  }

  suspend fun stagePdfFromUri(uri: Uri, displayName: String): PdfSourceInfo =
    withContext(Dispatchers.IO) {
      ensurePdfBox()
      val target = cachedPdfFile()
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(target).use { output ->
          input.copyTo(output)
        }
      } ?: throw IllegalStateException("تعذر فتح ملف PDF المحدد.")

      val pageCount = PDDocument.load(target).use { doc ->
        doc.numberOfPages
      }
      require(pageCount > 0) { "ملف PDF فارغ ولا يحتوي على صفحات." }

      PdfSourceInfo(
        fileName = displayName,
        totalPages = pageCount,
        cachedFilePath = target.absolutePath,
      )
    }

  suspend fun processBatchPages(
    startPage: Int,
    endPage: Int,
    extractImages: Boolean,
    demoPages: List<String>?,
    initialChapter: String,
  ): Pair<List<BookPage>, String> = withContext(Dispatchers.IO) {
    val resultPages = ArrayList<BookPage>(endPage - startPage + 1)
    var lastChapter = initialChapter

    if (demoPages != null) {
      for (p in startPage..endPage) {
        val rawText = demoPages.getOrNull(p - 1).orEmpty()
        val (analyzed, nextChapter) = analyzePage(p, rawText, lastChapter)
        lastChapter = nextChapter
        resultPages.add(analyzed)
      }
      return@withContext resultPages to lastChapter
    }

    ensurePdfBox()
    val pdfFile = cachedPdfFile()
    require(pdfFile.exists()) { "ملف PDF غير متوفر في الذاكرة المؤقتة." }

    val pfd: ParcelFileDescriptor? =
      if (extractImages) ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
      else null
    val renderer: PdfRenderer? = pfd?.let { PdfRenderer(it) }

    try {
      PDDocument.load(pdfFile).use { doc ->
        val stripper = PDFTextStripper()
        for (p in startPage..endPage) {
          stripper.startPage = p
          stripper.endPage = p
          val rawText = runCatching { stripper.getText(doc) }.getOrDefault("")
          val (analyzed, nextChapter) = analyzePage(p, rawText, lastChapter)
          lastChapter = nextChapter

          val blocks = analyzed.blocks.toMutableList()
          if (renderer != null && p - 1 in 0 until renderer.pageCount) {
            capturePageSnapshot(renderer, p)?.let { snapshotBlock ->
              blocks.add(snapshotBlock)
            }
          }
          resultPages.add(analyzed.copy(blocks = blocks))
        }
      }
    } finally {
      runCatching { renderer?.close() }
      runCatching { pfd?.close() }
    }

    resultPages to lastChapter
  }

  private fun capturePageSnapshot(renderer: PdfRenderer, pageNumber: Int): PageBlock.DrawingOrVideo? {
    return runCatching {
      renderer.openPage(pageNumber - 1).use { page ->
        val maxWidth = 760
        val scale = (maxWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.4f, 1.1f)
        val width = (page.width * scale).toInt().coerceAtLeast(1)
        val height = (page.height * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 65, baos)
        bitmap.recycle()
        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        PageBlock.DrawingOrVideo(
          mode = "animated_drawing",
          caption = "معاينة بصرية للصفحة $pageNumber",
          assetRef = "assets/p$pageNumber.jpg",
          imageDataUrl = "data:image/jpeg;base64,$encoded",
        )
      }
    }.getOrNull()
  }

  fun analyzePage(
    pageNumber: Int,
    rawText: String,
    currentChapter: String,
  ): Pair<BookPage, String> {
    val lines = rawText
      .split(Regex("\\r?\\n"))
      .map { it.trim() }
      .filter { it.isNotEmpty() }

    val chapterRegex = Regex("^(الفصل|الباب|الوحدة|Chapter)\\s+.*", RegexOption.IGNORE_CASE)
    val chapter = lines.firstOrNull { chapterRegex.matches(it) } ?: currentChapter.ifBlank { "الفصل الأول" }

    val title = lines.firstOrNull()?.take(90) ?: "صفحة $pageNumber"
    val bodyLines = if (lines.size > 1) lines.drop(1) else lines

    val lawRegex = Regex("(قانون|قاعدة|معادلة|صيغة|مبدأ|Law|Formula|Equation|=)", RegexOption.IGNORE_CASE)
    val blocks = ArrayList<PageBlock>()
    var simIdx = 1

    if (bodyLines.isEmpty()) {
      blocks.add(PageBlock.Paragraph("صفحة تحتوي على محتوى بصري."))
    } else {
      bodyLines.forEach { line ->
        if (lawRegex.containsMatchIn(line) && line.length < 220) {
          blocks.add(
            PageBlock.Law(
              label = "قانون / قاعدة تفاعلية",
              formula = line,
              explanation = "اضغط لتشغيل المحاكاة التفاعلية الخاصة بهذا القانون.",
              simulationId = "sim_p${pageNumber}_${simIdx++}",
            )
          )
        } else {
          blocks.add(PageBlock.Paragraph(line))
        }
      }
    }

    return BookPage(
      pageNumber = pageNumber,
      chapter = chapter,
      title = title,
      animationConfig = AnimationConfig(textTypingSpeedMs = 20, drawSvgStepByStep = true),
      blocks = blocks,
    ) to chapter
  }

  fun generateDemoPages(count: Int = 25): List<String> {
    return (1..count).map { i ->
      val ch = when {
        i <= 10 -> "الفصل الأول: أساسيات الحركة"
        i <= 20 -> "الفصل الثاني: الطاقة"
        else -> "الفصل الثالث: الضوء"
      }
      buildString {
        appendLine(ch)
        appendLine("الدرس $i: تطبيقات الفيزياء التفاعلية")
        appendLine("شرح مبسط للمفاهيم العلمية وحركة الأجسام في الفضاء ثلاثي الأبعاد.")
        if (i % 2 == 1) {
          appendLine("قانون الحركة ($i): F = m × a")
        }
      }
    }
  }
}
