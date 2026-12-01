package com.example.nastolki.ui.games

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.adapters.MatchHistoryAdapter
import com.example.nastolki.databinding.FragmentGameDetailBinding
import com.example.nastolki.ui.matches.MatchEditFragment
import com.example.nastolki.models.Game
import com.example.nastolki.models.GameStats
import com.example.nastolki.utils.CoverImageResolver
import com.example.nastolki.viewmodels.GameDetailViewModel
import com.example.nastolki.viewmodels.ViewModelFactory

/**
 * Экран 3 из ТЗ — «Детальный просмотр»: все поля игры, личные показатели,
 * история партий и действия «Редактировать» / «Удалить».
 */
class GameDetailFragment : Fragment() {

    private var _binding: FragmentGameDetailBinding? = null
    private val binding get() = _binding!!

    private val gameId: Long by lazy { requireArguments().getLong(ARG_GAME_ID) }

    private val viewModel: GameDetailViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings, gameId)
    }

    private lateinit var historyAdapter: MatchHistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        historyAdapter = MatchHistoryAdapter { item -> openMatchEditor(item.matchId) }
        binding.recyclerMatchHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerMatchHistory.adapter = historyAdapter

        binding.buttonBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.buttonDelete.setOnClickListener { confirmDelete() }
        binding.buttonEdit.setOnClickListener { openEditor() }

        viewModel.game.observe(viewLifecycleOwner) { game -> game?.let(::renderGame) }
        viewModel.stats.observe(viewLifecycleOwner) { stats -> renderStats(stats) }
        viewModel.matchHistory.observe(viewLifecycleOwner) { history ->
            historyAdapter.submitList(history)
            binding.layoutHistoryEmpty.visibility =
                if (history.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.deleted.observe(viewLifecycleOwner) { deleted ->
            if (deleted) {
                Toast.makeText(requireContext(), R.string.game_deleted, Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun renderGame(game: Game) {
        binding.textGameName.text = game.name
        binding.textGenre.text = game.genre
        binding.textPlayersRange.text =
            getString(R.string.players_range_format, game.minPlayers, game.maxPlayers)
        binding.textDuration.text = getString(R.string.duration_format, game.durationMinutes)
        binding.textRating.text = game.difficulty
        binding.textDescription.text = game.description
        binding.imageCover.setImageResource(
            CoverImageResolver.resolve(requireContext(), game.imageResName)
        )
    }

    private fun renderStats(stats: GameStats) {
        binding.textMatchesPlayed.text = stats.matchesPlayed.toString()
        binding.textWins.text = stats.wins.toString()
        binding.textLosses.text = stats.losses.toString()
        binding.textWinRate.text = getString(R.string.percent_format, stats.winRatePercent)
        binding.textBestScore.text =
            stats.bestScore?.toString() ?: getString(R.string.no_value)
    }

    /** ТЗ требует подтверждение перед удалением. */
    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.deleteGame() }
            .show()
    }

    /** Партия из истории открывается в той же форме, что и на вкладке «Партии». */
    private fun openMatchEditor(matchId: Long) {
        openScreen(MatchEditFragment.newInstance(matchId))
    }

    private fun openEditor() {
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

    companion object {
        private const val ARG_GAME_ID = "game_id"

        fun newInstance(gameId: Long) = GameDetailFragment().apply {
            arguments = Bundle().apply { putLong(ARG_GAME_ID, gameId) }
        }
    }
}
