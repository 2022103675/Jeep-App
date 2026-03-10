package com.thesis.jeepapp.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentProfileSettingsBinding

class ProfileSettingsFragment : Fragment() {

    private var _binding: FragmentProfileSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var currentUsername = "" 

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupListeners()
        loadUserData()
    }

    private fun loadUserData() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get().addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUsername = document.getString("username") ?: ""
                    val email = document.getString("email") ?: ""
                    val contact = document.getString("contact") ?: ""
                    
                    binding.etUsername.setText(currentUsername)
                    binding.etEmail.setText(email)
                    binding.etContact.setText(contact)
                    
                    setupUI()
                    updateProfileStatus()
                }
            }
        } else {
            // Admin/Tester bypass (hardcoded session)
            currentUsername = "admin"
            binding.etUsername.setText(currentUsername)
            setupUI()
        }
    }

    private fun setupUI() {
        if (currentUsername.lowercase() == "admin") {
            binding.tvStatusHeader.text = "Admin Profile"
            binding.ivStatusIcon.setImageResource(R.drawable.ic_person)
            binding.ivStatusIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.progress_start))
            binding.vStatusLine.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            binding.tvStatusDescription.text = "Admin account does not require profile completion."
            binding.pbStatus.visibility = View.GONE
            binding.vStatusLine.visibility = View.VISIBLE

            // Ensure Admin cannot edit anything
            binding.etUsername.isEnabled = false
            binding.etContact.isEnabled = false
            binding.etEmail.isEnabled = false
            binding.btnSave.visibility = View.GONE
        } else {
            binding.tvStatusHeader.text = "Profile Status"
            binding.pbStatus.visibility = View.VISIBLE
            binding.vStatusLine.visibility = View.GONE
            binding.btnSave.visibility = View.VISIBLE
            
            // Allow User to edit username and contact, but lock email
            binding.etUsername.isEnabled = true
            binding.etContact.isEnabled = true
            binding.etEmail.isEnabled = false 
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateProfileStatus()
            }
        }

        binding.etUsername.addTextChangedListener(textWatcher)
        binding.etContact.addTextChangedListener(textWatcher)
        binding.etEmail.addTextChangedListener(textWatcher)

        binding.btnSave.setOnClickListener {
            saveUserData()
        }
    }

    private fun saveUserData() {
        val uid = auth.currentUser?.uid ?: return
        val updates = hashMapOf<String, Any>(
            "username" to binding.etUsername.text.toString().trim(),
            "contact" to binding.etContact.text.toString().trim()
        )
        
        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Profile updated!", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateProfileStatus() {
        if (currentUsername.lowercase() == "admin") return

        val fields = listOf(
            binding.etUsername.text.toString(),
            binding.etContact.text.toString(),
            binding.etEmail.text.toString()
        )

        val filledFields = fields.count { it.isNotBlank() }
        val totalFields = fields.size
        val progress = (filledFields.toFloat() / totalFields.toFloat() * 100).toInt()

        binding.pbStatus.progress = progress

        when {
            filledFields == totalFields -> {
                binding.tvStatusHeader.text = "Profile Complete"
                binding.tvStatusDescription.text = "Your profile is fully updated!"
                binding.ivStatusIcon.setColorFilter(ContextCompat.getColor(requireContext(), android.R.color.holo_green_light))
            }
            filledFields == 0 -> {
                binding.tvStatusHeader.text = "Profile Incomplete"
                binding.tvStatusDescription.text = "$totalFields fields need to be filled up."
                binding.ivStatusIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.accent_red))
            }
            else -> {
                val remaining = totalFields - filledFields
                binding.tvStatusHeader.text = "Profile Incomplete"
                binding.tvStatusDescription.text = "$remaining field${if (remaining > 1) "s" else ""} not yet filled up."
                binding.ivStatusIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.badge_yellow))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}