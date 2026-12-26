package com.diegotrigo.chatbot.chatbot_backend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.diegotrigo.chatbot.chatbot_backend.repository.ChatMessageRepository;
import com.diegotrigo.chatbot.chatbot_backend.service.ChatRateLimiter;
import com.diegotrigo.chatbot.chatbot_backend.service.OpenAIService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ChatControllerTests {

	private static final String USER_ID = "3f2c1a90-5b7e-4a52-9c1d-7e8f90a1b2c3";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ChatMessageRepository repository;

	@MockitoBean
	private OpenAIService openAIService;

	@MockitoBean
	private ChatRateLimiter rateLimiter;

	@BeforeEach
	void setUp() {
		repository.deleteAll();
		given(rateLimiter.tryAcquire(anyString())).willReturn(true);
	}

	@Test
	void answersAndKeepsTheHistoryInOrder() throws Exception {
		String longAnswer = "a".repeat(5000);
		given(openAIService.getChatCompletion("hola")).willReturn(longAnswer);

		send(USER_ID, "hola").andExpect(status().isOk())
			.andExpect(jsonPath("$.fromUser").value(false))
			.andExpect(jsonPath("$.message").value(longAnswer));

		mvc.perform(get("/api/chat/history/" + USER_ID))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].message").value("hola"))
			.andExpect(jsonPath("$[1].message").value(longAnswer));
	}

	@Test
	void rejectsInvalidInputWithoutCallingOpenAI() throws Exception {
		send(USER_ID, "   ").andExpect(status().isBadRequest());
		send(USER_ID, "a".repeat(2001)).andExpect(status().isBadRequest());
		send("admin", "hola").andExpect(status().isBadRequest());
		mvc.perform(get("/api/chat/history/admin")).andExpect(status().isBadRequest());

		verifyNoInteractions(openAIService);
	}

	@Test
	void rejectsRequestsOverTheLimit() throws Exception {
		given(rateLimiter.tryAcquire(anyString())).willReturn(false);

		send(USER_ID, "hola").andExpect(status().isTooManyRequests());

		verifyNoInteractions(openAIService);
	}

	@Test
	void hidesAndDoesNotStoreOpenAIErrors() throws Exception {
		given(openAIService.getChatCompletion("hola")).willThrow(new IllegalStateException("detalle interno"));

		send(USER_ID, "hola").andExpect(status().isBadGateway())
			.andExpect(content().string(not(containsString("detalle interno"))));

		mvc.perform(get("/api/chat/history/" + USER_ID)).andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void onlyAllowsTheConfiguredOrigin() throws Exception {
		mvc.perform(preflight("http://localhost:5173"))
			.andExpect(status().isOk())
			.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
		mvc.perform(preflight("https://otra-web.example")).andExpect(status().isForbidden());
	}

	private ResultActions send(String userId, String message) throws Exception {
		return mvc.perform(post("/api/chat/send").contentType(MediaType.APPLICATION_JSON)
			.content("{\"userId\": \"%s\", \"message\": \"%s\"}".formatted(userId, message)));
	}

	private static RequestBuilder preflight(String origin) {
		return options("/api/chat/send").header("Origin", origin)
			.header("Access-Control-Request-Method", "POST")
			.header("Access-Control-Request-Headers", "content-type");
	}
}
