// src/store/authStore.ts
import { create } from "zustand";
import { authApi } from "@/lib/api";
import type { AuthState, LoginRequest, RegisterRequest, UserProfile, TokenResponse } from "@/types";

interface AuthStore extends AuthState {
  login:    (data: LoginRequest)    => Promise<void>;
  register: (data: RegisterRequest) => Promise<void>;
  logout:   ()                      => Promise<void>;
  setUser:  (user: UserProfile)     => void;
  initialize: () => void;
}

export const useAuthStore = create<AuthStore>((set, get) => ({
  user:            null,
  tokens:          null,
  isAuthenticated: false,
  isLoading:       false,

  initialize() {
    if (typeof window === "undefined") return;
    const accessToken  = localStorage.getItem("accessToken");
    const refreshToken = localStorage.getItem("refreshToken");
    const userStr      = localStorage.getItem("user");
    if (accessToken && userStr) {
      try {
        const user = JSON.parse(userStr) as UserProfile;
        set({ user, tokens: { accessToken, refreshToken: refreshToken!, tokenType: "Bearer", expiresIn: 900 }, isAuthenticated: true });
      } catch { /* ignore */ }
    }
  },

  async login(data) {
    set({ isLoading: true });
    try {
      const res = await authApi.login(data);
      persistTokens(res);
      set({ user: res.user as unknown as UserProfile, tokens: { accessToken: res.accessToken, refreshToken: res.refreshToken, tokenType: "Bearer", expiresIn: res.expiresIn }, isAuthenticated: true });
    } finally {
      set({ isLoading: false });
    }
  },

  async register(data) {
    set({ isLoading: true });
    try {
      const res = await authApi.register(data);
      persistTokens(res);
      set({ user: res.user as unknown as UserProfile, tokens: { accessToken: res.accessToken, refreshToken: res.refreshToken, tokenType: "Bearer", expiresIn: res.expiresIn }, isAuthenticated: true });
    } finally {
      set({ isLoading: false });
    }
  },

  async logout() {
    try { await authApi.logout(); } catch { /* ignore */ }
    clearTokens();
    set({ user: null, tokens: null, isAuthenticated: false });
  },

  setUser(user) {
    set({ user });
    if (typeof window !== "undefined") {
      localStorage.setItem("user", JSON.stringify(user));
    }
  },
}));

function persistTokens(res: TokenResponse) {
  if (typeof window === "undefined") return;
  localStorage.setItem("accessToken",  res.accessToken);
  localStorage.setItem("refreshToken", res.refreshToken);
  localStorage.setItem("user",         JSON.stringify(res.user));
}

function clearTokens() {
  if (typeof window === "undefined") return;
  ["accessToken", "refreshToken", "user"].forEach(k => localStorage.removeItem(k));
}
