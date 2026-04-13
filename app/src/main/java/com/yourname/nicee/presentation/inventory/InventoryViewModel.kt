package com.yourname.nicee.presentation.inventory

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.yourname.nicee.data.model.InventoryItem
import com.yourname.nicee.data.repository.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.fragment.app.setFragmentResult

class InventoryViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    private val _inventoryItems = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventoryItems: StateFlow<List<InventoryItem>> = _inventoryItems

    init {
        loadInventory()
    }

    private fun loadInventory() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // Gọi hàm getInventory từ Repository mà chúng ta đã viết lúc trước
        repository.getInventory(userId) { itemsMap ->
            // Chuyển đổi dữ liệu Map từ Firebase thành danh sách InventoryItem
            val itemsList = itemsMap.map { data ->
                InventoryItem(
                    id = data["id"] as? String ?: "",
                    itemName = data["itemName"] as? String ?: "",
                    quantity = (data["quantity"] as? Long)?.toInt() ?: 0,
                    type = data["type"] as? String ?: "",
                    imageResName = data["imageResName"] as? String ?: ""
                )
            }
            // Đẩy dữ liệu mới lên giao diện
            _inventoryItems.value = itemsList
        }
    }
}