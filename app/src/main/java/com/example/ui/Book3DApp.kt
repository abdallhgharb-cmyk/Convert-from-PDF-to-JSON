package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.converter.ConverterScreen
import com.example.ui.converter.ConverterViewModel
import com.example.ui.reader.ReaderScreen
import com.example.ui.reader.ReaderViewModel
import com.example.ui.theme.DeepAmber
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.SoftIndigo
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.launch

const val ROUTE_READER = "reader"
const val ROUTE_CONVERTER = "converter"

@Composable
fun Book3DApp(
  readerViewModel: ReaderViewModel = viewModel(),
  converterViewModel: ConverterViewModel = viewModel(),
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_READER
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()
  val converterState by converterViewModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(readerState.snackbarMessage) {
    val msg = readerState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    readerViewModel.consumeSnackbar()
  }

  LaunchedEffect(converterState.snackbarMessage) {
    val msg = converterState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    converterViewModel.consumeSnackbar()
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
      val isWideScreen = maxWidth >= 840.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MidnightBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          StudioHeaderBar()
        },
        bottomBar = {
          if (!isWideScreen) {
            NavigationBar(
              containerColor = SlateSurface,
              windowInsets = WindowInsets.navigationBars,
            ) {
              NavigationBarItem(
                selected = currentRoute == ROUTE_READER,
                onClick = {
                  if (currentRoute != ROUTE_READER) {
                    navController.navigate(ROUTE_READER) {
                      popUpTo(ROUTE_READER) { inclusive = false }
                      launchSingleTop = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (currentRoute == ROUTE_READER) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                    contentDescription = "قارئ الكتاب 3D",
                  )
                },
                label = { Text("قارئ الكتاب 3D", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MidnightBg,
                  selectedTextColor = SoftAmber,
                  indicatorColor = WarmAmber,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_tab_reader"),
              )

              NavigationBarItem(
                selected = currentRoute == ROUTE_CONVERTER,
                onClick = {
                  if (currentRoute != ROUTE_CONVERTER) {
                    navController.navigate(ROUTE_CONVERTER) {
                      popUpTo(ROUTE_READER) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (currentRoute == ROUTE_CONVERTER) Icons.Rounded.PictureAsPdf else Icons.Outlined.PictureAsPdf,
                    contentDescription = "محوّل PDF إلى JSON",
                  )
                },
                label = { Text("محوّل PDF إلى JSON", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = SoftIndigo,
                  indicatorColor = ElectricIndigo,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_tab_converter"),
              )
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (isWideScreen) {
            NavigationRail(
              containerColor = SlateSurface,
            ) {
              NavigationRailItem(
                selected = currentRoute == ROUTE_READER,
                onClick = {
                  if (currentRoute != ROUTE_READER) {
                    navController.navigate(ROUTE_READER) {
                      popUpTo(ROUTE_READER) { inclusive = false }
                      launchSingleTop = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (currentRoute == ROUTE_READER) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                    contentDescription = "قارئ الكتاب 3D",
                  )
                },
                label = { Text("القارئ 3D") },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MidnightBg,
                  selectedTextColor = SoftAmber,
                  indicatorColor = WarmAmber,
                ),
                modifier = Modifier.testTag("rail_tab_reader"),
              )

              NavigationRailItem(
                selected = currentRoute == ROUTE_CONVERTER,
                onClick = {
                  if (currentRoute != ROUTE_CONVERTER) {
                    navController.navigate(ROUTE_CONVERTER) {
                      popUpTo(ROUTE_READER) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (currentRoute == ROUTE_CONVERTER) Icons.Rounded.PictureAsPdf else Icons.Outlined.PictureAsPdf,
                    contentDescription = "محوّل PDF",
                  )
                },
                label = { Text("محوّل PDF") },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = SoftIndigo,
                  indicatorColor = ElectricIndigo,
                ),
                modifier = Modifier.testTag("rail_tab_converter"),
              )
            }
          }

          NavHost(
            navController = navController,
            startDestination = ROUTE_READER,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(ROUTE_READER) {
              ReaderScreen(viewModel = readerViewModel)
            }
            composable(ROUTE_CONVERTER) {
              ConverterScreen(
                viewModel = converterViewModel,
                onOpenBookInReader = { doc ->
                  scope.launch {
                    readerViewModel.ingestBookDocument(doc, announce = true)
                    navController.navigate(ROUTE_READER) {
                      popUpTo(ROUTE_READER) { inclusive = true }
                      launchSingleTop = true
                    }
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudioHeaderBar() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SlateSurface)
      .statusBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.linearGradient(listOf(WarmAmber, DeepAmber, ElectricIndigo)),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "3D",
          color = MidnightBg,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 15.sp,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "منصة الكتاب التفاعلي 3D + محوّل PDF",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "تحويل PDF بالدفعات • قراءة 3D تفاعلية • محاكيات علمية",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    HorizontalDivider(color = SlateOutline)
  }
}
