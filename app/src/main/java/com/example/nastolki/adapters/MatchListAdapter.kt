package com.example.nastolki.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.nastolki.R
import com.example.nastolki.databinding.ItemMatchBinding
import com.example.nastolki.models.MatchListItem
import com.example.nastolki.utils.DateUtils

/** Список всех партий: игра, дата, число участников и победитель. */
class MatchListAdapter(
    private val onItemClick: (MatchListItem) -> Unit
) : ListAdapter<MatchListItem, MatchListAdapter.MatchViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val binding = ItemMatchBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MatchViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) =
        holder.bind(getItem(position))

    class MatchViewHolder(
        private val binding: ItemMatchBinding,
        private val onItemClick: (MatchListItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MatchListItem) {
            val context = binding.root.context
            binding.textGameName.text = item.gameName
            binding.textDateAndDuration.text = context.getString(
                R.string.match_date_and_duration_format,
                DateUtils.formatDateTime(item.dateMillis),
                item.durationMinutes
            )
            binding.textPlayersCount.text = context.resources.getQuantityString(
                R.plurals.participants_count, item.playersCount, item.playersCount
            )
            // Победителя может не быть — в кооперативных партиях его не отмечают.
            binding.textWinner.text = item.winnerName
                ?.let { context.getString(R.string.match_winner_format, it) }
                ?: context.getString(R.string.match_no_winner)
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MatchListItem>() {
            override fun areItemsTheSame(old: MatchListItem, new: MatchListItem) =
                old.matchId == new.matchId

            override fun areContentsTheSame(old: MatchListItem, new: MatchListItem) = old == new
        }
    }
}
