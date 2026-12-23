package com.example.ui.components

import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import kotlinx.coroutines.delay

private val SplashBgColor = Color(0xFF100C15)

/**
 * Animated opening splash screen playing `res/raw/splash_intro.gif`.
 * Supports BOTH new Android phones (API 28+ ImageDecoder / AnimatedImageDrawable)
 * AND older Android phones (API 24–27 Movie decoder) with zero external library bloat.
 */
@Composable
fun SplashIntroScreen(
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LaunchedEffect(Unit) {
    delay(3200L)
    onFinished()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SplashBgColor)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onFinished,
      )
      .testTag("splash_intro_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .aspectRatio(1f)
          .drawWithContent {
            drawContent()
            // Subtle radial feather so the emblem blends seamlessly into the dark backdrop
            drawRect(
              brush = Brush.radialGradient(
                colorStops = arrayOf(
                  0.68f to Color.Transparent,
                  1.0f to SplashBgColor,
                ),
                center = center,
                radius = size.minDimension / 1.92f,
              ),
            )
          },
        contentAlignment = Alignment.Center,
      ) {
        AndroidView(
          factory = { context ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
              ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                try {
                  val source = ImageDecoder.createSource(context.resources, R.raw.splash_intro)
                  val drawable = ImageDecoder.decodeDrawable(source)
                  setImageDrawable(drawable)
                  if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    drawable.start()
                  }
                } catch (_: Exception) {
                  setImageResource(R.drawable.zemen_house_logo)
                }
              }
            } else {
              LegacyGifView(context, R.raw.splash_intro)
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.height(22.dp))
      Text(
        text = stringResource(R.string.developer_name),
        color = Color.White.copy(alpha = 0.78f),
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.developer_phone),
        color = Color(0xFFFFD54F).copy(alpha = 0.9f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
      )
    }

    // Subtle tap-to-skip pill in bottom corner
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = Color.White.copy(alpha = 0.14f),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 36.dp)
        .clickable(onClick = onFinished)
        .testTag("splash_skip_button"),
    ) {
      Text(
        text = stringResource(R.string.splash_skip),
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      )
    }
  }
}

/** Lightweight GIF player fallback for older Android devices (API 24–27). */
@android.annotation.SuppressLint("ViewConstructor")
@Suppress("DEPRECATION")
private class LegacyGifView(
  context: android.content.Context,
  rawResId: Int,
) : View(context) {
  private val movie: Movie? = try {
    context.resources.openRawResource(rawResId).use { Movie.decodeStream(it) }
  } catch (_: Exception) {
    null
  }
  private var startTimeMs: Long = 0L

  init {
    setLayerType(LAYER_TYPE_SOFTWARE, null)
  }

  override fun onDraw(canvas: Canvas) {
    val m = movie ?: return
    val now = SystemClock.uptimeMillis()
    if (startTimeMs == 0L) startTimeMs = now
    val duration = m.duration().takeIf { it > 0 } ?: 3000
    val relTime = ((now - startTimeMs) % duration).toInt()
    m.setTime(relTime)

    val mw = m.width().toFloat().coerceAtLeast(1f)
    val mh = m.height().toFloat().coerceAtLeast(1f)
    val scale = minOf(width / mw, height / mh)
    val dx = (width - mw * scale) / 2f
    val dy = (height - mh * scale) / 2f

    canvas.save()
    canvas.translate(dx, dy)
    canvas.scale(scale, scale)
    m.draw(canvas, 0f, 0f)
    canvas.restore()

    postInvalidateOnAnimation()
  }
}
