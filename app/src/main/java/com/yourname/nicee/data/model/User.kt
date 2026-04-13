package com.yourname.nicee.data.model

data class User(
    val uid: String = "",
    val name: String = "Nông dân mới",
    val gold: Int = 20,
    val exp: Int = 0,
    val level: Int = 1,
    val inventory: Map<String, Int> = emptyMap(),


    val farmState: Map<String, String> = emptyMap()
)