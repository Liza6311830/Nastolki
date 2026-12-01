package com.example.nastolki.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.nastolki.R
import com.example.nastolki.databinding.ItemGameBinding
import com.example.nastolki.models.GameListItem
import com.example.nastolki.utils.CoverImageResolver

/**
 * Адаптер списка игр. Построен на [ListAdapter]: [DiffUtil] сам считает
 * разницу между старым и новым списком, поэтому при обновлении данных
 * перерисовываются только изменившиеся карточки.
 */
class GameListAdapter(
    /** Формат результата: true — «60% побед», false — «3 из 5». Настройка пользователя. */
    private val showWinRateAsPercent: Boolean,
    private val onItemClick: (GameListItem) -> Unit
) : ListAdapter<GameListItem, GameListAdapter.GameViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GameViewHolder {
        val binding = ItemGameBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GameViewHolder(binding, showWinRateAsPercent, onItemClick)
    }

    override fun onBindViewHolder(holder: GameViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class GameViewHolder(
        private val binding: ItemGameBinding,
        private val showWinRateAsPercent: Boolean,
        private val onItemClick: (GameListItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: GameListItem) {
            val resources = binding.root.resources
            binding.textGameName.text = item.name
            binding.textGenre.text = item.genre
            binding.textPlayersRange.text =
                resources.getString(R.string.players_range_format, item.minPlayers, item.maxPlayers)
            binding.textMatchesSummary.text =
                resources.getQuantityString(R.plurals.matches_count, item.matchesCount, item.matchesCount)
            binding.textWinRate.text = if (showWinRateAsPercent) {
                resources.getString(R.string.win_rate_format, item.winRatePercent)
            } else {
                resources.getString(R.string.win_rate_fraction_format, item.winsCount, item.matchesCount)
            }
            binding.imageCover.setImageResource(
                CoverImageResolver.resolve(binding.root.context, item.imageResName)
            )
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<GameListItem>() {
            override fun areItemsTheSame(old: GameListItem, new: GameListItem) = old.id == new.id
            override fun areContentsTheSame(old: GameListItem, new: GameListItem) = old == new
        }
    }
}
