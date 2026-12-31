package com.example.wellnessapp.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.wellnessapp.databinding.RowMessageBinding
import com.example.wellnessapp.model.ChatMessage

// Author: ajsnh123
class MessageAdapter(
    private val context: Context,
    private val messages: List<ChatMessage>
) : BaseAdapter() {

    override fun getCount(): Int = messages.size

    override fun getItem(position: Int): Any = messages[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val b = if (convertView == null) {
            RowMessageBinding.inflate(LayoutInflater.from(context), parent, false)
        } else {
            RowMessageBinding.bind(convertView)
        }
        val message = messages[position]

        if (message.role == "USER") {
            b.textViewUser.text = message.content
            b.textViewUser.visibility = View.VISIBLE
            b.textViewAssistant.visibility = View.GONE
        } else {
            b.textViewAssistant.text = message.content
            b.textViewAssistant.visibility = View.VISIBLE
            b.textViewUser.visibility = View.GONE
        }

        return b.root
    }
}
