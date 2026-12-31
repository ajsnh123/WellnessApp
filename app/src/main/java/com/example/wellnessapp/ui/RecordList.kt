// Author: ajsnh123
package com.example.wellnessapp.ui

import android.content.Intent
import android.widget.LinearLayout
import com.example.wellnessapp.RecordEditActivity
import com.example.wellnessapp.model.HealthRecord

fun fillRecords(layout: LinearLayout, records: List<HealthRecord>) {
    layout.removeAllViews()

    val adapter = RecordAdapter(layout.context, records)
    for (i in records.indices) {
        val row = adapter.getView(i, null, layout)
        row.setOnClickListener {
            val intent = Intent(layout.context, RecordEditActivity::class.java)
                .putExtra("record_id", records[i].id)
            layout.context.startActivity(intent)
        }
        layout.addView(row)
    }
}
