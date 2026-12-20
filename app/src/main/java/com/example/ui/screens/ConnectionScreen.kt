package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.obd.BluetoothDeviceItem
import com.example.obd.BoostUnit
import com.example.obd.ConnectionStatus
import com.example.obd.Elm327BluetoothClient
import com.example.obd.ElmProtocol
import com.example.obd.PollingProfile
import com.example.ui.DiagnosticUiState
import com.example.ui.theme.LocalDiagColors
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionScreen(
  state: DiagnosticUiState,
  onPermissionsUpdated: () -> Unit,
  onRefreshDevices: () -> Unit,
  onStartDiscovery: () -> Unit,
  onConnectDevice: (BluetoothDeviceItem) -> Unit,
  onDisconnect: () -> Unit,
  onSelectProtocol: (ElmProtocol) -> Unit,
  onSelectBoostUnit: (BoostUnit) -> Unit,
  onSelectPollingInterval: (Long) -> Unit,
  onToggleSlowTiming: (Boolean) -> Unit,
  onSelectPollingProfile: (PollingProfile) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val diagColors = LocalDiagColors.current
  var showCompatibilityGuide by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
      onPermissionsUpdated()
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Vehicle Hero Banner Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column {
          Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_caravan_banner),
              contentDescription = "Схема Dodge Caravan 1998 2.5 TD VM Motori",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
            )
          }
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Dodge Caravan 1998 • 2.5 TD VM Motori",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Двигатель VM 425 OHV / ЭБУ Bosch MSA 15 • Разъём OBD-II 16-pin (K-Line Pin 7 / J1850 Pin 2)",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            ConnectionStatusBanner(
              status = state.connectionStatus,
              onDisconnect = onDisconnect,
            )
          }
        }
      }
    }

    // Bluetooth Permission / State Card
    if (!state.isBluetoothSupported || !state.hasBluetoothPermission || !state.isBluetoothEnabled) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(18.dp),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.BluetoothDisabled,
                contentDescription = "Статус Bluetooth",
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  when {
                    !state.isBluetoothSupported -> "Bluetooth недоступен на этом устройстве"
                    !state.hasBluetoothPermission -> "Требуется разрешение Bluetooth"
                    else -> "Bluetooth выключен"
                  },
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Text(
              text =
                when {
                  !state.isBluetoothSupported ->
                    "В текущей среде нет адаптера Bluetooth. Вы можете пользоваться справочником кодов ошибок автономно."
                  !state.hasBluetoothPermission ->
                    "Разрешите доступ к Bluetooth-устройствам рядом для поиска и подключения ELM327."
                  else ->
                    "Включите Bluetooth и предварительно выполните сопряжение с ELM327 (обычно PIN-код 1234 или 0000)."
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isBluetoothSupported && !state.hasBluetoothPermission) {
              Button(
                onClick = {
                  permissionLauncher.launch(Elm327BluetoothClient.requiredPermissions())
                },
                modifier = Modifier.fillMaxWidth().testTag("grant_bluetooth_permission_button"),
              ) {
                Text("Разрешить Bluetooth")
              }
            } else if (state.isBluetoothSupported && !state.isBluetoothEnabled) {
              Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                modifier = Modifier.fillMaxWidth().testTag("open_bluetooth_settings_button"),
              ) {
                Text("Открыть настройки Bluetooth")
              }
            }
          }
        }
      }
    }

    // Protocol & Polling Settings Card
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
            text = "Протокол ЭБУ и настройки опроса",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = state.preferences.preferredProtocol.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ElmProtocol.entries.forEach { proto ->
              FilterChip(
                selected = state.preferences.preferredProtocol == proto,
                onClick = { onSelectProtocol(proto) },
                label = { Text(proto.shortName) },
                modifier = Modifier.testTag("protocol_chip_${proto.atCommand.lowercase()}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Медленный тайминг K-Line (ATAT2 + ATST96)",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Улучшает стабильность связи с ЭБУ Bosch 1998 г. на недорогих ELM327.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
              checked = state.preferences.slowKLineTiming,
              onCheckedChange = onToggleSlowTiming,
              modifier = Modifier.testTag("slow_kline_switch"),
            )
          }

          Text(
            text = "Режим опроса шины K-Line",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = state.preferences.pollingProfile.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PollingProfile.entries.forEach { profile ->
              FilterChip(
                selected = state.preferences.pollingProfile == profile,
                onClick = { onSelectPollingProfile(profile) },
                label = { Text(profile.label) },
                modifier = Modifier.testTag("polling_profile_${profile.name.lowercase()}"),
              )
            }
          }

          Text(
            text = "Единицы наддува и пауза цикла",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            BoostUnit.entries.forEach { unit ->
              FilterChip(
                selected = state.preferences.boostUnit == unit,
                onClick = { onSelectBoostUnit(unit) },
                label = { Text(unit.label) },
              )
            }
            listOf(300L to "0.3 сек", 500L to "0.5 сек", 1000L to "1.0 сек").forEach { (ms, lbl) ->
              FilterChip(
                selected = state.preferences.pollingIntervalMs == ms,
                onClick = { onSelectPollingInterval(ms) },
                label = { Text("Пауза $lbl") },
              )
            }
          }
        }
      }
    }

    // ELM327 Devices List Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "АДАПТЕРЫ BLUETOOTH",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onRefreshDevices,
            modifier = Modifier.testTag("refresh_bt_devices_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить список", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Обновить")
          }
          OutlinedButton(
            onClick = onStartDiscovery,
            enabled = state.hasBluetoothPermission && state.isBluetoothEnabled && !state.isDiscovering,
            modifier = Modifier.testTag("scan_bt_devices_button"),
          ) {
            if (state.isDiscovering) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Rounded.Search, contentDescription = "Поиск Bluetooth", modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (state.isDiscovering) "Поиск…" else "Найти")
          }
        }
      }
    }

    if (state.devices.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(18.dp),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Сопряжённые адаптеры не найдены",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Вставьте ELM327 в диагностический разъём, свяжите его в настройках Bluetooth (обычно имя OBDII / V-LINK, пароль 1234) и нажмите «Обновить».",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
              modifier = Modifier.testTag("pair_in_settings_button"),
            ) {
              Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Системный Bluetooth")
            }
          }
        }
      }
    } else {
      items(state.devices, key = { it.address }) { device ->
        val isActive =
          (state.connectionStatus as? ConnectionStatus.Connected)?.deviceAddress == device.address
        DeviceItemCard(
          device = device,
          isConnected = isActive,
          isConnecting = state.connectionStatus is ConnectionStatus.Connecting ||
            state.connectionStatus is ConnectionStatus.Initializing,
          onConnect = { onConnectDevice(device) },
        )
      }
    }

    // Honest ELM327 vs DRB-III guide for 1998 Caravan 2.5 TD VM Motori
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { showCompatibilityGuide = !showCompatibilityGuide }
                .padding(vertical = 4.dp)
                .testTag("drb3_compatibility_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Справка по совместимости",
                tint = diagColors.gaugeCyan,
              )
              Text(
                text = "Важно про ELM327 и DRB-III на 2.5 TD (1998)",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Icon(
              imageVector =
                if (showCompatibilityGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = "Развернуть справку",
            )
          }

          AnimatedVisibility(visible = showCompatibilityGuide) {
            Column(
              modifier = Modifier.padding(top = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "• Почему другие программы (Car Scanner) лагают и врут с температурой: шина ISO 9141-2 1998 г. очень медленная (10.4 кбит/с). Когда сканер опрашивает 15+ PID подряд, буфер ЭБУ не успевает, а отброшенные/сдвинутые байты дают ложные 215°C или скачки скорости. Режим «Быстрый (3 PID)» и фильтрация мусорных ответов в этой программе убирают эти сбои.",
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "• Что видит ELM327 vs DRB-III: ELM327 работает только по линии двигателя (K-Line Pin 7: стандартные PID, Mode 03/07 и KWP Mode 18). Заводская шина Chrysler CCD (контакты 3 и 11 — блоки ABS, Airbag, BCM, тест форсунки №1 и угла опережения) в адаптере ELM327 отсутствует аппаратно — её видит только DRB-III.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "• Замена DRB-III для ошибок двигателя — ключ зажигания: 3 раза за 5 сек включите/выключите зажигание (ON-OFF-ON-OFF-ON без стартера). Выданные 2-значные коды (например 14, 24, 54) сразу расшифруются в разделе «Ошибки».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun ConnectionStatusBanner(
  status: ConnectionStatus,
  onDisconnect: () -> Unit,
) {
  val diagColors = LocalDiagColors.current
  when (status) {
    ConnectionStatus.Disconnected -> {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Статус: Отключено",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(12.dp),
        )
      }
    }
    is ConnectionStatus.Connecting -> {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Text(
            text = "Подключение к ${status.deviceName}…",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
    is ConnectionStatus.Initializing -> {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Text(text = status.stepLabel, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
    is ConnectionStatus.Connected -> {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = if (status.ecuResponding) diagColors.okContainer else diagColors.warningContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (status.ecuResponding) "Подключено: ${status.deviceName}"
                  else "${status.deviceName} (ожидание ЭБУ)",
                style = MaterialTheme.typography.titleMedium,
                color = if (status.ecuResponding) diagColors.ok else diagColors.warning,
              )
              Text(
                text = "${status.adapterVersion} • ${status.activeProtocol}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = onDisconnect,
              modifier = Modifier.testTag("disconnect_elm_button"),
            ) {
              Icon(Icons.Rounded.LinkOff, contentDescription = "Отключить", modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Откл.")
            }
          }
        }
        if (status.isSuspiciousCloneV21) {
          Surface(
            color = diagColors.faultContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Внимание: ваш адаптер определяется как урезанный клон ELM327 v2.1 (отклонил ATAL). " +
                "Именно такие клоны вызывают обрывы и задержки на Chrysler 1998 г. Рекомендуется адаптер v1.5 на чипе PIC18F25K80.",
              style = MaterialTheme.typography.bodyMedium,
              color = diagColors.fault,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
    }
    is ConnectionStatus.Error -> {
      Surface(
        color = diagColors.faultContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Ошибка: ${status.message}",
          style = MaterialTheme.typography.bodyMedium,
          color = diagColors.fault,
          modifier = Modifier.padding(12.dp),
        )
      }
    }
  }
}

@Composable
private fun DeviceItemCard(
  device: BluetoothDeviceItem,
  isConnected: Boolean,
  isConnecting: Boolean,
  onConnect: () -> Unit,
) {
  val diagColors = LocalDiagColors.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector =
            if (isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
          contentDescription = "Устройство Bluetooth",
          tint =
            when {
              isConnected -> diagColors.ok
              device.isLikelyElm -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = device.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            if (device.isLikelyElm) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "ELM327",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = "${device.address}${if (device.isBonded) " • Сопряжено" else " • Найдено"}",
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = onConnect,
        enabled = !isConnecting && !isConnected,
        modifier = Modifier.testTag("connect_device_${device.address}"),
      ) {
        Text(if (isConnected) "Активно" else "Выбрать")
      }
    }
  }
}
