package com.example.nastolki.ui.games

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.databinding.FragmentGameEditBinding
import com.example.nastolki.models.Game
import com.example.nastolki.utils.GameField
import com.example.nastolki.utils.GameFormInput
import com.example.nastolki.utils.ValidationError
import com.example.nastolki.viewmodels.GameEditViewModel
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar

/**
 * Экран 2 из ТЗ — «Добавление/Редактирование». Один экран работает в двух
 * режимах: если передан id игры, поля заполняются её значениями.
 *
 * Проверка ввода живёт в [com.example.nastolki.utils.GameFormValidator]:
 * фрагмент только показывает ошибки, которые вернула ViewModel.
 */
class GameEditFragment : Fragment() {

    private var _binding: FragmentGameEditBinding? = null
    private val binding get() = _binding!!

    private val gameId: Long by lazy { arguments?.getLong(ARG_GAME_ID) ?: 0L }

    private val viewModel: GameEditViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings, gameId)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.textScreenTitle.setText(
            if (viewModel.isNewGame) R.string.title_new_game else R.string.title_edit_game
        )

        binding.buttonBack.setOnClickListener { close() }
        binding.buttonCancel.setOnClickListener { close() }
        binding.buttonSave.setOnClickListener { viewModel.save(collectInput()) }

        viewModel.game.observe(viewLifecycleOwner) { game -> game?.let(::fillForm) }
        viewModel.fieldErrors.observe(viewLifecycleOwner) { errors -> renderErrors(errors) }
        viewModel.saveState.observe(viewLifecycleOwner) { state -> renderSaveState(state) }
    }

    /** Собирает значения полей как есть — проверяет их валидатор. */
    private fun collectInput() = GameFormInput(
        name = binding.inputName.text?.toString().orEmpty(),
        genre = binding.chipGroupGenre.selectedText(),
        difficulty = binding.chipGroupDifficulty.selectedText(),
        minPlayers = binding.inputMinPlayers.text?.toString().orEmpty(),
        maxPlayers = binding.inputMaxPlayers.text?.toString().orEmpty(),
        durationMinutes = binding.inputDuration.text?.toString().orEmpty(),
        description = binding.inputDescription.text?.toString().orEmpty()
    )

    private fun fillForm(game: Game) {
        binding.inputName.setText(game.name)
        binding.inputMinPlayers.setText(game.minPlayers.toString())
        binding.inputMaxPlayers.setText(game.maxPlayers.toString())
        binding.inputDuration.setText(game.durationMinutes.toString())
        binding.inputDescription.setText(game.description)
        binding.chipGroupGenre.selectByText(game.genre)
        binding.chipGroupDifficulty.selectByText(game.difficulty)
    }

    private fun renderErrors(errors: Map<GameField, ValidationError>) {
        binding.fieldName.error = errors[GameField.NAME]?.let { getString(messageFor(it)) }
        binding.fieldMinPlayers.error = errors[GameField.MIN_PLAYERS]?.let { getString(messageFor(it)) }
        binding.fieldMaxPlayers.error = errors[GameField.MAX_PLAYERS]?.let { getString(messageFor(it)) }
        binding.fieldDuration.error = errors[GameField.DURATION]?.let { getString(messageFor(it)) }

        // У чипов нет своего поля ошибки — подсвечиваем подпись над ними.
        markLabel(binding.labelGenre, R.string.field_genre,
            errors.containsKey(GameField.GENRE), R.string.error_genre_required)
        markLabel(binding.labelDifficulty, R.string.field_difficulty,
            errors.containsKey(GameField.DIFFICULTY), R.string.error_difficulty_required)

        if (errors.isNotEmpty()) {
            Snackbar.make(binding.root, R.string.error_form_invalid, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun renderSaveState(state: GameEditViewModel.SaveState) {
        val saving = state is GameEditViewModel.SaveState.Saving
        binding.progressSave.visibility = if (saving) View.VISIBLE else View.GONE
        binding.buttonSave.isEnabled = !saving
        binding.buttonCancel.isEnabled = !saving

        when (state) {
            is GameEditViewModel.SaveState.Saved -> {
                Toast.makeText(requireContext(), R.string.game_saved, Toast.LENGTH_SHORT).show()
                viewModel.onSaveStateHandled()
                close()
            }
            is GameEditViewModel.SaveState.Failed -> {
                Snackbar.make(binding.root, R.string.error_save_failed, Snackbar.LENGTH_LONG).show()
                viewModel.onSaveStateHandled()
            }
            else -> Unit
        }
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

    /** Текст выбранного чипа или пустая строка, если ничего не выбрано. */
    private fun ChipGroup.selectedText(): String {
        for (index in 0 until childCount) {
            val chip = getChildAt(index) as? Chip ?: continue
            if (chip.isChecked) return chip.text.toString()
        }
        return ""
    }

    /** Отмечает чип, текст которого совпадает со значением из базы. */
    private fun ChipGroup.selectByText(value: String) {
        for (index in 0 until childCount) {
            val chip = getChildAt(index) as? Chip ?: continue
            chip.isChecked = chip.text.toString() == value
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_GAME_ID = "game_id"

        /** [gameId] == 0 — создание новой игры. */
        fun newInstance(gameId: Long) = GameEditFragment().apply {
            arguments = Bundle().apply { putLong(ARG_GAME_ID, gameId) }
        }
    }
}
