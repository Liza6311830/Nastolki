package com.example.nastolki.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.nastolki.R
import com.example.nastolki.databinding.ItemMatchHistoryBinding
import com.example.nastolki.models.MatchHistoryItem
import com.example.nastolki.utils.DateUtils

/** История партий на карточке игры: дата, участники и результат владельца. */
class MatchHistoryAdapter(
    private val onItemClick: (MatchHistoryItem) -> Unit
) : ListAdapter<MatchHistoryItem, MatchHistoryAdapter.MatchViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val binding = ItemMatchHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return MatchViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) =
        holder.bind(getItem(position))

    class MatchViewHolder(
        private val binding: ItemMatchHistoryBinding,
        private val onItemClick: (MatchHistoryItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MatchHistoryItem) {
            val context = binding.root.context
            binding.textDateAndDuration.text = context.getString(
                R.string.match_date_and_duration_format,
                DateUtils.formatDateTime(item.dateMillis),
                item.durationMinutes
            )
            binding.textPlayersSummary.text = item.playersSummary
            binding.root.setOnClickListener { onItemClick(item) }

            // null — победитель не отмечен (кооперативная партия), бейдж скрыт.
            when (item.didCurrentUserWin) {
                true -> showBadge(R.string.result_win, R.drawable.bg_badge_win)
                false -> showBadge(R.string.result_loss, R.drawable.bg_badge_loss)
                null -> binding.badgeResult.visibility = View.GONE
            }
        }

        private fun showBadge(textRes: Int, backgroundRes: Int) {
            binding.badgeResult.visibility = View.VISIBLE
            binding.badgeResult.setText(textRes)
            binding.badgeResult.setBackgroundResource(backgroundRes)
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MatchHistoryItem>() {
            override fun areItemsTheSame(old: MatchHistoryItem, new: MatchHistoryItem) =
                old.matchId == new.matchId

            override fun areContentsTheSame(old: MatchHistoryItem, new: MatchHistoryItem) =
                old == new
        }
    }
}
