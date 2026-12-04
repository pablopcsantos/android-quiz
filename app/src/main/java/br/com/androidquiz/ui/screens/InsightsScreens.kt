package br.com.androidquiz.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.androidquiz.FavoriteQuestionItem
import br.com.androidquiz.QuizUiState
import br.com.androidquiz.ui.theme.JetBrainsMono
import br.com.androidquiz.ui.theme.QuizSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: QuizUiState,
    onSelectBankFilter: (Long?) -> Unit,
    onPracticeSpecialty: (subject: String, onlyWrong: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var bankMenuExpanded by remember { mutableStateOf(false) }
    val selectedBankName = remember(state.statsBankFilterId, state.banks) {
        state.banks.firstOrNull { it.id == state.statsBankFilterId }?.name ?: "Todos os bancos"
    }

    val totalQuestions = remember(state.specialtyStats) {
        if (state.statsBankFilterId != null) {
            state.banks.firstOrNull { it.id == state.statsBankFilterId }?.count ?: 0
        } else {
            state.banks.sumOf { it.count }
        }
    }
    val totalAnswered = remember(state.statsBankFilterId, state.bankSummaries) {
        if (state.statsBankFilterId != null) {
            state.bankSummaries[state.statsBankFilterId]?.answeredCount ?: 0
        } else {
            state.bankSummaries.values.sumOf { it.answeredCount }
        }
    }
    val totalCorrect = remember(state.statsBankFilterId, state.bankSummaries) {
        if (state.statsBankFilterId != null) {
            state.bankSummaries[state.statsBankFilterId]?.correctCount ?: 0
        } else {
            state.bankSummaries.values.sumOf { it.correctCount }
        }
    }
    val overallAcc = if (totalAnswered == 0) 0 else ((totalCorrect * 100f) / totalAnswered).toInt()
    val dateFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExposedDropdownMenuBox(
                expanded = bankMenuExpanded,
                onExpandedChange = { bankMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedBankName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Filtrar estatísticas") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bankMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("stats_bank_filter")
                )
                ExposedDropdownMenu(
                    expanded = bankMenuExpanded,
                    onDismissRequest = { bankMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Todos os bancos") },
                        onClick = {
                            onSelectBankFilter(null)
                            bankMenuExpanded = false
                        }
                    )
                    state.banks.forEach { bank ->
                        DropdownMenuItem(
                            text = { Text(bank.name) },
                            onClick = {
                                onSelectBankFilter(bank.id)
                                bankMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatKpiColumn("Aproveitamento", "$overallAcc%", Modifier.weight(1f))
                    StatKpiColumn("Respondidas", "$totalAnswered/$totalQuestions", Modifier.weight(1f))
                    StatKpiColumn("Simulados", "${state.examHistory.size}", Modifier.weight(1f))
                }
            }
        }

        item {
            Text("Desempenho por especialidade", style = MaterialTheme.typography.titleMedium)
        }

        if (state.specialtyStats.isEmpty()) {
            item {
                EmptyPlaceholderCard(
                    icon = Icons.Filled.BarChart,
                    title = "Sem estatísticas disponíveis",
                    subtitle = "Importe um banco e responda questões para acompanhar sua evolução por especialidade."
                )
            }
        } else {
            items(state.specialtyStats, key = { it.subject }) { stat ->
                val accColor = when {
                    stat.answeredCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                    stat.accuracyPercent >= 75 -> QuizSemanticColors.successLight
                    stat.accuracyPercent >= 50 -> QuizSemanticColors.warningLight
                    else -> MaterialTheme.colorScheme.error
                }
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stat.subject,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (stat.answeredCount == 0) "Sem respostas" else "${stat.accuracyPercent}%",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = accColor
                            )
                        }
                        Text(
                            "${stat.answeredCount} de ${stat.totalCount} respondidas · ${stat.correctCount} acertos · ${stat.wrongCount} erros",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { if (stat.answeredCount == 0) 0f else stat.correctCount.toFloat() / stat.answeredCount },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = accColor
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onPracticeSpecialty(stat.subject, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Praticar")
                            }
                            if (stat.wrongCount > 0) {
                                OutlinedButton(
                                    onClick = { onPracticeSpecialty(stat.subject, true) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Erros (${stat.wrongCount})")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.examHistory.isNotEmpty()) {
            item {
                Text(
                    "Simulados cronometrados recentes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(state.examHistory, key = { it.id }) { exam ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.bankName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${exam.correctCount}/${exam.totalQuestions} acertos · ${formatSeconds(exam.elapsedSeconds)} · ${dateFormatter.format(Date(exam.completedAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "${exam.accuracyPercent}%",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteQuestionItem>,
    onOpenFavorite: (FavoriteQuestionItem) -> Unit,
    onRemoveFavorite: (bankId: Long, ordinal: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (favorites.isEmpty()) {
            item {
                EmptyPlaceholderCard(
                    icon = Icons.Filled.Star,
                    title = "Nenhuma questão favoritada",
                    subtitle = "Toque na estrela durante o estudo, simulado ou listagem do banco para salvar questões importantes para revisão."
                )
            }
        } else {
            item {
                Text(
                    "${favorites.size} questão(ões) favorita(s)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(favorites, key = { "${it.bankId}_${it.ordinal}" }) { item ->
                ElevatedCard(
                    onClick = { onOpenFavorite(item) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_item_${item.bankId}_${item.ordinal}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.bankName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "· Nº ${item.question.number}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                item.question.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildString {
                                if (item.question.subjects.isNotEmpty()) append(item.question.subjects.joinToString(", "))
                                if (item.answer != null) {
                                    if (isNotEmpty()) append(" · ")
                                    append(if (item.answer.correct) "Acerto" else "Erro")
                                }
                            }
                            if (meta.isNotEmpty()) {
                                Text(
                                    meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { onRemoveFavorite(item.bankId, item.ordinal) },
                            modifier = Modifier.testTag("remove_fav_${item.bankId}_${item.ordinal}")
                        ) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "Remover dos favoritos",
                                tint = QuizSemanticColors.favoriteGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupScreen(
    state: QuizUiState,
    onExportFullBackupFile: () -> Unit,
    onCopyFullBackupClipboard: () -> Unit,
    onRestoreBackupFile: () -> Unit,
    onRestoreBackupPasted: (String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onExportSingleBank: (bankId: Long, bankName: String, includeProgress: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Backup local completo", style = MaterialTheme.typography.titleMedium)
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
            Text("Exportar banco individual", style = MaterialTheme.typography.titleMedium)

            state.banks.forEach { bank ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(bank.name, fontWeight = FontWeight.SemiBold)
                        Text("${bank.count} questões", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun EmptyPlaceholderCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
