package com.example.wellnessapp.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.wellnessapp.R
import com.example.wellnessapp.databinding.RowReminderBinding
import com.example.wellnessapp.model.Reminder

// Author: ajsnh123
class ReminderAdapter(
    private val context: Context,
    private val reminders: List<Reminder>,
    private val onDelete: (Reminder) -> Unit
) : BaseAdapter() {

    override fun getCount(): Int = reminders.size

    override fun getItem(position: Int): Any = reminders[position]

    override fun getItemId(position: Int): Long = reminders[position].id

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val b = if (convertView == null) {
            RowReminderBinding.inflate(LayoutInflater.from(context), parent, false)
        } else {
            RowReminderBinding.bind(convertView)
        }
        val reminder = reminders[position]

        b.textViewTime.text = reminder.remindTime
        b.textViewReminderTitle.text = reminder.title
        b.textViewRepeat.setText(if (reminder.repeatDaily) R.string.every_day else R.string.once)
        b.buttonDeleteReminder.setOnClickListener { onDelete(reminder) }

        return b.root
    }
}
