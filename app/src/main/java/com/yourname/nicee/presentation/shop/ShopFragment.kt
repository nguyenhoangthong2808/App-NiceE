package com.yourname.nicee.presentation.shop

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourname.nicee.R
import com.yourname.nicee.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

// Tạo một Factory nhỏ để khởi tạo ViewModel kèm theo Repository
class ShopViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShopViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ShopViewModel(FirebaseRepository()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class ShopFragment : Fragment() {

    private lateinit var viewModel: ShopViewModel
    private lateinit var shopAdapter: ShopAdapter
    private lateinit var rvShopItems: RecyclerView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate layout cho Fragment
        return inflater.inflate(R.layout.fragment_shop, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Khởi tạo ViewModel bằng Factory
        viewModel = ViewModelProvider(this, ShopViewModelFactory())[ShopViewModel::class.java]

        // 2. Cài đặt RecyclerView và Adapter
        rvShopItems = view.findViewById(R.id.rvShopItems)

        // Khởi tạo Adapter và truyền hàm buyItem vào nút click
        shopAdapter = ShopAdapter { clickedItem ->
            viewModel.buyItem(clickedItem)
        }

        rvShopItems.adapter = shopAdapter
        // LayoutManager đã được set trong XML, nhưng nếu chưa có thì bật dòng dưới lên:
        // rvShopItems.layoutManager = GridLayoutManager(requireContext(), 2)

        // 3. Quan sát Dữ liệu (Observe Data)
        observeViewModel()
    }

    private fun observeViewModel() {
        // Cập nhật danh sách vật phẩm lên màn hình
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.shopItems.collect { items ->
                shopAdapter.submitList(items)
            }
        }

        // Lắng nghe và hiển thị thông báo Mua hàng
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.toastMessage.collect { message ->
                if (message != null) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    viewModel.clearToastMessage() // Xóa thông báo để không bị hiện lại
                }
            }
        }
    }
}