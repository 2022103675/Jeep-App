package com.thesis.jeepapp.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentMapBinding

class MapFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var isMapDark = true

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private val defaultLocation = LatLng(14.8512, 120.8161) // Malolos Crossing
    private val bulacanCenter = LatLng(14.8512, 120.8161) // Zoom target for Bulacan

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            checkPrivacyAndEnableLocation()
        } else {
            Toast.makeText(requireContext(), "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupUI()
        loadUserData()
    }

    private fun setupUI() {
        binding.btnUserAccount.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.btnNavProfile.setOnClickListener {
            findNavController().navigate(R.id.action_mapFragment_to_profileSettingsFragment)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        binding.btnNavSettings.setOnClickListener {
            findNavController().navigate(R.id.action_mapFragment_to_settingsFragment)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.nav_graph, true)
                .build()
            findNavController().navigate(R.id.startFragment, null, navOptions)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        binding.btnToggleMapTheme.setOnClickListener {
            isMapDark = !isMapDark
            setMapStyle(isMapDark)
            updateThemeButtonUI()
        }

        binding.btnCenterMap.setOnClickListener {
            getDeviceLocation()
        }
        
        updateThemeButtonUI()
    }

    private fun updateThemeButtonUI() {
        if (isMapDark) {
            binding.ivMapThemeIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.accent_red))
        } else {
            binding.ivMapThemeIcon.setColorFilter(Color.parseColor("#FFD700"))
        }
    }

    private fun loadUserData() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get().addOnSuccessListener { document ->
                if (document.exists()) {
                    val username = document.getString("username") ?: "User"
                    binding.tvUsernameBadge.text = username.uppercase()
                    binding.tvUsernameDrawer.text = username
                }
            }
        } else {
            binding.tvUsernameBadge.text = "ADMIN"
            binding.tvUsernameDrawer.text = "Admin"
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        setMapStyle(isMapDark)
        checkPrivacyAndEnableLocation()
        getDeviceLocation()
    }

    /**
     * Helper to create a small resized version of the jeepney icon for future use.
     */
    private fun getJeepneyIcon(): BitmapDescriptor {
        val drawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_jeepney)
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable?.setBounds(0, 0, canvas.width, canvas.height)
        drawable?.draw(canvas)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun checkPrivacyAndEnableLocation() {
        if (!::mMap.isInitialized) return

        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isLiveTrackingEnabled = sharedPref.getBoolean("live_tracking_enabled", true)

        if (isLiveTrackingEnabled) {
            enableMyLocation()
        } else {
            mMap.isMyLocationEnabled = false
            Toast.makeText(requireContext(), "Live tracking is disabled in settings", Toast.LENGTH_SHORT).show()
        }
    }

    private fun enableMyLocation() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            mMap.isMyLocationEnabled = true
            mMap.uiSettings.isMyLocationButtonEnabled = false
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getDeviceLocation() {
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isLiveTrackingEnabled = sharedPref.getBoolean("live_tracking_enabled", true)
        
        if (!isLiveTrackingEnabled) return

        try {
            if (mMap.isMyLocationEnabled) {
                val locationResult = fusedLocationClient.lastLocation
                locationResult.addOnCompleteListener(requireActivity()) { task ->
                    if (task.isSuccessful) {
                        val lastKnownLocation = task.result
                        if (lastKnownLocation != null) {
                            // Check if the user is in Bulacan or nearby
                            if (isPointInBulacan(lastKnownLocation.latitude, lastKnownLocation.longitude)) {
                                mMap.animateCamera(
                                    CameraUpdateFactory.newLatLngZoom(
                                        LatLng(lastKnownLocation.latitude, lastKnownLocation.longitude),
                                        15f
                                    )
                                )
                            } else {
                                // Not in Bulacan, zoom to Bulacan area
                                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(bulacanCenter, 11f))
                            }
                        }
                    } else {
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(bulacanCenter, 11f))
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.e("Exception: %s", e.message, e)
        }
    }

    /**
     * Approximate bounding box check for Bulacan.
     */
    private fun isPointInBulacan(lat: Double, lng: Double): Boolean {
        return lat in 14.6..15.2 && lng in 120.7..121.2
    }

    private fun setMapStyle(isDark: Boolean) {
        if (!::mMap.isInitialized) return
        try {
            val styleResource = if (isDark) R.raw.map_style_dark else R.raw.map_style_light
            val success = mMap.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(requireContext(), styleResource)
            )
            if (!success) {
                mMap.setMapStyle(null)
            }
        } catch (e: Resources.NotFoundException) {
            mMap.setMapStyle(null)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}