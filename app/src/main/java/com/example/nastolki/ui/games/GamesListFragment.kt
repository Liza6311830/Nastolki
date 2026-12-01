package com.example.nastolki.ui.games

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.adapters.GameListAdapter
import com.example.nastolki.databinding.DialogGameFiltersBinding
import com.example.nastolki.databinding.FragmentGamesListBinding
import com.example.nastolki.models.GameListItem
import com.example.nastolki.viewmodels.FilterState
import com.example.nastolki.viewmodels.GameListViewModel
import com.example.nastolki.viewmodels.SortMode
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar

/**
 * Экран 1 из ТЗ — «Список»: коллекция настольных игр, сводка по ней, поиск,
 * фильтры, сортировка и кнопка добавления.
 */
class GamesListFragment : Fragment() {

    private var _binding: FragmentGamesListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: GameListViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings)
    }

    private lateinit var adapter: GameListAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGamesListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as NastolkiApp
        adapter = GameListAdapter(app.settings.showWinRateAsPercent) { game -> openGameDetail(game) }
        binding.recyclerGames.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerGames.adapter = adapter

        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        })

        binding.buttonFilters.setOnClickListener { showFiltersDialog() }
        binding.buttonResetFilters.setOnClickListener {
            binding.editSearch.setText("")
            viewModel.resetFilters()
        }
        binding.buttonAddGame.setOnClickListener { openGameEditor(gameId = 0L) }

        viewModel.games.observe(viewLifecycleOwner) { games -> renderList(games) }
        viewModel.filters.observe(viewLifecycleOwner) { state -> renderActiveFilters(state) }

        viewModel.summary.observe(viewLifecycleOwner) { summary ->
            binding.textGamesCount.text = summary.gamesCount.toString()
            binding.textMatchesCount.text = summary.matchesCount.toString()
            binding.textWinsCount.text = summary.winsCount.toString()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressGames.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.hasError.observe(viewLifecycleOwner) { hasError ->
            if (hasError) {
                Snackbar.make(binding.root, R.string.error_load_failed, Snackbar.LENGTH_LONG).show()
                viewModel.onErrorShown()
            }
        }
    }

    private fun renderList(games: List<GameListItem>) {
        adapter.submitList(games)
        val isEmpty = games.isEmpty()
        binding.recyclerGames.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.layoutEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE

        if (isEmpty) {
            // Пустая коллекция и «по фильтру ничего не нашлось» — разные ситуации.
            val filtered = viewModel.filters.value?.isFiltered == true
            binding.textEmptyTitle.setText(
                if (filtered) R.string.empty_search_title else R.string.empty_games_title
            )
            binding.textEmptySubtitle.setText(
                if (filtered) R.string.empty_search_subtitle else R.string.empty_games_subtitle
            )
        }
    }

    /** Показывает, какие фильтры сейчас применены, и даёт их сбросить. */
    private fun renderActiveFilters(state: FilterState) {
        val parts = mutableListOf<String>()
        if (state.search.isNotBlank()) {
            parts += getString(R.string.active_filter_search, state.search.trim())
        }
        if (state.genre.isNotEmpty()) {
            parts += getString(R.string.active_filter_genre, state.genre)
        }
        if (state.difficulty.isNotEmpty()) {
            parts += getString(R.string.active_filter_difficulty, state.difficulty)
        }

        binding.layoutActiveFilters.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
        binding.textActiveFilters.text =
            parts.joinToString(getString(R.string.active_filters_separator))
    }

    /** Диалог с сортировкой и двумя фильтрами: они применяются вместе. */
    private fun showFiltersDialog() {
        val state = viewModel.filters.value ?: FilterState()
        val dialogBinding = DialogGameFiltersBinding.inflate(layoutInflater)

        dialogBinding.chipGroupSort.check(
            when (state.sort) {
                SortMode.NAME -> R.id.chipSortName
                SortMode.RECENT -> R.id.chipSortRecent
                SortMode.MATCHES -> R.id.chipSortMatches
            }
        )
        dialogBinding.chipGroupGenre.checkByText(state.genre, R.id.chipGenreAll)
        dialogBinding.chipGroupDifficulty.checkByText(state.difficulty, R.id.chipDifficultyAll)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.filters_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_reset) { _, _ ->
                binding.editSearch.setText("")
                viewModel.resetFilters()
            }
            .setPositiveButton(R.string.action_apply) { _, _ ->
                viewModel.setSortMode(
                    when (dialogBinding.chipGroupSort.checkedChipId) {
                        R.id.chipSortRecent -> SortMode.RECENT
                        R.id.chipSortMatches -> SortMode.MATCHES
                        else -> SortMode.NAME
                    }
                )
                viewModel.setGenreFilter(
                    dialogBinding.chipGroupGenre.selectedValue(R.id.chipGenreAll)
                )
                viewModel.setDifficultyFilter(
                    dialogBinding.chipGroupDifficulty.selectedValue(R.id.chipDifficultyAll)
                )
            }
            .show()
    }

    /**
     * Значение выбранного чипа. Текст чипа совпадает с тем, что хранится
     * в базе, поэтому отдельная таблица соответствий не нужна.
     * Чип «Все» означает «фильтр не применён» — пустая строка.
     */
    private fun ChipGroup.selectedValue(allChipId: Int): String {
        val checkedId = checkedChipId
        if (checkedId == View.NO_ID || checkedId == allChipId) return ""
        return findViewById<Chip>(checkedId)?.text?.toString().orEmpty()
    }

    private fun ChipGroup.checkByText(value: String, allChipId: Int) {
        if (value.isEmpty()) {
            check(allChipId)
            return
        }
        for (index in 0 until childCount) {
            val chip = getChildAt(index) as? Chip ?: continue
            if (chip.text.toString() == value) {
                check(chip.id)
                return
            }
        }
        check(allChipId)
    }

    private fun openGameDetail(game: GameListItem) {
        openScreen(GameDetailFragment.newInstance(game.id))
    }

    /** [gameId] == 0 — создание новой игры. */
    private fun openGameEditor(gameId: Long) {
        openScreen(GameEditFragment.newInstance(gameId))
    }

    /** Переход внутри вкладки: с анимацией и с возвратом по кнопке «Назад». */
    private fun openScreen(fragment: Fragment) {
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.slide_in_right, R.anim.fade_out,
                R.anim.fade_in, R.anim.slide_out_right
            )
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
