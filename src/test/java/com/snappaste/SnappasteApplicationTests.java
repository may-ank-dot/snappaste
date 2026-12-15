package com.snappaste;

import com.snappaste.dto.CreatePasteRequest;
import com.snappaste.dto.UnlockPasteRequest;
import com.snappaste.model.Paste;
import com.snappaste.repository.PasteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SnapPasteApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PasteRepository pasteRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void setUp() {
		pasteRepository.deleteAll();
	}

	@Test
	@DisplayName("Should encrypt password-protected paste with AES-256-GCM at rest and decrypt on valid unlock")
	void shouldEncryptAtRestAndDecryptOnUnlock() throws Exception {
		CreatePasteRequest request = new CreatePasteRequest();
		request.setTitle("DB Credentials");
		request.setContent("mysql://admin:SuperSecret123@prod-db:3306/app");
		request.setLanguage("plaintext");
		request.setExpiryOption("1h");
		request.setPassword("VaultKey@2026");

		MvcResult createResult = mockMvc.perform(post("/api/pastes")
						.header("X-Forwarded-For", "10.0.0.1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.passwordProtected").value(true))
				.andReturn();

		JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
		String pasteId = createdJson.path("id").textValue();
		assertNotNull(pasteId);

		// 1. Verify stored database content is encrypted ciphertext (not plaintext)
		Paste storedPaste = pasteRepository.findById(pasteId).orElseThrow();
		assertTrue(storedPaste.isEncrypted());
		assertNotEquals(request.getContent(), storedPaste.getContent());
		assertFalse(storedPaste.getContent().contains("SuperSecret123"));

		// 2. Verify GET hides content until unlocked
		mockMvc.perform(get("/api/pastes/" + pasteId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.passwordProtected").value(true));

		// 3. Verify wrong password is rejected with 401 Unauthorized
		UnlockPasteRequest wrongUnlock = new UnlockPasteRequest();
		wrongUnlock.setPassword("WrongPassword");

		mockMvc.perform(post("/api/pastes/" + pasteId + "/unlock")
						.header("X-Forwarded-For", "10.0.0.1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(wrongUnlock)))
				.andExpect(status().isUnauthorized());

		// 4. Verify correct password decrypts and returns original content
		UnlockPasteRequest validUnlock = new UnlockPasteRequest();
		validUnlock.setPassword("VaultKey@2026");

		mockMvc.perform(post("/api/pastes/" + pasteId + "/unlock")
						.header("X-Forwarded-For", "10.0.0.1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(validUnlock)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").value(request.getContent()));
	}

	@Test
	@DisplayName("Should allow only one reader when concurrent requests access a Burn-on-Read paste")
	void shouldEnforceAtomicBurnOnReadUnderConcurrency() throws Exception {
		CreatePasteRequest request = new CreatePasteRequest();
		request.setTitle("One-Time API Token");
		request.setContent("sk-live-9876543210abcdef");
		request.setLanguage("plaintext");
		request.setExpiryOption("burn");

		MvcResult createResult = mockMvc.perform(post("/api/pastes")
						.header("X-Forwarded-For", "10.0.0.2")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andReturn();

		String pasteId = objectMapper.readTree(createResult.getResponse().getContentAsString())
				.path("id").textValue();
		assertNotNull(pasteId);

		int threadCount = 5;
		int successCount = 0;
		int notFoundCount = 0;

		try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
			CountDownLatch readyLatch = new CountDownLatch(threadCount);
			CountDownLatch startLatch = new CountDownLatch(1);
			List<Future<Integer>> results = new ArrayList<>();

			for (int i = 0; i < threadCount; i++) {
				results.add(executor.submit(() -> {
					readyLatch.countDown();
					startLatch.await();
					return mockMvc.perform(get("/api/pastes/" + pasteId))
							.andReturn()
							.getResponse()
							.getStatus();
				}));
			}

			readyLatch.await();
			startLatch.countDown();

			for (Future<Integer> future : results) {
				int status = future.get(5, TimeUnit.SECONDS);
				if (status == 200) successCount++;
				else if (status == 404) notFoundCount++;
			}
		}

		assertEquals(1, successCount, "Exactly one concurrent request must succeed for Burn-on-Read");
		assertEquals(threadCount - 1, notFoundCount, "All other concurrent requests must receive 404");
		assertFalse(pasteRepository.existsById(pasteId), "Paste must be deleted from storage after single read");
	}

	@Test
	@DisplayName("Should return 429 Too Many Requests when IP exceeds paste creation rate limit")
	void shouldEnforceRateLimitOnPasteCreation() throws Exception {
		CreatePasteRequest request = new CreatePasteRequest();
		request.setTitle("Rate Limit Test");
		request.setContent("System.out.println(\"Hello\");");
		request.setLanguage("java");
		request.setExpiryOption("15m");

		String payload = objectMapper.writeValueAsString(request);
		String testIp = "192.168.1.99";

		// First 10 requests within 1 minute should succeed
		for (int i = 0; i < 10; i++) {
			mockMvc.perform(post("/api/pastes")
							.header("X-Forwarded-For", testIp)
							.contentType(MediaType.APPLICATION_JSON)
							.content(payload))
					.andExpect(status().isCreated());
		}

		// 11th request from same IP should be blocked with 429
		mockMvc.perform(post("/api/pastes")
						.header("X-Forwarded-For", testIp)
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.error").exists());
	}
}
