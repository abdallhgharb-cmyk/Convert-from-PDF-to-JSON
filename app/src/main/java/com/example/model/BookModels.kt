package com.example.model

data class BookDocument(
  val meta: BookMeta,
  val pages: List<BookPage>,
)

data class BookMeta(
  val bookId: String,
  val title: String,
  val language: String = "ar",
  val direction: String = "rtl",
  val themeColor: String = "#d97706",
  val totalPages: Int = 0,
  val batchSize: Int = 10,
  val lawsCount: Int = 0,
  val mediaCount: Int = 0,
  val tocIndex: List<TocItem> = emptyList(),
  val updatedAt: Long = System.currentTimeMillis(),
)

data class TocItem(
  val pageIndex: Int,
  val pageNumber: Int,
  val chapter: String,
  val title: String,
)

data class AnimationConfig(
  val textTypingSpeedMs: Int = 20,
  val drawSvgStepByStep: Boolean = true,
)

data class BookPage(
  val pageNumber: Int,
  val chapter: String,
  val title: String,
  val animationConfig: AnimationConfig = AnimationConfig(),
  val blocks: List<PageBlock> = emptyList(),
)

sealed class PageBlock {
  data class Paragraph(val content: String) : PageBlock()

  data class Law(
    val label: String,
    val formula: String,
    val explanation: String,
    val simulationId: String,
  ) : PageBlock()

  data class DrawingOrVideo(
    val mode: String,
    val caption: String,
    val assetRef: String,
    val imageDataUrl: String? = null,
    val assetUrl: String? = null,
  ) : PageBlock()
}

enum class BatchStatus {
  PENDING,
  PROCESSING,
  DONE,
}

data class ConversionBatch(
  val index: Int,
  val startPage: Int,
  val endPage: Int,
  val status: BatchStatus = BatchStatus.PENDING,
  val pages: List<BookPage> = emptyList(),
)

object SampleBooks {
  val interactivePhysicsSample: BookDocument by lazy {
    val pages = listOf(
      BookPage(
        pageNumber = 1,
        chapter = "الفصل الأول: حركة الأجسام",
        title = "السرعة والتسارع في حياتنا اليومية",
        animationConfig = AnimationConfig(textTypingSpeedMs = 18, drawSvgStepByStep = true),
        blocks = listOf(
          PageBlock.Paragraph(
            "عندما يبدأ جسم حركته من السكون ثم تزداد سرعته تدريجياً، فإننا نلاحظ تغيراً مستمراً في موقعه وسرعته مع مرور الزمن."
          ),
          PageBlock.Law(
            label = "قانون السرعة المتوسطة",
            formula = "v = Δx / Δt",
            explanation = "السرعة المتوسطة تساوي التغير في الإزاحة مقسوماً على التغير في الزمن.",
            simulationId = "sim_velocity",
          ),
          PageBlock.DrawingOrVideo(
            mode = "animated_drawing",
            caption = "رسم متحرك لمنحنى المسافة مع الزمن",
            assetRef = "motion_curve",
          ),
        ),
      ),
      BookPage(
        pageNumber = 2,
        chapter = "الفصل الأول: حركة الأجسام",
        title = "القصور الذاتي وقانون نيوتن الأول",
        animationConfig = AnimationConfig(textTypingSpeedMs = 18, drawSvgStepByStep = true),
        blocks = listOf(
          PageBlock.Paragraph(
            "يميل الجسم الساكن إلى البقاء ساكناً، والجسم المتحرك إلى الاستمرار في حركته بسرعة ثابتة وفي خط مستقيم ما لم تؤثر فيه قوة خارجية محصلة."
          ),
          PageBlock.Law(
            label = "قانون نيوتن الأول",
            formula = "∑F = 0  ⇒  v = ثابت",
            explanation = "إذا كانت محصلة القوى المؤثرة تساوي صفراً، تبقى السرعة المتجهة ثابتة.",
            simulationId = "sim_inertia",
          ),
          PageBlock.DrawingOrVideo(
            mode = "animated_drawing",
            caption = "رسم متجهي لتوازن القوى",
            assetRef = "forces_vector",
          ),
        ),
      ),
      BookPage(
        pageNumber = 3,
        chapter = "الفصل الثاني: سلوك الضوء",
        title = "انعكاس الضوء وانكساره",
        animationConfig = AnimationConfig(textTypingSpeedMs = 18, drawSvgStepByStep = true),
        blocks = listOf(
          PageBlock.Paragraph(
            "عندما يصطدم شعاع ضوئي بسطح عاكس أو ينتقل بين وسطين شفافين مختلفين، تتغير زاوية مساره وفق قواعد هندسية دقيقة."
          ),
          PageBlock.Law(
            label = "قانون الانعكاس",
            formula = "θ_i = θ_r",
            explanation = "زاوية السقوط تساوي زاوية الانعكاس مقاستين بالنسبة للعمود المقام.",
            simulationId = "sim_reflection",
          ),
          PageBlock.DrawingOrVideo(
            mode = "animated_drawing",
            caption = "رسم مسار الشعاع الضوئي الساقط والمنعكس",
            assetRef = "light_ray",
          ),
        ),
      ),
    )

    BookDocument(
      meta = BookMeta(
        bookId = computeBookId("أسرار الحركة والضوء في الكون", pages.size),
        title = "أسرار الحركة والضوء في الكون",
        language = "ar",
        direction = "rtl",
        themeColor = "#d97706",
        totalPages = pages.size,
        batchSize = 10,
        lawsCount = 3,
        mediaCount = 3,
        tocIndex = pages.mapIndexed { idx, p ->
          TocItem(
            pageIndex = idx,
            pageNumber = p.pageNumber,
            chapter = p.chapter,
            title = p.title,
          )
        },
      ),
      pages = pages,
    )
  }

  fun computeBookId(title: String, pageCount: Int): String {
    val cleanTitle = title.trim().ifEmpty { "book" }.take(24).replace(Regex("\\s+"), "_")
    return "book_${cleanTitle}_${pageCount}p"
  }
}
