package com.lifesync.analytics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.lifesync.model.HealthMetrics;
import com.lifesync.model.MoodEntry;
import com.lifesync.model.MoodLevel;
import com.lifesync.model.ProductivityMetrics;
import com.lifesync.model.User;
import com.lifesync.repository.HealthMetricsRepository;
import com.lifesync.repository.MoodEntryRepository;
import com.lifesync.repository.ProductivityMetricsRepository;
import com.lifesync.repository.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@DisplayName("Analytics Integration Tests")
class AnalyticsIntegrationTest {

    // ─── TestContainers ───────────────────────────────────────────────────────

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:15-alpine"))
            .withDatabaseName("lifesync_analytics_test")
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

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private HealthMetricsRepository healthMetricsRepository;
    @Autowired private ProductivityMetricsRepository productivityMetricsRepository;
    @Autowired private MoodEntryRepository moodEntryRepository;

    private UUID testUserId;

    @BeforeEach
    void setUp() {
        // Clean state
        moodEntryRepository.deleteAll();
        productivityMetricsRepository.deleteAll();
        healthMetricsRepository.deleteAll();
        userRepository.deleteAll();

        // Create a test user
        User user = User.builder()
                .email("analytics-user@lifesync.app")
                .passwordHash("$2a$12$somehashedpassword")
                .firstName("Analytics")
                .lastName("User")
                .age(28)
                .build();
        testUserId = userRepository.save(user).getId();

        // Seed 7 days of each metric type
        seedHealthMetrics();
        seedProductivityMetrics();
        seedMoodEntries();
    }

    // ─── Dashboard Summary ────────────────────────────────────────────────────

