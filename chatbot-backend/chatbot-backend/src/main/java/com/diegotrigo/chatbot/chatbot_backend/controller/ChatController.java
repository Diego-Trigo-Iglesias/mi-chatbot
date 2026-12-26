package com.diegotrigo.chatbot.chatbot_backend.controller;

import com.diegotrigo.chatbot.chatbot_backend.dto.ChatMessageDTO;
import com.diegotrigo.chatbot.chatbot_backend.model.ChatMessage;
import com.diegotrigo.chatbot.chatbot_backend.repository.ChatMessageRepository;
import com.diegotrigo.chatbot.chatbot_backend.service.ChatRateLimiter;
import com.diegotrigo.chatbot.chatbot_backend.service.OpenAIService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatMessageRepository chatMessageRepository;
    private final OpenAIService openAIService;
    private final ChatRateLimiter rateLimiter;

    public ChatController(ChatMessageRepository chatMessageRepository,
                          OpenAIService openAIService,
                          ChatRateLimiter rateLimiter) {
        this.chatMessageRepository = chatMessageRepository;
        this.openAIService = openAIService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/send")
    public ChatMessage receiveMessage(@Valid @RequestBody ChatMessageDTO dto, HttpServletRequest request) {
        if (!rateLimiter.tryAcquire(request.getRemoteAddr())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }

        chatMessageRepository.save(new ChatMessage(dto.getUserId(), dto.getMessage(), true, LocalDateTime.now()));

        String answer;
        try {
            answer = openAIService.getChatCompletion(dto.getMessage());
        } catch (RuntimeException e) {
            // El detalle se queda en el log: el cliente solo recibe un 502 genérico.
            log.error("Fallo al consultar OpenAI", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
        return chatMessageRepository.save(new ChatMessage(dto.getUserId(), answer, false, LocalDateTime.now()));
    }

    @GetMapping("/history/{userId}")
    public List<ChatMessage> getHistory(@PathVariable @Pattern(regexp = ChatMessageDTO.USER_ID_PATTERN) String userId) {
        return chatMessageRepository.findByUserIdOrderByTimestampAsc(userId);
    }
}
