package com.joao.minhavida.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joao.minhavida.data.model.WishlistItem
import com.joao.minhavida.ui.MainViewModel
import com.joao.minhavida.ui.theme.GreenPositive
import com.joao.minhavida.ui.theme.LimeAccent
import com.joao.minhavida.ui.theme.RedNegative
import java.util.UUID

@Composable
fun NotasScreen(vm: MainViewModel) {
    val notes by vm.notes.collectAsState()
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = notes.filter { !it.archived }.filter {
        query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true) ||
            it.tags.any { t -> t.contains(query, true) }
    }.sortedByDescending { it.pinned }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = LimeAccent) {
                Icon(Icons.Default.Add, contentDescription = "Nova nota")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            Text("Anotações", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar por palavra ou tag") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { note ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { vm.togglePinNote(note.id) }) {
                                    Icon(Icons.Default.PushPin, contentDescription = "Fixar", tint = if (note.pinned) LimeAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (note.body.isNotBlank()) Text(note.body, style = MaterialTheme.typography.bodyMedium)
                            if (note.tags.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(note.tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.labelSmall, color = LimeAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nova Nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Conteúdo") }, minLines = 3)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (separadas por vírgula)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        vm.addNote(title.trim(), body.trim(), tags.split(",").map { it.trim() }.filter { it.isNotBlank() })
                        showAdd = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun CapturarScreen(vm: MainViewModel) {
    val captures by vm.captures.collectAsState()
    var text by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("ideia") }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Captura Rápida (5s)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ideia", "insight", "lembrete").forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.replaceFirstChar { it.uppercase() }) })
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Digite sua ideia, insight ou lembrete...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (text.isNotBlank()) {
                    vm.addCapture(text.trim(), type)
                    text = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar em 1 toque") }

        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(captures.filter { it.status != "arquivado" }, key = { it.id }) { cap ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("[${cap.type.uppercase()}] • ${cap.createdAt}", style = MaterialTheme.typography.labelSmall, color = LimeAccent)
                            Text(cap.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { vm.updateCaptureStatus(cap.id, "arquivado") }) { Text("Arquivar") }
                    }
                }
            }
        }
    }
}

@Composable
fun WishlistScreen(vm: MainViewModel) {
    val items by vm.wishlist.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = LimeAccent) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar item")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            Text("Wishlist", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (item.isBelowTarget) {
                                    AssistChip(onClick = {}, label = { Text("Abaixo do alvo!", color = GreenPositive) })
                                }
                            }
                            Text("Cor: ${item.cor.ifBlank { "—" }} • Tam: ${item.tamanho.ifBlank { "—" }} • Alvo: R$ ${item.precoAlvo ?: "—"}",
                                style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            if (item.precos == null) {
                                Text("Pesquisando os preços…", style = MaterialTheme.typography.labelMedium, color = LimeAccent)
                            } else {
                                val min = item.precos.menorPreco
                                val best = item.precos.melhorOferta
                                val stock = when (best?.emEstoqueTamanho) {
                                    true -> "Em estoque"
                                    false -> "Sem estoque"
                                    null -> "não confirmado"
                                }
                                Text("Menor: R$ ${min ?: "—"} (${best?.loja ?: "—"}) • Estoque: $stock", style = MaterialTheme.typography.bodyMedium)
                                if (best?.link?.contains("outletcent.shop", true) == true) {
                                    Text("AVISO: Loja não confiável!", color = RedNegative, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var nome by remember { mutableStateOf("") }
        var cor by remember { mutableStateOf("") }
        var tamanho by remember { mutableStateOf("") }
        var categoria by remember { mutableStateOf("tenis") }
        var alvo by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Novo item na Wishlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nome, onValueChange = { nome = it }, label = { Text("Nome (ex: Tênis Nike)") })
                    OutlinedTextField(value = categoria, onValueChange = { categoria = it }, label = { Text("Categoria (tenis, roupa, outros)") })
                    OutlinedTextField(value = cor, onValueChange = { cor = it }, label = { Text("Cor (obrigatória p/ tênis/roupa)") })
                    OutlinedTextField(value = tamanho, onValueChange = { tamanho = it }, label = { Text("Tamanho") })
                    OutlinedTextField(value = alvo, onValueChange = { alvo = it }, label = { Text("Preço-alvo (R$)") })
                    errorMsg?.let { Text(it, color = RedNegative, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val isWearable = categoria.lowercase() in listOf("tenis", "tênis", "roupa", "calcado", "calçado")
                    if (nome.isBlank()) {
                        errorMsg = "Informe o nome."
                    } else if (isWearable && cor.isBlank()) {
                        errorMsg = "Cor é obrigatória para tênis/roupa!"
                    } else {
                        vm.addWishlistItem(
                            WishlistItem(
                                id = UUID.randomUUID().toString().take(8),
                                nome = nome.trim(),
                                cor = cor.trim(),
                                tamanho = tamanho.trim(),
                                categoria = categoria.trim(),
                                precoAlvo = alvo.replace(",", ".").toDoubleOrNull(),
                                criadoEm = vm.todayIso()
                            )
                        )
                        showAdd = false
                    }
                }) { Text("Adicionar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun AgendaScreen(vm: MainViewModel) {
    val events by vm.events.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = LimeAccent) {
                Icon(Icons.Default.Add, contentDescription = "Novo evento")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            Text("Agenda", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events.filter { !it.archived }, key = { it.id }) { ev ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${ev.startAt} • ${ev.location.ifBlank { "Sem local" }}", style = MaterialTheme.typography.bodySmall, color = LimeAccent)
                            if (ev.notes.isNotBlank()) Text(ev.notes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var startAt by remember { mutableStateOf("${vm.todayIso()} 14:00") }
        var location by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Novo Evento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") })
                    OutlinedTextField(value = startAt, onValueChange = { startAt = it }, label = { Text("Data e hora (YYYY-MM-DD HH:mm)") })
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Local") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        vm.addEvent(title.trim(), startAt.trim(), location.trim(), "")
                        showAdd = false
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
        )
    }
}
