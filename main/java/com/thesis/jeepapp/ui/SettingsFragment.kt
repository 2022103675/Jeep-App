package com.thesis.jeepapp.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentSettingsBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        
        // --- Dark Mode ---
        val isDarkMode = sharedPref.getBoolean("is_dark_mode", true)
        binding.switchDarkMode.isChecked = isDarkMode
        updateThemeText(isDarkMode)

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("is_dark_mode", isChecked).apply()
            
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
            updateThemeText(isChecked)
        }

        // --- Arrival Alert ---
        val isArrivalAlertEnabled = sharedPref.getBoolean("arrival_alert_enabled", true)
        binding.switchArrivalAlert.isChecked = isArrivalAlertEnabled

        binding.switchArrivalAlert.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("arrival_alert_enabled", isChecked).apply()
            val message = if (isChecked) "Arrival alerts enabled" else "Arrival alerts disabled"
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }

        // --- Navigation ---
        binding.btnLocationPrivacy.setOnClickListener {
            findNavController().navigate(R.id.action_settingsFragment_to_locationPrivacyFragment)
        }

        binding.btnAboutApp.setOnClickListener {
            findNavController().navigate(R.id.action_settingsFragment_to_aboutAppFragment)
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun updateThemeText(isDark: Boolean) {
        binding.tvThemeStatus.text = if (isDark) "Currently enabled" else "Currently disabled"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}