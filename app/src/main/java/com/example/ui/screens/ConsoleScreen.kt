package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.obd.ConsoleDirection
import com.example.ui.DiagnosticUiState
import com.example.ui.theme.LocalDiagColors
import com.example.ui.theme.MonoFontFamily

private val quickCommands =
  listOf(
    "ATZ" to "ATZ (Сброс)",
    "ATI" to "ATI (Чип)",
    "ATRV" to "ATRV (Вольт)",
    "ATDP" to "ATDP (Протокол)",
    "ATPC" to "ATPC (Закрыть шину)",
    "ATSP0" to "ATSP0 (Авто)",
    "ATSP3" to "ATSP3 (ISO9141)",
    "ATSP4" to "ATSP4 (KWP 5b)",
    "0100" to "0100 (PIDs)",
    "010C" to "010C (Обороты)",
    "0105" to "0105 (ОЖ)",
    "010B" to "010B (Наддув)",
    "010D" to "010D (Скорость)",
    "03" to "03 (Ошибки)",
    "1800FF00" to "1800FF00 (KWP18)",
  )

@Composable
fun ConsoleScreen(
  state: DiagnosticUiState,
  onSendCommand: (String) -> Unit,
  onClearConsole: () -> Unit,
  onToggleLogPolling: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var commandInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val diagColors = LocalDiagColors.current

  LaunchedEffect(state.consoleLogs.size) {
    if (state.consoleLogs.isNotEmpty()) {
      listState.animateScrollToItem(state.consoleLogs.lastIndex)
    }
  }

  Column(
    modifier = modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(text = "AT / OBD-II Терминал", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "Прямые команды ELM327 для отладки 2.5 TD",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      androidx.compose.material3.FilterChip(
        selected = state.logPollingToConsole,
        onClick = onToggleLogPolling,
        label = { Text("Лог опроса") },
        modifier = Modifier.testTag("toggle_polling_log_chip"),
      )
      IconButton(
        onClick = onClearConsole,
        modifier = Modifier.testTag("clear_console_button"),
      ) {
        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Очистить терминал")
      }
    }

    // Quick preset chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      quickCommands.forEach { (cmd, label) ->
        AssistChip(
          onClick = { onSendCommand(cmd) },
          label = { Text(label, fontFamily = MonoFontFamily) },
          modifier = Modifier.testTag("quick_cmd_${cmd.lowercase()}"),
        )
      }
    }

    // Log Window
    Surface(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      shape = RoundedCornerShape(16.dp),
      tonalElevation = 2.dp,
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(state.consoleLogs, key = { it.id }) { entry ->
          val prefix =
            when (entry.direction) {
              ConsoleDirection.TX -> "TX >"
              ConsoleDirection.RX -> "RX <"
              ConsoleDirection.SYSTEM -> "SYS "
            }
          val lineColor =
            when (entry.direction) {
              ConsoleDirection.TX -> MaterialTheme.colorScheme.primary
              ConsoleDirection.RX -> diagColors.ok
              ConsoleDirection.SYSTEM -> MaterialTheme.colorScheme.secondary
            }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "${entry.timestamp} $prefix",
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.labelSmall,
              color = lineColor,
            )
            Text(
              text = entry.text,
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Command input bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = commandInput,
        onValueChange = { commandInput = it },
        label = { Text("Команда (напр. ATSP3, 010C)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Send,
          ),
        keyboardActions =
          KeyboardActions(
            onSend = {
              if (commandInput.isNotBlank()) {
                onSendCommand(commandInput)
                commandInput = ""
              }
            }
          ),
        modifier = Modifier.weight(1f).testTag("console_command_input"),
      )
      Button(
        onClick = {
          if (commandInput.isNotBlank()) {
            onSendCommand(commandInput)
            commandInput = ""
          }
        },
        modifier = Modifier.height(54.dp).testTag("console_send_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить команду")
        Spacer(modifier = Modifier.width(4.dp))
        Text("Пуск")
      }
    }
  }
}
