package com.example.wellnessapp.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.wellnessapp.databinding.RowDayBinding
import java.time.LocalDate

// Author: ajsnh123
class CalendarAdapter(
    private val context: Context,
    private val days: List<LocalDate?>,
    private val recordDates: List<String>,
    private val selectedDate: LocalDate
) : BaseAdapter() {

    override fun getCount(): Int = days.size

    override fun getItem(position: Int): Any? = days[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val b = if (convertView == null) {
            RowDayBinding.inflate(LayoutInflater.from(context), parent, false)
        } else {
            RowDayBinding.bind(convertView)
        }
        val day = days[position]

        if (day == null) {
            b.root.visibility = View.INVISIBLE
            return b.root
        }

        b.root.visibility = View.VISIBLE
        b.textViewDay.text = day.dayOfMonth.toString()
        b.textViewDay.isActivated = day == selectedDate
        b.textViewDay.isEnabled = day <= LocalDate.now()

        if (day.toString() in recordDates) {
            b.viewDot.visibility = View.VISIBLE
        } else {
            b.viewDot.visibility = View.GONE
        }

        return b.root
    }
}
