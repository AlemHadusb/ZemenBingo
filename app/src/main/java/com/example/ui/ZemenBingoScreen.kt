package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AddCartelaDialog
import com.example.ui.components.BingoNumberPickerDialog
import com.example.ui.components.BottomBingoBar
import com.example.ui.components.CalledBallsStrip
import com.example.ui.components.CartelaCardItem
import com.example.ui.components.ConfirmDeleteAllDialog
import com.example.ui.components.EmptyCardsState
import com.example.ui.components.GameMenuDrawerContent
import com.example.ui.components.QrCardsDialog
import com.example.ui.theme.ZemenGreen

@Composable
fun ZemenBingoScreen(
  viewModel: BingoViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var menuOpen by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.message) {
    val msg = uiState.message
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  BackHandler(enabled = menuOpen) {
    menuOpen = false
  }

  Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(hostState = snackbarHostState)
      },
      topBar = {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Primary Green Header Bar
          Surface(
            color = ZemenGreen,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 12.dp, end = 0.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.app_name),
                  color = Color.White,
                  fontSize = 17.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  lineHeight = 20.sp,
                )
                Text(
                  text = stringResource(R.string.subtitle_total_cards, uiState.activeCards.size),
                  color = Color.White.copy(alpha = 0.88f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  lineHeight = 14.sp,
                  modifier = Modifier.testTag("total_cards_subtitle"),
                )
              }

              // Right Action Icons (each keeps full 48.dp touch target)
              IconButton(
                onClick = { viewModel.setShowAddModal(true) },
                modifier = Modifier.testTag("header_add_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = stringResource(R.string.cd_add_cartela),
                  tint = Color.White,
                  modifier = Modifier.size(24.dp),
                )
              }
              IconButton(
                onClick = viewModel::undo,
                enabled = uiState.canUndo,
                modifier = Modifier.testTag("header_undo_button"),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_undo),
                  contentDescription = stringResource(R.string.cd_undo),
                  tint = if (uiState.canUndo) Color.White else Color.White.copy(alpha = 0.42f),
                  modifier = Modifier.size(22.dp),
                )
              }
              IconButton(
                onClick = viewModel::redo,
                enabled = uiState.canRedo,
                modifier = Modifier.testTag("header_redo_button"),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_redo),
                  contentDescription = stringResource(R.string.cd_redo),
                  tint = if (uiState.canRedo) Color.White else Color.White.copy(alpha = 0.42f),
                  modifier = Modifier.size(22.dp),
                )
              }
              IconButton(
                onClick = viewModel::toggleDarkMode,
                modifier = Modifier.testTag("header_theme_button"),
              ) {
                Icon(
                  painter = painterResource(if (uiState.isDarkMode) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                  contentDescription = stringResource(R.string.cd_toggle_theme),
                  tint = Color.White,
                  modifier = Modifier.size(21.dp),
                )
              }
              IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.testTag("header_menu_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Menu,
                  contentDescription = stringResource(R.string.cd_open_menu),
                  tint = Color.White,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }

          // Called Balls Strip below header
          CalledBallsStrip(
            calledBalls = uiState.calledBalls,
            onBallTap = viewModel::toggleBall,
          )
        }
      },
      bottomBar = {
        BottomBingoBar(
          calledBalls = uiState.calledBalls.toSet(),
          onColumnClick = { column -> viewModel.openPicker(column) },
        )
      },
    ) { innerPadding ->
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        val columns = when {
          maxWidth >= 900.dp -> 4
          maxWidth >= 600.dp -> 3
          else -> 2
        }

        if (uiState.activeCards.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            EmptyCardsState(
              isDarkMode = uiState.isDarkMode,
              onAddClick = { viewModel.setShowAddModal(true) },
            )
          }
        } else {
          val calledSet = remember(uiState.calledBalls) { uiState.calledBalls.toSet() }
          Column(modifier = Modifier.fillMaxSize()) {
            // Optional active rule / offset chip strip
            if (uiState.selectedRules.isNotEmpty() || uiState.numberOffset != 0) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (uiState.selectedRules.isNotEmpty()) {
                  val preview = uiState.selectedRules.take(4).joinToString(", ") { it.code }
                  val extra = if (uiState.selectedRules.size > 4) " +${uiState.selectedRules.size - 4}" else ""
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZemenGreen.copy(alpha = 0.14f),
                    modifier = Modifier.clickable { menuOpen = true },
                  ) {
                    Text(
                      text = "Rules: $preview$extra",
                      color = ZemenGreen,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
                if (uiState.numberOffset != 0) {
                  val sign = if (uiState.numberOffset > 0) "+" else ""
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    modifier = Modifier.clickable { menuOpen = true },
                  ) {
                    Text(
                      text = "Offset: $sign${uiState.numberOffset}",
                      color = MaterialTheme.colorScheme.secondary,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }

            LazyVerticalGrid(
              columns = GridCells.Fixed(columns),
              modifier = Modifier
                .fillMaxSize()
                .testTag("cartela_grid"),
              contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(
                items = uiState.activeCards,
                key = { it.card.id },
              ) { evaluated ->
                CartelaCardItem(
                  evaluated = evaluated,
                  calledBalls = calledSet,
                  markColor = uiState.markColor,
                  numberOffset = uiState.numberOffset,
                  onDelete = { viewModel.removeCard(evaluated.card.id) },
                  onCellToggle = viewModel::toggleBall,
                  modifier = Modifier.animateItem(),
                )
              }
            }
          }
        }
      }
    }

    // Right-side Slide-In Game Menu Drawer ("ሜኑ ጸወታ")
    AnimatedVisibility(
      visible = menuOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.48f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { menuOpen = false },
          ),
      )
    }

    AnimatedVisibility(
      visible = menuOpen,
      enter = slideInHorizontally(initialOffsetX = { it }),
      exit = slideOutHorizontally(targetOffsetX = { it }),
      modifier = Modifier.align(Alignment.CenterEnd),
    ) {
      GameMenuDrawerContent(
        selectedMarkColor = uiState.markColor,
        selectedRules = uiState.selectedRules,
        numberOffset = uiState.numberOffset,
        onClose = { menuOpen = false },
        onOpenQr = { viewModel.setShowQrModal(true) },
        onClearMarks = viewModel::clearAllMarks,
        onDeleteAll = { viewModel.setShowDeleteAllConfirm(true) },
        onSelectMarkColor = viewModel::setMarkColor,
        onToggleRule = viewModel::toggleRule,
        onClearRules = viewModel::clearSelectedRules,
        onAdjustOffset = viewModel::adjustOffset,
        onResetOffset = viewModel::resetOffset,
      )
    }

    // Pop-up Modals
    uiState.activePickerColumn?.let { column ->
      BingoNumberPickerDialog(
        column = column,
        calledBalls = uiState.calledBalls.toSet(),
        onNumberToggle = viewModel::toggleBall,
        onDismiss = { viewModel.openPicker(null) },
      )
    }

    if (uiState.showAddModal) {
      AddCartelaDialog(
        totalAvailableCards = uiState.totalAvailableCards,
        onAddSingle = viewModel::addSingleCard,
        onAddMultiple = viewModel::addMultipleCards,
        onDismiss = { viewModel.setShowAddModal(false) },
      )
    }

    if (uiState.showQrModal) {
      QrCardsDialog(
        activeCards = uiState.activeCards,
        onDismiss = { viewModel.setShowQrModal(false) },
      )
    }

    if (uiState.showDeleteAllConfirm) {
      ConfirmDeleteAllDialog(
        onConfirm = viewModel::deleteAllCardsAndReset,
        onDismiss = { viewModel.setShowDeleteAllConfirm(false) },
      )
    }
  }
}
