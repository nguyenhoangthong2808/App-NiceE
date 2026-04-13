package com.yourname.nicee.presentation.learning

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.yourname.nicee.R
import com.yourname.nicee.databinding.FragmentLearningBinding
import com.yourname.nicee.presentation.profile.viewmodel.UserViewModel
import kotlin.math.pow

class LearningFragment : Fragment(R.layout.fragment_learning) {

    private var _binding: FragmentLearningBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // --- NÂNG CẤP: Kết nối Shared ViewModel để đồng bộ Header ---
    private val userViewModel: UserViewModel by activityViewModels()

    private val flashcardList = mutableListOf<Map<String, Any>>()
    private var currentIndex = 0
    private var currentCorrectMeaning = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentLearningBinding.bind(view)

        // 1. Khởi tạo lắng nghe Header
        setupHeaderListener()

        // 2. Lấy dữ liệu từ Firebase
        fetchAllFlashcards()

        // 3. Sự kiện click đáp án
        binding.btnOption1.setOnClickListener { checkAnswer(binding.btnOption1.text.toString()) }
        binding.btnOption2.setOnClickListener { checkAnswer(binding.btnOption2.text.toString()) }
        binding.btnOption3.setOnClickListener { checkAnswer(binding.btnOption3.text.toString()) }

        binding.btnNext.setOnClickListener {
            currentIndex++
            showCurrentQuestion()
        }

        binding.btnAddFlashcard.setOnClickListener { currentView ->
            androidx.navigation.Navigation.findNavController(currentView)
                .navigate(R.id.addflashcardFragment)
        }
    }

    // --- HÀM MỚI: Đồng bộ thanh trạng thái trên Header ---
    private fun setupHeaderListener() {
        // Thay vì findViewById, ta dùng binding để truy cập layoutHeader
        val header = binding.layoutHeader

        userViewModel.userStats.observe(viewLifecycleOwner) { stats ->
            // Sử dụng binding để gọi trực tiếp các ID bên trong layoutHeader
            header.tvGoldBalance.text = String.format("%,d", stats.gold)
            header.tvLevel.text = "Lv.${stats.level}"
            header.tvExpValue.text = "${stats.xp} / ${stats.maxXp}"

            val pbExp = header.pbExp
            pbExp.max = 100
            if (stats.maxXp > 0) {
                val progressPercent = ((stats.xp.toDouble() / stats.maxXp.toDouble()) * 100).toInt()
                pbExp.progress = progressPercent
            }
        }
    }

    private fun fetchAllFlashcards() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).collection("flashcards")
            .get()
            .addOnSuccessListener { documents ->
                if (_binding == null) return@addOnSuccessListener
                if (documents.isEmpty) {
                    binding.tvWord.text = "Trống"
                    binding.tvPhonetic.text = "Bấm + để thêm từ"
                    return@addOnSuccessListener
                }
                flashcardList.clear()
                for (doc in documents) flashcardList.add(doc.data)
                flashcardList.shuffle()
                currentIndex = 0
                showCurrentQuestion()
            }
    }

    private fun showCurrentQuestion() {
        if (flashcardList.isEmpty()) return
        if (currentIndex >= flashcardList.size) {
            flashcardList.shuffle()
            currentIndex = 0
        }

        val currentCard = flashcardList[currentIndex]
        binding.tvWord.text = currentCard["word"]?.toString() ?: ""
        binding.tvPhonetic.text = currentCard["phonetic"]?.toString() ?: ""
        currentCorrectMeaning = currentCard["meaning"]?.toString() ?: ""

        val options = mutableListOf<String>()
        options.add(currentCorrectMeaning)

        val otherMeanings = flashcardList
            .map { it["meaning"]?.toString() ?: "" }
            .filter { it != currentCorrectMeaning && it.isNotEmpty() }
            .shuffled()

        if (otherMeanings.size >= 2) {
            options.add(otherMeanings[0])
            options.add(otherMeanings[1])
        } else {
            options.add("Sai A"); options.add("Sai B")
        }

        options.shuffle()
        binding.btnOption1.text = options[0]
        binding.btnOption2.text = options[1]
        binding.btnOption3.text = options[2]
    }

    private fun checkAnswer(selectedAnswer: String) {
        val isCorrect = (selectedAnswer == currentCorrectMeaning)
        if (isCorrect) {
            rewardUser() // Cộng thưởng ngay khi chọn đúng
        }
        showFeedbackBottomSheet(isCorrect)
    }

    // --- HÀM MỚI: Cộng Vàng và EXP khi học bài ---
    private fun rewardUser() {
        val uid = auth.currentUser?.uid ?: return
        val userRef = db.collection("users").document(uid)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            var gold = snapshot.getLong("gold") ?: 0L
            var xp = snapshot.getLong("xp") ?: 0L
            var level = snapshot.getLong("level") ?: 1L

            gold += 2 // Thưởng 2 vàng mỗi từ đúng
            xp += 100 // Thưởng 100 EXP

            // Logic thăng cấp đồng bộ với Farm
            var maxXp = (1000.0 * 1.5.pow((level - 1).toDouble())).toLong()
            while (xp >= maxXp) {
                xp -= maxXp
                level += 1
                maxXp = (1000.0 * 1.5.pow((level - 1).toDouble())).toLong()
            }

            transaction.set(userRef, mapOf("gold" to gold, "xp" to xp, "level" to level), SetOptions.merge())
            null
        }
    }

    private fun showFeedbackBottomSheet(isCorrect: Boolean) {
        val bottomSheetDialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.layout_feedback_bottom_sheet, null)

        val title = view.findViewById<TextView>(R.id.tvFeedbackTitle)
        val message = view.findViewById<TextView>(R.id.tvFeedbackMessage)
        val btnContinue = view.findViewById<Button>(R.id.btnContinue)

        if (isCorrect) {
            title.text = "Chính xác!"
            title.setTextColor(Color.parseColor("#4CAF50"))
            message.text = "Bạn được nhận +2 Vàng và +100 EXP ✨"
        } else {
            title.text = "Sai rồi!"
            title.setTextColor(Color.parseColor("#F44336"))
            message.text = "Đáp án đúng: $currentCorrectMeaning"
        }

        btnContinue.setOnClickListener {
            bottomSheetDialog.dismiss()
            currentIndex++
            showCurrentQuestion()
        }

        bottomSheetDialog.setContentView(view)
        bottomSheetDialog.setCancelable(false)
        bottomSheetDialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}