    @Nested
    @DisplayName("Dashboard Summary Endpoint")
    class DashboardSummary {

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/dashboard → 200 with all three scores")
        void shouldReturnDashboardWithAllScores() throws Exception {
            mockMvc.perform(get("/api/analytics/dashboard"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.healthScore").isNumber())
                    .andExpect(jsonPath("$.productivityScore").isNumber())
                    .andExpect(jsonPath("$.moodScore").isNumber())
                    .andExpect(jsonPath("$.overallScore").isNumber())
                    .andExpect(jsonPath("$.healthScore").value(allOf(greaterThanOrEqualTo(0), lessThanOrEqualTo(100))))
                    .andExpect(jsonPath("$.productivityScore").value(allOf(greaterThanOrEqualTo(0), lessThanOrEqualTo(100))))
                    .andExpect(jsonPath("$.moodScore").value(allOf(greaterThanOrEqualTo(0), lessThanOrEqualTo(100))));
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/dashboard → contains trend fields")
        void shouldReturnDashboardWithTrends() throws Exception {
            mockMvc.perform(get("/api/analytics/dashboard"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.healthTrend").isNotEmpty())
                    .andExpect(jsonPath("$.productivityTrend").isNotEmpty())
                    .andExpect(jsonPath("$.moodTrend").isNotEmpty());
        }

        @Test
        @DisplayName("GET /api/analytics/dashboard → 401 without authentication")
        void shouldReturn401WhenUnauthenticated() throws Exception {
            mockMvc.perform(get("/api/analytics/dashboard"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ─── Weekly Report ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Weekly Report Endpoint")
    class WeeklyReport {

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/weekly → 200 with 7-day breakdown")
        void shouldReturnWeeklyReport() throws Exception {
            mockMvc.perform(get("/api/analytics/weekly"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.period").exists())
                    .andExpect(jsonPath("$.dailyScores").isArray())
                    .andExpect(jsonPath("$.dailyScores.length()").value(7))
                    .andExpect(jsonPath("$.averageHealthScore").isNumber())
                    .andExpect(jsonPath("$.averageProductivityScore").isNumber())
                    .andExpect(jsonPath("$.averageMoodScore").isNumber());
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/weekly → contains insights array")
        void shouldReturnInsightsInWeeklyReport() throws Exception {
            mockMvc.perform(get("/api/analytics/weekly"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.insights").isArray())
                    .andExpect(jsonPath("$.insights[0].type").isNotEmpty())
                    .andExpect(jsonPath("$.insights[0].message").isNotEmpty());
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/weekly?startDate=... → 200 for custom date range")
        void shouldReturnReportForCustomDateRange() throws Exception {
            String startDate = LocalDate.now().minusDays(14).toString();
            String endDate   = LocalDate.now().minusDays(7).toString();

            mockMvc.perform(get("/api/analytics/weekly")
                            .param("startDate", startDate)
                            .param("endDate", endDate))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.period.startDate").value(startDate))
                    .andExpect(jsonPath("$.period.endDate").value(endDate));
        }
    }

    // ─── Score History ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Score History Endpoint")
    class ScoreHistory {

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/history/health → 200 with paginated results")
        void shouldReturnPaginatedHealthHistory() throws Exception {
            mockMvc.perform(get("/api/analytics/history/health")
                            .param("page", "0")
                            .param("size", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content.length()").value(lessThanOrEqualTo(5)))
                    .andExpect(jsonPath("$.totalElements").isNumber())
                    .andExpect(jsonPath("$.totalPages").isNumber());
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/history/mood → 200 with correct data shape")
        void shouldReturnMoodHistoryWithCorrectShape() throws Exception {
            mockMvc.perform(get("/api/analytics/history/mood"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].date").isNotEmpty())
                    .andExpect(jsonPath("$.content[0].score").isNumber())
                    .andExpect(jsonPath("$.content[0].category").isNotEmpty());
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/history/productivity → 400 for invalid page size")
        void shouldReturn400ForInvalidPageSize() throws Exception {
            mockMvc.perform(get("/api/analytics/history/productivity")
                            .param("page", "0")
                            .param("size", "500"))  // exceeds max
                    .andExpect(status().isBadRequest());
        }
    }

    // ─── AI Recommendations ───────────────────────────────────────────────────

    @Nested
    @DisplayName("AI Recommendations Endpoint")
    class AiRecommendations {

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/recommendations → 200 with prioritized list")
        void shouldReturnAiRecommendations() throws Exception {
            mockMvc.perform(get("/api/analytics/recommendations"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.recommendations").isArray())
                    .andExpect(jsonPath("$.recommendations[0].category").isNotEmpty())
                    .andExpect(jsonPath("$.recommendations[0].priority").isNotEmpty())
                    .andExpect(jsonPath("$.recommendations[0].action").isNotEmpty());
        }

        @Test
        @WithMockUser(username = "analytics-user@lifesync.app")
        @DisplayName("GET /api/analytics/recommendations → categories are valid enum values")
        void shouldReturnValidRecommendationCategories() throws Exception {
            mockMvc.perform(get("/api/analytics/recommendations"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(
                            "$.recommendations[*].category",
                            everyItem(anyOf(is("HEALTH"), is("PRODUCTIVITY"), is("MOOD"), is("GENERAL")))));
        }
    }

    // ─── Data Seeding Helpers ─────────────────────────────────────────────────

    private void seedHealthMetrics() {
        for (int i = 0; i < 7; i++) {
            healthMetricsRepository.save(HealthMetrics.builder()
                    .userId(testUserId)
                    .sleepHours(7.0 + (i % 2 * 0.5))
                    .stepsPerDay(8000 + (i * 200))
                    .heartRateBpm(68 + i)
                    .waterIntakeLiters(2.0 + (i % 3 * 0.3))
                    .date(LocalDate.now().minusDays(i))
                    .build());
        }
    }

    private void seedProductivityMetrics() {
        for (int i = 0; i < 7; i++) {
            productivityMetricsRepository.save(ProductivityMetrics.builder()
                    .userId(testUserId)
                    .focusTimeMinutes(300 + (i * 30))
                    .tasksCompleted(3 + i)
                    .deepWorkSessions(2 + (i % 3))
                    .distractionsCount(5 - (i % 3))
                    .date(LocalDate.now().minusDays(i))
                    .build());
        }
    }

    private void seedMoodEntries() {
        MoodLevel[] levels = {MoodLevel.HAPPY, MoodLevel.NEUTRAL, MoodLevel.VERY_HAPPY,
                MoodLevel.GOOD, MoodLevel.HAPPY, MoodLevel.NEUTRAL, MoodLevel.GOOD};
        for (int i = 0; i < 7; i++) {
            moodEntryRepository.save(MoodEntry.builder()
                    .userId(testUserId)
                    .moodLevel(levels[i])
                    .journalNote("Day " + i + " journal entry")
                    .sentimentScore(0.5 + (i % 3 * 0.1))
                    .recordedAt(LocalDateTime.now().minusDays(i))
                    .build());
        }
    }
}
