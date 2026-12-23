package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.theme.ZemenGreenLight

/**
 * Bold, high-contrast, eye-catching Bingo Cartela card designed for fast hall scanning.
 * Winning cards pop with a radiant 3dp glowing border, prominent pattern badge(s),
 * and glossy contrasting winning cells that stand out unmistakably.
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
  val hasLines = evaluated.lineCount > 0

  // Maximum-contrast winning highlight color (switch to Cyan if user marks in Orange)
  val winFill = if (markColor == MarkColorOption.ORANGE) WinCyan else WinGold
  val winGlow = if (markColor == MarkColorOption.ORANGE) WinCyanGlow else WinGoldGlow
  val winText = if (markColor == MarkColorOption.ORANGE) WinCyanText else WinGoldText

  val cardShape = RoundedCornerShape(14.dp)
  val borderColor by animateColorAsState(
    targetValue = when {
      isWinning -> winFill
      hasLines -> ZemenGreenLight
      else -> ZemenGreen.copy(alpha = 0.35f)
    },
    animationSpec = tween(220),
    label = "card_border_color",
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .then(
        if (isWinning) {
          Modifier.shadow(
            elevation = 12.dp,
            shape = cardShape,
            ambientColor = winFill,
            spotColor = winFill,
          )
        } else {
          Modifier.shadow(
            elevation = 4.dp,
            shape = cardShape,
            ambientColor = Color.Black.copy(alpha = 0.16f),
            spotColor = ZemenGreenDark.copy(alpha = 0.22f),
          )
        }
      )
      .border(
        width = if (isWinning) 3.dp else 1.4.dp,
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
      // Rich Gradient Emerald Card Header Bar
      val headerBrush = if (isWinning) {
        Brush.horizontalGradient(
          listOf(lerp(ZemenGreenDark, Color.Black, 0.12f), ZemenGreen, lerp(ZemenGreen, winFill, 0.35f))
        )
      } else {
        Brush.horizontalGradient(
          listOf(ZemenGreenDark, ZemenGreen, lerp(ZemenGreen, ZemenGreenLight, 0.22f))
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(headerBrush)
          .padding(start = 8.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "No: ${card.id}",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(
              when {
                isWinning -> winFill
                hasLines -> winFill.copy(alpha = 0.88f)
                else -> Color.White.copy(alpha = 0.24f)
              }
            )
            .border(
              width = 1.dp,
              color = if (isWinning || hasLines) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.3f),
              shape = RoundedCornerShape(7.dp),
            )
            .padding(horizontal = 6.dp, vertical = 2.5.dp),
        ) {
          Text(
            text = "L: ${evaluated.lineCount}",
            color = if (isWinning || hasLines) winText else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_card_${card.id}"),
        ) {
          Box(
            modifier = Modifier
              .size(26.dp)
              .shadow(2.dp, CircleShape)
              .clip(CircleShape)
              .background(Color.White),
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

      // Winning Pattern Badges strip (unmistakable banner on winners)
      if (isWinning && evaluated.winningBadges.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                listOf(winFill.copy(alpha = 0.32f), winFill.copy(alpha = 0.16f))
              )
            )
            .padding(horizontal = 6.dp, vertical = 3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          evaluated.winningBadges.take(3).forEach { badge ->
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(winFill)
                .border(0.75.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                .padding(horizontal = 6.dp, vertical = 1.5.dp),
            ) {
              Text(
                text = badge,
                color = winText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 11.sp,
              )
            }
          }
          if (evaluated.winningBadges.size > 3) {
            Text(
              text = "+${evaluated.winningBadges.size - 3}",
              color = MaterialTheme.colorScheme.onSurface,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }

      // Glossy B I N G O Sub-header Row matching exact column colors
      Row(modifier = Modifier.fillMaxWidth()) {
        BingoColumn.entries.forEachIndexed { idx, column ->
          Box(
            modifier = Modifier
              .weight(1f)
              .background(
                Brush.verticalGradient(
                  listOf(
                    lerp(column.color, Color.White, 0.2f),
                    column.color,
                    lerp(column.color, Color.Black, 0.16f),
                  )
                )
              )
              .padding(vertical = 4.5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = column.letter.toString(),
              color = Color.White,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center,
            )
          }
          if (idx < 4) {
            Box(
              modifier = Modifier
                .width(0.8.dp)
                .height(24.dp)
                .background(Color.White.copy(alpha = 0.3f)),
            )
          }
        }
      }

      // Bold, High-Contrast 5x5 Number Grid
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(3.5.dp),
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
      ) {
        for (row in 0..4) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
          ) {
            for (col in 0..4) {
              val cellCoord = GridCell(row, col)
              val colColor = BingoColumn.entries[col].color
              val isFree = (row == 2 && col == 2) || card.grid[row][col] == 0
              val displayNum = card.displayedNumber(row, col, numberOffset)
              val isMarked = isFree || displayNum in calledBalls
              val isWinningCell = isWinning && cellCoord in evaluated.winningCells

              CartelaCell(
                text = if (isFree) "F" else displayNum.toString(),
                columnColor = colColor,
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
  columnColor: Color,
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
  val tileShape = RoundedCornerShape(7.dp)
  val baseCellBg = when {
    isWinningCell -> winFill.copy(alpha = 0.28f)
    isFree -> ZemenGreen.copy(alpha = 0.14f)
    else -> columnColor.copy(alpha = 0.06f)
  }
  val tileBorder = when {
    isWinningCell -> winFill.copy(alpha = 0.85f)
    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  }

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .clip(tileShape)
      .background(baseCellBg)
      .border(width = if (isWinningCell) 1.2.dp else 0.75.dp, color = tileBorder, shape = tileShape)
      .then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
      ),
    contentAlignment = Alignment.Center,
  ) {
    when {
      isWinningCell -> {
        GlossyDisc(
          baseColor = winFill,
          highlightColor = winGlow,
          rimColor = Color.White,
          rimWidth = 2.dp,
          modifier = Modifier
            .fillMaxSize()
            .padding(1.dp),
        ) {
          Text(
            text = text,
            color = winText,
            fontSize = if (isFree) 13.5.sp else 13.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
      }
      isMarked -> {
        GlossyDisc(
          baseColor = markColor,
          highlightColor = lerp(markColor, Color.White, 0.38f),
          rimColor = if (isFree) WinGoldGlow.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.55f),
          rimWidth = if (isFree) 1.8.dp else 1.1.dp,
          modifier = Modifier
            .fillMaxSize()
            .padding(1.5.dp),
        ) {
          Text(
            text = text,
            color = Color.White,
            fontSize = if (isFree) 13.5.sp else 13.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
      }
      else -> {
        Text(
          text = text,
          color = MaterialTheme.colorScheme.onSurface,
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun GlossyDisc(
  baseColor: Color,
  highlightColor: Color,
  rimColor: Color,
  rimWidth: androidx.compose.ui.unit.Dp,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val shadeColor = lerp(baseColor, Color.Black, 0.24f)
  Box(
    modifier = modifier
      .shadow(elevation = 3.dp, shape = CircleShape)
      .clip(CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val radius = size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(highlightColor, baseColor, shadeColor),
          center = Offset(size.width * 0.34f, size.height * 0.28f),
          radius = radius * 1.25f,
        ),
        radius = radius,
      )
      // Specular gloss pill
      drawOval(
        color = Color.White.copy(alpha = 0.42f),
        topLeft = Offset(size.width * 0.22f, size.height * 0.1f),
        size = Size(size.width * 0.34f, size.height * 0.17f),
      )
      // Crisp inner rim
      drawCircle(
        color = rimColor,
        radius = radius - (rimWidth.toPx() / 2f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = rimWidth.toPx()),
      )
    }
    content()
  }
}
