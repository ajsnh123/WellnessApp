package com.example.wellnessapp.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.wellnessapp.databinding.RowActionBinding
import com.example.wellnessapp.model.PendingAction

// Author: ajsnh123
class ActionAdapter(
    private val context: Context,
    private val actions: List<PendingAction>,
    private val onApprove: (PendingAction) -> Unit,
    private val onReject: (PendingAction) -> Unit
) : BaseAdapter() {

    override fun getCount(): Int = actions.size

    override fun getItem(position: Int): Any = actions[position]

    override fun getItemId(position: Int): Long = actions[position].id

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val b = if (convertView == null) {
            RowActionBinding.inflate(LayoutInflater.from(context), parent, false)
        } else {
            RowActionBinding.bind(convertView)
        }
        val action = actions[position]

        b.textViewDescription.text = action.description
        b.buttonApprove.setOnClickListener { onApprove(action) }
        b.buttonReject.setOnClickListener { onReject(action) }

        return b.root
    }
}
