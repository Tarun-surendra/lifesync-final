package com.lifesync.scoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lifesync.service.scoring.HealthScoringEngine;

import com.lifesync.model.HealthMetrics;
import com.lifesync.model.ScoreResult;
import com.lifesync.model.User;
import com.lifesync.repository.HealthMetricsRepository;
import com.lifesync.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import com.lifesync.exception.UserNotFoundException;
import com.lifesync.exception.NoHealthDataException;
import com.lifesync.exception.ScoringException;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HealthScoringEngine Tests")
class HealthScoringEngineTest {

    @Mock
    private HealthMetricsRepository healthMetricsRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private HealthScoringEngine healthScoringEngine;

    private UUID userId;
    private User mockUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        mockUser = User.builder()
                .id(userId)
                .age(30)
                .gender("MALE")
                .weightKg(75.0)
                .heightCm(178.0)
                .build();
    }

    // ─── Score Calculation ────────────────────────────────────────────────────

    @Nested
    @DisplayName("Score Calculation")
    class ScoreCalculation {

        @Test
        @DisplayName("Should return perfect score 100 for optimal metrics")
        void shouldReturnPerfectScoreForOptimalMetrics() {
            HealthMetrics optimalMetrics = HealthMetrics.builder()
                    .userId(userId)
                    .sleepHours(8.0)
                    .stepsPerDay(10000)
                    .heartRateBpm(65)
                    .waterIntakeLiters(2.5)
                    .date(LocalDate.now())
                    .build();

            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(optimalMetrics));

            ScoreResult result = healthScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isEqualTo(100);
            assertThat(result.getCategory()).isEqualTo("EXCELLENT");
            assertThat(result.getUserId()).isEqualTo(userId);
        }

        @Test
        @DisplayName("Should return score 0 for completely missing/zero metrics")
        void shouldReturnZeroScoreForMissingMetrics() {
            HealthMetrics zeroMetrics = HealthMetrics.builder()
                    .userId(userId)
                    .sleepHours(0.0)
                    .stepsPerDay(0)
                    .heartRateBpm(0)
                    .waterIntakeLiters(0.0)
                    .date(LocalDate.now())
                    .build();

            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(zeroMetrics));

            ScoreResult result = healthScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isEqualTo(0);
            assertThat(result.getCategory()).isEqualTo("POOR");
        }

        @ParameterizedTest(name = "Sleep {0}hrs → score bucket {1}")
        @CsvSource({
                "4.0,  POOR",
                "6.0,  FAIR",
                "7.5,  GOOD",
                "8.0,  EXCELLENT",
                "9.5,  GOOD"
        })
        @DisplayName("Should map sleep hours to correct score category")
        void shouldMapSleepToScoreCategory(double sleepHours, String expectedCategory) {
            HealthMetrics metrics = HealthMetrics.builder()
                    .userId(userId)
                    .sleepHours(sleepHours)
                    .stepsPerDay(8000)
                    .heartRateBpm(70)
                    .waterIntakeLiters(2.0)
                    .date(LocalDate.now())
                    .build();

            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(metrics));

            ScoreResult result = healthScoringEngine.calculateScore(userId);

            assertThat(result.getCategory()).isEqualTo(expectedCategory);
        }

        @Test
        @DisplayName("Score should be bounded between 0 and 100")
        void scoreShouldBeBoundedBetweenZeroAndOneHundred() {
            HealthMetrics extremeMetrics = HealthMetrics.builder()
                    .userId(userId)
                    .sleepHours(24.0)       // impossible value
                    .stepsPerDay(100000)    // extreme value
                    .heartRateBpm(200)      // extreme value
                    .waterIntakeLiters(20.0)
                    .date(LocalDate.now())
                    .build();

            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(extremeMetrics));

            ScoreResult result = healthScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isBetween(0, 100);
        }
    }

    // ─── Trend Analysis ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("Trend Analysis")
    class TrendAnalysis {

        @Test
        @DisplayName("Should detect IMPROVING trend when last 7 days scores increase")
        void shouldDetectImprovingTrend() {
            List<HealthMetrics> improvingMetrics = List.of(
                    buildMetrics(5.0, 4000, LocalDate.now().minusDays(6)),
                    buildMetrics(6.0, 5000, LocalDate.now().minusDays(5)),
                    buildMetrics(6.5, 6000, LocalDate.now().minusDays(4)),
                    buildMetrics(7.0, 7000, LocalDate.now().minusDays(3)),
                    buildMetrics(7.5, 8000, LocalDate.now().minusDays(2)),
                    buildMetrics(8.0, 9000, LocalDate.now().minusDays(1)),
                    buildMetrics(8.0, 10000, LocalDate.now())
            );

            given(healthMetricsRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(improvingMetrics);

            String trend = healthScoringEngine.calculateTrend(userId, 7);

            assertThat(trend).isEqualTo("IMPROVING");
        }

        @Test
        @DisplayName("Should detect DECLINING trend when scores drop over 7 days")
        void shouldDetectDecliningTrend() {
            List<HealthMetrics> decliningMetrics = List.of(
                    buildMetrics(8.0, 10000, LocalDate.now().minusDays(6)),
                    buildMetrics(7.5, 8000, LocalDate.now().minusDays(5)),
                    buildMetrics(7.0, 7000, LocalDate.now().minusDays(4)),
                    buildMetrics(6.5, 5000, LocalDate.now().minusDays(3)),
                    buildMetrics(6.0, 4000, LocalDate.now().minusDays(2)),
                    buildMetrics(5.5, 3000, LocalDate.now().minusDays(1)),
                    buildMetrics(5.0, 2000, LocalDate.now())
            );

            given(healthMetricsRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(decliningMetrics);

            String trend = healthScoringEngine.calculateTrend(userId, 7);

            assertThat(trend).isEqualTo("DECLINING");
        }

        @Test
        @DisplayName("Should return INSUFFICIENT_DATA when fewer than 3 data points exist")
        void shouldReturnInsufficientDataForFewPoints() {
            given(healthMetricsRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(List.of(buildMetrics(7.0, 8000, LocalDate.now())));

            String trend = healthScoringEngine.calculateTrend(userId, 7);

            assertThat(trend).isEqualTo("INSUFFICIENT_DATA");
        }
    }

    // ─── Exception Handling ───────────────────────────────────────────────────

    @Nested
    @DisplayName("Exception Handling")
    class ExceptionHandling {

        @Test
        @DisplayName("Should throw UserNotFoundException when user does not exist")
        void shouldThrowWhenUserNotFound() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> healthScoringEngine.calculateScore(userId))
                    .isInstanceOf(UserNotFoundException.class)
                    .hasMessageContaining(userId.toString());
        }

        @Test
        @DisplayName("Should throw NoHealthDataException when no metrics exist for user")
        void shouldThrowWhenNoHealthData() {
            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> healthScoringEngine.calculateScore(userId))
                    .isInstanceOf(NoHealthDataException.class);
        }

        @Test
        @DisplayName("Should throw ScoringException when repository throws unexpected error")
        void shouldWrapUnexpectedExceptionInScoringException() {
            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willThrow(new RuntimeException("DB connection lost"));

            assertThatThrownBy(() -> healthScoringEngine.calculateScore(userId))
                    .isInstanceOf(ScoringException.class)
                    .hasCauseInstanceOf(RuntimeException.class);
        }
    }

    // ─── Interaction Verification ─────────────────────────────────────────────

    @Nested
    @DisplayName("Interaction Verification")
    class InteractionVerification {

        @Test
        @DisplayName("Should call repository exactly once per score calculation")
        void shouldCallRepositoryOnce() {
            given(userRepository.findById(userId)).willReturn(Optional.of(mockUser));
            given(healthMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(buildMetrics(7.5, 8000, LocalDate.now())));

            healthScoringEngine.calculateScore(userId);

            then(healthMetricsRepository).should(times(1)).findLatestByUserId(userId);
            then(userRepository).should(times(1)).findById(userId);
        }

        @Test
        @DisplayName("Should never call repository if user not found early exit")
        void shouldNotCallMetricsRepoIfUserMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> healthScoringEngine.calculateScore(userId))
                    .isInstanceOf(UserNotFoundException.class);

            then(healthMetricsRepository).shouldHaveNoInteractions();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private HealthMetrics buildMetrics(double sleepHours, int steps, LocalDate date) {
        return HealthMetrics.builder()
                .userId(userId)
                .sleepHours(sleepHours)
                .stepsPerDay(steps)
                .heartRateBpm(72)
                .waterIntakeLiters(2.0)
                .date(date)
                .build();
    }
}
