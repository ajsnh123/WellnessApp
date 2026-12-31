package com.example.wellnessapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.databinding.ActivityRecordEditBinding
import com.example.wellnessapp.model.RecordRequest
import com.example.wellnessapp.network.RetrofitClient
import com.example.wellnessapp.network.problem
import kotlinx.coroutines.launch
import java.time.LocalDate

// Author: ajsnh123 (original), Chen Qijiang (updates)
class RecordEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecordEditBinding

    private var recordId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRecordEditBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        recordId = intent.getLongExtra("record_id", -1L)

        if(recordId != -1L){
            binding.textViewTitle.text = getString(R.string.edit_record)
            loadRecord()
            binding.buttonDelete.visibility = View.VISIBLE
            binding.buttonDelete.setOnClickListener { confirmDelete() }
        }

        binding.apply {
            editDate.setText(intent.getStringExtra("record_date") ?: LocalDate.now().toString())

            editDate.isFocusable = false
            editDate.setOnClickListener {
                val date = LocalDate.parse(editDate.text.toString())
                DatePickerDialog(this@RecordEditActivity, { _, year, month, day ->
                    editDate.setText(LocalDate.of(year, month + 1, day).toString())
                    layoutDate.error = null
                }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                    datePicker.maxDate = System.currentTimeMillis()
                    show()
                }
            }

            spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selected = spinnerType.selectedItem.toString()
                    layoutValue.error = null
                    layoutValue.hint = getString(when (selected) {
                        "SLEEP" -> R.string.value_sleep
                        "EXERCISE" -> R.string.value_exercise
                        "WATER" -> R.string.value_water
                        else -> R.string.value_mood
                    })
                    if (selected == "SLEEP") {
                        groupSleepKind.visibility = View.VISIBLE
                    } else {
                        groupSleepKind.visibility = View.GONE
                    }
                    if (selected == "EXERCISE") {
                        groupExerciseType.visibility = View.VISIBLE
                    } else {
                        groupExerciseType.visibility = View.GONE
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

            buttonSave.setOnClickListener { save() }
        }
    }

    private fun save() {
        binding.apply {
            layoutDate.error = null
            layoutValue.error = null
            layoutNote.error = null

            val type = spinnerType.selectedItem.toString()
            val value = editValue.text.toString().trim().toDoubleOrNull()
            val note = editNote.text.toString().trim()
            if (value == null) {
                layoutValue.error = getString(R.string.error_value_required)
                return
            }
            val valid = when (type) {
                "SLEEP" -> value > 0 && value <= 24
                "EXERCISE" -> value > 0 && value <= 1440
                "WATER" -> value > 0 && value <= 20000
                else -> value in 1.0..5.0 && value % 1.0 == 0.0
            }
            if (!valid) {
                layoutValue.error = getString(if (type == "MOOD") R.string.invalid_mood else R.string.invalid_value)
                return
            }
            var sleepKind: String? = null
            if (type == "SLEEP") {
                sleepKind = spinnerSleepKind.selectedItem.toString()
            }
            var exerciseType: String? = null
            if (type == "EXERCISE") {
                exerciseType = spinnerExerciseType.selectedItem.toString()
            }

            buttonSave.isEnabled = false
            val request = RecordRequest(type, editDate.text.toString().trim(), value, sleepKind, note.ifEmpty { null }, exerciseType)
            lifecycleScope.launch {
                try {
                    val response = if (recordId == -1L) {
                        RetrofitClient.api.createRecord(request)
                    } else {
                        RetrofitClient.api.updateRecord(recordId, request)
                    }
                    if (response.isSuccessful) {
                        showToast(getString(R.string.record_saved))
                        finish()
                    }else if(response.code() == 400){
                        val fields = mapOf(
                            "recordDate" to layoutDate,
                            "value" to layoutValue,
                            "note" to layoutNote
                        )
                        val problem = response.problem()
                        fields.forEach { (key, layout) -> layout.error = problem?.errors?.get(key)?.firstOrNull() }
                    }else if (response.code() == 401){
                        WellnessApplication.session.clear()
                        startActivity(Intent(this@RecordEditActivity, LoginActivity::class.java))
                        finish()
                    } else {
                        showToast(response.problem()?.title ?: getString(R.string.error_unknown, response.code()))
                    }
                }catch (e : Exception){
                    Log.e("RecordEdit", "request failed", e)
                    showToast(getString(R.string.error_network))
                } finally {
                    buttonSave.isEnabled = true
                }
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun loadRecord() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getRecord(recordId)
                val record = response.body()
                if (response.isSuccessful && record != null) {
                    binding.apply {
                        editDate.setText(record.recordDate)
                        editValue.setText(record.value.toString())
                        if (record.note != null) {
                            editNote.setText(record.note)
                        }

                        val types = resources.getStringArray(R.array.record_types)
                        spinnerType.setSelection(types.indexOf(record.recordType))

                        if (record.sleepKind != null) {
                            val sleepKinds = resources.getStringArray(R.array.record_sleep_kinds)
                            spinnerSleepKind.setSelection(sleepKinds.indexOf(record.sleepKind))
                        }

                        if (record.exerciseType != null) {
                            val exerciseTypes = resources.getStringArray(R.array.record_exercise_types)
                            spinnerExerciseType.setSelection(exerciseTypes.indexOf(record.exerciseType))
                        }
                    }
                } else {
                    showToast(getString(R.string.error_unknown, response.code()))
                    finish()
                }
            } catch (e: Exception) {
                Log.e("RecordEdit", "load failed", e)
                showToast(getString(R.string.error_network))
                finish()
            }
        }
    }

    private fun confirmDelete(){
        AlertDialog.Builder(this)
            .setMessage(R.string.delete_confirm)
            .setPositiveButton(R.string.delete) { _, _ -> deleteRecord() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteRecord() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteRecord(recordId)
                if (response.isSuccessful) {
                    showToast(getString(R.string.record_deleted))
                    finish()
                } else if (response.code() == 401) {
                    WellnessApplication.session.clear()
                    startActivity(Intent(this@RecordEditActivity, LoginActivity::class.java))
                    finish()
                } else {
                    showToast(getString(R.string.error_unknown, response.code()))
                }
            } catch (e: Exception) {
                Log.e("RecordEdit", "delete failed", e)
                showToast(getString(R.string.error_network))
            }
        }
    }
}
