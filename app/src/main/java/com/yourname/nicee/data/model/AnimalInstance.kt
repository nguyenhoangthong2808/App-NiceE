package com.yourname.nicee.data.model

import com.google.firebase.firestore.PropertyName

data class AnimalInstance(
    @get:PropertyName("id") @set:PropertyName("id") var id: String = "",
    @get:PropertyName("name") @set:PropertyName("name") var name: String = "",
    @get:PropertyName("imageRes") @set:PropertyName("imageRes") var imageRes: String = "",
    @get:PropertyName("spawnTime") @set:PropertyName("spawnTime") var spawnTime: Long = 0L,
    @get:PropertyName("produceDuration") @set:PropertyName("produceDuration") var produceDuration: Long = 0L
) {
    constructor() : this("", "", "", 0L, 0L)
}