package com.joao.minhavida.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joao.minhavida.data.model.*
import com.joao.minhavida.data.parser.QuickAddParser
import com.joao.minhavida.data.parser.QuickAddResult
import com.joao.minhavida.ui.MainViewModel
import com.joao.minhavida.ui.theme.*
import java.time.LocalDate
import java.util.UUID

@Composable
fun GranaScreen(vm: MainViewModel) {
    val finance by vm.financeFile.collectAsState()
    var selectedMonth by remember { mutableIntStateOf(LocalDate.now().monthValue - 1) }
    var quickText by remember { mutableStateOf("") }
    var quickConfirm by remember { mutableStateOf<QuickAddResult.Success?>(null) }
    var quickError by remember { mutableStateOf<String?>(null) }
    var showAddModal by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSimulator by remember { mutableStateOf(false) }

    val activeEntries = finance.lancamentos.filter { !it.arquivado }
    val monthEntries = activeEntries.filter { (it.mes ?: (it.data.split("-").getOrNull(1)?.toIntOrNull()?.minus(1) ?: selectedMonth)) == selectedMonth }

    val extraIncome = monthEntries.filter { it.isIncome }.sumOf { it.valor }
    val consolidatedIncome = finance.config.salarioMensal + extraIncome
    val monthExpenses = monthEntries.filter { !it.isIncome }.sumOf { it.valor }
    val freeBalance = consolidatedIncome - monthExpenses
    val budgetPct = if (finance.config.limiteMensal > 0) (monthExpenses / finance.config.limiteMensal) * 100.0 else 0.0

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddModal = true }, containerColor = LimeAccent) {
                Icon(Icons.Default.Add, contentDescription = "Novo lançamento")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Grana", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Row {
                        TextButton(onClick = { showSimulator = !showSimulator }) {
                            Text(if (showSimulator) "Ver Extrato" else "Posso Comprar?")
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Configurações")
                        }
                    }
                }
            }

            // Month selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(12) { idx ->
                        FilterChip(
                            selected = selectedMonth == idx,
                            onClick = { selectedMonth = idx },
                            label = { Text(FinanceCategories.months[idx]) }
                        )
                    }
                }
            }

            // Quick-Add Bar
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quickText,
                        onValueChange = { quickText = it; quickError = null },
                        label = { Text("Adição rápida (ex: coxinha 5)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = {
                        when (val res = QuickAddParser.parse(quickText)) {
                            is QuickAddResult.Success -> quickConfirm = res
                            is QuickAddResult.Error -> quickError = res.message
                        }
                    }) { Text("Anotar") }
                }
                quickError?.let { Text(it, color = RedNegative, style = MaterialTheme.typography.bodySmall) }
            }

            if (showSimulator) {
                item {
                    SimulatorCard(
                        activeEntries = activeEntries,
                        monthlyLimit = finance.config.limiteMensal
                    )
                }
            } else {
                // Dashboard cards
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Saldo livre", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "R$ %.2f".format(freeBalance),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (freeBalance >= 0) GreenPositive else RedNegative
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Entradas: R$ %.2f".format(consolidatedIncome), color = GreenPositive, style = MaterialTheme.typography.bodySmall)
                                Text("Saídas: R$ %.2f".format(monthExpenses), color = RedNegative, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (budgetPct / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (budgetPct <= 100.0) GreenPositive else RedNegative
                            )
                            val diff = finance.config.limiteMensal - monthExpenses
                            Text(
                                if (diff >= 0) "Dentro do Budget (folga de R$ %.2f)".format(diff)
                                else "Acima do Budget (+R$ %.2f)".format(-diff),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (diff >= 0) GreenPositive else RedNegative
                            )
                        }
                    }
                }

                item {
                    Text("Lançamentos (${monthEntries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(monthEntries, key = { it.id }) { entry ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.descricao, fontWeight = FontWeight.Bold)
                                val loc = entry.local?.let { " • $it" } ?: ""
                                Text("${entry.categoria}$loc • ${entry.data}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (entry.isIncome) "+R$ %.2f".format(entry.valor) else "R$ %.2f".format(entry.valor),
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.isIncome) GreenPositive else MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(onClick = { vm.deleteFinanceEntry(entry.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = RedNegative)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick-Add Confirmation Dialog
    quickConfirm?.let { res ->
        AlertDialog(
            onDismissRequest = { quickConfirm = null },
            title = { Text("Confirmar lançamento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    res.entries.forEach { e ->
                        val loc = e.local?.let { " [$it]" } ?: ""
                        Text("• ${e.descricao}$loc: R$ %.2f (${e.categoria})".format(e.valor))
                    }
                    res.warning?.let { Text(it, color = OrangeWarning, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addFinanceEntries(res.entries)
                    quickText = ""
                    quickConfirm = null
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { quickConfirm = null }) { Text("Cancelar") } }
        )
    }

    // FinControl "+" Modal
    if (showAddModal) {
        var isIncome by remember { mutableStateOf(false) }
        var desc by remember { mutableStateOf("") }
        var valorStr by remember { mutableStateOf("") }
        var parcelas by remember { mutableIntStateOf(1) }
        var cat by remember { mutableStateOf(FinanceCategories.expense.first()) }

        AlertDialog(
            onDismissRequest = { showAddModal = false },
            title = { Text(if (isIncome) "Nova Entrada" else "Novo Gasto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isIncome, onClick = { isIncome = false; cat = FinanceCategories.expense.first() }, label = { Text("Gasto") })
                        FilterChip(selected = isIncome, onClick = { isIncome = true; cat = FinanceCategories.income.first() }, label = { Text("Entrada") })
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") })
                    OutlinedTextField(value = valorStr, onValueChange = { valorStr = it }, label = { Text("Valor (R$)") })
                    if (!isIncome) {
                        OutlinedTextField(
                            value = parcelas.toString(),
                            onValueChange = { parcelas = (it.toIntOrNull() ?: 1).coerceIn(1, 24) },
                            label = { Text("Parcelas (1-24)") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = valorStr.replace(",", ".").toDoubleOrNull()
                    if (desc.isNotBlank() && v != null && v > 0) {
                        val today = vm.todayIso()
                        if (isIncome || parcelas <= 1) {
                            vm.addFinanceEntries(
                                listOf(
                                    FinanceEntry(
                                        id = UUID.randomUUID().toString().take(8),
                                        descricao = desc.trim(),
                                        valor = v,
                                        categoria = cat,
                                        tipo = if (isIncome) "receita" else "gasto",
                                        data = today,
                                        mes = selectedMonth,
                                        criadoEm = today
                                    )
                                )
                            )
                        } else {
                            val parts = FinanceCalculator.splitInstallments(v, parcelas)
                            val list = parts.mapIndexed { idx, p ->
                                FinanceEntry(
                                    id = UUID.randomUUID().toString().take(8),
                                    descricao = "${desc.trim()} (${idx + 1}/$parcelas)",
                                    valor = p,
                                    categoria = cat,
                                    tipo = "gasto",
                                    data = today,
                                    mes = (selectedMonth + idx) % 12,
                                    valorTotal = v,
                                    parcelas = parcelas,
                                    valorParcela = p,
                                    criadoEm = today
                                )
                            }
                            vm.addFinanceEntries(list)
                        }
                        showAddModal = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAddModal = false }) { Text("Cancelar") } }
        )
    }

    if (showSettings) {
        var sal by remember { mutableStateOf(finance.config.salarioMensal.toString()) }
        var lim by remember { mutableStateOf(finance.config.limiteMensal.toString()) }
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Configurações Financeiras") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sal, onValueChange = { sal = it }, label = { Text("Salário mensal (R$)") })
                    OutlinedTextField(value = lim, onValueChange = { lim = it }, label = { Text("Limite mensal (R$)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = sal.replace(",", ".").toDoubleOrNull() ?: finance.config.salarioMensal
                    val l = lim.replace(",", ".").toDoubleOrNull() ?: finance.config.limiteMensal
                    vm.updateFinanceConfig(s, l)
                    showSettings = false
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SimulatorCard(activeEntries: List<FinanceEntry>, monthlyLimit: Double) {
    var itemName by remember { mutableStateOf("") }
    var totalStr by remember { mutableStateOf("") }
    var installmentsStr by remember { mutableStateOf("3") }
    var startMonth by remember { mutableIntStateOf(LocalDate.now().monthValue - 1) }
    var result by remember { mutableStateOf<FinanceCalculator.SimulationResult?>(null) }

    val monthlyExpenses = remember(activeEntries) {
        activeEntries.filter { !it.isIncome }.groupBy {
            it.mes ?: (it.data.split("-").getOrNull(1)?.toIntOrNull()?.minus(1) ?: 0)
        }.mapValues { (_, list) -> list.sumOf { it.valor } }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Simulador: Posso Comprar?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Nome do item") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = totalStr, onValueChange = { totalStr = it }, label = { Text("Valor total (R$)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = installmentsStr, onValueChange = { installmentsStr = it }, label = { Text("Parcelas (1-24)") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val total = totalStr.replace(",", ".").toDoubleOrNull() ?: return@Button
                    val inst = (installmentsStr.toIntOrNull() ?: 1).coerceIn(1, 24)
                    result = FinanceCalculator.simulatePurchase(total, inst, startMonth, monthlyExpenses, monthlyLimit)
                }) { Text("Simular") }
                TextButton(onClick = { itemName = ""; totalStr = ""; result = null }) { Text("Limpar") }
            }

            result?.let { sim ->
                val bannerColor = if (sim.canBuy) GreenPositive else OrangeWarning
                Text(
                    if (sim.canBuy) "Pode comprar! Seu orçamento aguenta."
                    else "Aperto em ${sim.tightMonths.joinToString { it.monthName }}! Considere adiar ou aumentar parcelas.",
                    color = bannerColor,
                    fontWeight = FontWeight.Bold
                )
                // Stacked Bar Chart with dashed red budget line
                val maxVal = (sim.projections.maxOfOrNull { it.totalProjected } ?: monthlyLimit).coerceAtLeast(monthlyLimit * 1.1)
                Canvas(Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp)) {
                    val barW = size.width / 14f
                    val gap = (size.width - barW * 12) / 13f
                    sim.projections.forEachIndexed { idx, p ->
                        val x = gap + idx * (barW + gap)
                        val existingH = ((p.existingExpenses / maxVal) * size.height).toFloat()
                        val simH = ((p.simulatedInstallment / maxVal) * size.height).toFloat()
                        drawRect(
                            color = GreenPositive,
                            topLeft = Offset(x, size.height - existingH),
                            size = Size(barW, existingH)
                        )
                        if (simH > 0f) {
                            drawRect(
                                color = LilacSim,
                                topLeft = Offset(x, size.height - existingH - simH),
                                size = Size(barW, simH)
                            )
                        }
                    }
                    val limitY = size.height - ((monthlyLimit / maxVal) * size.height).toFloat()
                    drawLine(
                        color = RedNegative,
                        start = Offset(0f, limitY),
                        end = Offset(size.width, limitY),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                }
            }
        }
    }
}
