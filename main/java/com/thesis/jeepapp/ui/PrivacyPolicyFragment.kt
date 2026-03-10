package com.thesis.jeepapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.thesis.jeepapp.R
import com.thesis.jeepapp.databinding.FragmentPrivacyPolicyBinding

class PrivacyPolicyFragment : Fragment() {

    private var _binding: FragmentPrivacyPolicyBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPrivacyPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnDeleteAccount.setOnClickListener {
            checkAdminAndDelete()
        }
    }

    private fun checkAdminAndDelete() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get().addOnSuccessListener { document ->
                if (document.exists()) {
                    val username = document.getString("username") ?: ""
                    if (username.lowercase() == "admin") {
                        Toast.makeText(requireContext(), "The admin account cannot be deleted.", Toast.LENGTH_LONG).show()
                    } else {
                        showDeleteAccountDialog()
                    }
                } else {
                    // Document doesn't exist, allow deletion of Auth account
                    showDeleteAccountDialog()
                }
            }.addOnFailureListener {
                // If we can't check, play it safe
                showDeleteAccountDialog()
            }
        }
    }

    private fun showDeleteAccountDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Account")
            .setMessage("Are you sure you want to delete your account? This action is permanent and will remove all your data.")
            .setPositiveButton("Delete") { _, _ ->
                deleteUserAccount()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteUserAccount() {
        val user = auth.currentUser
        val uid = user?.uid

        if (uid != null) {
            // 1. Delete user data from Firestore
            db.collection("users").document(uid).delete()
                .addOnSuccessListener {
                    // 2. Delete user from Firebase Authentication
                    user.delete()
                        .addOnSuccessListener {
                            Toast.makeText(requireContext(), "Account deleted successfully", Toast.LENGTH_SHORT).show()
                            navigateToStart()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(requireContext(), "Error deleting account: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(requireContext(), "Error deleting user data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun navigateToStart() {
        val navOptions = NavOptions.Builder()
            .setPopUpTo(R.id.nav_graph, true)
            .build()
        findNavController().navigate(R.id.startFragment, null, navOptions)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}