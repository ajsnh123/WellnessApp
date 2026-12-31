package com.example.wellnessapp.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.LoginActivity
import com.example.wellnessapp.R
import com.example.wellnessapp.WellnessApplication
import com.example.wellnessapp.databinding.FragmentChatBinding
import com.example.wellnessapp.model.ChatRequest
import com.example.wellnessapp.model.PendingAction
import com.example.wellnessapp.network.RetrofitClient
import com.example.wellnessapp.network.problem
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Author: ajsnh123 (original), Chen Qijiang (updates)
class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonBack.setOnClickListener { requireActivity().finish() }
        binding.buttonSend.setOnClickListener {
            send()
        }
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
        loadActions()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadHistory() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getChatHistory()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    binding.listViewMessages.adapter = MessageAdapter(requireContext(), body)
                    binding.listViewMessages.setSelection(body.size - 1)
                } else if (response.code() == 401) {
                    goToLogin()
                } else {
                    showMessage(getString(R.string.error_unknown, response.code()))
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun send() {
        val message = binding.editMessage.text.toString().trim()
        if (message.isEmpty()) return

        binding.buttonSend.isEnabled = false
        binding.textViewThinking.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.sendMessage(ChatRequest(message))
                if (response.isSuccessful) {
                    if (binding.editMessage.text.toString().trim() == message) binding.editMessage.text.clear()
                    loadHistory()
                    loadActions()
                } else if (response.code() == 503) {
                    showMessage(getString(R.string.ai_unavailable))
                } else if (response.code() == 400) {
                    binding.editMessage.error = response.problem()?.title
                } else if (response.code() == 401) {
                    goToLogin()
                } else {
                    showMessage(getString(R.string.error_unknown, response.code()))
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }

            binding.buttonSend.isEnabled = true
            binding.textViewThinking.visibility = View.GONE
        }
    }

    private fun loadActions() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getPendingActions()
                val actions = response.body()
                if (response.isSuccessful && actions != null) {
                    showActions(actions)
                } else if (response.code() == 401) {
                    goToLogin()
                } else {
                    showMessage(getString(R.string.error_unknown, response.code()))
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun showActions(actions: List<PendingAction>) {
        binding.layoutApproval.visibility = if (actions.isEmpty()) View.GONE else View.VISIBLE
        binding.textViewApproval.text = getString(R.string.approval_count, actions.size)
        binding.layoutActions.removeAllViews()
        if (actions.isEmpty()) return

        val adapter = ActionAdapter(
            requireContext(),
            actions,
            onApprove = { decide(it, true) },
            onReject = { decide(it, false) }
        )
        binding.layoutActions.addView(adapter.getView(0, null, binding.layoutActions))
    }

    private fun decide(action: PendingAction, approved: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = if (approved) {
                    RetrofitClient.api.approveAction(action.id)
                } else {
                    RetrofitClient.api.rejectAction(action.id)
                }
                if (response.isSuccessful) {
                    showMessage(getString(if (approved) R.string.action_approved else R.string.action_rejected))
                    loadActions()
                } else if (response.code() == 401) {
                    goToLogin()
                } else {
                    showMessage(getString(R.string.error_unknown, response.code()))
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun goToLogin() {
        WellnessApplication.session.clear()
        startActivity(Intent(requireContext(), LoginActivity::class.java))
        requireActivity().finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
