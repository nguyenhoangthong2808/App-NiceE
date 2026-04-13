package com.yourname.nicee.presentation.main

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.firebase.auth.FirebaseAuth
import com.yourname.nicee.R
import com.yourname.nicee.data.repository.FirebaseRepository
import com.yourname.nicee.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        setupFirebase()

        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously()
                .addOnSuccessListener {
                    // Người dùng đã có UID ẩn danh, dữ liệu sẽ bắt đầu lưu vào đây
                    Log.d("AUTH", "Đã đăng nhập ẩn danh: ${it.user?.uid}")
                }
                .addOnFailureListener {
                    Log.e("AUTH", "Lỗi đăng nhập: ${it.message}")
                }
        }
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as? NavHostFragment

        if (navHostFragment != null) {
            val navController = navHostFragment.navController
            binding.bottomNavigation.setupWithNavController(navController)
            binding.bottomNavigation.itemIconTintList = null
        }
    }

    private fun setupFirebase() {
        try {
            val repository = FirebaseRepository()
            repository.signInAnonymously {
                Toast.makeText(this, "Sẵn sàng học tập & trồng trọt!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}