package com.thesis.jeepapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentRegisterBinding

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnRegister.setOnClickListener {
            val name = binding.etFullName.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()
            val confirmPassword = binding.etConfirmPassword.text.toString()

            if (name.isNotEmpty() && username.isNotEmpty() && email.isNotEmpty() && 
                password.isNotEmpty() && confirmPassword.isNotEmpty()) {
                
                if (username.lowercase() == "admin") {
                    Toast.makeText(requireContext(), "Username 'admin' is reserved", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (password == confirmPassword) {
                    checkUsernameAndRegister(email, password, name, username)
                } else {
                    Toast.makeText(requireContext(), "Passwords do not match", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkUsernameAndRegister(email: String, pass: String, name: String, username: String) {
        db.collection("users")
            .whereEqualTo("username", username)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // Username is completely new
                    registerOrLinkAccount(email, pass, name, username)
                } else {
                    // Username exists. Check if it belongs to the same email (orphaned profile)
                    val existingEmail = documents.documents[0].getString("email")
                    if (existingEmail == email) {
                        // It's the same person trying to re-register after deleting Auth account
                        registerOrLinkAccount(email, pass, name, username)
                    } else {
                        Toast.makeText(requireContext(), "Username is already taken", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Error checking username: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun registerOrLinkAccount(email: String, pass: String, name: String, username: String) {
        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.email == email) {
            // Already logged in (e.g. Google Auth), just save profile
            saveUserProfile(currentUser.uid, email, name, username)
        } else {
            // Not logged in, create new Auth account
            registerNewAccount(email, pass, name, username)
        }
    }

    private fun registerNewAccount(email: String, pass: String, name: String, username: String) {
        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                saveUserProfile(auth.currentUser?.uid, email, name, username)
            } else {
                if (task.exception is FirebaseAuthUserCollisionException) {
                    // Auth account exists. Force login and update profile.
                    auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { loginTask ->
                        if (loginTask.isSuccessful) {
                            saveUserProfile(auth.currentUser?.uid, email, name, username)
                        } else {
                            Toast.makeText(requireContext(), "Account exists. Please log in.", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveUserProfile(userId: String?, email: String, name: String, username: String) {
        if (userId == null) return
        
        val user = hashMapOf(
            "fullName" to name,
            "username" to username,
            "email" to email,
            "contact" to ""
        )

        // Using .set() with Merge will overwrite existing data or create it if missing
        db.collection("users").document(userId).set(user)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                findNavController().navigate(R.id.action_registerFragment_to_mapFragment)
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Failed to save profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}