package com.example.wellnessapp.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.wellnessapp.databinding.RowRecordBinding
import com.example.wellnessapp.model.HealthRecord


// Author: ajsnh123
class RecordAdapter(

    private val context: Context,

    private val records: List<HealthRecord>

) : BaseAdapter() {
    
    override fun getCount(): Int = records.size

    override fun getItem(position: Int): Any = records[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val b = if (convertView == null) {
            RowRecordBinding.inflate(LayoutInflater.from(context), parent, false)
        } else {
            RowRecordBinding.bind(convertView)
        }
        val record = records[position]

        if (record.exerciseType != null) {
            b.textViewType.text = "${formatType(record.recordType)} · ${formatType(record.exerciseType)}"
        } else if (record.sleepKind == "NAP") {
            b.textViewType.text = "${formatType(record.recordType)} · ${formatType(record.sleepKind)}"
        } else {
            b.textViewType.text = formatType(record.recordType)
        }

        b.textViewDate.text = record.recordDate

        b.textViewValue.text = formatNumber(record.value)

        b.textViewUnit.text = record.unit

        b.imageViewBadge.setImageResource(getTypeBadge(record.recordType))

        if (record.note != null) {

            b.textViewNote.text = record.note

            b.textViewNote.visibility = View.VISIBLE

        } else {

            b.textViewNote.visibility = View.GONE
        }

        return b.root
    }
}