package com.yourname.nicee.presentation.profile.viewmodel


import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.pow

class UserViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _userStats = MutableLiveData<UserStats>()
    val userStats: LiveData<UserStats> = _userStats

    data class UserStats(
        val gold: Long = 0,
        val xp: Long = 0,
        val level: Long = 1,
        val streak: Long = 0,
        val maxXp: Long = 1000
    )

    init {
        startListening()
    }

    private fun startListening() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                val g = snapshot.getLong("gold") ?: 0L
                val x = snapshot.getLong("xp") ?: 0L
                val l = snapshot.getLong("level") ?: 1L
                val s = snapshot.getLong("streak") ?: 0L

                // Công thức tính Max XP đồng bộ
                val mx = (1000.0 * 1.5.pow((l - 1).toDouble())).toLong()

                _userStats.value = UserStats(g, x, l, s, mx)
            }
        }
    }
}