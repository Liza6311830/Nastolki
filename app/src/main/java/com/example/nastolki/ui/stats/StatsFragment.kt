package com.example.nastolki.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nastolki.NastolkiApp
import com.example.nastolki.R
import com.example.nastolki.adapters.RatingAdapter
import com.example.nastolki.databinding.FragmentStatsBinding
import com.example.nastolki.models.NameValue
import com.example.nastolki.models.PersonalResults
import com.example.nastolki.models.StatsData
import com.example.nastolki.viewmodels.StatsViewModel
import com.example.nastolki.viewmodels.ViewModelFactory
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter

/**
 * Экран 4 из ТЗ — «Статистика»: числовые показатели и две диаграммы,
 * построенные по реальным партиям пользователя (MPAndroidChart).
 */
class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StatsViewModel by viewModels {
        val app = requireActivity().application as NastolkiApp
        ViewModelFactory(app.repository, app.settings)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    private lateinit var ratingAdapter: RatingAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ratingAdapter = RatingAdapter()
        binding.recyclerRating.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerRating.adapter = ratingAdapter

        viewModel.stats.observe(viewLifecycleOwner) { stats -> render(stats) }
        viewModel.ratings.observe(viewLifecycleOwner) { ratings ->
            ratingAdapter.submitList(ratings)
            binding.textRatingEmpty.visibility = if (ratings.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun render(stats: StatsData) {
        // Пока партий нет, диаграммы строить не из чего.
        binding.layoutContent.visibility = if (stats.isEmpty) View.GONE else View.VISIBLE
        binding.layoutEmptyState.visibility = if (stats.isEmpty) View.VISIBLE else View.GONE
        if (stats.isEmpty) return

        binding.textTotalMatches.text = stats.matchesCount.toString()
        binding.textTotalWins.text = stats.results.wins.toString()
        binding.textWinRate.text = getString(R.string.percent_format, stats.winRatePercent)
        binding.textAvgDuration.text =
            getString(R.string.minutes_format, stats.averageDurationMinutes)
        binding.textFavoriteGame.text = stats.favoriteGame ?: getString(R.string.no_value)

        renderResultsChart(stats.results)
        renderGamesChart(stats.topGames)
    }

    /** Круговая диаграмма: победы, поражения и партии без победителя. */
    private fun renderResultsChart(results: PersonalResults) {
        val entries = mutableListOf<PieEntry>()
        val colors = mutableListOf<Int>()
        if (results.wins > 0) {
            entries += PieEntry(results.wins.toFloat(), getString(R.string.result_win))
            colors += color(R.color.win)
        }
        if (results.losses > 0) {
            entries += PieEntry(results.losses.toFloat(), getString(R.string.result_loss))
            colors += color(R.color.loss)
        }
        if (results.withoutWinner > 0) {
            entries += PieEntry(results.withoutWinner.toFloat(), getString(R.string.match_no_winner))
            colors += color(R.color.chip_orange)
        }

        val dataSet = PieDataSet(entries, "").apply {
            setColors(colors)
            sliceSpace = 2f
            valueTextSize = 14f
            valueTextColor = color(R.color.white)
        }

        binding.chartResults.apply {
            data = PieData(dataSet)
            description.isEnabled = false
            legend.textColor = color(R.color.text_secondary)
            legend.textSize = 12f
            setUsePercentValues(false)
            setEntryLabelColor(color(R.color.white))
            setEntryLabelTextSize(12f)
            setHoleColor(color(R.color.surface))
            holeRadius = 52f
            transparentCircleRadius = 56f
            animateY(600)
            invalidate()
        }
    }

    /** Столбчатая диаграмма: сколько партий сыграно в каждую игру. */
    private fun renderGamesChart(topGames: List<NameValue>) {
        val entries = topGames.mapIndexed { index, item ->
            BarEntry(index.toFloat(), item.value.toFloat())
        }
        val dataSet = BarDataSet(entries, "").apply {
            setColors(listOf(color(R.color.primary)))
            valueTextSize = 12f
            valueTextColor = color(R.color.text_primary)
        }

        binding.chartGames.apply {
            data = BarData(dataSet).apply { barWidth = 0.5f }
            description.isEnabled = false
            legend.isEnabled = false
            setFitBars(true)
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            axisLeft.textColor = color(R.color.text_secondary)
            axisLeft.setDrawGridLines(true)
            axisLeft.gridColor = color(R.color.divider)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.setDrawGridLines(false)
            xAxis.textColor = color(R.color.text_secondary)
            xAxis.valueFormatter = IndexAxisValueFormatter(topGames.map { it.label })
            animateY(600)
            invalidate()
        }
    }

    private fun color(@ColorRes colorRes: Int): Int =
        ContextCompat.getColor(requireContext(), colorRes)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
