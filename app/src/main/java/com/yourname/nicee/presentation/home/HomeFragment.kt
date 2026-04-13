package com.yourname.nicee.presentation.home // Nhớ đổi đúng package của bạn

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.yourname.nicee.R
import com.yourname.nicee.presentation.profile.viewmodel.UserViewModel

class HomeFragment : Fragment() {

    // Sử dụng Shared ViewModel để lấy dữ liệu đồng bộ với Farm
    private val userViewModel: UserViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Ánh xạ các View bên trong thanh trạng thái (layout_user_status)
        // Chúng ta truy cập thông qua cái ID 'layoutStatus' trong file include
        val statusView = view.findViewById<View>(R.id.headerHome)

        val tvGold = statusView.findViewById<TextView>(R.id.tvGoldBalance)
        val tvLevel = statusView.findViewById<TextView>(R.id.tvLevel)
        val tvExp = statusView.findViewById<TextView>(R.id.tvExpValue)
        val pbExp = statusView.findViewById<ProgressBar>(R.id.pbExp)
        val tvStreak = statusView.findViewById<TextView>(R.id.tvStreakValue)

        // 2. Lắng nghe dữ liệu thay đổi từ UserViewModel
        // Khi Farm thu hoạch và cộng tiền, Home sẽ tự nhảy số ở đây!
        userViewModel.userStats.observe(viewLifecycleOwner) { stats ->
            // Cập nhật Vàng (định dạng dấu phẩy cho đẹp, VD: 1,250)
            tvGold.text = String.format("%,d", stats.gold)

            // Cập nhật Cấp độ
            tvLevel.text = "Lv.${stats.level}"

            // Cập nhật Chuỗi ngày (Streak)
            tvStreak.text = stats.streak.toString()

            // Cập nhật EXP và Thanh tiến trình
            tvExp.text = "${stats.xp} / ${stats.maxXp}"

            pbExp.max = 100
            if (stats.maxXp > 0) {
                val progressPercent = ((stats.xp.toDouble() / stats.maxXp.toDouble()) * 100).toInt()
                pbExp.progress = progressPercent
            }
        }

        // 3. Logic riêng của trang chủ (Ví dụ: Nút bắt đầu, Sự kiện...)
        setupHomeLogic(view)
    }

    private fun setupHomeLogic(view: View) {
        // Thêm các xử lý click cho các nút khác trên trang chủ của bạn ở đây
    }
}