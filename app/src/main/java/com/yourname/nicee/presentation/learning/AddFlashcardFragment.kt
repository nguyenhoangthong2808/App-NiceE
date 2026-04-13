package com.yourname.nicee.presentation.learning

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.yourname.nicee.R
import com.yourname.nicee.databinding.FragmentAddFlashcardBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AddFlashcardFragment : Fragment(R.layout.fragment_add_flashcard) {

    private var _binding: FragmentAddFlashcardBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            processPdfFile(uri)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAddFlashcardBinding.bind(view)
        PDFBoxResourceLoader.init(requireContext())

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnUploadFile.setOnClickListener { filePickerLauncher.launch("application/pdf") }
        binding.btnSaveCard.setOnClickListener { saveSingleFlashcard() }
    }

    // --- HÀM 1: LƯU THỦ CÔNG (CÓ CHECK TRÙNG) ---
    private fun saveSingleFlashcard() {
        val currentUser = auth.currentUser ?: return
        val word = binding.etEnglishWord.text.toString().trim()
        val phonetic = binding.etPhonetic.text.toString().trim()
        val meaning = binding.etVietnameseMeaning.text.toString().trim()
        val selectedSeed = getSelectedSeed() ?: return

        if (word.isEmpty() || meaning.isEmpty()) {
            Toast.makeText(requireContext(), "Vui lòng nhập Từ và Nghĩa!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveCard.isEnabled = false

        // Kiểm tra xem từ này đã tồn tại trong ngăn tủ của User chưa
        db.collection("users").document(currentUser.uid).collection("flashcards")
            .whereEqualTo("word", word)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    // Nếu danh sách trả về không rỗng -> Đã trùng
                    Toast.makeText(requireContext(), "Từ '$word' đã có trong bộ sưu tập rồi!", Toast.LENGTH_SHORT).show()
                    binding.btnSaveCard.isEnabled = true
                } else {
                    // Nếu không trùng -> Tiến hành lưu
                    val flashcard = hashMapOf(
                        "word" to word,
                        "phonetic" to phonetic,
                        "meaning" to meaning,
                        "rewardSeed" to selectedSeed,
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(currentUser.uid).collection("flashcards")
                        .add(flashcard)
                        .addOnSuccessListener {
                            if (_binding != null) {
                                Toast.makeText(requireContext(), "Đã lưu từ vựng mới!", Toast.LENGTH_SHORT).show()
                                findNavController().popBackStack()
                            }
                        }
                }
            }
    }

    // --- HÀM 2: LƯU TỪ PDF (CÓ CHECK TRÙNG HÀNG LOẠT) ---
    private fun processPdfFile(uri: Uri) {
        val currentUser = auth.currentUser ?: return
        val selectedSeed = getSelectedSeed() ?: return

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(uri)
                val document = PDDocument.load(inputStream)
                val text = PDFTextStripper().getText(document)
                document.close()

                val lines = text.split("\n")
                val batch = db.batch()
                var addedCount = 0
                var skippedCount = 0

                // 1. Lấy danh sách các từ ĐÃ CÓ trên Firebase để đối chiếu
                val existingWords = db.collection("users").document(currentUser.uid).collection("flashcards")
                    .get().await().documents.map { it.getString("word")?.lowercase() }

                for (line in lines) {
                    val parts = line.split("/")
                    if (parts.size >= 3) {
                        val word = parts[0].replace("\"", "").replace(",", "").trim()
                        val meaning = parts.subList(2, parts.size).joinToString("/").replace("\"", "").trim()

                        if (word.isNotEmpty() && meaning.isNotEmpty()) {
                            // 2. Kiểm tra xem từ trong file có nằm trong danh sách ĐÃ CÓ không
                            if (existingWords.contains(word.lowercase())) {
                                skippedCount++
                                continue // Bỏ qua từ này, nhảy sang vòng lặp tiếp theo
                            }

                            val docRef = db.collection("users").document(currentUser.uid).collection("flashcards").document()
                            batch.set(docRef, hashMapOf(
                                "word" to word,
                                "phonetic" to "/${parts[1].trim()}/",
                                "meaning" to meaning,
                                "rewardSeed" to selectedSeed,
                                "createdAt" to System.currentTimeMillis()
                            ))
                            addedCount++
                        }
                    }
                }

                if (addedCount > 0) {
                    batch.commit().await()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Thành công: +$addedCount từ. Bỏ qua: $skippedCount từ trùng.", Toast.LENGTH_LONG).show()
                        findNavController().popBackStack()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Tất cả từ trong file đều đã tồn tại hoặc file lỗi!", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun getSelectedSeed(): String? {
        return when (binding.rgRewards.checkedRadioButtonId) {
            R.id.rbSeed1 -> "Hạt lúa"
            R.id.rbSeed2 -> "Hạt hoa hồng"
            R.id.rbSeed3 -> "Hạt bí ngô"
            else -> {
                Toast.makeText(requireContext(), "Hãy chọn hạt giống trước!", Toast.LENGTH_SHORT).show()
                null
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}