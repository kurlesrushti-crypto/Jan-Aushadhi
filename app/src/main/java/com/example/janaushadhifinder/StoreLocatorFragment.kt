package com.example.janaushadhifinder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.janaushadhifinder.ui.theme.JanAushadhiTheme

class StoreLocatorFragment : Fragment() {

    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                JanAushadhiTheme {
                    StoreLocatorScreen(viewModel)
                }
            }
        }
    }
}
