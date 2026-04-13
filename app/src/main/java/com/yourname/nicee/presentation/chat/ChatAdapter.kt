package com.yourname.nicee.presentation.chat

import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.play.core.integrity.v
import com.yourname.nicee.R

class ChatAdapter(private val messages: MutableList<ChatMessage>) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    override fun getItemViewType(position: Int) = if (messages[position].isUser) 1 else 2

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == 1) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_right, parent, false)
            UserViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_left, parent, false)
            BotViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position]
        if (holder is UserViewHolder) holder.bind(msg) else if (holder is BotViewHolder) holder.bind(msg)
    }

    override fun getItemCount() = messages.size

    fun updateMessages(newList: List<ChatMessage>) {
        if (messages.size == newList.size) {

            messages[messages.size - 1] = newList.last()
            notifyItemChanged(messages.size - 1)
        } else {

            val oldSize = messages.size
            messages.clear()
            messages.addAll(newList)

            notifyItemRangeInserted(oldSize, newList.size - oldSize)
        }
    }
    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // THAY ĐỔI Ở ĐÂY: Thêm view. trước findViewById
        private val tvMessage: TextView = view.findViewById(R.id.tvMessageRight)

        fun bind(message: ChatMessage) {
            tvMessage.text = message.text
        }
    }
    // ViewHolder cho tin nhắn của Dino (Bên trái)
    class BotViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvMessage: TextView = view.findViewById(R.id.tvMessageLeft)

        fun bind(message: ChatMessage) {

            var formattedText = message.text.replace(Regex("\\*\\*(.*?)\\*\\*"), "<b>$1</b>")


            formattedText = formattedText.replace("* ", "- ")


            tvMessage.text = Html.fromHtml(formattedText, Html.FROM_HTML_MODE_LEGACY)
        }
    }
}