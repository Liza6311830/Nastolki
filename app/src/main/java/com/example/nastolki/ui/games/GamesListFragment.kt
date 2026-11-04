package com.example.nastolki.ui.games

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.adapters.GameListAdapter
import com.example.nastolki.databinding.FragmentGamesListBinding
import com.example.nastolki.models.GameListItem
import com.example.nastolki.viewmodels.GameListViewModel
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.snackbar.Snackbar

/**
 * Экран 1 из ТЗ — «Список»: коллекция настольных игр, сводка по ней и кнопка
 * добавления. Карточка показывает жанр, число игроков, сыгранные партии и
 * процент побед владельца приложения.
 */
class GamesListFragment : Fragment() {

    private var _binding: FragmentGamesListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: GameListViewModel by viewModels {
        ViewModelFactory((requireActivity().application as NastolkiApp).repository)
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

        adapter = GameListAdapter { game -> openGameDetail(game) }
        binding.recyclerGames.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerGames.adapter = adapter

        binding.buttonAddGame.setOnClickListener { openGameEditor(gameId = 0L) }

        viewModel.games.observe(viewLifecycleOwner) { games -> renderList(games) }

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
