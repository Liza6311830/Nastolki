package com.example.nastolki.ui.matches

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.databinding.DialogNewPlayerBinding
import com.example.nastolki.databinding.FragmentMatchEditBinding
import com.example.nastolki.databinding.ItemParticipantInputBinding
import com.example.nastolki.models.Game
import com.example.nastolki.models.MatchParticipantInput
import com.example.nastolki.utils.DateUtils
import com.example.nastolki.utils.MatchField
import com.example.nastolki.utils.MatchFormValidator
import com.example.nastolki.utils.ValidationError
import com.example.nastolki.viewmodels.MatchEditViewModel
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.snackbar.Snackbar
import java.util.Calendar

/**
 * Форма записи результата партии: игра, дата, длительность, состав
 * участников с очками и отметкой победителя.
 *
 * Строки участников не в RecyclerView, а добавляются в обычный контейнер:
 * их единицы, зато введённые очки не теряются при переиспользовании строк.
 * Очки и победитель читаются из полей в момент сохранения и при изменении
 * состава — поэтому набранный текст не пропадает.
 */
class MatchEditFragment : Fragment() {

    private var _binding: FragmentMatchEditBinding? = null
    private val binding get() = _binding!!

    private val matchId: Long by lazy { arguments?.getLong(ARG_MATCH_ID) ?: 0L }

