package com.example.nastolki.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.nastolki.databinding.FragmentPlaceholderBinding

/**
 * Временный экран «в разработке» для вкладок, которые ещё не реализованы.
 * Позволяет проверить навигацию до того, как готовы сами экраны.
 */
class PlaceholderFragment : Fragment() {

    private var _binding: FragmentPlaceholderBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textScreenName.text = arguments?.getString(ARG_SCREEN_NAME).orEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_SCREEN_NAME = "screen_name"

        fun newInstance(screenName: String) = PlaceholderFragment().apply {
            arguments = Bundle().apply { putString(ARG_SCREEN_NAME, screenName) }
        }
    }
}
