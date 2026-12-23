package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import androidx.core.net.toUri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.BingoRed
import com.example.ui.theme.ZemenGreen
import com.example.ui.theme.ZemenGreenDark

/**
 * Target geofence center: 14°24'50.7"N 38°11'16.2"E
 * Converted to decimal degrees:
 * - Latitude:  14 + 24/60 + 50.7/3600 = 14.4140833
 * - Longitude: 38 + 11/60 + 16.2/3600 = 38.1878333
 */
private const val TARGET_LAT = 14.4140833
private const val TARGET_LON = 38.1878333
private const val ALLOWED_RADIUS_METERS = 4000f // 4 km

private sealed interface GeofenceStatus {
  data object NeedsPermission : GeofenceStatus
  data object LocationOff : GeofenceStatus
  data object Checking : GeofenceStatus
  data object Allowed : GeofenceStatus
  data object MockDetected : GeofenceStatus
  data class OutsideRadius(val distanceKm: Float) : GeofenceStatus
}

/**
 * Real-GPS 4 km geofence gate using native Android LocationManager (API 24–37, zero extra libs).
 * Disables/locks the app whenever:
 * - Location permission is denied,
 * - Device GPS/Location is turned OFF,
 * - A mock/fake GPS location is detected, or
 * - The device is farther than 4 km from 14°24'50.7"N 38°11'16.2"E.
 */
@Composable
fun LocationGeofenceGate(
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var status by remember { mutableStateOf<GeofenceStatus>(GeofenceStatus.Checking) }
  var checkTrigger by remember { mutableIntStateOf(0) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    status = if (granted) GeofenceStatus.Checking else GeofenceStatus.NeedsPermission
    checkTrigger++
  }

  // Re-evaluate automatically when returning from Settings or unlocking screen
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        checkTrigger++
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Prompt for permission once when initially missing
  LaunchedEffect(Unit) {
    if (!hasLocationPermission(context)) {
      permissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        )
      )
    }
  }

  // Actively watch real GPS/Network location whenever permission is granted
  DisposableEffect(checkTrigger) {
    if (!hasLocationPermission(context)) {
      status = GeofenceStatus.NeedsPermission
      return@DisposableEffect onDispose {}
    }

    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager == null || !isSystemLocationEnabled(locationManager)) {
      status = GeofenceStatus.LocationOff
      return@DisposableEffect onDispose {}
    }

    fun evaluateLocation(location: Location) {
      if (isMockLocation(location)) {
        status = GeofenceStatus.MockDetected
        return
      }
      val results = FloatArray(1)
      Location.distanceBetween(
        location.latitude,
        location.longitude,
        TARGET_LAT,
        TARGET_LON,
        results,
      )
      val distanceMeters = results[0]
      status = if (distanceMeters <= ALLOWED_RADIUS_METERS) {
        GeofenceStatus.Allowed
      } else {
        GeofenceStatus.OutsideRadius(distanceKm = distanceMeters / 1000f)
      }
    }

    // Use a recent cached real fix immediately while requesting fresh updates
    val bestRecent = getBestRecentLocation(locationManager)
    if (bestRecent != null) {
      evaluateLocation(bestRecent)
    } else if (status != GeofenceStatus.Allowed) {
      status = GeofenceStatus.Checking
    }

    val listener = object : LocationListener {
      override fun onLocationChanged(location: Location) {
        evaluateLocation(location)
      }

      override fun onProviderEnabled(provider: String) {
        checkTrigger++
      }

      override fun onProviderDisabled(provider: String) {
        if (!isSystemLocationEnabled(locationManager)) {
          status = GeofenceStatus.LocationOff
        }
      }

      @Deprecated("Deprecated in Java")
      override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    @SuppressLint("MissingPermission")
    fun startUpdates() {
      val providers = listOfNotNull(
        LocationManager.GPS_PROVIDER.takeIf { safeIsProviderEnabled(locationManager, it) },
        LocationManager.NETWORK_PROVIDER.takeIf { safeIsProviderEnabled(locationManager, it) },
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          LocationManager.FUSED_PROVIDER.takeIf { safeIsProviderEnabled(locationManager, it) }
        } else null,
      )
      if (providers.isEmpty()) {
        status = GeofenceStatus.LocationOff
        return
      }
      for (provider in providers) {
        try {
          locationManager.requestLocationUpdates(
            provider,
            4000L,
            25f,
            listener,
            Looper.getMainLooper(),
          )
        } catch (_: Exception) {
          // Provider unavailable on this device
        }
      }
    }

    startUpdates()

    onDispose {
      try {
        locationManager.removeUpdates(listener)
      } catch (_: Exception) {
        // Ignore cleanup errors
      }
    }
  }

  when (val current = status) {
    GeofenceStatus.Allowed -> content()
    GeofenceStatus.Checking -> LocationLockedScreen(
      title = stringResource(R.string.loc_checking_title),
      description = stringResource(R.string.loc_checking_desc),
      accentColor = ZemenGreen,
      showProgress = true,
      primaryButtonText = null,
      onPrimaryClick = null,
      secondaryButtonText = null,
      onSecondaryClick = null,
    )
    GeofenceStatus.NeedsPermission -> LocationLockedScreen(
      title = stringResource(R.string.loc_permission_title),
      description = stringResource(R.string.loc_permission_desc),
      accentColor = BingoRed,
      showProgress = false,
      primaryButtonText = stringResource(R.string.loc_permission_btn),
      onPrimaryClick = {
        permissionLauncher.launch(
          arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
          )
        )
      },
      secondaryButtonText = stringResource(R.string.loc_open_app_settings),
      onSecondaryClick = {
        val intent = Intent(
          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
          Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
      },
    )
    GeofenceStatus.LocationOff -> LocationLockedScreen(
      title = stringResource(R.string.loc_off_title),
      description = stringResource(R.string.loc_off_desc),
      accentColor = BingoRed,
      showProgress = false,
      primaryButtonText = stringResource(R.string.loc_turn_on_btn),
      onPrimaryClick = {
        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
      },
      secondaryButtonText = stringResource(R.string.loc_retry_btn),
      onSecondaryClick = { checkTrigger++ },
    )
    GeofenceStatus.MockDetected -> LocationLockedScreen(
      title = stringResource(R.string.loc_mock_title),
      description = stringResource(R.string.loc_mock_desc),
      accentColor = BingoRed,
      showProgress = false,
      primaryButtonText = stringResource(R.string.loc_retry_btn),
      onPrimaryClick = { checkTrigger++ },
      secondaryButtonText = null,
      onSecondaryClick = null,
    )
    is GeofenceStatus.OutsideRadius -> LocationLockedScreen(
      title = stringResource(R.string.loc_outside_title),
      description = stringResource(R.string.loc_outside_desc, current.distanceKm),
      accentColor = BingoRed,
      showProgress = false,
      primaryButtonText = stringResource(R.string.loc_retry_btn),
      onPrimaryClick = { checkTrigger++ },
      secondaryButtonText = null,
      onSecondaryClick = null,
    )
  }
}

