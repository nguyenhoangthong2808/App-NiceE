package com.yourname.nicee.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.yourname.nicee.data.model.Flashcard
import com.yourname.nicee.data.model.ShopItem

class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // =========================================================================
    // 1. QUẢN LÝ TÀI KHOẢN (Đăng nhập & Khởi tạo dữ liệu)
    // =========================================================================

    fun signInAnonymously(onComplete: (Boolean) -> Unit) {
        auth.signInAnonymously()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid
                    // Sau khi đăng nhập thành công, kiểm tra xem đã có data chưa
                    checkAndInitializeUser(userId, onComplete)
                } else {
                    onComplete(false)
                }
            }
    }

    private fun checkAndInitializeUser(userId: String?, onComplete: (Boolean) -> Unit) {
        if (userId == null) {
            onComplete(false)
            return
        }

        val userRef = db.collection("users").document(userId)

        userRef.get().addOnSuccessListener { document ->
            if (!document.exists()) {
                // Nếu người dùng mới hoàn toàn, tạo chỉ số cơ bản (Tặng 5000 vàng để test)
                val initialData = hashMapOf(
                    "name" to "Nông dân mới",
                    "gold" to 5000,
                    "exp" to 0,
                    "level" to 1,
                    "streak" to 0,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                userRef.set(initialData).addOnSuccessListener {
                    // Gọi các hàm tạo dữ liệu mặc định cho tân thủ
                    initializeInventory(userId)
                    seedFlashcardsDatabase()

                    onComplete(true)
                }
            } else {
                // Người dùng cũ quay lại
                onComplete(true)
            }
        }.addOnFailureListener {
            onComplete(false)
        }
    }

    private fun initializeInventory(userId: String) {
        val inventoryRef = db.collection("users").document(userId).collection("inventory")

        // Tặng 3 hạt giống lúa mặc định
        val defaultItem = hashMapOf(
            "itemName" to "Hạt giống lúa",
            "quantity" to 3,
            "type" to "SEED",
            "imageResName" to "ic_seed_rice"
        )
        // Ép ID tĩnh để dễ quản lý
        inventoryRef.document("item_seed_rice").set(defaultItem)
    }

    private fun seedFlashcardsDatabase() {
        // Tạo bộ từ vựng mẫu (Chỉ chạy khi tạo user mới)
        val sampleCards = listOf(
            Flashcard("1", "SUNFLOWER", "/ˈsʌnflaʊər/", "Hoa hướng dương", "Cây cối"),
            Flashcard("2", "CHICKEN", "/ˈtʃɪkɪn/", "Con gà", "Động vật"),
            Flashcard("3", "CORN", "/kɔːrn/", "Bắp ngô", "Nông sản")
        )

        val batch = db.batch()
        sampleCards.forEach { card ->
            val docRef = db.collection("flashcards").document(card.id)
            batch.set(docRef, card)
        }
        batch.commit()
    }


    // 2. TÍNH NĂNG NÔNG TRẠI (Cửa hàng & Kho đồ)
    fun getShopItems(callback: (List<ShopItem>?, String?) -> Unit) {
        db.collection("shop_items")
            .get()
            .addOnSuccessListener { result ->
                val items = result.mapNotNull { it.toObject(ShopItem::class.java) }
                callback(items, null)
            }
            .addOnFailureListener { e ->
                callback(null, e.message)
            }
    }
    fun buyItem(
        userId: String,
        itemId: String,
        itemName: String,
        price: Int,
        itemType: String,
        imageResName: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val userRef = db.collection("users").document(userId)
        val itemRef = userRef.collection("inventory").document(itemId)

        db.runTransaction { transaction ->
            // BƯỚC 1: ĐỌC DỮ LIỆU
            val userSnapshot = transaction.get(userRef)
            val itemSnapshot = transaction.get(itemRef)

            // Kiểm tra tiền
            val currentGold = userSnapshot.getLong("gold")?.toInt() ?: 0
            if (currentGold < price) {
                throw Exception("Bạn không đủ vàng để mua món này!")
            }

            // BƯỚC 2: GHI/CẬP NHẬT DỮ LIỆU
            // Trừ vàng
            transaction.update(userRef, "gold", currentGold - price)

            // Thêm vật phẩm vào kho
            if (itemSnapshot.exists()) {
                val currentQuantity = itemSnapshot.getLong("quantity")?.toInt() ?: 0
                transaction.update(itemRef, "quantity", currentQuantity + 1)
            } else {
                val newItem = hashMapOf(
                    "itemName" to itemName,
                    "quantity" to 1,
                    "type" to itemType,
                    "imageResName" to imageResName
                )
                transaction.set(itemRef, newItem)
            }

            null // Trả về null để kết thúc transaction
        }.addOnSuccessListener {
            onResult(true, "Mua $itemName thành công!")
        }.addOnFailureListener { e ->
            onResult(false, e.message ?: "Lỗi giao dịch, vui lòng thử lại!")
        }
    }

    // Lấy danh sách túi đồ của người dùng (Lắng nghe real-time)
    fun getInventory(userId: String, onResult: (List<Map<String, Any>>) -> Unit) {
        val inventoryRef = db.collection("users").document(userId).collection("inventory")

        // Lắng nghe thay đổi, mua đồ xong tự cập nhật
        inventoryRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                onResult(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val itemsList = mutableListOf<Map<String, Any>>()
                for (doc in snapshot.documents) {
                    val data = doc.data
                    if (data != null) {
                        // Thêm ID của document vào Map
                        val itemData = data.toMutableMap()
                        itemData["id"] = doc.id
                        itemsList.add(itemData)
                    }
                }
                onResult(itemsList)
            }
        }
    }
    // Hàm sử dụng vật phẩm (Trừ số lượng hoặc xóa khỏi kho)
    fun useItem(userId: String, inventoryItemId: String, onResult: (Boolean) -> Unit) {
        val itemRef = db.collection("users").document(userId).collection("inventory").document(inventoryItemId)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(itemRef)
            if (snapshot.exists()) {
                val currentQuantity = snapshot.getLong("quantity")?.toInt() ?: 0
                if (currentQuantity > 1) {
                    // Nếu còn nhiều hơn 1 con -> Trừ đi 1
                    transaction.update(itemRef, "quantity", currentQuantity - 1)
                } else {
                    // Nếu chỉ còn 1 con cuối cùng -> Xóa luôn thẻ đồ đó khỏi kho
                    transaction.delete(itemRef)
                }
            }
            null
        }.addOnSuccessListener {
            onResult(true)
        }.addOnFailureListener {
            onResult(false)
        }
    }
    fun updateFarmPlot(userId: String, plotId: String, count: Int) {
        val db = FirebaseFirestore.getInstance()
        val data = mapOf(
            "current_count" to count,
            "last_updated" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(userId)
            .collection("farm_metadata").document(plotId)
            .set(data, com.google.firebase.firestore.SetOptions.merge())
            .addOnFailureListener { e ->
                Log.e("DINO_DB", "Lỗi tự động tải lên: ${e.message}")
            }
    }





}