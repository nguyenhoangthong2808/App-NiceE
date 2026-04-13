package com.yourname.nicee.presentation.chat

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourname.nicee.R
import com.yourname.nicee.databinding.FragmentChatBinding
import kotlinx.coroutines.launch

class ChatFragment : Fragment(R.layout.fragment_chat) {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ChatViewModel by viewModels()
    private lateinit var chatAdapter: ChatAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentChatBinding.bind(view)

        chatAdapter = ChatAdapter(mutableListOf())
        binding.rvChatMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }

        //  tin nhắn
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.messages.collect { newList ->
                chatAdapter.updateMessages(newList)
                if (newList.isNotEmpty()) {
                    binding.rvChatMessages.scrollToPosition(newList.size - 1)
                }
            }
        }

        //  trạng thái gửi
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isLoading.collect { loading ->
                binding.btnSendMessage.isEnabled = !loading
                binding.etMessage.isEnabled = !loading
            }
        }

        binding.btnSendMessage.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                viewModel.sendMessage(text)
                binding.etMessage.text.clear()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}