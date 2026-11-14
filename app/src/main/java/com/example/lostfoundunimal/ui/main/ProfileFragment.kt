package com.example.lostfoundunimal.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.FragmentProfileBinding
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvEmail.text = FirebaseAuth.getInstance().currentUser?.email.orEmpty()

        UserRepository().getProfile { result ->
            val b = _binding ?: return@getProfile  // fragment sudah ditutup
            result.onSuccess {
                b.tvNama.text = it.nama
                b.tvNoHp.text = it.noHp
            }
        }

        binding.btnLogout.setOnClickListener {
            AuthRepository().logout()
            startActivity(
                Intent(requireContext(), LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
