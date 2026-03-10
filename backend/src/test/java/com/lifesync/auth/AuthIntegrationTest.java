package com.lifesync.auth;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifesync.dto.LoginRequest;
import com.lifesync.dto.RegisterRequest;
import com.lifesync.dto.TokenResponse;
import com.lifesync.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@DisplayName("Auth Integration Tests")
class AuthIntegrationTest {

    // ─── TestContainers ───────────────────────────────────────────────────────

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:15-alpine"))
            .withDatabaseName("lifesync_test")
            .withUsername("test_user")
            .withPassword("test_password")
            .withReuse(true);

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(
            DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379)
            .withReuse(true);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    // ─── Registration ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("User Registration")
    class UserRegistration {

        @Test
        @DisplayName("POST /api/auth/register → 201 with tokens on valid request")
        void shouldRegisterUserAndReturnTokens() throws Exception {
            RegisterRequest request = RegisterRequest.builder()
                    .email("alice@lifesync.app")
                    .password("Str0ng!Pass#99")
                    .firstName("Alice")
                    .lastName("Smith")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.user.email").value("alice@lifesync.app"))
                    .andExpect(jsonPath("$.user.id").isNotEmpty());
        }

        @Test
        @DisplayName("POST /api/auth/register → 409 when email already registered")
        void shouldReturnConflictForDuplicateEmail() throws Exception {
            RegisterRequest request = RegisterRequest.builder()
                    .email("duplicate@lifesync.app")
                    .password("Str0ng!Pass#99")
                    .firstName("Bob")
                    .lastName("Jones")
                    .build();

            // First registration succeeds
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            // Second registration with same email should fail
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("EMAIL_ALREADY_EXISTS"))
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }

        @Test
        @DisplayName("POST /api/auth/register → 400 for weak password")
        void shouldRejectWeakPassword() throws Exception {
            RegisterRequest weakPasswordRequest = RegisterRequest.builder()
                    .email("weak@lifesync.app")
                    .password("password")  // too weak
                    .firstName("Weak")
                    .lastName("Pass")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(weakPasswordRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
        }

        @Test
        @DisplayName("POST /api/auth/register → 400 for invalid email format")
        void shouldRejectInvalidEmailFormat() throws Exception {
            RegisterRequest invalidEmail = RegisterRequest.builder()
                    .email("not-an-email")
                    .password("Str0ng!Pass#99")
                    .firstName("Bad")
                    .lastName("Email")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidEmail)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty());
        }

        @Test
        @DisplayName("Registered user should be persisted in database")
        void shouldPersistUserInDatabase() throws Exception {
            RegisterRequest request = RegisterRequest.builder()
                    .email("persist@lifesync.app")
                    .password("Str0ng!Pass#99")
                    .firstName("Persist")
                    .lastName("Test")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            assertThat(userRepository.existsByEmail("persist@lifesync.app")).isTrue();
        }

        @Test
        @DisplayName("Registered user password should be hashed in database")
        void shouldHashPasswordInDatabase() throws Exception {
            String plainPassword = "Str0ng!Pass#99";

            RegisterRequest request = RegisterRequest.builder()
                    .email("hash-test@lifesync.app")
                    .password(plainPassword)
                    .firstName("Hash")
                    .lastName("Test")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            var user = userRepository.findByEmail("hash-test@lifesync.app").orElseThrow();
            assertThat(user.getPasswordHash()).isNotEqualTo(plainPassword);
            assertThat(user.getPasswordHash()).startsWith("$2a$"); // bcrypt prefix
        }
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("User Login")
    class UserLogin {

        private static final String TEST_EMAIL    = "login-test@lifesync.app";
        private static final String TEST_PASSWORD = "Str0ng!Pass#99";

        @BeforeEach
        void registerTestUser() throws Exception {
            RegisterRequest registerRequest = RegisterRequest.builder()
                    .email(TEST_EMAIL)
                    .password(TEST_PASSWORD)
                    .firstName("Login")
                    .lastName("Test")
                    .build();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(registerRequest)))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("POST /api/auth/login → 200 with valid credentials")
        void shouldLoginWithValidCredentials() throws Exception {
            LoginRequest loginRequest = new LoginRequest(TEST_EMAIL, TEST_PASSWORD);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.expiresIn").isNumber());
        }

        @Test
        @DisplayName("POST /api/auth/login → 401 with wrong password")
        void shouldReturn401ForWrongPassword() throws Exception {
            LoginRequest badCredentials = new LoginRequest(TEST_EMAIL, "WrongPassword123!");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(badCredentials)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
        }

        @Test
        @DisplayName("POST /api/auth/login → 401 for non-existent email")
        void shouldReturn401ForNonExistentEmail() throws Exception {
            LoginRequest nonExistent = new LoginRequest("ghost@lifesync.app", "AnyPassword1!");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(nonExistent)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
        }
    }

    // ─── Token Refresh ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Token Refresh")
    class TokenRefresh {

        @Test
        @DisplayName("POST /api/auth/refresh → 200 with valid refresh token")
        void shouldRefreshTokenSuccessfully() throws Exception {
            // Register and login to get tokens
            RegisterRequest registerRequest = RegisterRequest.builder()
                    .email("refresh@lifesync.app")
                    .password("Str0ng!Pass#99")
                    .firstName("Refresh")
                    .lastName("Test")
                    .build();

            MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(registerRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();

            TokenResponse tokens = objectMapper.readValue(
                    registerResult.getResponse().getContentAsString(),
                    TokenResponse.class);

            // Use refresh token
            mockMvc.perform(post("/api/auth/refresh")
                            .header("Authorization", "Bearer " + tokens.getRefreshToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.accessToken").value(not(tokens.getAccessToken())));
        }

        @Test
        @DisplayName("POST /api/auth/refresh → 401 with expired refresh token")
        void shouldReturn401ForExpiredRefreshToken() throws Exception {
            mockMvc.perform(post("/api/auth/refresh")
                            .header("Authorization", "Bearer expired.fake.token"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("TOKEN_EXPIRED"));
        }
    }

    // ─── Logout ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Logout")
    class Logout {

        @Test
        @DisplayName("POST /api/auth/logout → 204, token invalidated in Redis")
        void shouldLogoutAndInvalidateToken() throws Exception {
            // Register + get token
            RegisterRequest registerRequest = RegisterRequest.builder()
                    .email("logout@lifesync.app")
                    .password("Str0ng!Pass#99")
                    .firstName("Logout")
                    .lastName("Test")
                    .build();

            MvcResult result = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(registerRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();

            TokenResponse tokens = objectMapper.readValue(
                    result.getResponse().getContentAsString(), TokenResponse.class);

            // Logout
            mockMvc.perform(post("/api/auth/logout")
                            .header("Authorization", "Bearer " + tokens.getAccessToken()))
                    .andExpect(status().isNoContent());

            // Token should be invalidated - can't use it anymore
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + tokens.getAccessToken()))
                    .andExpect(status().isUnauthorized());
        }
    }
}
