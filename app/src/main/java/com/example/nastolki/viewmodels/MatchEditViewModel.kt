package com.example.nastolki.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nastolki.models.Game
import com.example.nastolki.models.Match
import com.example.nastolki.models.MatchParticipantInput
import com.example.nastolki.models.MatchPlayerCrossRef
import com.example.nastolki.models.Player
import com.example.nastolki.repository.GameRepository
import com.example.nastolki.utils.MatchField
import com.example.nastolki.utils.MatchFormValidator
import com.example.nastolki.utils.ValidationError
import kotlinx.coroutines.launch

/**
 * Состояние формы партии: выбранная игра, дата, длительность, состав
 * участников с очками и отметкой победителя.
 *
 * Методы изменения состава принимают текущий список из формы: так уже
 * введённые очки не теряются, когда пользователь добавляет или убирает
 * участника.
 */
class MatchEditViewModel(
    private val repository: GameRepository,
    private val matchId: Long
) : ViewModel() {

    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        object Saved : SaveState()
        object Failed : SaveState()
    }

    val isNewMatch: Boolean get() = matchId == 0L

    private val _games = MutableLiveData<List<Game>>(emptyList())
    val games: LiveData<List<Game>> = _games

    private val _participants = MutableLiveData<List<MatchParticipantInput>>(emptyList())
    val participants: LiveData<List<MatchParticipantInput>> = _participants

    private val _selectedGameId = MutableLiveData(0L)
    val selectedGameId: LiveData<Long> = _selectedGameId

    private val _dateMillis = MutableLiveData(System.currentTimeMillis())
    val dateMillis: LiveData<Long> = _dateMillis

    private val _durationText = MutableLiveData("")
    val durationText: LiveData<String> = _durationText

    private val _notesText = MutableLiveData("")
    val notesText: LiveData<String> = _notesText

    private val _fieldErrors = MutableLiveData<Map<MatchField, ValidationError>>(emptyMap())
    val fieldErrors: LiveData<Map<MatchField, ValidationError>> = _fieldErrors

    private val _saveState = MutableLiveData<SaveState>(SaveState.Idle)
    val saveState: LiveData<SaveState> = _saveState

    private val _deleted = MutableLiveData(false)
    val deleted: LiveData<Boolean> = _deleted

    private var allPlayers: List<Player> = emptyList()
    private var loadedMatch: Match? = null

    /** Игроки, которых ещё нет в составе партии. */
    fun availablePlayers(current: List<MatchParticipantInput>): List<Player> =
        allPlayers.filter { player -> current.none { it.playerId == player.id } }

    init {
        viewModelScope.launch {
            try {
                val games = repository.getAllGames()
                allPlayers = repository.getPlayers()
                if (isNewMatch) prepareNewMatch() else loadExistingMatch()
                // Для новой партии выбираем первую игру, чтобы Spinner и
                // состояние формы совпадали с самого начала.
                if (_selectedGameId.value == 0L) {
                    games.firstOrNull()?.let { selectGame(it.id) }
                }
                _games.value = games
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось открыть форму партии", e)
            }
        }
    }

    /** Новая партия: владелец приложения сразу в составе. */
    private fun prepareNewMatch() {
        val owner = allPlayers.firstOrNull { it.isCurrentUser } ?: return
        _participants.value = listOf(MatchParticipantInput(owner.id, owner.name))
    }

    private suspend fun loadExistingMatch() {
        val match = repository.getMatch(matchId) ?: return
        loadedMatch = match
        _selectedGameId.value = match.gameId
        _dateMillis.value = match.dateMillis
        _durationText.value = match.durationMinutes.toString()
        _notesText.value = match.notes
        _participants.value = repository.getParticipants(matchId).map { row ->
            MatchParticipantInput(
                playerId = row.playerId,
                playerName = row.playerName,
                score = row.score.toString(),
                isWinner = row.isWinner
            )
        }
    }

    /**
     * Выбор игры. Для новой партии длительность подставляется из средней
     * длительности этой игры — чаще всего её и не надо менять.
     */
    fun selectGame(gameId: Long) {
        if (_selectedGameId.value == gameId) return
        _selectedGameId.value = gameId
        if (_durationText.value.isNullOrBlank()) {
            val game = _games.value?.firstOrNull { it.id == gameId }
            if (game != null) _durationText.value = game.durationMinutes.toString()
        }
    }

    fun setDate(millis: Long) {
        _dateMillis.value = millis
    }

    fun addParticipant(current: List<MatchParticipantInput>, player: Player) {
        if (current.any { it.playerId == player.id }) return
        _participants.value = current + MatchParticipantInput(player.id, player.name)
    }

    /** Создаёт нового игрока в базе и сразу добавляет его в состав партии. */
    fun addNewPlayer(current: List<MatchParticipantInput>, name: String) {
        viewModelScope.launch {
            try {
                val player = repository.createPlayer(name)
                allPlayers = allPlayers + player
                addParticipant(current, player)
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось добавить игрока", e)
                _saveState.value = SaveState.Failed
            }
        }
    }

    fun removeParticipant(current: List<MatchParticipantInput>, playerId: Long) {
        _participants.value = current.filterNot { it.playerId == playerId }
    }

    fun save(durationText: String, notes: String, participants: List<MatchParticipantInput>) {
        val gameId = _selectedGameId.value ?: 0L
        val errors = MatchFormValidator.validate(gameId, durationText, participants)
        _fieldErrors.value = errors
        if (errors.isNotEmpty()) return

        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val match = Match(
                    id = matchId,
                    gameId = gameId,
                    dateMillis = _dateMillis.value ?: System.currentTimeMillis(),
                    durationMinutes = durationText.trim().toInt(),
                    notes = notes.trim()
                )
                val refs = participants.map { participant ->
                    MatchPlayerCrossRef(
                        matchId = matchId,
                        playerId = participant.playerId,
                        score = MatchFormValidator.parseScore(participant.score) ?: 0,
                        isWinner = participant.isWinner
                    )
                }
                repository.saveMatch(match, refs)
                _saveState.value = SaveState.Saved
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось сохранить партию", e)
                _saveState.value = SaveState.Failed
            }
        }
    }

    fun deleteMatch() {
        val match = loadedMatch ?: return
        viewModelScope.launch {
            try {
                repository.deleteMatch(match)
                _deleted.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось удалить партию", e)
                _saveState.value = SaveState.Failed
            }
        }
    }

    fun onSaveStateHandled() {
        _saveState.value = SaveState.Idle
    }

    private companion object {
        const val TAG = "MatchEditViewModel"
    }
}
