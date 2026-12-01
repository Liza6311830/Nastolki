package com.example.nastolki.ui.settings

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.databinding.FragmentSettingsBinding
import com.example.nastolki.settings.AppSettings
import com.example.nastolki.viewmodels.SettingsViewModel
import com.example.nastolki.viewmodels.SortMode
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.snackbar.Snackbar

/**
 * Экран 5 из ТЗ — «Настройки»: оформление, сортировка по умолчанию, формат
 * показа результатов и порог попадания в рейтинг игроков. Плюс действие
 * «Очистить историю партий» с подтверждением.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings)
    }

    private val settings: AppSettings get() = viewModel.settings

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showCurrentValues()

        binding.chipGroupTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.chipThemeLight -> AppSettings.ThemeMode.LIGHT
                R.id.chipThemeDark -> AppSettings.ThemeMode.DARK
                else -> AppSettings.ThemeMode.SYSTEM
            }
            // Меняем тему только если пользователь выбрал другое значение:
            // смена ночного режима пересоздаёт экран.
            if (settings.themeMode != mode) settings.themeMode = mode
        }

        binding.chipGroupSort.setOnCheckedChangeListener { _, checkedId ->
            settings.defaultSortColumn = when (checkedId) {
                R.id.chipSortRecent -> SortMode.RECENT.column
                R.id.chipSortMatches -> SortMode.MATCHES.column
                else -> SortMode.NAME.column
            }
        }

        binding.chipGroupWinRate.setOnCheckedChangeListener { _, checkedId ->
            settings.showWinRateAsPercent = checkedId != R.id.chipWinRateFraction
        }

        binding.chipGroupMinMatches.setOnCheckedChangeListener { _, checkedId ->
            settings.minMatchesForRating = when (checkedId) {
                R.id.chipMinMatches1 -> 1
                R.id.chipMinMatches3 -> 3
                R.id.chipMinMatches5 -> 5
                R.id.chipMinMatches10 -> 10
                else -> 2
            }
        }

        binding.buttonClearHistory.setOnClickListener { confirmClearHistory() }

        viewModel.historyCleared.observe(viewLifecycleOwner) { result ->
            when (result) {
                true -> {
                    Snackbar.make(binding.root, R.string.history_cleared, Snackbar.LENGTH_SHORT).show()
                    viewModel.onHistoryResultShown()
                }
                false -> {
                    Snackbar.make(
                        binding.root, R.string.error_clear_history_failed, Snackbar.LENGTH_LONG
                    ).show()
                    viewModel.onHistoryResultShown()
                }
                else -> Unit
            }
        }
    }

    /** Отмечает чипы по сохранённым настройкам. */
    private fun showCurrentValues() {
        binding.chipGroupTheme.check(
            when (settings.themeMode) {
                AppSettings.ThemeMode.LIGHT -> R.id.chipThemeLight
                AppSettings.ThemeMode.DARK -> R.id.chipThemeDark
                AppSettings.ThemeMode.SYSTEM -> R.id.chipThemeSystem
            }
        )
        binding.chipGroupSort.check(
            when (SortMode.fromColumn(settings.defaultSortColumn)) {
                SortMode.RECENT -> R.id.chipSortRecent
                SortMode.MATCHES -> R.id.chipSortMatches
                SortMode.NAME -> R.id.chipSortName
            }
        )
        binding.chipGroupWinRate.check(
            if (settings.showWinRateAsPercent) R.id.chipWinRatePercent else R.id.chipWinRateFraction
        )
        binding.chipGroupMinMatches.check(
            when (settings.minMatchesForRating) {
                1 -> R.id.chipMinMatches1
                3 -> R.id.chipMinMatches3
                5 -> R.id.chipMinMatches5
                10 -> R.id.chipMinMatches10
                else -> R.id.chipMinMatches2
            }
        )
    }

    private fun confirmClearHistory() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.confirm_clear_history_title)
            .setMessage(R.string.confirm_clear_history_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.clearMatchHistory() }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
