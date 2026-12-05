package com.joao.minhavida.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.joao.minhavida.data.drive.DriveSyncManager
import com.joao.minhavida.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val drive = DriveSyncManager(application)
    private val json = drive.json
    private val saoPauloZone = ZoneId.of("America/Sao_Paulo")

    private val _darkMode = MutableStateFlow(true)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _driveEmail = MutableStateFlow(drive.getAccountEmail())
    val driveEmail: StateFlow<String?> = _driveEmail.asStateFlow()

    private val _syncStatus = MutableStateFlow("Pronto")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    // Modules state
    private val _financeFile = MutableStateFlow(FinanceFile())
    val financeFile: StateFlow<FinanceFile> = _financeFile.asStateFlow()

    private val _workoutsFile = MutableStateFlow(WorkoutsFile())
    val workoutsFile: StateFlow<WorkoutsFile> = _workoutsFile.asStateFlow()

    private val _wishlist = MutableStateFlow<List<WishlistItem>>(emptyList())
    val wishlist: StateFlow<List<WishlistItem>> = _wishlist.asStateFlow()

    private val _notes = MutableStateFlow<List<NoteItem>>(emptyList())
    val notes: StateFlow<List<NoteItem>> = _notes.asStateFlow()

    private val _events = MutableStateFlow<List<AgendaEvent>>(emptyList())
    val events: StateFlow<List<AgendaEvent>> = _events.asStateFlow()

    private val _captures = MutableStateFlow<List<CaptureItem>>(emptyList())
    val captures: StateFlow<List<CaptureItem>> = _captures.asStateFlow()

    init {
        syncAll()
    }

    fun refreshAccount() {
        _driveEmail.value = drive.getAccountEmail()
        syncAll()
    }

    fun toggleDarkMode() {
        _darkMode.value = !_darkMode.value
    }

    fun syncAll() {
        viewModelScope.launch {
            _syncStatus.value = "Sincronizando..."
            // Finanças
            drive.readJsonFromDriveOrCache("financas", "financas.json")?.let { raw ->
                runCatching { json.decodeFromString<FinanceFile>(raw) }
                    .onSuccess { _financeFile.value = it }
            }
            // Academia
            drive.readJsonFromDriveOrCache("academia", "workouts.json")?.let { raw ->
                runCatching { json.decodeFromString<WorkoutsFile>(raw) }
                    .onSuccess { _workoutsFile.value = it }
            }
            // Wishlist
            drive.readJsonFromDriveOrCache("wishlist", "wishlist.json")?.let { raw ->
                runCatching { json.decodeFromString<List<WishlistItem>>(raw) }
                    .onSuccess { _wishlist.value = it }
            }
            // Anotações
            drive.readJsonFromDriveOrCache("anotacoes", "notes.json")?.let { raw ->
                runCatching { json.decodeFromString<List<NoteItem>>(raw) }
                    .onSuccess { _notes.value = it }
            }
            // Agenda
            drive.readJsonFromDriveOrCache("agenda", "events.json")?.let { raw ->
                runCatching { json.decodeFromString<List<AgendaEvent>>(raw) }
                    .onSuccess { _events.value = it }
            }
            // Capturas
            drive.readJsonFromDriveOrCache("capturas", "captures.json")?.let { raw ->
                runCatching { json.decodeFromString<List<CaptureItem>>(raw) }
                    .onSuccess { _captures.value = it }
            }
            _syncStatus.value = if (drive.isSignedIn()) "Drive conectado" else "Modo local (cache)"
        }
    }

    fun todayIso(): String = LocalDate.now(saoPauloZone).format(DateTimeFormatter.ISO_LOCAL_DATE)

    // --- Finanças ---
    fun addFinanceEntries(entries: List<FinanceEntry>) {
        val current = _financeFile.value
        val updated = current.copy(lancamentos = entries + current.lancamentos)
        _financeFile.value = updated
        persistFinance(updated)
    }

    fun updateFinanceEntry(entry: FinanceEntry) {
        val current = _financeFile.value
        val updated = current.copy(
            lancamentos = current.lancamentos.map { if (it.id == entry.id) entry else it }
        )
        _financeFile.value = updated
        persistFinance(updated)
    }

    fun deleteFinanceEntry(id: String) {
        val current = _financeFile.value
        val updated = current.copy(
            lancamentos = current.lancamentos.filterNot { it.id == id }
        )
        _financeFile.value = updated
        persistFinance(updated)
    }

    fun updateFinanceConfig(salario: Double, limite: Double) {
        val current = _financeFile.value
        val updated = current.copy(
            config = current.config.copy(salarioMensal = salario, limiteMensal = limite)
        )
        _financeFile.value = updated
        persistFinance(updated)
    }

    private fun persistFinance(file: FinanceFile) {
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("financas", "financas.json", json.encodeToString(file))
        }
    }

    // --- Academia ---
    fun saveWorkoutSession(session: WorkoutSession) {
        val current = _workoutsFile.value
        val updated = current.copy(sessoes = listOf(session) + current.sessoes)
        _workoutsFile.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("academia", "workouts.json", json.encodeToString(updated))
        }
    }

    // --- Wishlist ---
    fun addWishlistItem(item: WishlistItem) {
        val updated = listOf(item) + _wishlist.value
        _wishlist.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("wishlist", "wishlist.json", json.encodeToString(updated))
        }
    }

    fun updateWishlistStatus(id: String, newStatus: String) {
        val updated = _wishlist.value.map { if (it.id == id) it.copy(status = newStatus) else it }
        _wishlist.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("wishlist", "wishlist.json", json.encodeToString(updated))
        }
    }

    // --- Notas ---
    fun addNote(title: String, body: String, tags: List<String>) {
        val now = todayIso()
        val note = NoteItem(
            id = UUID.randomUUID().toString().take(8),
            title = title,
            body = body,
            tags = tags,
            createdAt = now,
            updatedAt = now
        )
        val updated = listOf(note) + _notes.value
        _notes.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("anotacoes", "notes.json", json.encodeToString(updated))
        }
    }

    fun togglePinNote(id: String) {
        val updated = _notes.value.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        _notes.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("anotacoes", "notes.json", json.encodeToString(updated))
        }
    }

    // --- Agenda ---
    fun addEvent(title: String, startAt: String, location: String, notes: String) {
        val ev = AgendaEvent(
            id = UUID.randomUUID().toString().take(8),
            title = title,
            startAt = startAt,
            location = location,
            notes = notes
        )
        val updated = (listOf(ev) + _events.value).sortedBy { it.startAt }
        _events.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("agenda", "events.json", json.encodeToString(updated))
        }
    }

    // --- Capturas ---
    fun addCapture(text: String, type: String) {
        val cap = CaptureItem(
            id = UUID.randomUUID().toString().take(8),
            text = text,
            type = type,
            status = "novo",
            createdAt = todayIso()
        )
        val updated = listOf(cap) + _captures.value
        _captures.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("capturas", "captures.json", json.encodeToString(updated))
        }
    }

    fun updateCaptureStatus(id: String, status: String) {
        val updated = _captures.value.map { if (it.id == id) it.copy(status = status) else it }
        _captures.value = updated
        viewModelScope.launch {
            drive.writeJsonToDriveAndCache("capturas", "captures.json", json.encodeToString(updated))
        }
    }
}
