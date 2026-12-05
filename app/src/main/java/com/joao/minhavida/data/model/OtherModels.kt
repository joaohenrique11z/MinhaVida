package com.joao.minhavida.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val body: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val origin: String = "joao",
    val archived: Boolean = false
)

@Serializable
data class AgendaEvent(
    val id: String,
    val title: String,
    @SerialName("start_at") val startAt: String, // YYYY-MM-DD HH:mm
    @SerialName("end_at") val endAt: String = "",
    val location: String = "",
    @SerialName("reminder_min") val reminderMin: Int = 15,
    val notes: String = "",
    val origin: String = "joao",
    val archived: Boolean = false
)

@Serializable
data class CaptureItem(
    val id: String,
    val text: String,
    val type: String = "ideia", // "ideia" | "insight" | "lembrete"
    val status: String = "novo", // "novo" | "processado" | "arquivado"
    @SerialName("created_at") val createdAt: String = "",
    val origin: String = "joao"
)
