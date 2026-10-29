package com.example.nastolki.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.nastolki.R
import com.example.nastolki.databinding.ActivityMainBinding
import com.example.nastolki.ui.common.PlaceholderFragment
import com.example.nastolki.ui.games.GamesListFragment

/**
 * Единственная Activity приложения. Держит нижнюю навигацию и подменяет
 * корневые фрагменты вкладок в [R.id.fragmentContainer].
 *
 * Вкладка «Игры» реализована; «Партии», «Статистика» и «Настройки» пока
 * заглушки — эти экраны появляются на неделях 9–11.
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
        R.id.nav_matches -> PlaceholderFragment.newInstance(getString(R.string.tab_matches))
        R.id.nav_stats -> PlaceholderFragment.newInstance(getString(R.string.tab_stats))
        R.id.nav_settings -> PlaceholderFragment.newInstance(getString(R.string.tab_settings))
        else -> GamesListFragment()
    }

    /** Заменяет содержимое вкладки, не накапливая переходы в back stack. */
    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
