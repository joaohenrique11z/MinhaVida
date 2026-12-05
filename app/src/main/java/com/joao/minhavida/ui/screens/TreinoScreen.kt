package com.joao.minhavida.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joao.minhavida.data.model.*
import com.joao.minhavida.ui.MainViewModel
import com.joao.minhavida.ui.theme.GreenPositive
import com.joao.minhavida.ui.theme.LimeAccent
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun TreinoScreen(vm: MainViewModel) {
    val workouts by vm.workoutsFile.collectAsState()
    var activeRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var finishedSummary by remember { mutableStateOf<WorkoutSession?>(null) }

    when {
        finishedSummary != null -> {
            val s = finishedSummary!!
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Treino Concluído!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = LimeAccent)
                Spacer(Modifier.height(12.dp))
                Text("Rotina: ${s.rotina}", style = MaterialTheme.typography.titleMedium)
                Text("Duração: ${s.duracaoSeg / 60}m ${s.duracaoSeg % 60}s")
                Text("Volume total: %.1f kg".format(s.volumeTotalKg), fontWeight = FontWeight.Bold)
                if (s.prs.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("PRs: ${s.prs.joinToString(", ")}", color = GreenPositive, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
                Button(onClick = { finishedSummary = null }) { Text("Voltar") }
            }
        }
        activeRoutine != null -> {
            LiveWorkoutView(
                routine = activeRoutine!!,
                previousSessions = workouts.sessoes,
                onFinish = { session ->
                    vm.saveWorkoutSession(session)
                    activeRoutine = null
                    finishedSummary = session
                },
                onCancel = { activeRoutine = null }
            )
        }
        else -> {
            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Treino", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            activeRoutine = WorkoutRoutine(
                                id = "livre",
                                nome = "Treino Livre",
                                exercicios = listOf(RoutineExercise("Supino reto", 3, "normal", 90))
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Iniciar treino vazio")
                    }
                }
                item {
                    Text("Rotinas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(workouts.rotinas, key = { it.id }) { routine ->
                    Card(onClick = { activeRoutine = routine }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(routine.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                routine.exercicios.joinToString(" • ") { "${it.exercicio} (${it.seriesPrevistas}x)" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (workouts.sessoes.isNotEmpty()) {
                    item {
                        Text("Últimas sessões", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(workouts.sessoes.take(5), key = { it.id }) { s ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(s.rotina, fontWeight = FontWeight.Bold)
                                    Text(s.data, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("%.0f kg".format(s.volumeTotalKg), color = LimeAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveWorkoutView(
    routine: WorkoutRoutine,
    previousSessions: List<WorkoutSession>,
    onFinish: (WorkoutSession) -> Unit,
    onCancel: () -> Unit
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var restSeconds by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSec++
            if (restRunning && restSeconds > 0) {
                restSeconds--
                if (restSeconds == 0) restRunning = false
            }
        }
    }

    // Build editable state prefilled from last session
    val exercisesState = remember(routine) {
        routine.exercicios.map { rex ->
            val prevEx = previousSessions.firstOrNull { s -> s.exercicios.any { it.exercicio == rex.exercicio } }
                ?.exercicios?.firstOrNull { it.exercicio == rex.exercicio }
            val sets = List(rex.seriesPrevistas) { idx ->
                val prevSet = prevEx?.series?.getOrNull(idx)
                mutableStateOf(
                    WorkoutSet(
                        tipo = rex.tipoSerie,
                        kg = prevSet?.kg ?: 0.0,
                        reps = prevSet?.reps ?: 10,
                        feita = false
                    )
                )
            }.toMutableStateList()
            rex to sets
        }
    }

    val totalVolume = exercisesState.sumOf { (_, sets) ->
        sets.filter { it.value.feita }.sumOf { it.value.kg * it.value.reps }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(routine.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${elapsedSec / 60}m ${elapsedSec % 60}s • %.0f kg".format(totalVolume), color = LimeAccent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) { Text("Cancelar") }
                Button(onClick = {
                    val sessionExercises = exercisesState.map { (rex, sets) ->
                        SessionExercise(rex.exercicio, sets.map { it.value })
                    }
                    onFinish(
                        WorkoutSession(
                            id = UUID.randomUUID().toString().take(8),
                            data = java.time.LocalDate.now().toString(),
                            rotina = routine.nome,
                            duracaoSeg = elapsedSec,
                            exercicios = sessionExercises,
                            volumeTotalKg = totalVolume
                        )
                    )
                }) { Text("Finalizar") }
            }
        }

        if (restRunning) {
            Card(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Descanso: ${restSeconds}s", fontWeight = FontWeight.Bold)
                    Row {
                        TextButton(onClick = { restSeconds = (restSeconds - 15).coerceAtLeast(0) }) { Text("-15s") }
                        TextButton(onClick = { restSeconds += 15 }) { Text("+15s") }
                        TextButton(onClick = { restRunning = false; restSeconds = 0 }) { Text("Pular") }
                    }
                }
            }
        }

        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(exercisesState) { (rex, sets) ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(rex.exercicio, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        sets.forEachIndexed { idx, setState ->
                            val s = setState.value
                            val rowBg = if (s.feita) GreenPositive.copy(alpha = 0.2f) else Color.Transparent
                            Row(
                                Modifier.fillMaxWidth().background(rowBg, RoundedCornerShape(6.dp)).padding(vertical = 4.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val typeLabel = when (s.tipo) {
                                    "W" -> "W"
                                    "drop" -> "D"
                                    "falha" -> "F"
                                    else -> "${idx + 1}"
                                }
                                Text(
                                    typeLabel,
                                    modifier = Modifier.width(28.dp).clickable {
                                        val next = when (s.tipo) {
                                            "normal" -> "W"
                                            "W" -> "drop"
                                            "drop" -> "falha"
                                            else -> "normal"
                                        }
                                        setState.value = s.copy(tipo = next)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = LimeAccent
                                )
                                OutlinedTextField(
                                    value = if (s.kg == 0.0) "" else s.kg.toString(),
                                    onValueChange = { v -> setState.value = s.copy(kg = v.toDoubleOrNull() ?: 0.0) },
                                    label = { Text("kg") },
                                    modifier = Modifier.width(84.dp),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = s.reps.toString(),
                                    onValueChange = { v -> setState.value = s.copy(reps = v.toIntOrNull() ?: 0) },
                                    label = { Text("reps") },
                                    modifier = Modifier.width(84.dp),
                                    singleLine = true
                                )
                                IconButton(onClick = {
                                    val nowDone = !s.feita
                                    setState.value = s.copy(feita = nowDone)
                                    if (nowDone) {
                                        restSeconds = rex.descansoSeg
                                        restRunning = true
                                    }
                                }) {
                                    Icon(Icons.Default.Check, contentDescription = "Concluir", tint = if (s.feita) GreenPositive else Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
