package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.obd.ConnectionStatus
import com.example.obd.DtcEntry
import com.example.obd.DtcSeverity
import com.example.ui.DiagnosticUiState
import com.example.ui.theme.LocalDiagColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun DtcScreen(
  state: DiagnosticUiState,
  onScanDtc: () -> Unit,
  onClearDtc: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  val isConnected = state.connectionStatus is ConnectionStatus.Connected

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      title = { Text("Сбросить ошибки ЭБУ?") },
      text = {
        Text(
          "Команда Mode 04 удалит сохранённые ошибки из памяти ЭБУ и погасит лампу Check Engine. " +
            "Выполняйте сброс при включённом зажигании (ON) и заглушенном двигателе."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirmDialog = false
            onClearDtc()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_clear_dtc_button"),
        ) {
          Text("Сбросить")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirmDialog = false }) { Text("Отмена") }
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Action Controls Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Чтение и сброс ошибок ЭБУ",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Запрашивает стандартные коды (Mode 03 / 07) и расширенную память Bosch KWP (Mode 18).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onScanDtc,
              enabled = isConnected && !state.isScanningDtc && !state.isClearingDtc,
              modifier = Modifier.weight(1f).testTag("scan_dtc_button"),
            ) {
              if (state.isScanningDtc) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.Rounded.Search, contentDescription = "Считать ошибки")
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(if (state.isScanningDtc) "Чтение…" else "Считать")
            }

            OutlinedButton(
              onClick = { showClearConfirmDialog = true },
              enabled = isConnected && !state.isScanningDtc && !state.isClearingDtc,
              modifier = Modifier.weight(1f).testTag("clear_dtc_button"),
            ) {
              if (state.isClearingDtc) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Сбросить ошибки")
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text("Сбросить")
            }
          }

          if (!isConnected) {
            Text(
              text = "Для чтения кодов из автомобиля сначала подключите ELM327 во вкладке «ELM327».",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          state.lastDtcScanMessage?.let { msg ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector =
                    if (state.scannedDtcs.isEmpty()) Icons.Rounded.CheckCircleOutline
                    else Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint =
                    if (state.scannedDtcs.isEmpty()) LocalDiagColors.current.ok
                    else LocalDiagColors.current.warning,
                )
                Text(text = msg, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }
    }

    // Scanned ECU DTC Results
    if (state.scannedDtcs.isNotEmpty()) {
      item {
        Text(
          text = "ОБНАРУЖЕННЫЕ ОШИБКИ (${state.scannedDtcs.size})",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(state.scannedDtcs, key = { "scanned_${it.code}_${it.status.name}" }) { entry ->
        DtcDetailCard(entry = entry)
      }
    }

    // Offline Searchable Reference for Dodge Caravan 2.5 TD VM Motori + DRB-III Blink Codes
    item {
      HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Справочник кодов VM 2.5 TD и DRB-III",
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          text = "Автономная база. Ищите по P-коду (P1391), 2-значному коду ключа (DRB-24, 54) или узлу (форсунка, турбина, CCD).",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          androidx.compose.material3.FilterChip(
            selected = state.dtcSearchQuery.isBlank(),
            onClick = { onSearchQueryChange("") },
            label = { Text("Все коды") },
          )
          androidx.compose.material3.FilterChip(
            selected = state.dtcSearchQuery.equals("DRB-", ignoreCase = true),
            onClick = { onSearchQueryChange("DRB-") },
            label = { Text("Ключ / DRB-III") },
          )
          androidx.compose.material3.FilterChip(
            selected = state.dtcSearchQuery.equals("форсунк", ignoreCase = true),
            onClick = { onSearchQueryChange("форсунк") },
            label = { Text("ТНВД / Форс.") },
          )
        }
        OutlinedTextField(
          value = state.dtcSearchQuery,
          onValueChange = onSearchQueryChange,
          label = { Text("Код (P1391, DRB-24) или симптом") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Поиск кода") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("dtc_search_input"),
        )
      }
    }

    items(state.referenceDtcs, key = { "ref_${it.code}" }) { entry ->
      DtcDetailCard(entry = entry)
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun DtcDetailCard(entry: DtcEntry) {
  val diagColors = LocalDiagColors.current
  val (badgeBg, badgeFg, icon) =
    when (entry.severity) {
      DtcSeverity.CRITICAL ->
        Triple(diagColors.faultContainer, diagColors.fault, Icons.Rounded.ErrorOutline)
      DtcSeverity.WARNING ->
        Triple(diagColors.warningContainer, diagColors.warning, Icons.Rounded.Build)
      DtcSeverity.INFO ->
        Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, Icons.Rounded.Info)
    }

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(16.dp))
              Text(
                text = entry.code,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = badgeFg,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = entry.status.labelRu,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Text(
          text = entry.severity.labelRu,
          style = MaterialTheme.typography.labelSmall,
          color = badgeFg,
        )
      }

      Text(
        text = entry.titleRu,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = entry.descriptionRu,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      entry.vm25HintRu?.let { hint ->
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = "Совет для VM 2.5 TD:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = hint,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}
