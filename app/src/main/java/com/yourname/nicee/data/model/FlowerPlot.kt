package com.yourname.nicee.data.model // Nhớ giữ nguyên tên package của bạn nhé

import com.google.firebase.firestore.PropertyName

data class FlowerPlot(
    @get:PropertyName("slotIndex") @set:PropertyName("slotIndex") var slotIndex: Int = -1,
    @get:PropertyName("flowerName") @set:PropertyName("flowerName") var flowerName: String = "",
    @get:PropertyName("imageResName") @set:PropertyName("imageResName") var imageResName: String = "",



    @get:PropertyName("isNeedsWater") @set:PropertyName("isNeedsWater") var isNeedsWater: Boolean = false,

    @get:PropertyName("isOccupied") @set:PropertyName("isOccupied") var isOccupied: Boolean = false,

    // 2 biến quản lý thời gian sinh trưởng
    @get:PropertyName("plantedTime") @set:PropertyName("plantedTime") var plantedTime: Long = 0L,
    @get:PropertyName("growDuration") @set:PropertyName("growDuration") var growDuration: Long = 0L
) {

    constructor() : this(-1, "", "", false, false, 0L, 0L)
}