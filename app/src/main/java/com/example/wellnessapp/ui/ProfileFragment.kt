package com.example.wellnessapp.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.LoginActivity
import com.example.wellnessapp.R
import com.example.wellnessapp.WellnessApplication
import com.example.wellnessapp.databinding.FragmentProfileBinding
import com.example.wellnessapp.model.Goal
import com.example.wellnessapp.model.GoalRequest
import com.example.wellnessapp.model.Preferences
import com.example.wellnessapp.network.RetrofitClient
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Author: ajsnh123 (original), Chen Qijiang (updates)
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private var goals: List<Goal> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.textViewSignedIn.text = getString(R.string.signed_in_as, WellnessApplication.session.getDisplayName())
        binding.buttonLogout.setOnClickListener { logout() }

        binding.layoutSleepGoal.helperText = getString(R.string.goal_range, "4", "12")
        binding.layoutExerciseGoal.helperText = getString(R.string.goal_range, "30", "1500")
        binding.layoutWaterGoal.helperText = getString(R.string.goal_range, "500", "5000")
        binding.buttonSaveGoals.setOnClickListener { saveGoals() }

        loadGoals()
        loadPreferences()
    }

    private fun loadGoals() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getGoals()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    goals = body
                    for (goal in goals) {
                        val text = formatNumber(goal.targetValue)
                        when (goal.goalType) {
                            "SLEEP" -> binding.editSleepGoal.setText(text)
                            "EXERCISE" -> binding.editExerciseGoal.setText(text)
                            "WATER" -> binding.editWaterGoal.setText(text)
                        }
                    }
                    binding.buttonSaveGoals.isEnabled = true
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun saveGoals() {
        val sleep = readGoal(binding.layoutSleepGoal, "SLEEP", 4, 12)
        val exercise = readGoal(binding.layoutExerciseGoal, "EXERCISE", 30, 1500)
        val water = readGoal(binding.layoutWaterGoal, "WATER", 500, 5000)
        if (sleep == null || exercise == null || water == null) return

        binding.buttonSaveGoals.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.updateGoals(listOf(sleep, exercise, water))
                if (response.isSuccessful) {
                    showMessage(getString(R.string.goals_saved))
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }

            binding.buttonSaveGoals.isEnabled = true
        }
    }

    private fun loadPreferences() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getPreferences()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    showPreferences(body)
                } else {
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun showPreferences(preferences: Preferences) {
        binding.switchAutoReminders.setOnCheckedChangeListener(null)
        binding.switchAutoReminders.isChecked = preferences.allowAutoReminders
        binding.switchAutoReminders.isEnabled = true
        binding.switchAutoReminders.setOnCheckedChangeListener { _, isChecked ->
            savePreferences(preferences, preferences.copy(allowAutoReminders = isChecked))
        }
        binding.buttonWindow.isEnabled = true
        binding.buttonWindow.setOnClickListener { editWindow(preferences) }
        binding.textViewWindow.text = getString(
            R.string.reminder_window,
            preferences.reminderWindowStart,
            preferences.reminderWindowEnd
        )
    }

    private fun editWindow(old: Preferences) {
        val format = DateTimeFormatter.ofPattern("HH:mm")
        pickTime(R.string.window_start, old.reminderWindowStart) { start ->
            pickTime(R.string.window_end, old.reminderWindowEnd) { end ->
                if (start >= end) {
                    showMessage(getString(R.string.invalid_window))
                } else {
                    savePreferences(old, old.copy(
                        reminderWindowStart = start.format(format),
                        reminderWindowEnd = end.format(format)
                    ))
                }
            }
        }
    }

    private fun pickTime(title: Int, value: String, onPicked: (LocalTime) -> Unit) {
        val time = LocalTime.parse(value)
        TimePickerDialog(requireContext(), { _, hour, minute ->
            onPicked(LocalTime.of(hour, minute))
        }, time.hour, time.minute, true).apply {
            setTitle(title)
            show()
        }
    }

    private fun savePreferences(old: Preferences, updated: Preferences) {
        binding.buttonWindow.isEnabled = false
        binding.switchAutoReminders.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response =
                    RetrofitClient.api.updatePreferences(updated)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    showPreferences(body)
                } else {
                    showPreferences(old)
                    showFailure(response.code())
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showPreferences(old)
                showMessage(getString(R.string.error_network))
            }
        }
    }

    private fun readGoal(layout: TextInputLayout, type: String, min: Int, max: Int): GoalRequest? {
        val value = layout.editText?.text.toString().toDoubleOrNull()
        if (value == null || value < min || value > max) {
            layout.error = getString(R.string.error_goal_range, min.toString(), max.toString())
            return null
        }

        layout.error = null
        val active = goals.find { it.goalType == type }?.active ?: true
        return GoalRequest(type, value, active)
    }

    private fun showFailure(code: Int) {
        if (code == 401) {
            WellnessApplication.session.clear()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finish()
        } else {
            showMessage(getString(R.string.error_unknown, code))
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun logout() {
        binding.apply {
            buttonLogout.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    RetrofitClient.api.logout()
                } catch (e: Exception) {
                    if (isActive) Log.e("Logout", "request failed", e)
                } finally {
                    WellnessApplication.session.clear()
                }
                if (!isActive) return@launch
                startActivity(Intent(requireContext(), LoginActivity::class.java))
                requireActivity().finish()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
