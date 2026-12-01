package com.example.nastolki.ui.matches

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.adapters.MatchListAdapter
import com.example.nastolki.databinding.FragmentMatchesListBinding
import com.example.nastolki.models.MatchListItem
import com.example.nastolki.viewmodels.MatchesViewModel
import com.example.nastolki.viewmodels.ViewModelFactory
import com.google.android.material.snackbar.Snackbar

/**
 * Экран «Партии»: все записанные партии от новых к старым. Отсюда
 * открывается форма записи результата — главный сценарий приложения.
 */
class MatchesListFragment : Fragment() {

    private var _binding: FragmentMatchesListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MatchesViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings)
    }

    private lateinit var adapter: MatchListAdapter
    private var hasGames = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchesListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MatchListAdapter { match -> openMatchEditor(match.matchId) }
        binding.recyclerMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerMatches.adapter = adapter

        binding.buttonAddMatch.setOnClickListener {
            if (hasGames) {
                openMatchEditor(matchId = 0L)
            } else {
                // Партию не к чему привязать, пока коллекция пуста.
                Snackbar.make(binding.root, R.string.error_no_games, Snackbar.LENGTH_LONG).show()
            }
        }

        viewModel.matches.observe(viewLifecycleOwner) { matches -> renderList(matches) }
        viewModel.hasGames.observe(viewLifecycleOwner) { exists -> hasGames = exists }
    }

    private fun renderList(matches: List<MatchListItem>) {
        adapter.submitList(matches)
        val isEmpty = matches.isEmpty()
        binding.recyclerMatches.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.layoutEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
    }

    /** [matchId] == 0 — запись новой партии. */
    private fun openMatchEditor(matchId: Long) {
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.slide_in_right, R.anim.fade_out,
                R.anim.fade_in, R.anim.slide_out_right
            )
            .replace(R.id.fragmentContainer, MatchEditFragment.newInstance(matchId))
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
