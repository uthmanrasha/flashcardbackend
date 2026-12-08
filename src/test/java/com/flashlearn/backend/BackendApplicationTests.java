package com.flashlearn.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties =
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
@AutoConfigureMockMvc
class BackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FlashcardRepository flashcardRepository;

	@Autowired
	private AppUserRepository appUserRepository;

	@BeforeEach
	void clearDatabase() {
		flashcardRepository.deleteAll();
		appUserRepository.deleteAll();
	}

	@Test
	void flashcardsRequireLogin() throws Exception {
		mockMvc.perform(get("/flashcards"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getFlashcardsReturnsAnEmptyListAtFirst() throws Exception {
		String token = registerAndGetToken("test@example.com");

		mockMvc.perform(get("/flashcards")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void postStoresFlashcardAndGetReturnsIt() throws Exception {
		String token = registerAndGetToken("test@example.com");

		mockMvc.perform(post("/flashcards")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                    {
                      "subject": "Informatik",
                      "question": "Was ist Polymorphie?",
                      "answer": "Ein Konzept der objektorientierten Programmierung.",
                      "difficultyLevel": "Hard"
                    }
                    """))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.subject").value("Informatik"));

		mockMvc.perform(get("/flashcards")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].question").value("Was ist Polymorphie?"));
	}

	@Test
	void ownerCanUpdateAndDeleteFlashcard() throws Exception {
		String token = registerAndGetToken("owner@example.com");
		long cardId = createFlashcard(token);

		mockMvc.perform(put("/flashcards/" + cardId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                    {
                      "subject": "Informatik",
                      "question": "Was ist eine Klasse?",
                      "answer": "Ein Bauplan für Objekte.",
                      "difficultyLevel": "Medium"
                    }
                    """))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.question").value("Was ist eine Klasse?"));

		mockMvc.perform(delete("/flashcards/" + cardId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/flashcards")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void userCannotReadOrChangeAnotherUsersFlashcard() throws Exception {
		String ownerToken = registerAndGetToken("owner@example.com");
		String otherToken = registerAndGetToken("other@example.com");
		long cardId = createFlashcard(ownerToken);

		mockMvc.perform(get("/flashcards")
						.header("Authorization", "Bearer " + otherToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());

		mockMvc.perform(put("/flashcards/" + cardId)
						.header("Authorization", "Bearer " + otherToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                    {
                      "subject": "Andere",
                      "question": "Fremde Karte",
                      "answer": "Darf nicht geändert werden.",
                      "difficultyLevel": "Einfach"
                    }
                    """))
				.andExpect(status().isNotFound());

		mockMvc.perform(delete("/flashcards/" + cardId)
						.header("Authorization", "Bearer " + otherToken))
				.andExpect(status().isNotFound());
	}

	private String registerAndGetToken(String email) throws Exception {
		MvcResult result = mockMvc.perform(post("/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                    {
                      "email": "%s",
                      "password": "testpassword123"
                    }
                    """.formatted(email)))
				.andExpect(status().isCreated())
				.andReturn();

		return extractJsonValue(result, "token");
	}

	private long createFlashcard(String token) throws Exception {
		MvcResult result = mockMvc.perform(post("/flashcards")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                    {
                      "subject": "Informatik",
                      "question": "Was ist Polymorphie?",
                      "answer": "Ein Konzept der objektorientierten Programmierung.",
                      "difficultyLevel": "Hard"
                    }
                    """))
				.andExpect(status().isCreated())
				.andReturn();

		return Long.parseLong(extractJsonValue(result, "id"));
	}

	private String extractJsonValue(MvcResult result, String key) throws Exception {
		String body = result.getResponse().getContentAsString();
		Matcher matcher = Pattern
				.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"?([^\",}]+)")
				.matcher(body);

		if (!matcher.find()) {
			throw new IllegalStateException("Feld '" + key + "' fehlt in der Antwort.");
		}

		return matcher.group(1);
	}
}