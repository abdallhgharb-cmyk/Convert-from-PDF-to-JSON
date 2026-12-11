package com.example.model

import org.json.JSONArray
import org.json.JSONObject

object BookJsonCodec {

  fun parseBookDocument(rawJson: String): BookDocument {
    val root = JSONObject(rawJson)
    val rawPages = root.optJSONArray("pages")
      ?: throw IllegalArgumentException("ملف JSON لا يحتوي على مصفوفة pages.")
    if (rawPages.length() == 0) {
      throw IllegalArgumentException("ملف JSON لا يحتوي على أي صفحات.")
    }

    val metaObj = root.optJSONObject("book_meta") ?: JSONObject()
    val language = metaObj.optString("language", "ar").ifBlank { "ar" }
    val direction = metaObj.optString(
      "direction",
      if (language.startsWith("ar", ignoreCase = true)) "rtl" else "ltr",
    ).ifBlank { "rtl" }
    val title = metaObj.optString("title", "كتاب بدون عنوان").ifBlank { "كتاب بدون عنوان" }
    val themeColor = metaObj.optString("theme_color", "#d97706").ifBlank { "#d97706" }
    val batchSize = metaObj.optInt("batch_size", 10).coerceIn(1, 100)

    var lawsCount = 0
    var mediaCount = 0
    val pages = ArrayList<BookPage>(rawPages.length())
    val toc = ArrayList<TocItem>(rawPages.length())

    for (i in 0 until rawPages.length()) {
      val pageObj = rawPages.optJSONObject(i) ?: continue
      val page = parsePageObject(pageObj, i)
      pages.add(page)
      page.blocks.forEach { block ->
        when (block) {
          is PageBlock.Law -> lawsCount++
          is PageBlock.DrawingOrVideo -> mediaCount++
          is PageBlock.Paragraph -> Unit
        }
      }
      toc.add(
        TocItem(
          pageIndex = pages.lastIndex,
          pageNumber = page.pageNumber,
          chapter = page.chapter,
          title = page.title,
        )
      )
    }

    if (pages.isEmpty()) {
      throw IllegalArgumentException("تعذر قراءة صفحات صالحة من JSON.")
    }

    val meta = BookMeta(
      bookId = SampleBooks.computeBookId(title, pages.size),
      title = title,
      language = language,
      direction = direction,
      themeColor = themeColor,
      totalPages = pages.size,
      batchSize = batchSize,
      lawsCount = lawsCount,
      mediaCount = mediaCount,
      tocIndex = toc,
      updatedAt = System.currentTimeMillis(),
    )

    return BookDocument(meta = meta, pages = pages)
  }

  fun parsePageObject(pageObj: JSONObject, fallbackIndex: Int): BookPage {
    val pageNumber = pageObj.optInt("page_number", fallbackIndex + 1)
    val chapter = pageObj.optString("chapter", "فصل عام").ifBlank { "فصل عام" }
    val title = pageObj.optString("title", "صفحة $pageNumber").ifBlank { "صفحة $pageNumber" }

    val animObj = pageObj.optJSONObject("animation_config")
    val animConfig = AnimationConfig(
      textTypingSpeedMs = animObj?.optInt("text_typing_speed_ms", 20) ?: 20,
      drawSvgStepByStep = animObj?.optBoolean("draw_svg_step_by_step", true) ?: true,
    )

    val blocksArr = pageObj.optJSONArray("blocks") ?: JSONArray()
    val blocks = ArrayList<PageBlock>(blocksArr.length())
    for (j in 0 until blocksArr.length()) {
      val bObj = blocksArr.optJSONObject(j) ?: continue
      when (bObj.optString("type", "paragraph")) {
        "law" -> {
          blocks.add(
            PageBlock.Law(
              label = bObj.optString("label", "قانون / قاعدة").ifBlank { "قانون / قاعدة" },
              formula = bObj.optString("formula", ""),
              explanation = bObj.optString("explanation", ""),
              simulationId = bObj.optString("simulation_id", "default").ifBlank { "default" },
            )
          )
        }
        "drawing_or_video" -> {
          val imgDataUrl = bObj.optString("image_data_url", "").takeIf { it.isNotBlank() }
          val assetUrl = bObj.optString("asset_url", "").takeIf { it.isNotBlank() }
          blocks.add(
            PageBlock.DrawingOrVideo(
              mode = bObj.optString("mode", "animated_drawing"),
              caption = bObj.optString("caption", "رسم توضيحي").ifBlank { "رسم توضيحي" },
              assetRef = bObj.optString("asset_ref", "motion_curve"),
              imageDataUrl = imgDataUrl,
              assetUrl = assetUrl,
            )
          )
        }
        else -> {
          blocks.add(PageBlock.Paragraph(content = bObj.optString("content", "")))
        }
      }
    }

    return BookPage(
      pageNumber = pageNumber,
      chapter = chapter,
      title = title,
      animationConfig = animConfig,
      blocks = blocks,
    )
  }

