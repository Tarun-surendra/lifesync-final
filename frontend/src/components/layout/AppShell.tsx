"use client";
// src/components/layout/AppShell.tsx
import { ReactNode } from "react";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { Sidebar } from "./Sidebar";
import { RouteErrorBoundary } from "@/components/errors/ErrorBoundary";
import { useAuthStore } from "@/store/authStore";
import { PageLoader } from "@/components/ui";

export function AppShell({ children }: { children: ReactNode }) {
  const { isAuthenticated, isLoading } = useAuthStore();
  const router = useRouter();

  useEffect(() => {
    if (!isLoading && !isAuthenticated) {
      router.replace("/auth/login");
    }
  }, [isAuthenticated, isLoading, router]);

  if (isLoading) return <PageLoader />;
  if (!isAuthenticated) return <PageLoader />;

  return (
    <div className="flex min-h-screen">
      <Sidebar />
      <main className="flex-1 ml-60 min-h-screen bg-slate-950">
        <RouteErrorBoundary>
          <div className="max-w-6xl mx-auto p-8">
            {children}
          </div>
        </RouteErrorBoundary>
      </main>
    </div>
  );
}
