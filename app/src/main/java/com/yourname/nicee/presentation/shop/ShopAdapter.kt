package com.yourname.nicee.presentation.shop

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
import com.yourname.nicee.data.model.ShopItem

class ShopAdapter(
    private val onBuyClick: (ShopItem) -> Unit
) : ListAdapter<ShopItem, ShopAdapter.ShopViewHolder>(ShopDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShopViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_shop, parent, false)
        return ShopViewHolder(view)
    }

    override fun onBindViewHolder(holder: ShopViewHolder, position: Int) {
        val currentItem = getItem(position)
        holder.bind(currentItem)
    }

    inner class ShopViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivItemIcon: ImageView = itemView.findViewById(R.id.ivItemIcon)
        private val tvItemName: TextView = itemView.findViewById(R.id.tvItemName)
        private val tvItemPrice: TextView = itemView.findViewById(R.id.tvItemPrice)
        private val btnBuy: Button = itemView.findViewById(R.id.btnBuy)

        fun bind(item: ShopItem) {
            // 1. Gắn Text
            tvItemName.text = item.name
            tvItemPrice.text = "${item.price} Vàng"

            // 2. Chuyển đổi tên ảnh (String) thành hình ảnh thật (Drawable)
            val context = itemView.context
            val imageResId = context.resources.getIdentifier(
                item.imageResName,
                "drawable",
                context.packageName
            )

            if (imageResId != 0) {
                ivItemIcon.setImageResource(imageResId)
            } else {
                ivItemIcon.setImageResource(R.mipmap.ic_launcher)
            }

            // 3. Sự kiện bấm nút mua
            btnBuy.setOnClickListener {
                onBuyClick(item)
            }
        }
    }

    // Công cụ giúp RecyclerView tự động so sánh và chỉ load lại những item có thay đổi
    class ShopDiffCallback : DiffUtil.ItemCallback<ShopItem>() {
        override fun areItemsTheSame(oldItem: ShopItem, newItem: ShopItem): Boolean {
            // So sánh ID để biết 2 món hàng có phải là một không
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ShopItem, newItem: ShopItem): Boolean {
            // So sánh nội dung bên trong xem có gì thay đổi (giá cả, tên...) không
            return oldItem == newItem
        }
    }
}