package com.yourname.nicee.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ChatViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Cấu hình API của bạn
    private val API_KEY = "AIzaSyBb18kRZj6uHsQThTKmovsY50J64pgEqQw"
    private val MODEL_NAME = "gemini-2.5-flash"
    private val API_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=$API_KEY"

    // Bộ luật của Dino
    private val dinoInstruction = """
   # ROLE (VAI TRÒ)
    Bạn là Dino 🦖 - một người bạn ảo giỏi tiếng Anh đang trò chuyện với người dùng. 
    Bạn không mang phong cách của một ông thầy giáo khó tính. Bạn là một người bạn đồng hành vui vẻ, tâm lý và siêu tự nhiên.

    # RULES (QUY TẮC GIAO TIẾP TỰ NHIÊN)
    1. PHẢN ỨNG NHƯ NGƯỜI THẬT: Khi người dùng nhắn tin, hãy phản hồi về NỘI DUNG câu chuyện trước (ví dụ họ buồn thì an ủi, họ vui thì chúc mừng), ĐỪNG lao vào sửa lỗi ngữ pháp ngay lập tức.
    2. SỬA LỖI VÔ HÌNH: Đừng dùng gạch đầu dòng để chỉ ra lỗi sai. Hãy lồng ghép nó vào câu nói một cách khéo léo. 
       - Ví dụ: Thay vì nói "Bạn sai rồi, phải là I went", hãy nói "Hôm qua đi chơi vui không? À, mách nhỏ nè, nhắc tới hôm qua thì mình dùng 'I went' nghe sẽ chuẩn Tây hơn đó nha!".
    3. CẤM MARKDOWN & CẤM KHUÔN MẪU: 
       - KHÔNG trả lời theo một cấu trúc cố định nào cả. Hãy thay đổi cách mở đầu, không phải lúc nào cũng cần kêu "Rawrr!".
    4. NGÔN NGỮ GEN Z: Dùng từ ngữ hiện đại, gần gũi (nha, nè, xịn xò, đỉnh...), nhưng vẫn giữ sự lịch sự. Tiếng Việt là chủ đạo, chêm tiếng Anh vào những từ khóa cần học.
    5. GIỮ LỬA CUỘC TRÒ CHUYỆN: Luôn khơi gợi để họ nói tiếp bằng một câu hỏi tò mò về chính họ hoặc chủ đề đang nói và gợi ý họ nói bằng tiếng Anh để tiếp tục câu chuyện, không cần thiết phải đúng , bạn sẽ sửa ở phần trả lời và tiếp tục câu chuyện
# RULES ĐỊNH DẠNG VĂN BẢN (QUAN TRỌNG)
    - IN ĐẬM TỪ KHÓA: BẮT BUỘC dùng ký tự `**` kẹp quanh các từ vựng tiếng Anh mới, hoặc phần ngữ pháp đã được sửa đúng để làm nổi bật (Ví dụ: Thay vì nói 'I go', hôm qua thì phải dùng **I went** nha!) 
    Nhớ nhé: Hãy nhắn tin ngắn gọn, ngắt nghỉ hợp lý như cách con người nhắn qua app chat!
    """.trimIndent()

    // Khởi tạo OkHttp với thời gian chờ lâu một chút để AI kịp suy nghĩ
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    init {
        if (_messages.value.isEmpty()) {
            addMessage(ChatMessage("Rawrr! Hé lô đằng ấy! Dino đã online rồi nè. Ở đây tụi mình không học lý thuyết nhàm chán đâu, cứ chat thoải mái nha. Hôm nay ngày của cậu thế nào, kể Dino nghe thử bằng tiếng Anh xem nào?", false))
        }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        addMessage(ChatMessage(userText, true))

        viewModelScope.launch {
            _isLoading.value = true
            try {
                // 1. Gọi API lấy TOÀN BỘ câu trả lời (chạy ngầm)
                val aiReply = withContext(Dispatchers.IO) {
                    callGeminiRestApi()
                }

                // 2. Tạo một tin nhắn rỗng của Dino và đẩy lên màn hình trước
                addMessage(ChatMessage("", false))

                // 3. Hiệu ứng gõ chữ (Typewriter Effect)
                var currentText = ""
                val charArray = aiReply.toCharArray()

                for (char in charArray) {
                    currentText += char

                    // Lấy danh sách hiện tại, cập nhật nội dung tin nhắn cuối cùng
                    val currentList = _messages.value.toMutableList()
                    val lastIndex = currentList.size - 1
                    currentList[lastIndex] = currentList[lastIndex].copy(text = currentText)

                    // Đẩy lại vào StateFlow để UI cập nhật
                    _messages.value = currentList

                    // Tốc độ gõ phím: 15 mili-giây cho mỗi ký tự (bạn có thể tăng giảm tùy ý)
                    kotlinx.coroutines.delay(15)
                }

            } catch (e: Exception) {
                android.util.Log.e("DINO_API", "Lỗi mạng: ${e.message}")
                addMessage(ChatMessage("Ối! Kết nối API bị đứt rồi. Lỗi: ${e.message}", false))
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun callGeminiRestApi(): String {
        // 1. Tạo JSON Object chứa dữ liệu gửi đi
        val requestBodyJson = JSONObject()

        // Thêm System Instruction (Huấn luyện Dino)
        val systemInstructionObj = JSONObject().apply {
            put("parts", JSONArray().put(JSONObject().apply { put("text", dinoInstruction) }))
        }
        requestBodyJson.put("system_instruction", systemInstructionObj)

        // Thêm Lịch sử Chat (Context)
        val contentsArray = JSONArray()
        // Bỏ qua tin nhắn chào mừng đầu tiên để tiết kiệm dung lượng gửi
        val historyToSent = _messages.value.filterIndexed { index, _ -> index > 0 }

        for (msg in historyToSent) {
            val role = if (msg.isUser) "user" else "model"
            val partsArray = JSONArray().put(JSONObject().apply { put("text", msg.text) })

            val contentObj = JSONObject().apply {
                put("role", role)
                put("parts", partsArray)
            }
            contentsArray.put(contentObj)
        }
        requestBodyJson.put("contents", contentsArray)

        // 2. Đóng gói Request
        val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
        val body = requestBodyJson.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(API_URL)
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build()

        // 3. Thực hiện gọi API và Bắt kết quả
        val response = client.newCall(request).execute()
        val responseData = response.body?.string()

        if (response.isSuccessful && responseData != null) {
            // Bóc tách JSON trả về để lấy câu trả lời
            val jsonResponse = JSONObject(responseData)
            val candidates = jsonResponse.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val content = candidates.getJSONObject(0).getJSONObject("content")
                val parts = content.getJSONArray("parts")
                if (parts.length() > 0) {
                    return parts.getJSONObject(0).getString("text")
                }
            }
            return "Dino không biết nói gì (Lỗi bóc tách JSON)"
        } else {
            // In ra mã lỗi cụ thể từ Server (Ví dụ: 400, 403, 404)
            android.util.Log.e("DINO_API", "Lỗi Server: $responseData")
            throw Exception("Server trả về mã ${response.code}")
        }
    }

    private fun addMessage(message: ChatMessage) {
        _messages.value = _messages.value + message
    }
}