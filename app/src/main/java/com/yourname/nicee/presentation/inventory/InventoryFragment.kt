package com.yourname.nicee.presentation.inventory

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.yourname.nicee.R
import com.yourname.nicee.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class InventoryFragment : Fragment(R.layout.fragment_inventory) {

    private lateinit var viewModel: InventoryViewModel
    private lateinit var inventoryAdapter: InventoryAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Nút Back để quay lại Nông trại
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        // 2. Khởi tạo ViewModel thông qua Factory
        viewModel = ViewModelProvider(this, InventoryViewModelFactory())[InventoryViewModel::class.java]

        // 3. Khởi tạo Adapter và bắt sự kiện bấm nút DÙNG
        inventoryAdapter = InventoryAdapter { clickedItem ->

            // Đóng gói thông tin món đồ
            val bundle = Bundle().apply {
                putString("ITEM_ID", clickedItem.id)
                putString("ITEM_NAME", clickedItem.itemName)
                putString("ITEM_TYPE", clickedItem.type)
                putString("ITEM_IMAGE", clickedItem.imageResName)
            }

            // Gửi gói hàng về cho Nông trại với mã "INVENTORY_REQUEST"
            setFragmentResult("INVENTORY_REQUEST", bundle)

            // Đóng Kho đồ, tự động quay về Nông trại
            findNavController().popBackStack()
        }

        // 4. Gắn Adapter vào RecyclerView
        val rvInventory = view.findViewById<RecyclerView>(R.id.rvInventory)
        rvInventory.adapter = inventoryAdapter

        // 5. Quan sát dữ liệu từ Firebase
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.inventoryItems.collect { items ->
                inventoryAdapter.submitList(items)
            }
        }
    }
}


class InventoryViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InventoryViewModel(FirebaseRepository()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}