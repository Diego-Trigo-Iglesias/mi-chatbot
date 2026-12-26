package com.diegotrigo.chatbot.chatbot_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ChatMessageDTO {

    /** Identificador largo y aleatorio (un UUID) que genera el navegador: quien no lo conoce no ve la conversación. */
    public static final String USER_ID_PATTERN = "[A-Za-z0-9-]{32,64}";

    @NotNull
    @Pattern(regexp = USER_ID_PATTERN)
    private String userId;

    @NotBlank
    @Size(max = 2000)
    private String message;

    public ChatMessageDTO() {}

    public ChatMessageDTO(String userId, String message) {
        this.userId = userId;
        this.message = message;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
