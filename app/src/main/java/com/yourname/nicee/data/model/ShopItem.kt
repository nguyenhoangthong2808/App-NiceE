package com.yourname.nicee.data.model

data class ShopItem(
    val id: String = "",           // VD: "item_sheep"
    val name: String = "",         // VD: "Cừu Bông"
    val price: Int = 0,            // VD: 150
    val imageResName: String = "", // Lưu tên file ảnh trong drawable (VD: "ic_sheep")
    val itemType: String = ""      // VD: "animal" hoặc "flower"
)