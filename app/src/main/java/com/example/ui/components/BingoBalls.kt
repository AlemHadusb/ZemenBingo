package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BingoColumn
import com.example.ui.theme.BingoRed
import com.example.ui.theme.ZemenGreen
import com.example.ui.theme.ZemenGreenDark
import com.example.ui.theme.ZemenGreenLight
import com.example.ui.theme.ZemenGreenSoftDark
import com.example.ui.theme.ZemenGreenSoftLight

/**
 * Glossy 3D circular Bingo ball drawn using layered radial gradients and specular highlight.
 */
@Composable
fun BingoBall3D(
  baseColor: Color,
  size: Dp,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  rimColor: Color = Color.White.copy(alpha = 0.4f),
  content: @Composable () -> Unit,
) {
  val lightColor = remember(baseColor) { lerp(baseColor, Color.White, 0.42f) }
  val darkColor = remember(baseColor) { lerp(baseColor, Color.Black, 0.28f) }

  Box(
    modifier = modifier
      .size(size)
      .shadow(elevation = if (highlighted) 7.dp else 4.dp, shape = CircleShape, clip = false)
      .clip(CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val radius = this.size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(lightColor, baseColor, darkColor),
          center = Offset(this.size.width * 0.34f, this.size.height * 0.28f),
          radius = radius * 1.25f,
        ),
        radius = radius,
      )
      // Subtle glossy specular shine at top-left
      drawOval(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(this.size.width * 0.2f, this.size.height * 0.1f),
        size = androidx.compose.ui.geometry.Size(this.size.width * 0.34f, this.size.height * 0.18f),
      )
      // Outer rim
      drawCircle(
        color = rimColor,
        radius = radius - 1.dp.toPx(),
        style = Stroke(width = if (highlighted) 2.5.dp.toPx() else 1.2.dp.toPx()),
      )
    }
    content()
  }
}

/**
 * Top horizontally scrollable called balls strip shown directly below the green header.
 */
@Composable
fun CalledBallsStrip(
  calledBalls: List<Int>,
  onBallTap: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()

  LaunchedEffect(calledBalls.size) {
    if (calledBalls.isNotEmpty()) {
      listState.animateScrollToItem(calledBalls.lastIndex)
    }
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp),
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(
          targetState = calledBalls.isEmpty(),
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "called_balls_strip_transition",
        ) { isEmpty ->
          if (isEmpty) {
            Text(
              text = stringResource(R.string.empty_called_balls),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            LazyRow(
              state = listState,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("called_balls_row"),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              items(calledBalls, key = { it }) { ball ->
                val column = BingoColumn.forNumber(ball)
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = ripple(bounded = false, radius = 26.dp),
                      role = Role.Button,
                      onClick = { onBallTap(ball) },
                    )
                    .semantics { contentDescription = "${column.letter} $ball, tap to unmark" }
                    .testTag("called_ball_$ball"),
                  contentAlignment = Alignment.Center,
                ) {
                  BingoBall3D(
                    baseColor = column.color,
                    size = 46.dp,
                    highlighted = ball == calledBalls.lastOrNull(),
                    rimColor = if (ball == calledBalls.lastOrNull()) Color.White else Color.White.copy(alpha = 0.35f),
                  ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text = column.letter.toString(),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp,
                      )
                      Text(
                        text = ball.toString(),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 16.sp,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
  }
}

/**
 * Bottom fixed navigation bar with five large 3D circular B, I, N, G, O buttons.
 */
@Composable
fun BottomBingoBar(
  calledBalls: Set<Int>,
  onColumnClick: (BingoColumn) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 8.dp,
    tonalElevation = 4.dp,
  ) {
    Column {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BingoColumn.entries.forEach { column ->
          val count = calledBalls.count { it in column.range }
          val interaction = remember { MutableInteractionSource() }
          val pressed by interaction.collectIsPressedAsState()
          val scale by animateFloatAsState(
            targetValue = if (pressed) 0.91f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "bottom_ball_scale",
          )

          Box(
            modifier = Modifier
              .scale(scale)
              .minimumInteractiveComponentSize()
              .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Button,
                onClick = { onColumnClick(column) },
              )
              .semantics { contentDescription = column.modalTitle }
              .testTag("bottom_btn_${column.letter}"),
            contentAlignment = Alignment.Center,
          ) {
            BingoBall3D(
              baseColor = column.color,
              size = 54.dp,
              highlighted = count > 0,
              rimColor = Color.White.copy(alpha = 0.55f),
            ) {
              Text(
                text = column.letter.toString(),
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
            if (count > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface)
                  .padding(1.5.dp)
                  .clip(CircleShape)
                  .background(ZemenGreenDark),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = count.toString(),
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  lineHeight = 10.sp,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Centered empty state when 0 cartelas are added: soft circle + crisp dartboard target + bold green text.
 */
@Composable
fun EmptyCardsState(
  isDarkMode: Boolean,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haloColor = if (isDarkMode) ZemenGreenSoftDark else ZemenGreenSoftLight
  val accentText = if (isDarkMode) ZemenGreenLight else ZemenGreen
  val emptyCd = stringResource(R.string.cd_empty_target)

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(24.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(),
        role = Role.Button,
        onClick = onAddClick,
      )
      .padding(horizontal = 28.dp, vertical = 24.dp)
      .testTag("empty_state_add_card"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(124.dp)
        .clip(CircleShape)
        .background(haloColor)
        .semantics { contentDescription = emptyCd },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(76.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        // Outer target rings
        drawCircle(color = BingoRed, radius = r, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = r * 0.75f, center = Offset(cx, cy))
        drawCircle(color = BingoRed, radius = r * 0.52f, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = r * 0.30f, center = Offset(cx, cy))
        drawCircle(color = BingoRed, radius = r * 0.14f, center = Offset(cx, cy))
        // Dart shaft and fletching aimed cleanly into bullseye
        val tip = Offset(cx + 2.dp.toPx(), cy - 2.dp.toPx())
        val tail = Offset(cx + r * 0.92f, cy - r * 0.92f)
        drawLine(
          color = Color(0xFF1F2937),
          start = tip,
          end = tail,
          strokeWidth = 3.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
        // Arrow tail feathers
        drawLine(
          color = ZemenGreen,
          start = tail,
          end = Offset(tail.x - 10.dp.toPx(), tail.y),
          strokeWidth = 4.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = ZemenGreen,
          start = tail,
          end = Offset(tail.x, tail.y + 10.dp.toPx()),
          strokeWidth = 4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = stringResource(R.string.empty_cards_prompt),
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
      ),
      color = accentText,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.width(1.dp))
  }
}
