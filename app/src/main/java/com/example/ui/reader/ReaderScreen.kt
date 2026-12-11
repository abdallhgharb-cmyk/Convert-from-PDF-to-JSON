package com.example.ui.reader

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BookMeta
import com.example.ui.components.Book3DStage
import com.example.ui.theme.DeepAmber
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.SoftIndigo
import com.example.ui.theme.WarmAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
  viewModel: ReaderViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val savedBooks by viewModel.savedBooks.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var showPasteSheet by rememberSaveable { mutableStateOf(false) }
  var showLibrarySheet by rememberSaveable { mutableStateOf(false) }
  var showTocSheet by rememberSaveable { mutableStateOf(false) }
  var showExportSheet by rememberSaveable { mutableStateOf(false) }
  var pasteJsonText by rememberSaveable { mutableStateOf("") }

  val jsonPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.importJsonFromUri(context, uri)
    }
  }

  val htmlExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/html"),
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.exportStandaloneHtmlToUri(context, uri)
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    AnimatedVisibility(visible = state.isIngesting) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(SlateSurface)
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = state.ingestLabel,
            style = MaterialTheme.typography.labelMedium,
            color = SoftAmber,
          )
          Text(
            text = "${state.ingestPercent}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        LinearProgressIndicator(
          progress = { state.ingestPercent / 100f },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
          color = WarmAmber,
          trackColor = SlateSurfaceElevated,
        )
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 840.dp

      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ReaderAuthorBar(
              onLoadSample = viewModel::loadSampleBook,
              onImportJson = { jsonPickerLauncher.launch(arrayOf("application/json", "text/plain")) },
              onOpenPaste = { showPasteSheet = true },
              onOpenLibrary = { showLibrarySheet = true },
              onOpenToc = { showTocSheet = true },
              onExportClick = { showExportSheet = true },
              compactMode = false,
            )
            ReaderNavigationBar(
              state = state,
              onPrev = viewModel::prevPage,
              onNext = viewModel::nextPage,
              onJumpTo = viewModel::goToPage,
              onReplay = viewModel::replayAnimation,
              onToggleInstant = viewModel::toggleInstantMode,
            )
            state.activeMeta?.let { meta ->
              Book3DStage(
                meta = meta,
                page = state.currentPage,
                cacheSourceLabel = state.cacheSourceLabel,
                instantTextMode = state.instantTextMode,
                replaySignal = state.replaySignal,
                turnDirectionSignal = state.turnDirectionSignal,
                onSwipeNext = viewModel::nextPage,
                onSwipePrev = viewModel::prevPage,
              )
            }
          }

          ReaderSidePane(
            meta = state.activeMeta,
            currentPageIndex = state.currentPageIndex,
            tocVisibleLimit = state.tocVisibleLimit,
            savedBooks = savedBooks,
            onJumpToPage = viewModel::goToPage,
            onLoadMoreToc = viewModel::loadMoreToc,
            onOpenBook = viewModel::openSavedBook,
            onDeleteBook = viewModel::deleteSavedBook,
            modifier = Modifier.width(340.dp),
          )
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ReaderAuthorBar(
            onLoadSample = viewModel::loadSampleBook,
            onImportJson = { jsonPickerLauncher.launch(arrayOf("application/json", "text/plain")) },
            onOpenPaste = { showPasteSheet = true },
            onOpenLibrary = { showLibrarySheet = true },
            onOpenToc = { showTocSheet = true },
            onExportClick = { showExportSheet = true },
            compactMode = true,
          )

          state.activeMeta?.let { meta ->
            ReaderBookSummaryStrip(meta = meta)
          }

          ReaderNavigationBar(
            state = state,
            onPrev = viewModel::prevPage,
            onNext = viewModel::nextPage,
            onJumpTo = viewModel::goToPage,
            onReplay = viewModel::replayAnimation,
            onToggleInstant = viewModel::toggleInstantMode,
          )

          state.activeMeta?.let { meta ->
            Book3DStage(
              meta = meta,
              page = state.currentPage,
              cacheSourceLabel = state.cacheSourceLabel,
              instantTextMode = state.instantTextMode,
              replaySignal = state.replaySignal,
              turnDirectionSignal = state.turnDirectionSignal,
              onSwipeNext = viewModel::nextPage,
              onSwipePrev = viewModel::prevPage,
            )
          }

          Spacer(Modifier.height(12.dp))
        }
      }
    }
  }

  if (showPasteSheet) {
    ModalBottomSheet(
      onDismissRequest = { showPasteSheet = false },
      containerColor = SlateSurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "لصق كود JSON لتشغيله في 3D",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = pasteJsonText,
          onValueChange = { pasteJsonText = it },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp, max = 240.dp)
            .testTag("paste_json_input"),
          placeholder = {
            Text(
              text = "{\"book_meta\": {\"title\": \"عنوان الكتاب\"}, \"pages\": [...]}",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
            )
          },
          textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = EmeraldAccent,
          ),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = WarmAmber,
            unfocusedBorderColor = SlateOutline,
            focusedContainerColor = MidnightBg,
            unfocusedContainerColor = MidnightBg,
          ),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = { pasteJsonText = "" },
            modifier = Modifier.testTag("clear_pasted_json_button"),
          ) {
            Text("مسح", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              viewModel.importJsonString(pasteJsonText)
              showPasteSheet = false
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldAccent,
              contentColor = MidnightBg,
            ),
            modifier = Modifier.testTag("apply_pasted_json_button"),
          ) {
            Text("تشغيل في 3D", fontWeight = FontWeight.Bold)
          }
        }
        Spacer(Modifier.height(14.dp))
      }
    }
  }

  if (showLibrarySheet) {
    ModalBottomSheet(
      onDismissRequest = { showLibrarySheet = false },
      containerColor = SlateSurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "الكتب المحفوظة (Room DB)",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "${savedBooks.size} كتب",
            style = MaterialTheme.typography.labelMedium,
            color = SoftAmber,
          )
        }
        SavedBooksList(
          savedBooks = savedBooks,
          activeBookId = state.activeMeta?.bookId,
          onOpenBook = {
            viewModel.openSavedBook(it)
            showLibrarySheet = false
          },
          onDeleteBook = viewModel::deleteSavedBook,
          modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
        )
        Spacer(Modifier.height(14.dp))
      }
    }
  }

  if (showTocSheet) {
    ModalBottomSheet(
      onDismissRequest = { showTocSheet = false },
      containerColor = SlateSurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val total = state.activeMeta?.totalPages ?: 0
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "فهرس الصفحات",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "${minOf(state.tocVisibleLimit, total)} / $total",
            style = MaterialTheme.typography.labelMedium,
            color = SoftAmber,
          )
        }
        TocList(
          meta = state.activeMeta,
          currentPageIndex = state.currentPageIndex,
          visibleLimit = state.tocVisibleLimit,
          onJumpToPage = {
            viewModel.goToPage(it)
            showTocSheet = false
          },
          onLoadMore = viewModel::loadMoreToc,
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        )
        Spacer(Modifier.height(14.dp))
      }
    }
  }

  if (showExportSheet) {
    ModalBottomSheet(
      onDismissRequest = { showExportSheet = false },
      containerColor = SlateSurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "تصدير الكتاب التفاعلي المستقل",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "احفظ الكتاب كملف HTML مستقل يعمل في أي متصفح أو شاركه مباشرة.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              val baseName = (state.activeMeta?.title ?: "book")
                .replace(Regex("[^\\u0600-\\u06FFa-zA-Z0-9_-]+"), "_")
              htmlExportLauncher.launch("${baseName}_3D_Book.html")
              showExportSheet = false
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldAccent,
              contentColor = MidnightBg,
            ),
            modifier = Modifier.weight(1f).testTag("export_html_save_button"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("حفظ كملف HTML", fontWeight = FontWeight.Bold)
          }
          FilledTonalButton(
            onClick = {
              viewModel.shareStandaloneHtml(context)
              showExportSheet = false
            },
            modifier = Modifier.weight(1f).testTag("export_html_share_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("مشاركة", fontWeight = FontWeight.Bold)
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun ReaderAuthorBar(
  onLoadSample: () -> Unit,
  onImportJson: () -> Unit,
  onOpenPaste: () -> Unit,
  onOpenLibrary: () -> Unit,
  onOpenToc: () -> Unit,
  onExportClick: () -> Unit,
  compactMode: Boolean,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(SlateSurface)
      .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilledTonalButton(
      onClick = onLoadSample,
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = WarmAmber.copy(alpha = 0.16f),
        contentColor = SoftAmber,
      ),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.testTag("load_sample_book_button"),
    ) {
      Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("كتاب تجريبي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }

    FilledTonalButton(
      onClick = onImportJson,
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = ElectricIndigo.copy(alpha = 0.2f),
        contentColor = SoftIndigo,
      ),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.testTag("import_json_file_button"),
    ) {
      Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("رفع JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }

    OutlinedButton(
      onClick = onOpenPaste,
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.testTag("open_paste_json_button"),
    ) {
      Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("لصق JSON", fontSize = 12.sp)
    }

    if (compactMode) {
      OutlinedButton(
        onClick = onOpenLibrary,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.testTag("open_library_sheet_button"),
      ) {
        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("المكتبة", fontSize = 12.sp)
      }

      OutlinedButton(
        onClick = onOpenToc,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.testTag("open_toc_sheet_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("الفهرس", fontSize = 12.sp)
      }
    }

    Button(
      onClick = onExportClick,
      colors = ButtonDefaults.buttonColors(
        containerColor = EmeraldAccent,
        contentColor = MidnightBg,
      ),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.testTag("export_standalone_html_button"),
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("تصدير HTML", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun ReaderBookSummaryStrip(meta: BookMeta) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(SlateSurface)
      .border(1.dp, SlateOutline, RoundedCornerShape(14.dp))
      .padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = meta.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${meta.totalPages} صفحة • ${meta.lawsCount} قانون • ${meta.mediaCount} رسم",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = meta.direction.uppercase(),
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = SoftAmber,
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(WarmAmber.copy(alpha = 0.16f))
        .padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun ReaderNavigationBar(
  state: ReaderUiState,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onJumpTo: (Int) -> Unit,
  onReplay: () -> Unit,
  onToggleInstant: () -> Unit,
) {
  val total = state.activeMeta?.totalPages ?: 0
  var jumpExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(SlateSurface)
      .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
      .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPrev,
        enabled = state.currentPageIndex > 0,
        modifier = Modifier.testTag("prev_page_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "السابقة", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("السابقة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }

      Box {
        OutlinedButton(
          onClick = { if (total > 0) jumpExpanded = true },
          modifier = Modifier.testTag("page_jump_button"),
        ) {
          Text(
            text = if (total > 0) "${state.currentPageIndex + 1} / $total" else "0 / 0",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = SoftAmber,
          )
        }
        DropdownMenu(
          expanded = jumpExpanded,
          onDismissRequest = { jumpExpanded = false },
          modifier = Modifier.heightIn(max = 280.dp),
        ) {
          state.activeMeta?.tocIndex?.forEach { item ->
            DropdownMenuItem(
              text = { Text("ص ${item.pageNumber} — ${item.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
              onClick = {
                jumpExpanded = false
                onJumpTo(item.pageIndex)
              },
            )
          }
        }
      }

      Button(
        onClick = onNext,
        enabled = total > 0 && state.currentPageIndex < total - 1,
        colors = ButtonDefaults.buttonColors(
          containerColor = WarmAmber,
          contentColor = MidnightBg,
        ),
        modifier = Modifier.testTag("next_page_button"),
      ) {
        Text("التالية", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "التالية", modifier = Modifier.size(16.dp))
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalButton(
        onClick = onReplay,
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = SkyAccent.copy(alpha = 0.16f),
          contentColor = SkyAccent,
        ),
        modifier = Modifier.weight(1f).testTag("replay_anim_button"),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("إعادة الحركة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }

      OutlinedButton(
        onClick = onToggleInstant,
        modifier = Modifier.weight(1f).testTag("toggle_instant_button"),
      ) {
        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (state.instantTextMode) "تفعيل الكتابة" else "إظهار فوري",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun ReaderSidePane(
  meta: BookMeta?,
  currentPageIndex: Int,
  tocVisibleLimit: Int,
  savedBooks: List<BookMeta>,
  onJumpToPage: (Int) -> Unit,
  onLoadMoreToc: () -> Unit,
  onOpenBook: (String) -> Unit,
  onDeleteBook: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (meta != null) {
      Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(18.dp),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReaderBookSummaryStrip(meta)
        }
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
      shape = RoundedCornerShape(18.dp),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("الكتب المحفوظة (${savedBooks.size})", style = MaterialTheme.typography.titleMedium)
        SavedBooksList(
          savedBooks = savedBooks,
          activeBookId = meta?.bookId,
          onOpenBook = onOpenBook,
          onDeleteBook = onDeleteBook,
          modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp),
        )
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
      shape = RoundedCornerShape(18.dp),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("فهرس الصفحات", style = MaterialTheme.typography.titleMedium)
        TocList(
          meta = meta,
          currentPageIndex = currentPageIndex,
          visibleLimit = tocVisibleLimit,
          onJumpToPage = onJumpToPage,
          onLoadMore = onLoadMoreToc,
          modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
        )
      }
    }
  }
}

@Composable
private fun SavedBooksList(
  savedBooks: List<BookMeta>,
  activeBookId: String?,
  onOpenBook: (String) -> Unit,
  onDeleteBook: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (savedBooks.isEmpty()) {
    Text(
      text = "لا توجد كتب محفوظة بعد.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(vertical = 8.dp),
    )
    return
  }

  LazyColumn(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(savedBooks, key = { it.bookId }) { book ->
      val isActive = book.bookId == activeBookId
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (isActive) WarmAmber.copy(alpha = 0.14f) else MidnightBg)
          .border(
            1.dp,
            if (isActive) DeepAmber.copy(alpha = 0.5f) else SlateOutline,
            RoundedCornerShape(12.dp),
          )
          .clickable { onOpenBook(book.bookId) }
          .padding(horizontal = 12.dp, vertical = 8.dp)
          .testTag("saved_book_card_${book.bookId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = book.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isActive) SoftAmber else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${book.totalPages} صفحة",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = { onDeleteBook(book.bookId) },
          modifier = Modifier.testTag("delete_book_${book.bookId}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "حذف الكتاب",
            tint = RoseError,
          )
        }
      }
    }
  }
}

@Composable
private fun TocList(
  meta: BookMeta?,
  currentPageIndex: Int,
  visibleLimit: Int,
  onJumpToPage: (Int) -> Unit,
  onLoadMore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val toc = meta?.tocIndex.orEmpty()
  if (toc.isEmpty()) {
    Text(
      text = "لا يوجد فهرس متاح.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    return
  }

  val displayed = toc.take(visibleLimit)
  LazyColumn(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items(displayed, key = { it.pageIndex }) { item ->
      val isCurrent = item.pageIndex == currentPageIndex
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (isCurrent) WarmAmber.copy(alpha = 0.18f) else MidnightBg)
          .border(
            1.dp,
            if (isCurrent) DeepAmber.copy(alpha = 0.5f) else SlateOutline,
            RoundedCornerShape(12.dp),
          )
          .clickable { onJumpToPage(item.pageIndex) }
          .padding(horizontal = 12.dp, vertical = 10.dp)
          .testTag("toc_item_${item.pageIndex}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${item.pageNumber}. ${item.title}",
          style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
          ),
          color = if (isCurrent) SoftAmber else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = item.chapter,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.width(100.dp),
        )
      }
    }

    if (displayed.size < toc.size) {
      item {
        FilledTonalButton(
          onClick = onLoadMore,
          modifier = Modifier.fillMaxWidth().testTag("load_more_toc_button"),
        ) {
          Text("عرض المزيد من الصفحات", color = SoftAmber)
        }
      }
    }
  }
}