    private val viewModel: MatchEditViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings, matchId)
    }

    private val participantRows = mutableListOf<ItemParticipantInputBinding>()
    private var games: List<Game> = emptyList()

    /** Позиция, выставленная программно: её callback Spinner'а нужно пропустить. */
    private var appliedGamePosition = -1

    private val gameSelectionListener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
            if (position == appliedGamePosition) return
            appliedGamePosition = position
            games.getOrNull(position)?.let { viewModel.selectGame(it.id) }
        }

        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.textScreenTitle.setText(
            if (viewModel.isNewMatch) R.string.title_new_match else R.string.title_edit_match
        )
        binding.buttonDelete.visibility = if (viewModel.isNewMatch) View.GONE else View.VISIBLE

        binding.spinnerGame.onItemSelectedListener = gameSelectionListener
        binding.buttonBack.setOnClickListener { close() }
        binding.buttonCancel.setOnClickListener { close() }
        binding.buttonDelete.setOnClickListener { confirmDelete() }
        binding.buttonDate.setOnClickListener { showDatePicker() }
        binding.buttonAddParticipant.setOnClickListener { showAddParticipantDialog() }
        binding.radioNoWinner.setOnClickListener { markWinner(playerId = null) }
        binding.buttonSave.setOnClickListener {
            viewModel.save(
                durationText = binding.inputDuration.text?.toString().orEmpty(),
                notes = binding.inputNotes.text?.toString().orEmpty(),
                participants = collectParticipants()
            )
        }

        viewModel.games.observe(viewLifecycleOwner) { list ->
            games = list
            binding.spinnerGame.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                list.map { it.name }
            )
            applySelectedGame()
        }
        viewModel.selectedGameId.observe(viewLifecycleOwner) { applySelectedGame() }
        viewModel.dateMillis.observe(viewLifecycleOwner) { millis ->
            binding.buttonDate.text = DateUtils.formatDate(millis)
        }
        viewModel.durationText.observe(viewLifecycleOwner) { text ->
            if (binding.inputDuration.text?.toString() != text) binding.inputDuration.setText(text)
        }
        viewModel.notesText.observe(viewLifecycleOwner) { text ->
            if (binding.inputNotes.text?.toString() != text) binding.inputNotes.setText(text)
        }
        viewModel.participants.observe(viewLifecycleOwner) { list -> renderParticipants(list) }
        viewModel.fieldErrors.observe(viewLifecycleOwner) { errors -> renderErrors(errors) }
        viewModel.saveState.observe(viewLifecycleOwner) { state -> renderSaveState(state) }
        viewModel.deleted.observe(viewLifecycleOwner) { deleted ->
            if (deleted) {
                Toast.makeText(requireContext(), R.string.match_deleted, Toast.LENGTH_SHORT).show()
                close()
            }
        }
    }

    // ---- Участники ---------------------------------------------------------

    /** Текущее состояние строк участников — то, что видит пользователь. */
    private fun collectParticipants(): List<MatchParticipantInput> =
        participantRows.map { row ->
            MatchParticipantInput(
                playerId = row.root.tag as Long,
                playerName = row.textPlayerName.text.toString(),
                score = row.inputScore.text?.toString().orEmpty(),
                isWinner = row.radioWinner.isChecked
            )
        }

    private fun renderParticipants(participants: List<MatchParticipantInput>) {
        binding.containerParticipants.removeAllViews()
        participantRows.clear()

        participants.forEach { participant ->
            val row = ItemParticipantInputBinding.inflate(
                layoutInflater, binding.containerParticipants, true
            )
            row.root.tag = participant.playerId
            row.textPlayerName.text = participant.playerName
            row.inputScore.setText(participant.score)
            row.radioWinner.isChecked = participant.isWinner
            row.radioWinner.setOnClickListener { markWinner(participant.playerId) }
            row.buttonRemove.setOnClickListener {
                viewModel.removeParticipant(collectParticipants(), participant.playerId)
            }
            participantRows += row
        }
        binding.radioNoWinner.isChecked = participants.none { it.isWinner }
    }

    /**
     * Победитель может быть только один, поэтому переключатели снимаются
     * вручную: обычная RadioGroup здесь не подходит — строки лежат в разных
     * контейнерах вместе с вариантом «без победителя».
     */
    private fun markWinner(playerId: Long?) {
        participantRows.forEach { row ->
            row.radioWinner.isChecked = playerId != null && row.root.tag as Long == playerId
        }
        binding.radioNoWinner.isChecked = playerId == null
    }

    private fun showAddParticipantDialog() {
        val current = collectParticipants()
        val available = viewModel.availablePlayers(current)
        val items = available.map { it.name } + getString(R.string.new_player)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_participant)
            .setItems(items.toTypedArray()) { _, which ->
                if (which == available.size) {
                    showNewPlayerDialog(current)
                } else {
                    viewModel.addParticipant(current, available[which])
                }
            }
            .show()
    }

    private fun showNewPlayerDialog(current: List<MatchParticipantInput>) {
        val dialogBinding = DialogNewPlayerBinding.inflate(layoutInflater)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.new_player)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_add) { _, _ ->
                val name = dialogBinding.inputPlayerName.text?.toString().orEmpty()
                if (name.isBlank()) {
                    Snackbar.make(
                        binding.root, R.string.error_player_name_required, Snackbar.LENGTH_SHORT
                    ).show()
                } else {
                    viewModel.addNewPlayer(current, name)
                }
            }
            .show()
    }

    // ---- Дата --------------------------------------------------------------

    private fun showDatePicker() {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = viewModel.dateMillis.value ?: System.currentTimeMillis()
        }
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                viewModel.setDate(calendar.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ---- Игра --------------------------------------------------------------

    private fun applySelectedGame() {
        val gameId = viewModel.selectedGameId.value ?: return
        val index = games.indexOfFirst { it.id == gameId }
        if (index < 0) return
        appliedGamePosition = index
        if (binding.spinnerGame.selectedItemPosition != index) {
            binding.spinnerGame.setSelection(index)
        }
    }

    // ---- Ошибки и сохранение ----------------------------------------------

    private fun renderErrors(errors: Map<MatchField, ValidationError>) {
        binding.fieldDuration.error = errors[MatchField.DURATION]?.let { getString(messageFor(it)) }

        markLabel(binding.labelGame, R.string.field_game,
            errors.containsKey(MatchField.GAME), R.string.error_game_required)
        markLabel(binding.labelParticipants, R.string.field_participants,
            errors.containsKey(MatchField.PARTICIPANTS), R.string.error_too_few_participants)

        // Подсвечиваем те поля очков, которые не разобрались в число.
        participantRows.forEach { row ->
            val raw = row.inputScore.text?.toString().orEmpty()
            row.inputScore.error = if (MatchFormValidator.parseScore(raw) == null) {
                getString(R.string.error_not_a_number)
            } else {
                null
            }
        }

        if (errors.isNotEmpty()) {
            val message = when {
                errors.containsKey(MatchField.SCORES) -> R.string.error_scores_invalid
                else -> R.string.error_form_invalid
            }
            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun renderSaveState(state: MatchEditViewModel.SaveState) {
        val saving = state is MatchEditViewModel.SaveState.Saving
        binding.progressSave.visibility = if (saving) View.VISIBLE else View.GONE
        binding.buttonSave.isEnabled = !saving
        binding.buttonCancel.isEnabled = !saving

        when (state) {
            is MatchEditViewModel.SaveState.Saved -> {
                Toast.makeText(requireContext(), R.string.match_saved, Toast.LENGTH_SHORT).show()
                viewModel.onSaveStateHandled()
                close()
            }
            is MatchEditViewModel.SaveState.Failed -> {
                Snackbar.make(binding.root, R.string.error_save_failed, Snackbar.LENGTH_LONG).show()
                viewModel.onSaveStateHandled()
            }
            else -> Unit
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.confirm_delete_match_title)
            .setMessage(R.string.confirm_delete_match_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.deleteMatch() }
            .show()
    }

    private fun markLabel(
        label: TextView,
        @StringRes labelRes: Int,
        hasError: Boolean,
        @StringRes errorRes: Int
    ) {
        label.setText(if (hasError) errorRes else labelRes)
        val color = if (hasError) R.color.loss else R.color.text_secondary
        label.setTextColor(ContextCompat.getColor(requireContext(), color))
    }

    @StringRes
    private fun messageFor(error: ValidationError): Int = when (error) {
        ValidationError.REQUIRED -> R.string.error_required
        ValidationError.NOT_A_NUMBER -> R.string.error_not_a_number
        ValidationError.OUT_OF_RANGE -> R.string.error_out_of_range
        ValidationError.MIN_GREATER_THAN_MAX -> R.string.error_min_greater_than_max
        ValidationError.TOO_FEW -> R.string.error_too_few_participants
    }

    private fun close() {
        parentFragmentManager.popBackStack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        participantRows.clear()
        _binding = null
    }

    companion object {
        private const val ARG_MATCH_ID = "match_id"

        /** [matchId] == 0 — запись новой партии. */
        fun newInstance(matchId: Long) = MatchEditFragment().apply {
            arguments = Bundle().apply { putLong(ARG_MATCH_ID, matchId) }
        }
    }
}
