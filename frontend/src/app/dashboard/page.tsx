"use client";
// src/app/dashboard/page.tsx
import { useQuery } from "react-query";
import { analyticsApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { ScoreCard, StatCard, EmptyState, LoadingSpinner, TrendBadge } from "@/components/ui";
import { CardErrorBoundary } from "@/components/errors/ErrorBoundary";
import { useAuthStore } from "@/store/authStore";
import Link from "next/link";

export default function DashboardPage() {
  const { user } = useAuthStore();

  const { data: dashboard, isLoading, error } = useQuery(
    "dashboard",
    analyticsApi.getDashboard,
    { refetchInterval: 5 * 60 * 1000 }
  );

  return (
    <AppShell>
      {/* Header */}
      <div className="mb-8">
        <h1 className="text-2xl font-bold">
          Good {timeOfDay()}, {user?.firstName ?? "there"} 👋
        </h1>
        <p className="text-slate-500 text-sm mt-1">
          Here's your wellness summary for today
        </p>
      </div>

      {isLoading && (
        <div className="flex items-center gap-3 text-slate-500">
          <LoadingSpinner /> Loading your scores…
        </div>
      )}

      {error && (
        <div className="card border-red-900 bg-red-950/20">
          <p className="text-red-400">Failed to load dashboard. Log some metrics first!</p>
          <div className="flex gap-3 mt-4 flex-wrap">
            <Link href="/health"       className="btn-primary text-sm">Log Health</Link>
            <Link href="/productivity" className="btn-primary text-sm">Log Productivity</Link>
            <Link href="/mood"         className="btn-primary text-sm">Log Mood</Link>
          </div>
        </div>
      )}

      {dashboard && (
        <>
          {/* Top Insight */}
          {dashboard.topInsight && (
            <div className="card border-indigo-800 bg-indigo-950/20 mb-6">
              <p className="text-sm text-indigo-300">
                💡 <strong>AI Insight:</strong> {dashboard.topInsight}
              </p>
            </div>
          )}

          {/* Overall Score */}
          <div className="card mb-6 flex items-center gap-6">
            <div>
              <p className="text-slate-400 text-sm font-medium">Overall Wellness Score</p>
              <p className="text-5xl font-bold text-indigo-400 mt-1">{dashboard.overallScore}</p>
            </div>
            <div className="flex-1 h-3 bg-slate-800 rounded-full overflow-hidden">
              <div className="h-full bg-gradient-to-r from-indigo-600 to-purple-500 rounded-full transition-all"
                   style={{ width: `${dashboard.overallScore}%` }} />
            </div>
          </div>

          {/* Score Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
            <CardErrorBoundary>
              <ScoreCard title="Health"       score={dashboard.healthScore}
                         category={dashboard.healthCategory}
                         trend={dashboard.healthTrend} icon="❤️" />
            </CardErrorBoundary>
            <CardErrorBoundary>
              <ScoreCard title="Productivity" score={dashboard.productivityScore}
                         category={dashboard.productivityCategory}
                         trend={dashboard.productivityTrend} icon="🎯" />
            </CardErrorBoundary>
            <CardErrorBoundary>
              <ScoreCard title="Mood"         score={dashboard.moodScore}
                         category={dashboard.moodCategory}
                         trend={dashboard.moodTrend} icon="😊" />
            </CardErrorBoundary>
          </div>

          {/* Quick Actions */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            {[
              { href: "/health",       label: "Log Health",  icon: "❤️"  },
              { href: "/productivity", label: "Log Work",    icon: "🎯"  },
              { href: "/mood",         label: "Log Mood",    icon: "😊"  },
              { href: "/tasks",        label: "My Tasks",    icon: "✅"  },
            ].map(({ href, label, icon }) => (
              <Link key={href} href={href}
                    className="card hover:border-indigo-700 transition-colors text-center py-4">
                <span className="text-2xl">{icon}</span>
                <p className="text-sm text-slate-400 font-medium mt-2">{label}</p>
              </Link>
            ))}
          </div>
        </>
      )}

      {!isLoading && !dashboard && !error && (
        <EmptyState
          icon="⚡"
          title="Welcome to LifeSync!"
          description="Start by logging your first metrics to see your AI wellness scores."
          action={
            <div className="flex gap-3 flex-wrap justify-center">
              <Link href="/health"       className="btn-primary">Log Health</Link>
              <Link href="/productivity" className="btn-primary">Log Productivity</Link>
              <Link href="/mood"         className="btn-primary">Log Mood</Link>
            </div>
          }
        />
      )}
    </AppShell>
  );
}

function timeOfDay() {
  const h = new Date().getHours();
  if (h < 12) return "morning";
  if (h < 18) return "afternoon";
  return "evening";
}
