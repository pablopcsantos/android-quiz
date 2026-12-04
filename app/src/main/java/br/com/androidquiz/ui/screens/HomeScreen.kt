package br.com.androidquiz.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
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
import br.com.androidquiz.QuestionBank
import br.com.androidquiz.QuizUiState
import br.com.androidquiz.ui.theme.JetBrainsMono
import br.com.androidquiz.ui.theme.QuizSemanticColors

@Composable
fun BanksHomeContent(
    state: QuizUiState,
    onOpenBank: (QuestionBank) -> Unit,
    onRenameBank: (QuestionBank, String) -> Unit,
    onDeleteBank: (QuestionBank) -> Unit,
    onGoToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var bankToDelete by remember { mutableStateOf<QuestionBank?>(null) }
    var bankToRename by remember { mutableStateOf<QuestionBank?>(null) }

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
                                    "Estudo por questões, sem Internet",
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
            Text(
                "Meus bancos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.catalogWarning != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        state.catalogWarning,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (state.loadingBanks) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Carregando bancos salvos no dispositivo…")
                }
            }
        } else if (state.banks.isEmpty()) {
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
                            "Acesse a aba Configurações para importar um arquivo .json do aparelho ou colar um JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onGoToSettings,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ir para Configurações")
                        }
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
                            IconButton(
                                onClick = { bankToRename = entry },
                                modifier = Modifier.testTag("rename_bank_card_${entry.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Renomear ${entry.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { bankToDelete = entry },
                                modifier = Modifier.testTag("delete_bank_card_${entry.id}")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Excluir ${entry.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Abrir banco",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (summary.favoriteCount > 0 || bankAcc != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                }
                                if (bankAcc != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            "$bankAcc% de acerto",
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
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

    val targetRename = bankToRename
    if (targetRename != null) {
        RenameBankDialog(
            currentName = targetRename.name,
            onDismiss = { bankToRename = null },
            onConfirm = { newName ->
                bankToRename = null
                onRenameBank(targetRename, newName)
            }
        )
    }

    val targetDelete = bankToDelete
    if (targetDelete != null) {
        DeleteBankDialog(
            bankName = targetDelete.name,
            confirmTestTag = "confirm_delete_home_bank_button",
            onDismiss = { bankToDelete = null },
            onConfirm = {
                bankToDelete = null
                onDeleteBank(targetDelete)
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
