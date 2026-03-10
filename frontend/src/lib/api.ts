// src/lib/api.ts
import axios, { AxiosInstance, AxiosError } from "axios";
import { ApiError } from "@/types";

// ─────────────────────────────────────────────────────────────────────────────
// Axios Instance
// ─────────────────────────────────────────────────────────────────────────────

const api: AxiosInstance = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080",
  headers: { "Content-Type": "application/json" },
  timeout: 10000,
});

// ── Request interceptor: attach access token ──────────────────────────────────
api.interceptors.request.use((config) => {
  if (typeof window !== "undefined") {
    const token = localStorage.getItem("accessToken");
    if (token) config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// ── Response interceptor: handle 401 with token refresh ───────────────────────
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as (typeof error.config) & { _retry?: boolean };

    if (error.response?.status === 401 && !original?._retry) {
      original._retry = true;
      try {
        const refreshToken = localStorage.getItem("refreshToken");
        if (!refreshToken) throw new Error("No refresh token");

        const { data } = await axios.post("/api/auth/refresh", null, {
          baseURL: process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080",
          headers: { Authorization: `Bearer ${refreshToken}` },
        });

        localStorage.setItem("accessToken", data.accessToken);
        localStorage.setItem("refreshToken", data.refreshToken);
        if (original) original.headers!.Authorization = `Bearer ${data.accessToken}`;
        return api(original!);
      } catch {
        // Refresh failed — clear storage, redirect to login
        localStorage.removeItem("accessToken");
        localStorage.removeItem("refreshToken");
        window.location.href = "/auth/login";
      }
    }
    return Promise.reject(error);
  }
);

export default api;

// ─────────────────────────────────────────────────────────────────────────────
// Auth API
// ─────────────────────────────────────────────────────────────────────────────

import type { RegisterRequest, LoginRequest, TokenResponse } from "@/types";

export const authApi = {
  register: (data: RegisterRequest) =>
    api.post<TokenResponse>("/api/auth/register", data).then(r => r.data),

  login: (data: LoginRequest) =>
    api.post<TokenResponse>("/api/auth/login", data).then(r => r.data),

  logout: () =>
    api.post("/api/auth/logout"),
};

// ─────────────────────────────────────────────────────────────────────────────
// User API
// ─────────────────────────────────────────────────────────────────────────────

import type { UserProfile, UpdateProfileRequest } from "@/types";

export const userApi = {
  getMe: () =>
    api.get<UserProfile>("/api/users/me").then(r => r.data),

  updateMe: (data: UpdateProfileRequest) =>
    api.put<UserProfile>("/api/users/me", data).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────────────────────
// Health Metrics API
// ─────────────────────────────────────────────────────────────────────────────

import type {
  LogHealthMetricsRequest, HealthMetricsResponse,
  PaginatedResponse
} from "@/types";

export const healthApi = {
  log: (data: LogHealthMetricsRequest) =>
    api.post<HealthMetricsResponse>("/api/metrics/health", data).then(r => r.data),

  getToday: () =>
    api.get<HealthMetricsResponse>("/api/metrics/health/today").then(r => r.data),

  getHistory: (page = 0, size = 20) =>
    api.get<PaginatedResponse<HealthMetricsResponse>>(
      `/api/metrics/health/history?page=${page}&size=${size}`
    ).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────────────────────
// Productivity API
// ─────────────────────────────────────────────────────────────────────────────

import type { LogProductivityMetricsRequest, ProductivityMetricsResponse } from "@/types";

export const productivityApi = {
  log: (data: LogProductivityMetricsRequest) =>
    api.post<ProductivityMetricsResponse>("/api/metrics/productivity", data).then(r => r.data),

  getToday: () =>
    api.get<ProductivityMetricsResponse>("/api/metrics/productivity/today").then(r => r.data),
};

// ─────────────────────────────────────────────────────────────────────────────
// Mood API
// ─────────────────────────────────────────────────────────────────────────────

import type { LogMoodRequest, MoodEntryResponse } from "@/types";

export const moodApi = {
  log: (data: LogMoodRequest) =>
    api.post<MoodEntryResponse>("/api/metrics/mood", data).then(r => r.data),

  getLatest: () =>
    api.get<MoodEntryResponse>("/api/metrics/mood/latest").then(r => r.data),

  getHistory: (page = 0, size = 20) =>
    api.get<PaginatedResponse<MoodEntryResponse>>(
      `/api/metrics/mood/history?page=${page}&size=${size}`
    ).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────────────────────
// Tasks API
// ─────────────────────────────────────────────────────────────────────────────

import type { Task, CreateTaskRequest, UpdateTaskRequest } from "@/types";

export const tasksApi = {
  list: () =>
    api.get<Task[]>("/api/tasks").then(r => r.data),

  create: (data: CreateTaskRequest) =>
    api.post<Task>("/api/tasks", data).then(r => r.data),

  update: (id: string, data: UpdateTaskRequest) =>
    api.put<Task>(`/api/tasks/${id}`, data).then(r => r.data),

  delete: (id: string) =>
    api.delete(`/api/tasks/${id}`),
};

// ─────────────────────────────────────────────────────────────────────────────
// Analytics API
// ─────────────────────────────────────────────────────────────────────────────

import type {
  DashboardResponse, WeeklyReportResponse,
  RecommendationsResponse, ScoreHistoryEntry
} from "@/types";

export const analyticsApi = {
  getDashboard: () =>
    api.get<DashboardResponse>("/api/analytics/dashboard").then(r => r.data),

  getWeeklyReport: (startDate?: string, endDate?: string) =>
    api.get<WeeklyReportResponse>("/api/analytics/weekly", {
      params: { startDate, endDate }
    }).then(r => r.data),

  getRecommendations: () =>
    api.get<RecommendationsResponse>("/api/analytics/recommendations").then(r => r.data),

  getScoreHistory: (category: string, page = 0, size = 20) =>
    api.get<PaginatedResponse<ScoreHistoryEntry>>(
      `/api/analytics/history/${category}?page=${page}&size=${size}`
    ).then(r => r.data),
};
