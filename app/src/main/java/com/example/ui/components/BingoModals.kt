package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BingoColumn
import com.example.data.EvaluatedCard
import com.example.domain.QrCodeEncoder
import com.example.ui.theme.BingoRed
import com.example.ui.theme.ZemenGreen

/**
 * Pop-up modal for picking/toggling numbers in a specific Bingo column (B, I, N, G, or O).
 * Displays a 3x5 grid of tactile 3D circular number buttons.
 */
@Composable
fun BingoNumberPickerDialog(
  column: BingoColumn,
  calledBalls: Set<Int>,
  onNumberToggle: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val numbers = remember(column) { column.range.toList() }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 420.dp)
        .testTag("picker_modal_${column.letter}"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 12.dp,
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        // Modal Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BingoBall3D(baseColor = column.color, size = 48.dp, highlighted = true) {
            Text(
              text = column.letter.toString(),
              color = Color.White,
              fontSize = 22.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Text(
            text = column.modalTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("picker_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3 rows x 5 columns grid of 3D circular buttons
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          for (row in 0 until 3) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              for (col in 0 until 5) {
                val number = numbers[row * 5 + col]
                val isMarked = number in calledBalls
                PickerBallButton(
                  number = number,
                  columnColor = column.color,
                  isMarked = isMarked,
                  onClick = { onNumberToggle(number) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Marked count footer + Done button
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val markedInCol = numbers.count { it in calledBalls }
          Text(
            text = "Marked: $markedInCol / 15",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = column.color),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("picker_done_button"),
          ) {
            Text(text = "Done", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun PickerBallButton(
  number: Int,
  columnColor: Color,
  isMarked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val desc = "$number, ${if (isMarked) "marked" else "unmarked"}"
  Box(
    modifier = modifier
      .padding(horizontal = 3.dp)
      .aspectRatio(1f)
      .clip(CircleShape)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 28.dp),
        role = Role.Button,
        onClick = onClick,
      )
      .semantics { contentDescription = desc }
      .testTag("picker_ball_$number"),
    contentAlignment = Alignment.Center,
  ) {
    if (isMarked) {
      BingoBall3D(
        baseColor = columnColor,
        size = 52.dp,
        highlighted = true,
        rimColor = Color.White,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = number.toString(),
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 18.sp,
          )
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(11.dp),
          )
        }
      }
    } else {
      val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(lerp(surfaceBg, Color.White, 0.25f))
          .border(2.dp, columnColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = number.toString(),
          color = MaterialTheme.colorScheme.onSurface,
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

/**
 * Add Cartela modal with Single and Multiple mode toggle tabs.
 */
@Composable
fun AddCartelaDialog(
  totalAvailableCards: Int,
  onAddSingle: (Int) -> Boolean,
  onAddMultiple: (Int, Int) -> Boolean,
  onDismiss: () -> Unit,
) {
  var isMultipleMode by remember { mutableStateOf(false) }
  var singleInput by remember { mutableStateOf("") }
  var fromInput by remember { mutableStateOf("1") }
  var toInput by remember { mutableStateOf("6") }
  var errorText by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.9f)
        .widthIn(max = 400.dp)
        .testTag("add_cartela_modal"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 12.dp,
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Add Cartela",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented toggle tabs: Single / Multiple
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        ) {
          ToggleTabButton(
            text = stringResource(R.string.add_tab_single),
            selected = !isMultipleMode,
            onClick = {
              isMultipleMode = false
              errorText = null
            },
            modifier = Modifier
              .weight(1f)
              .testTag("tab_single_cartela"),
          )
          ToggleTabButton(
            text = stringResource(R.string.add_tab_multiple),
            selected = isMultipleMode,
            onClick = {
              isMultipleMode = true
              errorText = null
            },
            modifier = Modifier
              .weight(1f)
              .testTag("tab_multiple_cartela"),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isMultipleMode) {
          OutlinedTextField(
            value = singleInput,
            onValueChange = { value ->
              singleInput = value.filter { it.isDigit() }
              errorText = null
            },
            label = { Text(stringResource(R.string.add_single_label)) },
            placeholder = { Text("1–$totalAvailableCards") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("single_cartela_input"),
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = fromInput,
              onValueChange = { value ->
                fromInput = value.filter { it.isDigit() }
                errorText = null
              },
              label = { Text(stringResource(R.string.add_from_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier
                .weight(1f)
                .testTag("multi_from_input"),
            )
            OutlinedTextField(
              value = toInput,
              onValueChange = { value ->
                toInput = value.filter { it.isDigit() }
                errorText = null
              },
              label = { Text(stringResource(R.string.add_to_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier
                .weight(1f)
                .testTag("multi_to_input"),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = errorText ?: "Available cards: 1–$totalAvailableCards",
          style = MaterialTheme.typography.bodySmall,
          color = if (errorText != null) BingoRed else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("add_cancel_button"),
          ) {
            Text(stringResource(R.string.btn_cancel), fontWeight = FontWeight.SemiBold)
          }
          Button(
            onClick = {
              if (!isMultipleMode) {
                val id = singleInput.toIntOrNull()
                if (id == null || id <= 0) {
                  errorText = "Enter a valid card number"
                } else if (!onAddSingle(id)) {
                  errorText = "Card #$id not found (1–$totalAvailableCards)"
                }
              } else {
                val from = fromInput.toIntOrNull()
                val to = toInput.toIntOrNull()
                if (from == null || to == null || from <= 0 || to <= 0) {
                  errorText = "Enter valid start and end numbers"
                } else if (!onAddMultiple(from, to)) {
                  errorText = "No valid cards in $from–$to"
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ZemenGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("add_confirm_button"),
          ) {
            Text(stringResource(R.string.btn_add), color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun ToggleTabButton(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(44.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) ZemenGreen else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
    )
  }
}

/**
 * Offline QR Code cards modal ("QR ኮድ ካርድታት") encoding active cartela numbers with pagination.
 */
@Composable
fun QrCardsDialog(
  activeCards: List<EvaluatedCard>,
  onDismiss: () -> Unit,
) {
  val chunks = remember(activeCards) {
    val ids = activeCards.map { it.card.id }.sorted()
    if (ids.isEmpty()) emptyList() else ids.chunked(24)
  }
  var pageIndex by remember { mutableIntStateOf(0) }
  val safePage = pageIndex.coerceIn(0, (chunks.size - 1).coerceAtLeast(0))

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 420.dp)
        .testTag("qr_cards_modal"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_qr_code),
            contentDescription = null,
            tint = ZemenGreen,
            modifier = Modifier.size(26.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.qr_modal_title),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (chunks.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(200.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No active cards to share.\nAdd cartelas first.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          // Badge "QR 1 of X"
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(20.dp))
              .background(ZemenGreen.copy(alpha = 0.14f))
              .padding(horizontal = 14.dp, vertical = 6.dp),
          ) {
            Text(
              text = stringResource(R.string.qr_badge_format, safePage + 1, chunks.size),
              color = ZemenGreen,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.sp,
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          val currentIds = chunks[safePage]
          val payload = remember(currentIds) {
            "ZEMEN:" + currentIds.joinToString(",")
          }
          val matrix = remember(payload) { QrCodeEncoder.encode(payload) }

          // Always draw QR code on crisp white quiet-zone plate for maximum scannability
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 3.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
          ) {
            Canvas(
              modifier = Modifier
                .size(232.dp)
                .padding(14.dp),
            ) {
              val quiet = 2
              val totalModules = matrix.size + quiet * 2
              val cellSize = size.minDimension / totalModules
              drawRect(color = Color.White, size = size)
              for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                  if (matrix.get(x, y)) {
                    drawRect(
                      color = Color(0xFF111827),
                      topLeft = Offset((x + quiet) * cellSize, (y + quiet) * cellSize),
                      size = Size(cellSize + 0.5f, cellSize + 0.5f),
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Cards: ${currentIds.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Pagination buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { if (safePage > 0) pageIndex = safePage - 1 },
              enabled = safePage > 0,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("qr_prev_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(stringResource(R.string.qr_prev), fontWeight = FontWeight.Bold)
            }
            Button(
              onClick = { if (safePage < chunks.lastIndex) pageIndex = safePage + 1 },
              enabled = safePage < chunks.lastIndex,
              colors = ButtonDefaults.buttonColors(containerColor = ZemenGreen),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("qr_next_button"),
            ) {
              Text(stringResource(R.string.qr_next), fontWeight = FontWeight.Bold)
              Spacer(modifier = Modifier.width(4.dp))
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
fun ConfirmDeleteAllDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.action_delete_all),
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text("Are you sure you want to delete all active cartelas and clear all marked balls?")
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = BingoRed),
        modifier = Modifier.testTag("confirm_delete_all_button"),
      ) {
        Text(stringResource(R.string.btn_confirm), color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.btn_cancel))
      }
    },
  )
}
