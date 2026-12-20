package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.obd.BoostUnit
import com.example.obd.ConnectionStatus
import com.example.obd.LiveTelemetry
import com.example.ui.DiagnosticUiState
import com.example.ui.theme.LocalDiagColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
  state: DiagnosticUiState,
  onTogglePolling: () -> Unit,
  onNavigateToConnection: () -> Unit,
  onNavigateToDtc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val diagColors = LocalDiagColors.current
  val isConnected = state.connectionStatus is ConnectionStatus.Connected
  val telemetry = state.telemetry

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Primary Dual Instrument Cluster (RPM + Turbo Boost) right at the top
    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 560.dp
        if (wide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            RpmGaugeCard(
              rpm = telemetry.rpm,
              modifier = Modifier.weight(1f),
            )
            BoostGaugeCard(
              telemetry = telemetry,
              boostUnit = state.preferences.boostUnit,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RpmGaugeCard(
              rpm = telemetry.rpm,
              modifier = Modifier.fillMaxWidth(),
            )
            BoostGaugeCard(
              telemetry = telemetry,
              boostUnit = state.preferences.boostUnit,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    // 2. Core Live Telemetry Sensor Grid immediately below the primary gauges
    item {
      val coolantColor =
        when (val t = telemetry.coolantTempC) {
          null -> MaterialTheme.colorScheme.onSurface
          in Int.MIN_VALUE..59 -> diagColors.gaugeCyan
          in 60..98 -> diagColors.ok
          else -> diagColors.fault
        }
      val voltageColor =
        when (val v = telemetry.batteryVoltage) {
          null -> MaterialTheme.colorScheme.onSurface
          in 0f..11.79f -> diagColors.fault
          in 11.8f..13.19f -> diagColors.warning
          else -> diagColors.ok
        }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SensorMetricCard(
            title = "Темп. ОЖ (ECT)",
            value = telemetry.coolantTempC?.let { "$it °C" } ?: "-- °C",
            subtitle =
              when (val t = telemetry.coolantTempC) {
                null -> "PID 0105"
                in Int.MIN_VALUE..59 -> "Прогрев (холодный)"
                in 60..98 -> "Рабочая норма"
                else -> "ВНИМАНИЕ: перегрев!"
              },
            icon = Icons.Rounded.Thermostat,
            accentColor = coolantColor,
            modifier = Modifier.weight(1f),
          )
          SensorMetricCard(
            title = "Скорость (VSS)",
            value = telemetry.speedKmh?.let { "$it км/ч" } ?: "-- км/ч",
            subtitle = "PID 010D",
            icon = Icons.Rounded.Speed,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SensorMetricCard(
            title = "Бортсеть (АКБ)",
            value =
              telemetry.batteryVoltage?.let { String.format(Locale.US, "%.1f В", it) } ?: "-- В",
            subtitle =
              when (val v = telemetry.batteryVoltage) {
                null -> "ATRV адаптер"
                in 0f..11.79f -> "Низкий заряд"
                in 11.8f..13.19f -> "Зажигание / без зарядки"
                else -> "Генератор в норме"
              },
            icon = Icons.Rounded.BatteryChargingFull,
            accentColor = voltageColor,
            modifier = Modifier.weight(1f),
          )
          SensorMetricCard(
            title = "Расход воздуха (MAF)",
            value =
              telemetry.mafGramsPerSec?.let { String.format(Locale.US, "%.1f г/с", it) }
                ?: "-- г/с",
            subtitle = "PID 0110 (ДМРВ)",
            icon = Icons.Rounded.Air,
            accentColor = diagColors.gaugeCyan,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SensorMetricCard(
            title = "Темп. впуска (IAT)",
            value = telemetry.intakeAirTempC?.let { "$it °C" } ?: "-- °C",
            subtitle = "PID 010F (после турбины)",
            icon = Icons.Rounded.Thermostat,
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
          )
          SensorMetricCard(
            title = "Нагрузка / Газ",
            value =
              when {
                telemetry.engineLoadPct != null ->
                  String.format(Locale.US, "%.0f %%", telemetry.engineLoadPct)
                telemetry.throttlePct != null ->
                  String.format(Locale.US, "%.0f %%", telemetry.throttlePct)
                else -> "-- %"
              },
            subtitle =
              if (telemetry.throttlePct != null) {
                String.format(Locale.US, "Педаль: %.0f %%", telemetry.throttlePct)
              } else {
                "PID 0104 / 0111"
              },
            icon = Icons.Rounded.Tune,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 3. MIL / Check Engine Banner (moved below instruments)
    item {
      MilStatusBanner(
        milOn = telemetry.milOn,
        dtcCount = telemetry.ecuDtcCount,
        onOpenDtc = onNavigateToDtc,
      )
    }

    // 4. Connected polling control strip (moved below instruments)
    if (isConnected) {
      val conn = state.connectionStatus as ConnectionStatus.Connected
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (conn.ecuResponding) "Опрос ЭБУ: ${conn.activeProtocol}"
                  else "ЭБУ не отвечает (${conn.activeProtocol})",
                style = MaterialTheme.typography.labelLarge,
                color = if (conn.ecuResponding) diagColors.ok else diagColors.warning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (telemetry.supportedPids.isNotEmpty()) {
                    "Поддержано PID: ${telemetry.supportedPids.size}"
                  } else {
                    "Приоритетный опрос 2.5 TD (010C, 0105, 010B)"
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
              onClick = onTogglePolling,
              modifier = Modifier.testTag("toggle_polling_button"),
            ) {
              Icon(
                imageVector = if (state.isPollingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPollingActive) "Пауза опроса" else "Запустить опрос",
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (state.isPollingActive) "Пауза" else "Опрос")
            }
          }
        }
      }
    }

    // 5. Disconnected / No ECU prompt (moved below instruments)
    item {
      AnimatedVisibility(visible = !isConnected) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(18.dp),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.BluetoothSearching,
                contentDescription = "Ожидание подключения ELM327",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
              Column {
                Text(
                  text = "Сканер ELM327 не подключен",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Подключите адаптер в разъём OBD-II под рулём, включите зажигание (ON) и выберите устройство.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Button(
              onClick = onNavigateToConnection,
              modifier = Modifier.fillMaxWidth().testTag("go_to_connection_button"),
            ) {
              Text("Подключить ELM327")
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(8.dp)) }
  }
}

@Composable
private fun RpmGaugeCard(rpm: Int?, modifier: Modifier = Modifier) {
  val diagColors = LocalDiagColors.current
  val textMeasurer = rememberTextMeasurer()
  val maxRpm = 5000f
  val targetSweep = ((rpm ?: 0).coerceIn(0, 5000) / maxRpm)
  val animatedFraction by
    animateFloatAsState(
      targetValue = targetSweep,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "rpm_arc",
    )

  val activeColor =
    when {
      rpm == null -> diagColors.gaugeTrack
      rpm >= 4200 -> diagColors.fault
      rpm >= 3400 -> diagColors.warning
      else -> diagColors.gaugeAmber
    }

  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  val majorTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
  val minorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
  val redlineColor = diagColors.fault
  val trackColor = diagColors.gaugeTrack

  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ОБОРОТЫ ДВИГАТЕЛЯ",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "PID 010C",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Box(
        modifier = Modifier.size(width = 250.dp, height = 168.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val startAngle = 150f
          val sweepTotal = 240f
          val strokeWidth = 14.dp.toPx()
          val outerInset = 18.dp.toPx()
          val diameter = (size.minDimension - outerInset * 2f).coerceAtLeast(100f)
          val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 12.dp.toPx())
          val arcSize = Size(diameter, diameter)
          val radius = diameter / 2f
          val center = Offset(topLeft.x + radius, topLeft.y + radius)

          // Background track arc
          drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = sweepTotal,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
          )

          // Diesel redline zone (4200..5000 rpm)
          drawArc(
            color = redlineColor.copy(alpha = 0.55f),
            startAngle = startAngle + sweepTotal * (4200f / maxRpm),
            sweepAngle = sweepTotal * (800f / maxRpm),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth * 0.45f, cap = StrokeCap.Butt),
          )

          // Active value arc
          if (rpm != null && animatedFraction > 0f) {
            drawArc(
              color = activeColor,
              startAngle = startAngle,
              sweepAngle = sweepTotal * animatedFraction,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
          }

          // Precision tick marks (every 250 rpm) and numeric labels (0, 1, 2, 3, 4, 5)
          val labelStyle =
            TextStyle(
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.sp,
              color = labelColor,
            )
          val totalSteps = 20 // 5000 / 250
          for (step in 0..totalSteps) {
            val frac = step.toFloat() / totalSteps
            val deg = startAngle + sweepTotal * frac
            val rad = deg * (PI / 180.0)
            val isMajor = step % 4 == 0
            val isMid = step % 2 == 0 && !isMajor
            val isRed = step * 250 >= 4200

            val tickOuter = radius + strokeWidth / 2f + 2.dp.toPx()
            val tickLen =
              when {
                isMajor -> 10.dp.toPx()
                isMid -> 6.dp.toPx()
                else -> 4.dp.toPx()
              }
            val tickInner = tickOuter - tickLen
            val startPt =
              Offset(center.x + (tickInner * cos(rad)).toFloat(), center.y + (tickInner * sin(rad)).toFloat())
            val endPt =
              Offset(center.x + (tickOuter * cos(rad)).toFloat(), center.y + (tickOuter * sin(rad)).toFloat())
            drawLine(
              color =
                when {
                  isRed -> redlineColor
                  isMajor -> majorTickColor
                  else -> minorTickColor
                },
              start = startPt,
              end = endPt,
              strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx(),
              cap = StrokeCap.Round,
            )

            if (isMajor) {
              val text = (step / 4).toString()
              val measured = textMeasurer.measure(text, style = labelStyle)
              val labelRadius = radius - strokeWidth / 2f - 14.dp.toPx()
              val lx = center.x + (labelRadius * cos(rad)).toFloat() - measured.size.width / 2f
              val ly = center.y + (labelRadius * sin(rad)).toFloat() - measured.size.height / 2f
              drawText(
                textLayoutResult = measured,
                color = if (isRed) redlineColor else labelColor,
                topLeft = Offset(lx, ly),
              )
            }
          }

          // Needle indicator tip dot
          if (rpm != null) {
            val angleRad = (startAngle + sweepTotal * animatedFraction) * (PI / 180.0)
            val dotCenter =
              Offset(
                x = center.x + (radius * cos(angleRad)).toFloat(),
                y = center.y + (radius * sin(angleRad)).toFloat(),
              )
            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = dotCenter)
            drawCircle(color = activeColor, radius = 3.dp.toPx(), center = dotCenter)
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(top = 34.dp),
        ) {
          Text(
            text = rpm?.toString() ?: "----",
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            color = if (rpm != null && rpm >= 4200) diagColors.fault else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "об/мин (×1000 шкала)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun BoostGaugeCard(
  telemetry: LiveTelemetry,
  boostUnit: BoostUnit,
  modifier: Modifier = Modifier,
) {
  val diagColors = LocalDiagColors.current
  val mapKpa = telemetry.mapKpa
  val boostBar = telemetry.boostBarGauge

  val fraction =
    when {
      mapKpa == null -> 0f
      else -> ((mapKpa - 50f) / 200f).coerceIn(0f, 1f)
    }
  val animatedFraction by
    animateFloatAsState(
      targetValue = fraction,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "boost_bar",
    )

  val valueDisplay =
    when {
      mapKpa == null -> "--"
      boostUnit == BoostUnit.KPA_ABSOLUTE -> "$mapKpa кПа"
      boostBar != null -> String.format(Locale.US, "%+.2f бар", boostBar)
      else -> "--"
    }

  val isOverboost = (boostBar ?: 0f) > 1.15f
  val scaleLabels =
    if (boostUnit == BoostUnit.KPA_ABSOLUTE) {
      listOf("50", "100", "150", "200", "250")
    } else {
      listOf("-0.5", "0.0", "+0.5", "+1.0", "+1.5")
    }

  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Compress,
            contentDescription = "Давление наддува турбины",
            tint = if (isOverboost) diagColors.fault else diagColors.gaugeCyan,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "НАДДУВ ТУРБИНЫ (MAP)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "PID 010B",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Text(
          text = valueDisplay,
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 32.sp,
          color = if (isOverboost) diagColors.fault else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (mapKpa != null) "MAP: $mapKpa кПа" else "Норма ХХ: ~98–103 кПа",
          fontFamily = MonoFontFamily,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val trackColor = diagColors.gaugeTrack
      val barColor = if (isOverboost) diagColors.fault else diagColors.gaugeCyan
      val overboostBg = diagColors.fault.copy(alpha = 0.25f)
      val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
      Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
        val barHeight = 12.dp.toPx()
        val corner = 6.dp.toPx()
        drawRoundRect(
          color = trackColor,
          size = Size(size.width, barHeight),
          cornerRadius = CornerRadius(corner, corner),
        )
        // Highlight overboost region (> ~215 kPa / +1.15 bar)
        val overStart = size.width * ((215f - 50f) / 200f)
        drawRoundRect(
          color = overboostBg,
          topLeft = Offset(overStart, 0f),
          size = Size(size.width - overStart, barHeight),
          cornerRadius = CornerRadius(corner, corner),
        )
        if (animatedFraction > 0f) {
          drawRoundRect(
            color = barColor,
            size = Size(size.width * animatedFraction, barHeight),
            cornerRadius = CornerRadius(corner, corner),
          )
        }
        // Graduated scale ticks below bar (every 0.25 bar / 25 kPa)
        val segments = 8
        for (i in 0..segments) {
          val x = (size.width * i / segments).coerceIn(1f, size.width - 1f)
          val isMajor = i % 2 == 0
          drawLine(
            color = tickColor,
            start = Offset(x, barHeight + 2.dp.toPx()),
            end = Offset(x, barHeight + if (isMajor) 7.dp.toPx() else 4.dp.toPx()),
            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        scaleLabels.forEach { label ->
          Text(
            text = label,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun MilStatusBanner(
  milOn: Boolean?,
  dtcCount: Int?,
  onOpenDtc: () -> Unit,
) {
  val diagColors = LocalDiagColors.current
  val container =
    when (milOn) {
      true -> diagColors.faultContainer
      false -> diagColors.okContainer
      null -> MaterialTheme.colorScheme.surfaceContainer
    }
  val accent =
    when (milOn) {
      true -> diagColors.fault
      false -> diagColors.ok
      null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = container,
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = "Индикатор Check Engine",
          tint = accent,
          modifier = Modifier.size(24.dp),
        )
        Column {
          Text(
            text =
              when (milOn) {
                true -> "Check Engine (MIL): ГОРИТ"
                false -> "Check Engine (MIL): Погашена"
                null -> "Check Engine (PID 0101): нет данных"
              },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (dtcCount != null) "Кодов ошибок в ЭБУ: $dtcCount"
              else "Откройте «Ошибки» для чтения (03 / 07 / 18)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      FilledTonalButton(
        onClick = onOpenDtc,
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
        modifier = Modifier.testTag("dashboard_open_dtc_button"),
      ) {
        Text("Ошибки")
      }
    }
  }
}

@Composable
private fun SensorMetricCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        color = accentColor,
        maxLines = 1,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
