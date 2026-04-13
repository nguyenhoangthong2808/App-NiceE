package com.yourname.nicee.presentation.farm

import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.yourname.nicee.R
import com.yourname.nicee.data.model.FlowerPlot

class FlowerAdapter(
    private val onFlowerClick: (FlowerPlot) -> Unit
) : RecyclerView.Adapter<FlowerAdapter.FlowerViewHolder>() {

    private var flowerList = MutableList(8) { index -> FlowerPlot(slotIndex = index) }

    fun updateData(newList: List<FlowerPlot>) {
        flowerList = MutableList(8) { index -> FlowerPlot(slotIndex = index) }
        newList.forEach { if (it.slotIndex in 0..7) flowerList[it.slotIndex] = it }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FlowerViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_flower_plot, parent, false)
        return FlowerViewHolder(view)
    }

    override fun onBindViewHolder(holder: FlowerViewHolder, position: Int) {
        val item = flowerList[position]

        // 🚨 QUAN TRỌNG: Hủy timer cũ để không bị nhảy số loạn xạ
        holder.countDownTimer?.cancel()

        if (item.isOccupied) {
            holder.ivFlower.visibility = View.VISIBLE
            val resId = holder.itemView.context.resources.getIdentifier(
                item.imageResName, "raw", holder.itemView.context.packageName
            )
            if (resId != 0) holder.ivFlower.setAnimation(resId)

            val now = System.currentTimeMillis()
            val remainingMillis = (item.plantedTime + item.growDuration) - now

            if (remainingMillis <= 0) {
                // HOA ĐÃ CHÍN
                holder.ivFlower.alpha = 1.0f
                holder.ivFlower.playAnimation()
                holder.tvCountdown.visibility = View.GONE
            } else {
                // HOA ĐANG MỌC (Mờ, dừng animation, hiện đồng hồ)
                holder.ivFlower.alpha = 0.5f
                holder.ivFlower.pauseAnimation()
                holder.tvCountdown.visibility = View.VISIBLE

                holder.countDownTimer = object : CountDownTimer(remainingMillis, 1000) {
                    override fun onTick(millisUntilFinished: Long) {
                        val seconds = millisUntilFinished / 1000
                        val m = seconds / 60
                        val s = seconds % 60
                        holder.tvCountdown.text = String.format("%02d:%02d", m, s)
                    }

                    override fun onFinish() {
                        holder.tvCountdown.visibility = View.GONE
                        holder.ivFlower.alpha = 1.0f
                        holder.ivFlower.playAnimation()
                    }
                }.start()
            }
            holder.ivActionIcon.visibility = if (item.isNeedsWater) View.VISIBLE else View.GONE
        } else {
            // Ô TRỐNG
            holder.ivFlower.visibility = View.INVISIBLE
            holder.ivFlower.cancelAnimation()
            holder.ivActionIcon.visibility = View.GONE
            holder.tvCountdown.visibility = View.GONE
        }

        // BẮT SỰ KIỆN CLICK
        holder.itemView.setOnClickListener {
            if (item.isOccupied) {
                val now = System.currentTimeMillis()
                val isReady = now >= (item.plantedTime + item.growDuration)

                if (isReady) {
                    onFlowerClick(item) // Gọi thu hoạch
                } else {
                    Toast.makeText(holder.itemView.context, "Hoa chưa chín, hãy đợi chút nhé!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun getItemCount(): Int = 8

    class FlowerViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val ivFlower: LottieAnimationView = v.findViewById(R.id.ivFlower)
        val ivActionIcon: ImageView = v.findViewById(R.id.ivActionIcon)
        val ivSoil: ImageView = v.findViewById(R.id.ivSoil)
        val tvCountdown: TextView = v.findViewById(R.id.tvCountdown)
        var countDownTimer: CountDownTimer? = null
    }
}