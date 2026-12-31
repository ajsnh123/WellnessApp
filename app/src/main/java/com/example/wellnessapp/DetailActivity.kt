package com.example.wellnessapp

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.databinding.ActivityDetailBinding
import com.example.wellnessapp.databinding.ItemBarBinding
import com.example.wellnessapp.databinding.ItemDayBinding
import com.example.wellnessapp.model.HealthRecord
import com.example.wellnessapp.model.SummaryDay
import com.example.wellnessapp.network.RetrofitClient
import com.example.wellnessapp.ui.averageMood
import com.example.wellnessapp.ui.fillRecords
import com.example.wellnessapp.ui.formatNumber
import com.example.wellnessapp.ui.formatType
import com.example.wellnessapp.ui.roundNumber
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Author: ajsnh123
class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    private var type = "SLEEP"
    private var color = R.color.sleep
    private var lightColor = R.color.sleep_light
    private var unit = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        type = intent.getStringExtra("type") ?: "SLEEP"
        when (type) {
            "SLEEP" -> setupType(R.color.sleep, R.color.sleep_light, R.color.sleep_tip, R.drawable.ic_sleep, R.string.unit_sleep)
            "EXERCISE" -> setupType(R.color.exercise, R.color.exercise, R.color.exercise_tip, R.drawable.ic_exercise, R.string.unit_exercise)
            "WATER" -> setupType(R.color.water, R.color.water_light, R.color.water_tip, R.drawable.ic_water, R.string.unit_water)
            else -> setupType(R.color.mood, R.color.mood, R.color.mood_tip, R.drawable.ic_mood, R.string.unit_mood)
        }

        binding.textViewTitle.text = formatType(type)
        binding.textViewRecords.text = getString(R.string.type_records, formatType(type))
        binding.buttonBack.setOnClickListener { finish() }
        binding.buttonAnalysis.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
                .putExtra("open_insights", true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadDetail()
    }

    private fun setupType(color: Int, lightColor: Int, tipColor: Int, icon: Int, unit: Int) {
        this.color = color
        this.lightColor = lightColor
        this.unit = getString(unit)
        binding.textViewTip.backgroundTintList = ColorStateList.valueOf(getColor(tipColor))
        binding.textViewTip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0)
        binding.textViewTip.compoundDrawableTintList = ColorStateList.valueOf(getColor(color))
    }

    private fun loadDetail() {
        lifecycleScope.launch {
            try {
                val summaryResponse = RetrofitClient.api.getSummary()
                val goalsResponse = RetrofitClient.api.getGoals()
                val recordsResponse = RetrofitClient.api.getRecords()
                val summary = summaryResponse.body()
                val goals = goalsResponse.body()
                val records = recordsResponse.body()

                if (summary != null && goals != null && records != null) {
                    val goal = goals.find { it.goalType == type && it.active }?.targetValue
                    val dailyGoal = if (type == "EXERCISE") null else goal
                    val weekRecords = records.filter { it.recordType == type && it.recordDate >= summary.from }
                    val average = when (type) {
                        "SLEEP" -> summary.averages.sleepHours
                        "EXERCISE" -> summary.averages.exerciseMinutesPerWeek
                        "WATER" -> summary.averages.waterMl
                        else -> averageMood(summary.days)
                    }

                    showAverage(average, goal)
                    showChart(summary.days, dailyGoal)
                    showStats(summary.days, dailyGoal, weekRecords.size)
                    showInsight(average, goal)
                    showRecords(weekRecords)
                } else if (summaryResponse.code() == 401 || goalsResponse.code() == 401 || recordsResponse.code() == 401) {
                    WellnessApplication.session.clear()
                    startActivity(Intent(this@DetailActivity, LoginActivity::class.java))
                    finish()
                } else {
                    val failed = listOf(summaryResponse, goalsResponse, recordsResponse).first { !it.isSuccessful }
                    showToast(getString(R.string.error_unknown, failed.code()))
                }
            } catch (e: Exception) {
                Log.e("Detail", "load failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }

    private fun getValue(day: SummaryDay): Double {
        return when (type) {
            "SLEEP" -> day.sleepHours
            "EXERCISE" -> day.exerciseMinutes
            "WATER" -> day.waterMl
            else -> day.mood ?: 0.0
        }
    }

    private fun showAverage(average: Double?, goal: Double?) {
        if (average == null) {
            binding.textViewAverage.text = getString(R.string.no_value)
            binding.textViewUnit.text = getString(R.string.not_enough_data)
        } else {
            binding.textViewAverage.text = formatNumber(average)
            binding.textViewUnit.text = unit
        }

        if (type == "MOOD") {
            binding.textViewGoal.visibility = View.GONE
        } else if (goal == null) {
            binding.textViewGoal.text = getString(R.string.no_goal)
        } else {
            binding.textViewGoal.text = getString(R.string.goal_value, formatNumber(goal), unit)
        }
    }

    private fun showChart(days: List<SummaryDay>, goal: Double?) {
        val chartHeight = 150 * resources.displayMetrics.density
        val max = maxOf(days.maxOfOrNull { getValue(it) } ?: 0.0, goal ?: 0.0)

        binding.layoutBars.removeAllViews()
        binding.layoutDays.removeAllViews()

        for (day in days) {
            val value = getValue(day)
            val bar = ItemBarBinding.inflate(layoutInflater, binding.layoutBars, true)
            if (value > 0) {
                val barColor = if (goal == null || value >= goal) color else lightColor
                bar.textViewValue.text = formatNumber(value)
                bar.viewBar.layoutParams.height = (chartHeight * value / max).toInt()
                bar.viewBar.backgroundTintList = ColorStateList.valueOf(getColor(barColor))
            }

            val label = ItemDayBinding.inflate(layoutInflater, binding.layoutDays, true)
            label.textViewDay.text =
                LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
        }

        if (goal != null) {
            val params = binding.viewGoalLine.layoutParams as ViewGroup.MarginLayoutParams
            params.bottomMargin = (chartHeight * goal / max).toInt()
            binding.viewGoalLine.layoutParams = params
            binding.viewGoalLine.visibility = View.VISIBLE
            binding.textViewLegend.visibility = View.VISIBLE
        }
    }

    private fun showStats(days: List<SummaryDay>, goal: Double?, recordCount: Int) {
        val none = getString(R.string.no_value)
        val values = days.map { getValue(it) }.filter { it > 0 }
        val lowest = values.minOrNull()?.let { formatNumber(it) } ?: none
        val highest = values.maxOrNull()?.let { formatNumber(it) } ?: none
        val logged = "${values.size}/${days.size}"
        val onGoal = if (goal == null || values.isEmpty()) none else "${values.count { it >= goal }}/${values.size}"

        binding.apply {
            when (type) {
                "SLEEP" -> {
                    showStat(textViewStat1, textViewLabel1, onGoal, R.string.stat_on_goal)
                    showStat(textViewStat2, textViewLabel2, lowest, R.string.stat_shortest)
                    showStat(textViewStat3, textViewLabel3, highest, R.string.stat_longest)
                    showStat(textViewStat4, textViewLabel4, formatNumber(roundNumber(days.sumOf { it.napHours })), R.string.stat_naps)
                }
                "EXERCISE" -> {
                    showStat(textViewStat1, textViewLabel1, logged, R.string.stat_active_days)
                    showStat(textViewStat2, textViewLabel2, recordCount.toString(), R.string.stat_sessions)
                    showStat(textViewStat3, textViewLabel3, highest, R.string.stat_best_day)
                    showStat(textViewStat4, textViewLabel4, formatNumber(roundNumber(values.sum())), R.string.stat_total)
                }
                "WATER" -> {
                    showStat(textViewStat1, textViewLabel1, onGoal, R.string.stat_on_goal)
                    showStat(textViewStat2, textViewLabel2, lowest, R.string.stat_lowest_ml)
                    showStat(textViewStat3, textViewLabel3, highest, R.string.stat_highest_ml)
                    showStat(textViewStat4, textViewLabel4, logged, R.string.stat_days_logged)
                }
                else -> {
                    showStat(textViewStat1, textViewLabel1, logged, R.string.stat_days_logged)
                    showStat(textViewStat2, textViewLabel2, lowest, R.string.stat_lowest)
                    showStat(textViewStat3, textViewLabel3, highest, R.string.stat_highest)
                    showStat(textViewStat4, textViewLabel4, values.count { it >= 4 }.toString(), R.string.stat_good_days)
                }
            }
        }
    }

    private fun showStat(valueView: TextView, labelView: TextView, value: String, label: Int) {
        valueView.text = value
        labelView.text = getString(label)
    }

    private fun showInsight(average: Double?, goal: Double?) {
        if (average == null) {
            binding.textViewInsight.text = getString(R.string.log_more)
            binding.textViewTip.text = getString(R.string.tip_log)
            return
        }

        val low = if (type == "MOOD") average < 3 else goal != null && average < goal
        if (goal == null) {
            binding.textViewInsight.text = getString(R.string.average_only, formatNumber(average), unit)
        } else if (low) {
            binding.textViewInsight.text =
                getString(R.string.below_goal, formatNumber(roundNumber(goal - average)), unit)
        } else {
            binding.textViewInsight.text = getString(R.string.above_goal, formatNumber(average), unit)
        }

        val tip = when (type) {
            "SLEEP" -> if (low) R.string.tip_sleep_low else R.string.tip_sleep
            "EXERCISE" -> if (low) R.string.tip_exercise_low else R.string.tip_exercise
            "WATER" -> if (low) R.string.tip_water_low else R.string.tip_water
            else -> if (low) R.string.tip_mood_low else R.string.tip_mood
        }
        binding.textViewTip.text = getString(tip)
    }

    private fun showRecords(records: List<HealthRecord>) {
        binding.textViewNoRecords.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
        fillRecords(binding.layoutRecords, records)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
