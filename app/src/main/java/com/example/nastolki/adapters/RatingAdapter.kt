package com.example.nastolki.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.nastolki.R
import com.example.nastolki.databinding.ItemRatingBinding
import com.example.nastolki.models.PlayerRating

/** Таблица рейтинга игроков: место, имя, рейтинг Эло, партии и победы. */
class RatingAdapter : ListAdapter<PlayerRating, RatingAdapter.RatingViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RatingViewHolder {
        val binding = ItemRatingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RatingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RatingViewHolder, position: Int) =
        holder.bind(getItem(position), position + 1)

    class RatingViewHolder(
        private val binding: ItemRatingBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PlayerRating, place: Int) {
            val context = binding.root.context
            binding.textPlace.text = place.toString()
            binding.textPlayerName.text = item.name
            binding.textRating.text = item.rating.toString()
            binding.textPlayerStats.text = context.getString(
                R.string.rating_player_stats_format,
                context.resources.getQuantityString(
                    R.plurals.matches_count, item.matches, item.matches
                ),
                item.winRatePercent
            )
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<PlayerRating>() {
            override fun areItemsTheSame(old: PlayerRating, new: PlayerRating) =
                old.playerId == new.playerId

            override fun areContentsTheSame(old: PlayerRating, new: PlayerRating) = old == new
        }
    }
}
