package com.example.nastolki.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.nastolki.R
import com.example.nastolki.databinding.ActivityMainBinding
import com.example.nastolki.ui.games.GamesListFragment
import com.example.nastolki.ui.matches.MatchesListFragment
import com.example.nastolki.ui.settings.SettingsFragment
import com.example.nastolki.ui.stats.StatsFragment

/**
 * Единственная Activity приложения. Держит нижнюю навигацию и подменяет
 * корневые фрагменты вкладок в [R.id.fragmentContainer].
 *
 * Все четыре вкладки реализованы: «Игры», «Партии», «Статистика»
 * и «Настройки».
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            showFragment(createFragment(R.id.nav_games))
        }

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            showFragment(createFragment(item.itemId))
            true
        }
    }

    private fun createFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_matches -> MatchesListFragment()
        R.id.nav_stats -> StatsFragment()
        R.id.nav_settings -> SettingsFragment()
        else -> GamesListFragment()
    }

    /** Заменяет содержимое вкладки, не накапливая переходы в back stack. */
    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
