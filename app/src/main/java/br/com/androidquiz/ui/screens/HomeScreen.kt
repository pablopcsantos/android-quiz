package br.com.androidquiz.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.androidquiz.BankProgressSummary
import br.com.androidquiz.BundledTestBank
import br.com.androidquiz.QuestionBank
import br.com.androidquiz.QuizUiState
import br.com.androidquiz.ui.theme.JetBrainsMono
import br.com.androidquiz.ui.theme.QuizSemanticColors

@Composable
fun BanksHomeContent(
    state: QuizUiState,
    onOpenDevicePicker: () -> Unit,
    onImportBundledBank: (BundledTestBank) -> Unit,
    onImportPastedJson: (name: String, json: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onOpenBank: (QuestionBank) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTestBanksDialog by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var pasteBankName by remember { mutableStateOf("") }
    var pasteJsonText by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }

    val totalQuestions = remember(state.banks) { state.banks.sumOf { it.count } }
    val totalAnswered = remember(state.bankSummaries) { state.bankSummaries.values.sumOf { it.answeredCount } }
    val totalCorrect = remember(state.bankSummaries) { state.bankSummaries.values.sumOf { it.correctCount } }
    val totalFavorites = remember(state.bankSummaries) { state.bankSummaries.values.sumOf { it.favoriteCount } }
    val accuracy = if (totalAnswered == 0) 0 else ((totalCorrect * 100f) / totalAnswered).toInt()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Estudo offline de residência",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "${state.banks.size} banco(s) · $totalQuestions questões",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "$accuracy%",
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HomeMetricPill(
                                label = "Respondidas",
                                value = "$totalAnswered",
                                modifier = Modifier.weight(1f)
                            )
                            HomeMetricPill(
                                label = "Acertos",
                                value = "$totalCorrect",
                                modifier = Modifier.weight(1f)
                            )
                            HomeMetricPill(
                                label = "Favoritas",
                                value = "$totalFavorites",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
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
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.bundledTestBanks.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showTestBanksDialog = true },
                        enabled = !state.importing,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("import_test_bank_button")
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Banco de teste", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = {
                        pasteError = null
                        showPasteJsonDialog = true
                    },
                    enabled = !state.importing,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("paste_json_button")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Colar JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text(
                "Meus bancos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.banks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Quiz,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Nenhum banco importado", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Selecione um arquivo .json do aparelho, carregue um banco de teste ou cole um JSON acima.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.banks, key = { it.id }) { entry ->
                val summary = state.bankSummaries[entry.id]
                    ?: BankProgressSummary(entry.id, 0, 0, 0, 0)
                val progress = if (entry.count == 0) 0f else (summary.answeredCount.toFloat() / entry.count).coerceIn(0f, 1f)
                val bankAcc = if (summary.answeredCount == 0) null else ((summary.correctCount * 100f) / summary.answeredCount).toInt()

                ElevatedCard(
                    onClick = { onOpenBank(entry) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_card_${entry.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${entry.count} questões · ${summary.answeredCount} respondidas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (summary.favoriteCount > 0) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Favoritas",
                                            tint = QuizSemanticColors.favoriteGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "${summary.favoriteCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMono
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            if (bankAcc != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        "$bankAcc%",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Abrir banco",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showTestBanksDialog) {
        AlertDialog(
            onDismissRequest = { showTestBanksDialog = false },
            title = { Text("Carregar banco de teste") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Escolha um banco incluído para testar no simulador:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.bundledTestBanks.forEach { item ->
                        OutlinedCard(
                            onClick = {
                                showTestBanksDialog = false
                                onImportBundledBank(item)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bundled_bank_${item.assetPath}")
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(item.displayName, fontWeight = FontWeight.SemiBold)
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTestBanksDialog = false }) { Text("Fechar") }
            }
        )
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
                            pasteError = null
                        },
                        label = { Text("Conteúdo JSON") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_json_input")
                    )
                    if (pasteError != null) {
                        Text(
                            pasteError.orEmpty(),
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
                            pasteError = "Cole o conteúdo JSON antes de importar."
                            return@TextButton
                        }
                        val name = pasteBankName.trim().ifEmpty { "Banco colado" }
                        onImportPastedJson(
                            name,
                            trimmed,
                            {
                                pasteBankName = ""
                                pasteJsonText = ""
                                pasteError = null
                                showPasteJsonDialog = false
                            },
                            { err -> pasteError = err }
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
}

@Composable
private fun HomeMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
