package com.thesis.jeepapp.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.gms.location.*
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentStartBinding
import java.util.*

class StartFragment : Fragment() {

    private var _binding: FragmentStartBinding? = null
    private val binding get() = _binding!!

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            checkLocationEnabled()
        } else {
            Toast.makeText(requireContext(), "Location permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        checkTermsAcceptance()
        setupClickListeners()
        requestLocationPermissions()
    }

    private fun checkTermsAcceptance() {
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val hasAccepted = sharedPref.getBoolean("terms_accepted", false)

        if (!hasAccepted) {
            showTermsDialog()
        }
    }

    private fun showTermsDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Terms of Service")
        builder.setMessage("Welcome to Jeep App! Before you proceed, please read and accept our Terms of Service and Privacy Policy to continue using our tracking features.")
        builder.setCancelable(false)
        
        builder.setPositiveButton("Accept") { dialog, _ ->
            val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            sharedPref.edit().putBoolean("terms_accepted", true).apply()
            dialog.dismiss()
            Toast.makeText(requireContext(), "Thank you for accepting!", Toast.LENGTH_SHORT).show()
        }

        builder.setNegativeButton("Decline") { _, _ ->
            showDeclineWarning()
        }

        builder.setNeutralButton("Read Terms") { _, _ ->
            findNavController().navigate(R.id.action_startFragment_to_termsServiceFragment)
        }

        builder.show()
    }

    private fun showDeclineWarning() {
        AlertDialog.Builder(requireContext())
            .setTitle("Warning")
            .setMessage("You will not be able to use the full features of the app without accepting the terms. Do you still wish to decline?")
            .setCancelable(false)
            .setPositiveButton("I'll Accept") { _, _ ->
                showTermsDialog()
            }
            .setNegativeButton("Decline & Exit") { _, _ ->
                requireActivity().finishAffinity()
            }
            .show()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            if (isTermsAccepted()) {
                findNavController().navigate(R.id.action_startFragment_to_loginFragment)
            } else {
                showTermsDialog()
            }
        }

        binding.btnSignUp.setOnClickListener {
            if (isTermsAccepted()) {
                findNavController().navigate(R.id.action_startFragment_to_registerFragment)
            } else {
                showTermsDialog()
            }
        }
    }

    private fun isTermsAccepted(): Boolean {
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        return sharedPref.getBoolean("terms_accepted", false)
    }

    private fun requestLocationPermissions() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                checkLocationEnabled()
            }
            else -> {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun checkLocationEnabled() {
        val lm = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Toast.makeText(requireContext(), "Please turn on your Location/GPS", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            startActivity(intent)
        } else {
            getCurrentLocation()
        }
    }

    @SuppressLint("MissingPermission")
    private fun getCurrentLocation() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                updateLocationText(location.latitude, location.longitude)
            } else {
                val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
                fusedLocationClient.requestLocationUpdates(locationRequest, object : LocationCallback() {
                    override fun onLocationResult(p0: LocationResult) {
                        p0.lastLocation?.let {
                            updateLocationText(it.latitude, it.longitude)
                            fusedLocationClient.removeLocationUpdates(this)
                        }
                    }
                }, Looper.getMainLooper())
            }
        }
    }

    private fun updateLocationText(lat: Double, lon: Double) {
        try {
            val geocoder = Geocoder(requireContext(), Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses: List<Address>? = geocoder.getFromLocation(lat, lon, 1)
            if (!addresses.isNullOrEmpty()) {
                val cityName = addresses[0].locality ?: addresses[0].adminArea ?: "UNKNOWN"
                binding.tvLocation.text = cityName.uppercase()
            }
        } catch (e: Exception) {
            binding.tvLocation.text = "LOCATION ERROR"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}