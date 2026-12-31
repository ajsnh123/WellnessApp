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
import com.example.wellnessapp.RecordEditActivity
import com.example.wellnessapp.WellnessApplication
import com.example.wellnessapp.databinding.FragmentRecordsBinding
import com.example.wellnessapp.model.HealthRecord
import com.example.wellnessapp.network.RetrofitClient
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// Author: ajsnh123
class RecordsFragment : Fragment() {

    private var _binding: FragmentRecordsBinding? = null
    private val binding get() = _binding!!

    private var allRecords: List<HealthRecord> = emptyList()
    private var selectedDate = LocalDate.now()
    private var currentMonth = YearMonth.now()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showCalendar()

        binding.buttonPrevious.setOnClickListener {
            changeMonth(currentMonth.minusMonths(1))
        }

        binding.buttonNext.setOnClickListener {
            changeMonth(currentMonth.plusMonths(1))
        }

        binding.fabAdd.setOnClickListener {
            val intent = Intent(requireContext(), RecordEditActivity::class.java)
                .putExtra("record_date", selectedDate.toString())
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadRecords()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecordsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun changeMonth(month: YearMonth) {
        currentMonth = month
        if (month == YearMonth.now()) {
            selectedDate = LocalDate.now()
        } else {
            selectedDate = month.atDay(1)
        }
        showCalendar()
        showRecords()
    }

    private fun showCalendar() {
        val days = mutableListOf<LocalDate?>()
        val blanks = currentMonth.atDay(1).dayOfWeek.value % 7
        for (i in 1..blanks) {
            days.add(null)
        }
        for (day in 1..currentMonth.lengthOfMonth()) {
            days.add(currentMonth.atDay(day))
        }

        val recordDates = allRecords.map { it.recordDate }

        binding.textViewMonth.text =
            currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        binding.buttonNext.isEnabled = currentMonth < YearMonth.now()
        binding.gridViewCalendar.adapter =
            CalendarAdapter(requireContext(), days, recordDates, selectedDate)

        binding.gridViewCalendar.setOnItemClickListener { _, _, position, _ ->
            val day = days[position]
            if (day != null && day <= LocalDate.now()) {
                selectedDate = day
                showCalendar()
                showRecords()
            }
        }
    }

    private fun showRecords() {
        val dayRecords = allRecords.filter { it.recordDate == selectedDate.toString() }

        binding.listViewRecords.adapter = RecordAdapter(requireContext(), dayRecords)
        if (dayRecords.isEmpty()) {
            binding.textViewEmpty.visibility = View.VISIBLE
        } else {
            binding.textViewEmpty.visibility = View.GONE
        }

        binding.listViewRecords.setOnItemClickListener { _, _, position, _ ->
            val record = dayRecords[position]
            val intent = Intent(requireContext(), RecordEditActivity::class.java)
                .putExtra("record_id", record.id)
            startActivity(intent)
        }
    }

    private fun loadRecords() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getRecords()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    allRecords = body
                    showCalendar()
                    showRecords()
                } else if (response.code() == 401) {
                    WellnessApplication.session.clear()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    requireActivity().finish()
                } else {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.error_unknown, response.code()),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                Toast.makeText(
                    requireContext(),
                    getString(R.string.error_network),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
