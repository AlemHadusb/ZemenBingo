package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BingoColumn
import com.example.data.EvaluatedCard
import com.example.data.GridCell
import com.example.data.MarkColorOption
import com.example.ui.theme.BingoRed
import com.example.ui.theme.WinCyan
import com.example.ui.theme.WinCyanGlow
import com.example.ui.theme.WinCyanText
import com.example.ui.theme.WinGold
import com.example.ui.theme.WinGoldGlow
import com.example.ui.theme.WinGoldText
import com.example.ui.theme.ZemenGreen
import com.example.ui.theme.ZemenGreenDark

/**
 * Single Bingo Cartela card designed for crisp 2-column mobile readability.
 * When any checked pattern rule is completed, the card glows with a bright contrasting border,
 * displays pattern badge(s) in the header, and highlights the exact winning cells unmistakably.
 */
@Composable
fun CartelaCardItem(
  evaluated: EvaluatedCard,
  calledBalls: Set<Int>,
  markColor: MarkColorOption,
  numberOffset: Int,
  onDelete: () -> Unit,
  onCellToggle: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val card = evaluated.card
  val isWinning = evaluated.isWinning

  // Choose maximum-contrast winning highlight color (switch to Cyan if user marks in Orange)
  val winFill = if (markColor == MarkColorOption.ORANGE) WinCyan else WinGold
  val winGlow = if (markColor == MarkColorOption.ORANGE) WinCyanGlow else WinGoldGlow
  val winText = if (markColor == MarkColorOption.ORANGE) WinCyanText else WinGoldText

  val cardShape = RoundedCornerShape(12.dp)
  val borderColor by animateColorAsState(
    targetValue = if (isWinning) winFill else MaterialTheme.colorScheme.outlineVariant,
    animationSpec = tween(220),
    label = "card_border_color",
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .then(
        if (isWinning) {
          Modifier.shadow(
            elevation = 10.dp,
            shape = cardShape,
            ambientColor = winFill,
            spotColor = winFill,
          )
        } else {
          Modifier
        }
      )
      .border(
        width = if (isWinning) 2.5.dp else 1.dp,
        color = borderColor,
        shape = cardShape,
      )
      .testTag("cartela_card_${card.id}"),
    shape = cardShape,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isWinning) 6.dp else 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Green Card Header Bar
      val headerBrush = if (isWinning) {
        Brush.horizontalGradient(listOf(ZemenGreenDark, ZemenGreen, lerp(ZemenGreen, winFill, 0.25f)))
      } else {
        Brush.horizontalGradient(listOf(ZemenGreen, ZemenGreen))
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(headerBrush)
          .padding(start = 7.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "No: ${card.id}",
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isWinning) winFill else Color.White.copy(alpha = 0.2f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
          Text(
            text = "L: ${evaluated.lineCount}",
            color = if (isWinning) winText else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_card_${card.id}"),
        ) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = stringResource(R.string.cd_delete_card) + " ${card.id}",
              tint = BingoRed,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      // Winning Pattern Badges strip (only shown when a card wins)
      if (isWinning && evaluated.winningBadges.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(winFill.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 2.5.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          evaluated.winningBadges.take(3).forEach { badge ->
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(winFill)
                .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
              Text(
                text = badge,
                color = winText,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 11.sp,
              )
            }
          }
          if (evaluated.winningBadges.size > 3) {
            Text(
              text = "+${evaluated.winningBadges.size - 3}",
              color = MaterialTheme.colorScheme.onSurface,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // B I N G O Sub-header Row matching exact column colors
      Row(modifier = Modifier.fillMaxWidth()) {
        BingoColumn.entries.forEach { column ->
          Box(
            modifier = Modifier
              .weight(1f)
              .background(column.color)
              .padding(vertical = 3.5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = column.letter.toString(),
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // 5x5 Number Grid
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        for (row in 0..4) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            for (col in 0..4) {
              val cellCoord = GridCell(row, col)
              val isFree = (row == 2 && col == 2) || card.grid[row][col] == 0
              val displayNum = card.displayedNumber(row, col, numberOffset)
              val isMarked = isFree || displayNum in calledBalls
              val isWinningCell = isWinning && cellCoord in evaluated.winningCells

              CartelaCell(
                text = if (isFree) "F" else displayNum.toString(),
                isFree = isFree,
                isMarked = isMarked,
                isWinningCell = isWinningCell,
                markColor = markColor.color,
                winFill = winFill,
                winGlow = winGlow,
                winText = winText,
                onClick = if (!isFree && displayNum in 1..75) {
                  { onCellToggle(displayNum) }
                } else {
                  null
                },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
    }
  }
}

@Composable
private fun CartelaCell(
  text: String,
  isFree: Boolean,
  isMarked: Boolean,
  isWinningCell: Boolean,
  markColor: Color,
  winFill: Color,
  winGlow: Color,
  winText: Color,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val baseCellBg = if (isWinningCell) {
    winFill.copy(alpha = 0.24f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
  }

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(6.dp))
      .background(baseCellBg)
      .then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
      ),
    contentAlignment = Alignment.Center,
  ) {
    when {
      isWinningCell -> {
        // Unmistakable bright contrasting winning cell circle with glowing rim
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(1.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(winGlow, winFill, lerp(winFill, Color.Black, 0.12f)),
              )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = text,
            color = winText,
            fontSize = if (isFree) 12.sp else 11.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
      }
      isMarked -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(
                  lerp(markColor, Color.White, 0.22f),
                  markColor,
                  lerp(markColor, Color.Black, 0.18f),
                ),
              )
            ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = text,
            color = Color.White,
            fontSize = if (isFree) 12.sp else 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
          )
        }
      }
      else -> {
        Text(
          text = text,
          color = MaterialTheme.colorScheme.onSurface,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
  }
}
