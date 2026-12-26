package com.diegotrigo.chatbot.chatbot_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class OpenAIServiceTests {

	private static final String URL = "https://api.openai.com/v1/chat/completions";

	private final RestClient.Builder builder = RestClient.builder();
	private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
	private final OpenAIService service = new OpenAIService(builder, "clave-de-prueba", "modelo-de-prueba");

	@Test
	void escapesThePromptAndReturnsOnlyTheText() {
		String prompt = "Dime \"hola\"\ny C:\\temp";
		server.expect(requestTo(URL))
			.andExpect(header("Authorization", "Bearer clave-de-prueba"))
			.andExpect(jsonPath("$.model").value("modelo-de-prueba"))
			.andExpect(jsonPath("$.messages.length()").value(1))
			.andExpect(jsonPath("$.messages[0].role").value("user"))
			.andExpect(jsonPath("$.messages[0].content").value(prompt))
			.andExpect(jsonPath("$.max_completion_tokens").value(1000))
			.andRespond(withSuccess("""
					{"id": "x", "choices": [{"index": 0, "message": {"role": "assistant", "content": "Hola"}}], "usage": {}}
					""", MediaType.APPLICATION_JSON));

		assertThat(service.getChatCompletion(prompt)).isEqualTo("Hola");
		server.verify();
	}

	@Test
	void failsWhenOpenAIFails() {
		server.expect(requestTo(URL)).andRespond(withServerError());

		assertThatThrownBy(() -> service.getChatCompletion("hola")).isInstanceOf(RestClientException.class);
	}

	@Test
	void failsWhenThereIsNoText() {
		server.expect(requestTo(URL)).andRespond(withSuccess("{\"choices\": []}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.getChatCompletion("hola")).isInstanceOf(IllegalStateException.class);
	}
}
