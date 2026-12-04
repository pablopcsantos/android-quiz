package br.com.androidquiz.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.androidquiz.QuizUiState
import br.com.androidquiz.ui.theme.JetBrainsMono

@Composable
fun SettingsScreen(
    state: QuizUiState,
    onOpenDevicePicker: () -> Unit,
    onImportPastedJson: (name: String, json: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onExportFullBackupFile: () -> Unit,
    onCopyFullBackupClipboard: () -> Unit,
    onRestoreBackupFile: () -> Unit,
    onRestoreBackupPasted: (String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onExportSingleBank: (bankId: Long, bankName: String, includeProgress: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var pasteBankName by remember { mutableStateOf("") }
    var pasteJsonText by remember { mutableStateOf("") }
    var pasteJsonError by remember { mutableStateOf<String?>(null) }

    var showPasteBackupDialog by remember { mutableStateOf(false) }
    var pasteBackupText by remember { mutableStateOf("") }
    var pasteBackupError by remember { mutableStateOf<String?>(null) }

    val totalAnswers = remember(state.bankSummaries) { state.bankSummaries.values.sumOf { it.answeredCount } }
    val totalFavorites = remember(state.bankSummaries) { state.bankSummaries.values.sumOf { it.favoriteCount } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Subseção: Importação
        Text(
            text = "Importação",
            style = MaterialTheme.typography.titleMedium
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Importar banco de questões", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Adicione novos bancos de questões offline selecionando um arquivo JSON do dispositivo ou colando o conteúdo JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenDevicePicker,
                enabled = !state.importing,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("import_device_button")
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Importar banco JSON do dispositivo")
            }

            OutlinedButton(
                onClick = {
                    pasteJsonError = null
                    showPasteJsonDialog = true
                },
                enabled = !state.importing,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("paste_json_button")
            ) {
                Icon(Icons.Filled.ContentPaste, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Colar JSON")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // Subseção: Backup e exportação
        Text(
            text = "Backup e exportação",
            style = MaterialTheme.typography.titleMedium
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Backup local completo", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Exporte ou restaure todos os seus bancos, respostas, favoritos e simulados em um único arquivo JSON offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${state.banks.size} banco(s) · $totalAnswers resposta(s) · $totalFavorites favorita(s) · ${state.examHistory.size} simulado(s)",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Button(
            onClick = onExportFullBackupFile,
            enabled = state.banks.isNotEmpty() && !state.importing,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("export_full_backup_button")
        ) {
            Icon(Icons.Filled.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Salvar backup completo (.json)")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopyFullBackupClipboard,
                enabled = state.banks.isNotEmpty() && !state.importing,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("copy_backup_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copiar JSON")
            }
            OutlinedButton(
                onClick = onRestoreBackupFile,
                enabled = !state.importing,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("restore_backup_file_button")
            ) {
                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Restaurar")
            }
        }

        OutlinedButton(
            onClick = {
                pasteBackupError = null
                showPasteBackupDialog = true
            },
            enabled = !state.importing,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("paste_backup_button")
        ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Colar JSON de backup")
        }

        if (state.banks.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Exportar banco individual", style = MaterialTheme.typography.titleSmall)

            state.banks.forEach { bank ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(bank.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${bank.count} questões",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onExportSingleBank(bank.id, bank.name, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Questões")
                            }
                            OutlinedButton(
                                onClick = { onExportSingleBank(bank.id, bank.name, true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Com histórico")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasteJsonDialog) {
        AlertDialog(
            onDismissRequest = { showPasteJsonDialog = false },
            title = { Text("Colar banco ou backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pasteBankName,
                        onValueChange = { pasteBankName = it },
                        label = { Text("Nome do banco (opcional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_bank_name_input")
                    )
                    OutlinedTextField(
                        value = pasteJsonText,
                        onValueChange = {
                            pasteJsonText = it
                            pasteJsonError = null
                        },
                        label = { Text("Conteúdo JSON") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_json_input")
                    )
                    if (pasteJsonError != null) {
                        Text(
                            text = pasteJsonError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = pasteJsonText.trim()
                        if (trimmed.isEmpty()) {
                            pasteJsonError = "Cole o JSON antes de importar."
                            return@TextButton
                        }
                        val name = pasteBankName.trim().ifEmpty { "Banco colado" }
                        onImportPastedJson(
                            name,
                            trimmed,
                            {
                                pasteBankName = ""
                                pasteJsonText = ""
                                pasteJsonError = null
                                showPasteJsonDialog = false
                            },
                            { err -> pasteJsonError = err }
                        )
                    },
                    modifier = Modifier.testTag("confirm_paste_json_button")
                ) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showPasteBackupDialog) {
        AlertDialog(
            onDismissRequest = { showPasteBackupDialog = false },
            title = { Text("Restaurar backup colado") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pasteBackupText,
                        onValueChange = {
                            pasteBackupText = it
                            pasteBackupError = null
                        },
                        label = { Text("JSON do backup") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_backup_input")
                    )
                    if (pasteBackupError != null) {
                        Text(
                            pasteBackupError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = pasteBackupText.trim()
                        if (trimmed.isEmpty()) {
                            pasteBackupError = "Cole o JSON de backup."
                            return@TextButton
                        }
                        onRestoreBackupPasted(
                            trimmed,
                            {
                                pasteBackupText = ""
                                pasteBackupError = null
                                showPasteBackupDialog = false
                            },
                            { err -> pasteBackupError = err }
                        )
                    },
                    modifier = Modifier.testTag("confirm_paste_backup_button")
                ) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteBackupDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
