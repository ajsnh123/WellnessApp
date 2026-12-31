package com.example.wellnessapp.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.DetailActivity
import com.example.wellnessapp.LoginActivity
import com.example.wellnessapp.R
import com.example.wellnessapp.RecordEditActivity
import com.example.wellnessapp.WellnessApplication
import com.example.wellnessapp.databinding.CardSummaryBinding
import com.example.wellnessapp.databinding.FragmentHomeBinding
import com.example.wellnessapp.model.Goal
import com.example.wellnessapp.model.HealthRecord
import com.example.wellnessapp.model.SummaryDay
import com.example.wellnessapp.network.RetrofitClient
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

// Author: ajsnh123
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.textViewTitle.text =
            getString(R.string.hello, WellnessApplication.session.getDisplayName())
        setupCard(binding.cardSleep, R.string.summary_sleep, "SLEEP", R.color.sleep)
        setupCard(binding.cardExercise, R.string.summary_exercise, "EXERCISE", R.color.exercise)
        setupCard(binding.cardWater, R.string.summary_water, "WATER", R.color.water)
        setupCard(binding.cardMood, R.string.summary_mood, "MOOD", R.color.mood)
        binding.buttonAddRecord.setOnClickListener {
            startActivity(Intent(requireContext(), RecordEditActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadSummary()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadSummary() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val summaryResponse = RetrofitClient.api.getSummary()
                val goalsResponse = RetrofitClient.api.getGoals()
                val recordsResponse = RetrofitClient.api.getRecords()
                val summary = summaryResponse.body()
                val goals = goalsResponse.body()
                val records = recordsResponse.body()

                if (summary != null && goals != null && records != null) {
                    val averages = summary.averages
                    showCard(
                        binding.cardSleep,
                        averages.sleepHours,
                        goals.find { it.goalType == "SLEEP" },
                        getString(R.string.unit_sleep)
                    )
                    showCard(
                        binding.cardExercise,
                        averages.exerciseMinutesPerWeek,
                        goals.find { it.goalType == "EXERCISE" },
                        getString(R.string.unit_exercise)
                    )
                    showCard(
                        binding.cardWater,
                        averages.waterMl,
                        goals.find { it.goalType == "WATER" },
                        getString(R.string.unit_water)
                    )
                    showMood(summary.days)
                    showBars(binding.cardSleep, summary.days.map { it.sleepHours }, R.color.sleep)
                    showBars(binding.cardExercise, summary.days.map { it.exerciseMinutes }, R.color.exercise)
                    showBars(binding.cardWater, summary.days.map { it.waterMl }, R.color.water)
                    showBars(binding.cardMood, summary.days.map { it.mood ?: 0.0 }, R.color.mood)
                    showToday(records.filter { it.recordDate == LocalDate.now().toString() })
                } else if (summaryResponse.code() == 401 || goalsResponse.code() == 401 || recordsResponse.code() == 401) {
                    WellnessApplication.session.clear()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    requireActivity().finish()
                } else {
                    val failed = listOf(summaryResponse, goalsResponse, recordsResponse).first { !it.isSuccessful }
                    showError(getString(R.string.error_unknown, failed.code()))
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                showError(getString(R.string.error_network))
            }
        }
    }

    private fun showToday(records: List<HealthRecord>) {
        binding.textViewNoRecords.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
        fillRecords(binding.layoutRecords, records)
    }

    private fun setupCard(card: CardSummaryBinding, name: Int, type: String, color: Int) {
        card.textViewName.text = getString(name)
        card.imageViewBadge.setImageResource(getTypeBadge(type))
        card.progressGoal.setIndicatorColor(requireContext().getColor(color))
        card.root.setOnClickListener {
            startActivity(Intent(requireContext(), DetailActivity::class.java).putExtra("type", type))
        }
    }

    private fun showMood(days: List<SummaryDay>) {
        showAverage(binding.cardMood, averageMood(days), getString(R.string.unit_mood))
        binding.cardMood.textViewGoal.text = getString(R.string.mood_days, days.count { it.mood != null })
        binding.cardMood.progressGoal.visibility = View.INVISIBLE
    }

    private fun showBars(card: CardSummaryBinding, values: List<Double>, color: Int) {
        val max = values.maxOrNull() ?: 0.0
        for (i in values.indices) {
            val bar = card.layoutBars.getChildAt(i) ?: break
            if (values[i] > 0) {
                bar.layoutParams.height = (card.layoutBars.height * values[i] / max).toInt()
                bar.backgroundTintList = ColorStateList.valueOf(requireContext().getColor(color))
            } else {
                bar.layoutParams.height = card.layoutBars.height / 12
                bar.backgroundTintList = null
            }
            bar.requestLayout()
        }
    }

    private fun showAverage(card: CardSummaryBinding, average: Double?, unit: String) {
        if (average == null) {
            card.textViewAverage.text = "–"
            card.textViewUnit.text = getString(R.string.not_enough_data)
        } else {
            card.textViewAverage.text = formatNumber(average)
            card.textViewUnit.text = unit
        }
    }

    private fun showCard(card: CardSummaryBinding, average: Double?, goal: Goal?, unit: String) {
        showAverage(card, average, unit)

        if (goal == null || !goal.active) {
            card.textViewGoal.text = getString(R.string.no_goal)
            card.progressGoal.visibility = View.INVISIBLE
        } else {
            card.textViewGoal.text =
                getString(R.string.goal_value, formatNumber(goal.targetValue), unit)
            card.progressGoal.visibility = View.VISIBLE
            card.progressGoal.progress = ((average ?: 0.0) / goal.targetValue * 100).toInt()
        }
    }

    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