  fun parsePagesArray(jsonArrayStr: String): List<BookPage> {
    val arr = JSONArray(jsonArrayStr)
    val result = ArrayList<BookPage>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      result.add(parsePageObject(obj, i))
    }
    return result
  }

  fun serializePagesArray(pages: List<BookPage>): String {
    val arr = JSONArray()
    pages.forEach { arr.put(pageToJson(it)) }
    return arr.toString()
  }

  fun pageToJson(page: BookPage): JSONObject {
    val obj = JSONObject()
    obj.put("page_number", page.pageNumber)
    obj.put("chapter", page.chapter)
    obj.put("title", page.title)

    val anim = JSONObject()
    anim.put("text_typing_speed_ms", page.animationConfig.textTypingSpeedMs)
    anim.put("draw_svg_step_by_step", page.animationConfig.drawSvgStepByStep)
    obj.put("animation_config", anim)

    val blocksArr = JSONArray()
    page.blocks.forEach { block ->
      val bObj = JSONObject()
      when (block) {
        is PageBlock.Paragraph -> {
          bObj.put("type", "paragraph")
          bObj.put("content", block.content)
        }
        is PageBlock.Law -> {
          bObj.put("type", "law")
          bObj.put("label", block.label)
          bObj.put("formula", block.formula)
          bObj.put("explanation", block.explanation)
          bObj.put("simulation_id", block.simulationId)
        }
        is PageBlock.DrawingOrVideo -> {
          bObj.put("type", "drawing_or_video")
          bObj.put("mode", block.mode)
          bObj.put("caption", block.caption)
          bObj.put("asset_ref", block.assetRef)
          if (!block.imageDataUrl.isNullOrBlank()) {
            bObj.put("image_data_url", block.imageDataUrl)
          }
          if (!block.assetUrl.isNullOrBlank()) {
            bObj.put("asset_url", block.assetUrl)
          }
        }
      }
      blocksArr.put(bObj)
    }
    obj.put("blocks", blocksArr)
    return obj
  }

  fun serializeBookDocument(doc: BookDocument, indentSpaces: Int = 2): String {
    val root = JSONObject()
    val meta = JSONObject()
    meta.put("title", doc.meta.title)
    meta.put("language", doc.meta.language)
    meta.put("direction", doc.meta.direction)
    meta.put("theme_color", doc.meta.themeColor)
    meta.put("total_pages", doc.pages.size)
    meta.put("batch_size", doc.meta.batchSize)
    root.put("book_meta", meta)

    val pagesArr = JSONArray()
    doc.pages.forEach { pagesArr.put(pageToJson(it)) }
    root.put("pages", pagesArr)

    return if (indentSpaces > 0) root.toString(indentSpaces) else root.toString()
  }

  fun serializeToc(toc: List<TocItem>): String {
    val arr = JSONArray()
    toc.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("pageIndex", item.pageIndex)
          put("page_number", item.pageNumber)
          put("chapter", item.chapter)
          put("title", item.title)
        }
      )
    }
    return arr.toString()
  }

  fun parseToc(json: String): List<TocItem> {
    if (json.isBlank()) return emptyList()
    val arr = JSONArray(json)
    val list = ArrayList<TocItem>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      list.add(
        TocItem(
          pageIndex = obj.optInt("pageIndex", i),
          pageNumber = obj.optInt("page_number", i + 1),
          chapter = obj.optString("chapter", "فصل عام"),
          title = obj.optString("title", "صفحة ${i + 1}"),
        )
      )
    }
    return list
  }

  fun buildStandaloneHtml(doc: BookDocument): String {
    val payload = JSONObject().apply {
      put("standalone_book_app", true)
      put(
        "book_meta",
        JSONObject().apply {
          put("title", doc.meta.title)
          put("language", doc.meta.language)
          put("direction", doc.meta.direction)
          put("theme_color", doc.meta.themeColor)
          put("total_pages", doc.pages.size)
          put("batch_size", doc.meta.batchSize)
        },
      )
      val pagesArr = JSONArray()
      doc.pages.forEach { pagesArr.put(pageToJson(it)) }
      put("pages", pagesArr)
    }.toString()

    val dir = if (doc.meta.direction == "ltr") "ltr" else "rtl"
    val safeTitle = doc.meta.title
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")

    return """
<!DOCTYPE html>
<html lang="${doc.meta.language}" dir="$dir">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$safeTitle — 3D Interactive Book</title>
  <style>
    body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:#070b14;color:#f1f5f9;min-height:100vh;display:flex;flex-direction:column}
    header{background:#0f172a;border-bottom:1px solid #334155;padding:12px 18px;display:flex;justify-content:space-between;align-items:center}
    main{max-width:860px;width:100%;margin:20px auto;padding:0 16px;flex:1}
    .controls{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:14px;background:#0f172a;padding:10px 14px;border-radius:14px;border:1px solid #1e293b}
    button{border:none;border-radius:10px;padding:8px 14px;font-weight:700;cursor:pointer;background:#f59e0b;color:#0f172a}
    button.sec{background:#1e293b;color:#f1f5f9}
    button:disabled{opacity:.4}
    .stage{perspective:2000px}
    .card{background:#fbf7ee;color:#0f172a;border-radius:18px;padding:24px;border-right:8px solid ${doc.meta.themeColor};box-shadow:0 24px 60px rgba(0,0,0,.6);transition:transform .45s ease,opacity .3s ease}
    .law{background:rgba(245,158,11,.12);border:1px solid rgba(217,119,6,.3);border-radius:14px;padding:14px;margin:14px 0}
    .formula{background:#fff;padding:10px;border-radius:10px;font-family:monospace;font-weight:700;text-align:center;margin:8px 0;direction:ltr}
    .media{background:#0f172a;color:#e2e8f0;border-radius:14px;padding:14px;margin:14px 0}
    .media img{max-width:100%;max-height:300px;display:block;margin:8px auto 0;border-radius:10px}
  </style>
</head>
<body>
  <header>
    <strong>$safeTitle</strong>
    <span id="badge">1 / ${doc.pages.size}</span>
  </header>
  <main>
    <div class="controls">
      <button id="prevBtn" class="sec">← السابقة</button>
      <span id="chapterLabel" style="font-size:13px;color:#fcd34d"></span>
      <button id="nextBtn">التالية →</button>
    </div>
    <div class="stage">
      <article id="card" class="card"></article>
    </div>
  </main>
  <script id="bookData" type="application/json">$payload</script>
  <script>
    const data = JSON.parse(document.getElementById('bookData').textContent);
    let idx = 0;
    const card = document.getElementById('card');
    const badge = document.getElementById('badge');
    const ch = document.getElementById('chapterLabel');
    const prevBtn = document.getElementById('prevBtn');
    const nextBtn = document.getElementById('nextBtn');
    function esc(s){return String(s||'').replace(/[&<>"']/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]));}
    function render(){
      const p = data.pages[idx];
      badge.textContent = (idx+1) + ' / ' + data.pages.length;
      ch.textContent = p.chapter || '';
      prevBtn.disabled = idx === 0;
      nextBtn.disabled = idx === data.pages.length - 1;
      let html = '<h2 style="margin-top:0">' + esc(p.title) + '</h2>';
      (p.blocks || []).forEach(b => {
        if (b.type === 'paragraph') html += '<p style="line-height:1.9;font-size:17px">' + esc(b.content) + '</p>';
        else if (b.type === 'law') html += '<div class="law"><strong>' + esc(b.label) + '</strong><div class="formula">' + esc(b.formula) + '</div><div style="font-size:14px">' + esc(b.explanation) + '</div></div>';
        else if (b.type === 'drawing_or_video') {
          html += '<div class="media"><div>' + esc(b.caption) + '</div>';
          if (b.image_data_url) html += '<img src="' + b.image_data_url + '" />';
          html += '</div>';
        }
      });
      card.innerHTML = html;
    }
    prevBtn.onclick = () => { if (idx > 0) { idx--; render(); } };
    nextBtn.onclick = () => { if (idx < data.pages.length - 1) { idx++; render(); } };
    render();
  </script>
</body>
</html>
""".trimIndent()
  }
}