@Composable
private fun LocationLockedScreen(
  title: String,
  description: String,
  accentColor: Color,
  showProgress: Boolean,
  primaryButtonText: String?,
  onPrimaryClick: (() -> Unit)?,
  secondaryButtonText: String?,
  onSecondaryClick: (() -> Unit)?,
) {
  val context = LocalContext.current

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("location_gate_screen"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 400.dp)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier = Modifier
              .size(76.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            if (showProgress) {
              CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(38.dp),
              )
            } else {
              Icon(
                painter = painterResource(R.drawable.ic_location_pin),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(38.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 20.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(22.dp))

          if (primaryButtonText != null && onPrimaryClick != null) {
            Button(
              onClick = onPrimaryClick,
              colors = ButtonDefaults.buttonColors(containerColor = ZemenGreen),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("location_gate_primary_btn"),
            ) {
              Text(
                text = primaryButtonText,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              )
            }
          }

          if (secondaryButtonText != null && onSecondaryClick != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onSecondaryClick,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("location_gate_secondary_btn"),
            ) {
              Text(
                text = secondaryButtonText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Support contact chip (ኣለም ሓዱሽ / 0985 00 5583)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ZemenGreen.copy(alpha = 0.1f),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                val dialIntent = Intent(Intent.ACTION_DIAL, "tel:0985005583".toUri())
                runCatching { context.startActivity(dialIntent) }
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_phone),
                contentDescription = stringResource(R.string.cd_call_developer),
                tint = ZemenGreenDark,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${stringResource(R.string.developer_name)} • ${stringResource(R.string.developer_phone)}",
                color = ZemenGreenDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

private fun hasLocationPermission(context: Context): Boolean {
  val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
  val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
  return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}

private fun isSystemLocationEnabled(manager: LocationManager): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    manager.isLocationEnabled
  } else {
    safeIsProviderEnabled(manager, LocationManager.GPS_PROVIDER) ||
      safeIsProviderEnabled(manager, LocationManager.NETWORK_PROVIDER)
  }
}

private fun safeIsProviderEnabled(manager: LocationManager, provider: String): Boolean =
  try {
    manager.isProviderEnabled(provider)
  } catch (_: Exception) {
    false
  }

@SuppressLint("MissingPermission")
private fun getBestRecentLocation(manager: LocationManager): Location? {
  val maxAgeMs = 2 * 60 * 1000L // Accept cached fix up to 2 minutes old while fresh fix arrives
  val now = System.currentTimeMillis()
  val providers = listOfNotNull(
    LocationManager.GPS_PROVIDER,
    LocationManager.NETWORK_PROVIDER,
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else null,
  )
  return providers
    .mapNotNull { provider ->
      try {
        manager.getLastKnownLocation(provider)
      } catch (_: Exception) {
        null
      }
    }
    .filter { (now - it.time) in 0..maxAgeMs }
    .minByOrNull { it.accuracy }
}

@Suppress("DEPRECATION")
private fun isMockLocation(location: Location): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    location.isMock
  } else {
    location.isFromMockProvider
  }
}
