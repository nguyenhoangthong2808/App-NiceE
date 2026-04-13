package com.yourname.nicee.presentation.shop

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.yourname.nicee.data.model.ShopItem
import com.yourname.nicee.data.repository.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ShopViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    private val _shopItems = MutableStateFlow<List<ShopItem>>(emptyList())
    val shopItems: StateFlow<List<ShopItem>> = _shopItems

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage

    private val auth = FirebaseAuth.getInstance()

    init {
        fetchShopItems()
    }

    // Lấy dữ liệu thực tế từ Firestore
    fun fetchShopItems() {
        _isLoading.value = true
        repository.getShopItems { items, error ->
            _isLoading.value = false
            if (error != null) {
                _toastMessage.value = "Lỗi tải cửa hàng: $error"
            } else {
                _shopItems.value = items ?: emptyList()
                if (items.isNullOrEmpty()) {
                    Log.d("DINO_DEBUG", "Shop trống, hãy thêm item trên Firebase Console!")
                }
            }
        }
    }

    fun buyItem(item: ShopItem) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            _toastMessage.value = "Lỗi: Bạn chưa đăng nhập!"
            return
        }

        _isLoading.value = true
        repository.buyItem(
            userId = userId,
            itemId = item.id,
            itemName = item.name,
            price = item.price,
            itemType = item.itemType,
            imageResName = item.imageResName
        ) { isSuccess, message ->
            _isLoading.value = false
            _toastMessage.value = message
        }
    }

    fun clearToastMessage() { _toastMessage.value = null }
}