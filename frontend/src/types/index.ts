// ─────────────────────────────────────────────────────────────────────────────
// LifeSync AI — Shared TypeScript Types
// src/types/index.ts
// ─────────────────────────────────────────────────────────────────────────────

export type UUID = string;
export type ISODate = string;        // "YYYY-MM-DD"
export type ISODateTime = string;    // "YYYY-MM-DDTHH:mm:ssZ"

export type ScoreCategory    = "EXCELLENT" | "GOOD" | "FAIR" | "POOR";
export type TrendDirection   = "IMPROVING" | "DECLINING" | "STABLE" | "VOLATILE" | "INSUFFICIENT_DATA";
export type MoodLevel        = "VERY_HAPPY" | "HAPPY" | "GOOD" | "NEUTRAL" | "SAD" | "VERY_SAD";
export type TaskStatus       = "TODO" | "IN_PROGRESS" | "COMPLETED" | "OVERDUE" | "CANCELLED";
export type RecommendationCategory = "HEALTH" | "PRODUCTIVITY" | "MOOD" | "GENERAL";
export type RecommendationPriority = "HIGH" | "MEDIUM" | "LOW";
export type MoodPatternType  = "CONSISTENTLY_POSITIVE" | "CONSISTENTLY_NEGATIVE" |
                               "IMPROVING" | "DECLINING" | "VOLATILE" | "STABLE" | "INSUFFICIENT_DATA";
export type AsyncStatus      = "idle" | "loading" | "success" | "error";

// ── Auth ──────────────────────────────────────────────────────────────────────

export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface UserSummary {
  id: UUID;
  email: string;
  firstName: string;
  lastName: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: "Bearer";
  expiresIn: number;
  user: UserSummary;
}

// ── User ──────────────────────────────────────────────────────────────────────

export interface UserProfile {
  id: UUID;
  email: string;
  firstName: string;
  lastName: string;
  age: number | null;
  gender: string | null;
  weightKg: number | null;
  heightCm: number | null;
  createdAt: ISODateTime;
  updatedAt: ISODateTime;
}

export interface UpdateProfileRequest {
  firstName?: string;
  lastName?: string;
  age?: number;
  gender?: string;
  weightKg?: number;
  heightCm?: number;
}

// ── Health Metrics ────────────────────────────────────────────────────────────

export interface LogHealthMetricsRequest {
  sleepHours: number;
  stepsPerDay: number;
  heartRateBpm: number;
  waterIntakeLiters: number;
  date?: ISODate;
}

export interface HealthMetricsResponse {
  id: UUID;
  date: ISODate;
  sleepHours: number;
  stepsPerDay: number;
  heartRateBpm: number;
  waterIntakeLiters: number;
  createdAt: ISODateTime;
}

// ── Productivity ──────────────────────────────────────────────────────────────

export interface LogProductivityMetricsRequest {
  focusTimeMinutes: number;
  tasksCompleted: number;
  deepWorkSessions: number;
  distractionsCount: number;
  date?: ISODate;
}

export interface ProductivityMetricsResponse {
  id: UUID;
  date: ISODate;
  focusTimeMinutes: number;
  tasksCompleted: number;
  deepWorkSessions: number;
  distractionsCount: number;
  createdAt: ISODateTime;
}

// ── Mood ──────────────────────────────────────────────────────────────────────

export interface LogMoodRequest {
  moodLevel: MoodLevel;
  journalNote?: string;
}

export interface MoodEntryResponse {
  id: UUID;
  moodLevel: MoodLevel;
  journalNote: string | null;
  sentimentScore: number | null;
  recordedAt: ISODateTime;
}

// ── Tasks ─────────────────────────────────────────────────────────────────────

export interface Task {
  id: UUID;
  title: string;
  description: string | null;
  status: TaskStatus;
  overdue: boolean;
  dueDate: ISODateTime | null;
  completedAt: ISODateTime | null;
  createdAt: ISODateTime;
  updatedAt: ISODateTime;
}

export interface CreateTaskRequest {
  title: string;
  description?: string;
  dueDate?: ISODateTime;
}

export interface UpdateTaskRequest {
  title?: string;
  description?: string;
  status?: TaskStatus;
  dueDate?: ISODateTime;
}

// ── Analytics / Dashboard ─────────────────────────────────────────────────────

export interface DashboardResponse {
  healthScore: number;
  productivityScore: number;
  moodScore: number;
  overallScore: number;
  healthCategory: ScoreCategory;
  productivityCategory: ScoreCategory;
  moodCategory: ScoreCategory;
  healthTrend: TrendDirection;
  productivityTrend: TrendDirection;
  moodTrend: TrendDirection;
  topInsight: string | null;
  lastUpdated: ISODateTime;
}

export interface DailyScoreEntry {
  date: ISODate;
  healthScore: number;
  productivityScore: number;
  moodScore: number;
  overallScore: number;
}

export interface WeeklyReportResponse {
  period: { startDate: ISODate; endDate: ISODate };
  dailyScores: DailyScoreEntry[];
  averageHealthScore: number;
  averageProductivityScore: number;
  averageMoodScore: number;
  averageOverallScore: number;
  insights: { type: string; message: string }[];
}

export interface Recommendation {
  id: UUID;
  category: RecommendationCategory;
  priority: RecommendationPriority;
  action: string;
  rationale: string;
  estimatedImpact: number;
}

export interface RecommendationsResponse {
  recommendations: Recommendation[];
  generatedAt: ISODateTime;
}

export interface ScoreHistoryEntry {
  date: ISODate;
  score: number;
  category: ScoreCategory;
}

// ── Pagination ────────────────────────────────────────────────────────────────

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

// ── API Error ─────────────────────────────────────────────────────────────────

export interface ApiError {
  error: string;
  message: string;
  status: number;
  timestamp: ISODateTime;
  path?: string;
  fieldErrors?: Record<string, string>;
}

// ── UI State ──────────────────────────────────────────────────────────────────

export interface AsyncState<T> {
  data: T | null;
  status: AsyncStatus;
  error: string | null;
}

export interface AuthState {
  user: UserProfile | null;
  tokens: Omit<TokenResponse, "user"> | null;
  isAuthenticated: boolean;
  isLoading: boolean;
}

// ── Helpers ───────────────────────────────────────────────────────────────────

export function defaultAsyncState<T>(): AsyncState<T> {
  return { data: null, status: "idle", error: null };
}

export function isApiError(value: unknown): value is ApiError {
  return typeof value === "object" && value !== null && "error" in value && "status" in value;
}

export const MOOD_LABELS: Record<MoodLevel, string> = {
  VERY_HAPPY: "Very Happy 😄",
  HAPPY:      "Happy 😊",
  GOOD:       "Good 🙂",
  NEUTRAL:    "Neutral 😐",
  SAD:        "Sad 😔",
  VERY_SAD:   "Very Sad 😢",
};

export const CATEGORY_COLORS: Record<ScoreCategory, string> = {
  EXCELLENT: "#22c55e",
  GOOD:      "#3b82f6",
  FAIR:      "#f59e0b",
  POOR:      "#ef4444",
};
