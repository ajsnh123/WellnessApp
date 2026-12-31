package com.example.wellnessapp.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.ChatActivity
import com.example.wellnessapp.LoginActivity
import com.example.wellnessapp.R
import com.example.wellnessapp.WellnessApplication
import com.example.wellnessapp.databinding.FragmentInsightsBinding
import com.example.wellnessapp.model.AnalyseRequest
import com.example.wellnessapp.model.PendingAction
import com.example.wellnessapp.model.Reminder
import com.example.wellnessapp.network.RetrofitClient
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Author: ajsnh123 (original), Chen Qijiang (updates)
class InsightsFragment : Fragment() {

    private var _binding: FragmentInsightsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInsightsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonAnalyse.setOnClickListener { analyse() }
        binding.buttonChat.setOnClickListener {
            startActivity(Intent(requireContext(), ChatActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadActions()
        loadReminders()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadActions() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getPendingActions()
                val actions = response.body()
                if (response.isSuccessful && actions != null) {
                    showActions(actions)
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "load actions failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun showActions(actions: List<PendingAction>) {
        binding.textViewNoActions.visibility = if (actions.isEmpty()) View.VISIBLE else View.GONE
        binding.layoutActions.removeAllViews()

        val adapter = ActionAdapter(
            requireContext(),
            actions,
            onApprove = { approve(it) },
            onReject = { reject(it) }
        )
        for (i in actions.indices) {
            binding.layoutActions.addView(adapter.getView(i, null, binding.layoutActions))
        }
    }

    private fun loadReminders() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getReminders()
                val reminders = response.body()
                if (response.isSuccessful && reminders != null) {
                    showReminders(reminders)
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "load reminders failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun showReminders(reminders: List<Reminder>) {
        binding.textViewNoReminders.visibility = if (reminders.isEmpty()) View.VISIBLE else View.GONE
        binding.layoutReminders.removeAllViews()

        val adapter = ReminderAdapter(requireContext(), reminders, onDelete = { confirmDelete(it) })
        for (i in reminders.indices) {
            binding.layoutReminders.addView(adapter.getView(i, null, binding.layoutReminders))
        }
    }

    private fun analyse() {
        binding.buttonAnalyse.isEnabled = false
        binding.progressAnalyse.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.analyse(AnalyseRequest())
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    binding.textViewSummary.text = body.summary
                    loadActions()
                    loadReminders()
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "analyse failed", e)
                showToast(getString(R.string.error_network))
            }

            binding.buttonAnalyse.isEnabled = true
            binding.progressAnalyse.visibility = View.GONE
        }
    }

    private fun approve(action: PendingAction) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.approveAction(action.id)
                if (response.isSuccessful) {
                    showToast(getString(R.string.action_approved))
                    loadActions()
                    loadReminders()
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "approve failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun reject(action: PendingAction) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.rejectAction(action.id)
                if (response.isSuccessful) {
                    showToast(getString(R.string.action_rejected))
                    loadActions()
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "reject failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun confirmDelete(reminder: Reminder) {
        AlertDialog.Builder(requireContext())
            .setMessage(R.string.delete_reminder_confirm)
            .setPositiveButton(R.string.delete) { _, _ -> deleteReminder(reminder) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteReminder(reminder: Reminder) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteReminder(reminder.id)
                if (response.isSuccessful) {
                    showToast(getString(R.string.record_deleted))
                    loadReminders()
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e("Insights", "delete failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun showFailure(code: Int) {
        if (code == 401) {
            WellnessApplication.session.clear()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finish()
        } else if (code == 503) {
            showToast(getString(R.string.ai_unavailable))
        } else {
            showToast(getString(R.string.error_unknown, code))
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
