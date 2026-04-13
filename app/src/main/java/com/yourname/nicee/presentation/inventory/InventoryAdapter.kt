package com.yourname.nicee.presentation.inventory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourname.nicee.R
import com.yourname.nicee.data.model.InventoryItem

class InventoryAdapter(
    private val onUseClick: (InventoryItem) -> Unit
) : ListAdapter<InventoryItem, InventoryAdapter.InventoryViewHolder>(InventoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_inventory, parent, false)
        return InventoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class InventoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivInvItemIcon: ImageView = itemView.findViewById(R.id.ivInvItemIcon)
        private val tvInvQuantity: TextView = itemView.findViewById(R.id.tvInvQuantity)
        private val tvInvItemName: TextView = itemView.findViewById(R.id.tvInvItemName)
        private val btnUse: Button = itemView.findViewById(R.id.btnUse)

        fun bind(item: InventoryItem) {
            tvInvItemName.text = item.itemName
            tvInvQuantity.text = item.quantity.toString()

            // Biến tên chuỗi thành hình ảnh
            val context = itemView.context
            val imageResId = context.resources.getIdentifier(
                item.imageResName,
                "drawable",
                context.packageName
            )

            if (imageResId != 0) {
                ivInvItemIcon.setImageResource(imageResId)
            } else {
                ivInvItemIcon.setImageResource(R.mipmap.ic_launcher)
            }

            // Gắn sự kiện click nút Sử dụng
            btnUse.setOnClickListener {
                onUseClick(item)
            }
        }
    }

    class InventoryDiffCallback : DiffUtil.ItemCallback<InventoryItem>() {
        override fun areItemsTheSame(oldItem: InventoryItem, newItem: InventoryItem) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: InventoryItem, newItem: InventoryItem) = oldItem == newItem
    }
}