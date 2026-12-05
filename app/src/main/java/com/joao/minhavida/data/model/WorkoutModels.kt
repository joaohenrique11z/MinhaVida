package com.joao.minhavida.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RoutineExercise(
    val exercicio: String,
    @SerialName("series_previstas") val seriesPrevistas: Int = 3,
    @SerialName("tipo_serie") val tipoSerie: String = "normal",
    @SerialName("descanso_seg") val descansoSeg: Int = 90,
    val nota: String = ""
)

@Serializable
data class WorkoutRoutine(
    val id: String,
    val nome: String,
    val exercicios: List<RoutineExercise> = emptyList()
)

@Serializable
data class WorkoutSet(
    val tipo: String = "normal", // "W" (aquecimento), "normal", "drop", "falha"
    val kg: Double = 0.0,
    val reps: Int = 0,
    val feita: Boolean = false
)

@Serializable
data class SessionExercise(
    val exercicio: String,
    val series: List<WorkoutSet> = emptyList()
)

@Serializable
data class WorkoutSession(
    val id: String,
    val data: String, // YYYY-MM-DD
    val rotina: String,
    @SerialName("duracao_seg") val duracaoSeg: Long = 0,
    val exercicios: List<SessionExercise> = emptyList(),
    @SerialName("volume_total_kg") val volumeTotalKg: Double = 0.0,
    val prs: List<String> = emptyList()
)

@Serializable
data class WorkoutsFile(
    val rotinas: List<WorkoutRoutine> = defaultRoutines(),
    val sessoes: List<WorkoutSession> = emptyList()
) {
    companion object {
        fun defaultRoutines() = listOf(
            WorkoutRoutine(
                id = "peito-triceps",
                nome = "Peito e tríceps",
                exercicios = listOf(
                    RoutineExercise("Supino reto", 4, "normal", 90),
                    RoutineExercise("Supino inclinado halteres", 3, "normal", 90),
                    RoutineExercise("Crucifixo máquina", 3, "normal", 60),
                    RoutineExercise("Tríceps corda", 3, "normal", 60)
                )
            ),
            WorkoutRoutine(
                id = "costas-biceps",
                nome = "Costas e bíceps",
                exercicios = listOf(
                    RoutineExercise("Puxada frontal", 4, "normal", 90),
                    RoutineExercise("Remada curvada", 3, "normal", 90),
                    RoutineExercise("Rosca direta", 3, "normal", 60)
                )
            ),
            WorkoutRoutine(
                id = "pernas-abdomen",
                nome = "Pernas e abdômen",
                exercicios = listOf(
                    RoutineExercise("Agachamento livre", 4, "normal", 120),
                    RoutineExercise("Leg press 45", 3, "normal", 90),
                    RoutineExercise("Cadeira extensora", 3, "normal", 60),
                    RoutineExercise("Abdominal supra", 3, "normal", 45)
                )
            )
        )
    }
}
