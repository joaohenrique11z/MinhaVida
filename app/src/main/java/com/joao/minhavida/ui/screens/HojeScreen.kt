package com.joao.minhavida.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joao.minhavida.ui.MainViewModel
import com.joao.minhavida.ui.theme.GreenPositive
import com.joao.minhavida.ui.theme.LimeAccent

@Composable
fun HojeScreen(
    vm: MainViewModel,
    onSignInClick: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val finance by vm.financeFile.collectAsState()
    val workouts by vm.workoutsFile.collectAsState()
    val events by vm.events.collectAsState()
    val captures by vm.captures.collectAsState()
    val wishlist by vm.wishlist.collectAsState()
    val email by vm.driveEmail.collectAsState()
    val syncStatus by vm.syncStatus.collectAsState()

    val today = vm.todayIso()
    val todayExpenses = finance.lancamentos.filter { !it.arquivado && !it.isIncome && it.data == today }.sumOf { it.valor }
    val todayWorkouts = workouts.sessoes.filter { it.data == today }
    val newCaptures = captures.filter { it.status == "novo" }
    val upcomingEvents = events.filter { !it.archived && it.startAt >= today }.take(3)
    val belowTargetWishlist = wishlist.filter { it.isBelowTarget }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Minha Vida", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = LimeAccent)
                    Text("Hoje • $today", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.syncAll() }) {
                        Icon(Icons.Default.Sync, contentDescription = "Sincronizar")
                    }
                    AssistChip(
                        onClick = onSignInClick,
                        label = { Text(if (email != null) "Drive OK" else "Conectar Drive") },
                        leadingIcon = {
                            Icon(
                                if (email != null) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (email != null) GreenPositive else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }
            Text(syncStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            SummaryCard(
                title = "Grana hoje",
                value = "R$ %.2f".format(todayExpenses),
                subtitle = "${finance.lancamentos.count { it.data == today }} lançamentos hoje",
                onClick = { onNavigateTab("grana") }
            )
        }

        item {
            SummaryCard(
                title = "Treino de hoje",
                value = if (todayWorkouts.isEmpty()) "Nenhum treino ainda" else todayWorkouts.joinToString { it.rotina },
                subtitle = "${workouts.sessoes.size} sessões registradas no total",
                onClick = { onNavigateTab("treino") }
            )
        }

        item {
            SummaryCard(
                title = "Capturas novas",
                value = "${newCaptures.size} pendentes",
                subtitle = newCaptures.firstOrNull()?.text ?: "Toque em Capturar para anotar em 5s",
                onClick = { onNavigateTab("capturar") }
            )
        }

        item {
            SummaryCard(
                title = "Próximos eventos",
                value = upcomingEvents.firstOrNull()?.title ?: "Agenda livre",
                subtitle = upcomingEvents.firstOrNull()?.startAt ?: "Sem compromissos próximos",
                onClick = { onNavigateTab("agenda") }
            )
        }

        if (belowTargetWishlist.isNotEmpty()) {
            item {
                Card(
                    onClick = { onNavigateTab("wishlist") },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Insight da Wishlist", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("${belowTargetWishlist.size} item(ns) abaixo do seu preço-alvo!")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
