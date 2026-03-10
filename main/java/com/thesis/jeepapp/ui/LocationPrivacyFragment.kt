package com.thesis.jeepapp.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.thesis.jeepapp.databinding.FragmentLocationPrivacyBinding

class LocationPrivacyFragment : Fragment() {

    private var _binding: FragmentLocationPrivacyBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLocationPrivacyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isLiveTrackingEnabled = sharedPref.getBoolean("live_tracking_enabled", true)

        binding.switchLiveTracking.isChecked = isLiveTrackingEnabled

        binding.switchLiveTracking.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("live_tracking_enabled", isChecked).apply()
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}