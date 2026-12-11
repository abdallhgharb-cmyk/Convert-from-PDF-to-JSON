package com.example.ui.converter

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BatchStatus
import com.example.model.BookDocument
import com.example.ui.components.parseBookThemeColor
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.SoftIndigo
import com.example.ui.theme.WarmAmber

private val THEME_SWATCHES = listOf(
  "#d97706",
  "#6366f1",
  "#10b981",
  "#e11d48",
  "#0ea5e9",
)

@Composable
fun ConverterScreen(
  viewModel: ConverterViewModel,
  onOpenBookInReader: (BookDocument) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.selectPdfUri(context, uri)
    }
  }

  val saveJsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      viewModel.saveJsonToUri(context, uri)
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 14.dp, vertical = 14.dp),
  ) {
    val isWide = maxWidth >= 860.dp

    if (isWide) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(
          modifier = Modifier.weight(5f),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          PdfSettingsCard(
            state = state,
            onTitleChange = viewModel::updateTitle,
            onLangChange = viewModel::updateLanguage,
            onBatchSizeChange = viewModel::updateBatchSizeText,
            onColorChange = viewModel::updateThemeColor,
            onExtractImagesChange = viewModel::updateExtractImages,
            onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
            onLoadDemo = viewModel::loadDemo25Pages,
            onClear = viewModel::clearProgress,
          )
          BatchQueueCard(
            state = state,
            onStart = viewModel::startOrResumeConversion,
            onPause = viewModel::pauseConversion,
            onMerge = { viewModel.mergeBatches(silent = false) },
          )
        }
        Column(
          modifier = Modifier.weight(7f),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          StatsGrid(state = state)
          JsonOutputCard(
            state = state,
            onOpenInReader = { viewModel.openFinalInReader(onOpenBookInReader) },
            onCopy = { viewModel.copyJsonToClipboard(context) },
            onShare = { viewModel.shareJsonFile(context) },
            onSave = { saveJsonLauncher.launch("book_final.json") },
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        PdfSettingsCard(
          state = state,
          onTitleChange = viewModel::updateTitle,
          onLangChange = viewModel::updateLanguage,
          onBatchSizeChange = viewModel::updateBatchSizeText,
          onColorChange = viewModel::updateThemeColor,
          onExtractImagesChange = viewModel::updateExtractImages,
          onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
          onLoadDemo = viewModel::loadDemo25Pages,
          onClear = viewModel::clearProgress,
        )
        BatchQueueCard(
          state = state,
          onStart = viewModel::startOrResumeConversion,
          onPause = viewModel::pauseConversion,
          onMerge = { viewModel.mergeBatches(silent = false) },
        )
        StatsGrid(state = state)
        JsonOutputCard(
          state = state,
          onOpenInReader = { viewModel.openFinalInReader(onOpenBookInReader) },
          onCopy = { viewModel.copyJsonToClipboard(context) },
          onShare = { viewModel.shareJsonFile(context) },
          onSave = { saveJsonLauncher.launch("book_final.json") },
        )
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun PdfSettingsCard(
  state: ConverterUiState,
  onTitleChange: (String) -> Unit,
  onLangChange: (String) -> Unit,
  onBatchSizeChange: (String) -> Unit,
  onColorChange: (String) -> Unit,
  onExtractImagesChange: (Boolean) -> Unit,
  onPickPdf: () -> Unit,
  onLoadDemo: () -> Unit,
  onClear: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = SlateSurface),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "1. رفع PDF وإعدادات الكتاب",
          style = MaterialTheme.typography.titleMedium,
          color = SoftIndigo,
        )
        TextButton(
          onClick = onClear,
          modifier = Modifier.testTag("clear_converter_button"),
        ) {
          Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = RoseError, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("تصفير الذاكرة", color = RoseError, fontSize = 12.sp)
        }
      }

      OutlinedTextField(
        value = state.title,
        onValueChange = onTitleChange,
        label = { Text("عنوان الكتاب") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ElectricIndigo,
          unfocusedBorderColor = SlateOutline,
          focusedContainerColor = MidnightBg,
          unfocusedContainerColor = MidnightBg,
        ),
        modifier = Modifier.fillMaxWidth().testTag("converter_title_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1.3f)) {
          Text(
            text = "اللغة والاتجاه",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
              selected = state.language == "ar",
              onClick = { onLangChange("ar") },
              label = { Text("العربية RTL", fontSize = 11.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricIndigo.copy(alpha = 0.25f),
                selectedLabelColor = SoftIndigo,
              ),
              modifier = Modifier.testTag("lang_ar_chip"),
            )
            FilterChip(
              selected = state.language == "en",
              onClick = { onLangChange("en") },
              label = { Text("English LTR", fontSize = 11.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricIndigo.copy(alpha = 0.25f),
                selectedLabelColor = SoftIndigo,
              ),
              modifier = Modifier.testTag("lang_en_chip"),
            )
          }
        }

        OutlinedTextField(
          value = state.batchSizeText,
          onValueChange = onBatchSizeChange,
          label = { Text("حجم الدفعة") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricIndigo,
            unfocusedBorderColor = SlateOutline,
            focusedContainerColor = MidnightBg,
            unfocusedContainerColor = MidnightBg,
          ),
          modifier = Modifier.weight(0.7f).testTag("converter_batch_size_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "لون هوية الكتاب",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            THEME_SWATCHES.forEach { hex ->
              val selected = state.themeColor.equals(hex, ignoreCase = true)
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(parseBookThemeColor(hex))
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) Color.White else SlateOutline,
                    shape = CircleShape,
                  )
                  .clickable { onColorChange(hex) }
                  .testTag("theme_swatch_$hex"),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "محدد",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "معاينة الصفحات",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(8.dp))
          Switch(
            checked = state.extractImages,
            onCheckedChange = onExtractImagesChange,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = ElectricIndigo,
            ),
            modifier = Modifier.testTag("extract_images_switch"),
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(MidnightBg)
          .border(1.5.dp, ElectricIndigo.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
          .clickable(onClick = onPickPdf)
          .padding(16.dp)
          .testTag("pick_pdf_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.PictureAsPdf,
          contentDescription = "اختيار ملف PDF",
          tint = SoftIndigo,
          modifier = Modifier.size(30.dp),
        )
        Text(
          text = state.sourceLabel,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = SoftIndigo,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "يعمل عبر منتقي الملفات الآمن بدون أذونات تخزين",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedButton(
        onClick = onLoadDemo,
        modifier = Modifier.fillMaxWidth().testTag("load_demo_25_button"),
      ) {
        Text("تحميل كتاب تجريبي (25 صفحة)", color = SoftIndigo, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun BatchQueueCard(
  state: ConverterUiState,
  onStart: () -> Unit,
  onPause: () -> Unit,
  onMerge: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = SlateSurface),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "2. محرك الدفعات والاستئناف",
        style = MaterialTheme.typography.titleMedium,
        color = EmeraldAccent,
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = state.statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "${state.progressPercent}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = SoftIndigo,
          )
        }
        LinearProgressIndicator(
          progress = { state.progressPercent / 100f },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
          color = EmeraldAccent,
          trackColor = MidnightBg,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val allDone = state.batches.isNotEmpty() && state.batches.all { it.status == BatchStatus.DONE }
        Button(
          onClick = onStart,
          enabled = !state.isRunning && state.batches.isNotEmpty() && !allDone,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
          modifier = Modifier.weight(1f).testTag("start_conversion_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("بدء", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onPause,
          enabled = state.isRunning && !state.isPaused,
          colors = ButtonDefaults.buttonColors(
            containerColor = WarmAmber,
            contentColor = MidnightBg,
          ),
          modifier = Modifier.weight(1f).testTag("pause_conversion_button"),
        ) {
          Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("إيقاف", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onMerge,
          enabled = state.doneBatchesCount > 0,
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldAccent,
            contentColor = MidnightBg,
          ),
          modifier = Modifier.weight(1f).testTag("merge_batches_button"),
        ) {
          Icon(Icons.Rounded.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("دمج", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("الدفعات:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
          "${state.doneBatchesCount} / ${state.batches.size}",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (state.batches.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightBg)
            .border(1.dp, SlateOutline, RoundedCornerShape(14.dp))
            .padding(18.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "ستظهر الدفعات هنا عند اختيار الكتاب",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          state.batches.forEach { batch ->
            val (badgeText, badgeColor) = when (batch.status) {
              BatchStatus.PENDING -> "بالانتظار" to MaterialTheme.colorScheme.onSurfaceVariant
              BatchStatus.PROCESSING -> "جاري التحويل..." to SoftIndigo
              BatchStatus.DONE -> "مكتملة" to EmeraldAccent
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MidnightBg)
                .border(1.dp, SlateOutline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "الدفعة #${batch.index} (${batch.startPage} – ${batch.endPage})",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              )
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = badgeColor,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(badgeColor.copy(alpha = 0.14f))
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatsGrid(state: ConverterUiState) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    StatBox("إجمالي الصفحات", state.totalPages.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
    StatBox("المنجزة", state.donePagesCount.toString(), EmeraldAccent, Modifier.weight(1f))
    StatBox("القوانين", state.lawsCount.toString(), WarmAmber, Modifier.weight(1f))
    StatBox("الرسوم", state.visualsCount.toString(), SoftIndigo, Modifier.weight(1f))
  }
}

@Composable
private fun StatBox(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SlateSurface)
      .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
      .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall,
      color = accent,
    )
  }
}

@Composable
private fun JsonOutputCard(
  state: ConverterUiState,
  onOpenInReader: () -> Unit,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onSave: () -> Unit,
) {
  val hasOutput = state.finalJsonString.isNotBlank()

  Card(
    colors = CardDefaults.cardColors(containerColor = SlateSurface),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "ملف JSON الناتج (book_final.json)",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "شغّله مباشرة في القارئ 3D أو احفظه/شاركه كملف",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = state.finalSizeKb,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          color = EmeraldAccent,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MidnightBg)
            .border(1.dp, SlateOutline, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }

      Button(
        onClick = onOpenInReader,
        enabled = hasOutput,
        colors = ButtonDefaults.buttonColors(
          containerColor = WarmAmber,
          contentColor = MidnightBg,
        ),
        modifier = Modifier.fillMaxWidth().testTag("open_converted_in_3d_button"),
      ) {
        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("تشغيل في القارئ 3D فوراً", fontWeight = FontWeight.ExtraBold)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onCopy,
          enabled = hasOutput,
          modifier = Modifier.weight(1f).testTag("copy_json_button"),
        ) {
          Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("نسخ", fontSize = 12.sp)
        }
        OutlinedButton(
          onClick = onShare,
          enabled = hasOutput,
          modifier = Modifier.weight(1f).testTag("share_json_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("مشاركة", fontSize = 12.sp)
        }
        Button(
          onClick = onSave,
          enabled = hasOutput,
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldAccent,
            contentColor = MidnightBg,
          ),
          modifier = Modifier.weight(1f).testTag("save_json_button"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("حفظ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }

      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 260.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightBg)
            .border(1.dp, SlateOutline, RoundedCornerShape(14.dp))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        ) {
          val previewText = if (state.finalJsonString.length > 8000) {
            state.finalJsonString.take(8000) + "\n\n... (تم اختصار المعاينة؛ الحفظ والمشاركة يشملان الملف الكامل)"
          } else {
            state.finalJsonString.ifBlank {
              "{\n  \"book_meta\": { ... },\n  \"pages\": [ ... ]\n}"
            }
          }
          Text(
            text = previewText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = if (hasOutput) EmeraldAccent else SlateSurfaceElevated,
          )
        }
      }
    }
  }
}
