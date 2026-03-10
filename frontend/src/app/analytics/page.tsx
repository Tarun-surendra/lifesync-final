"use client";
// src/app/analytics/page.tsx
import { useQuery } from "react-query";
import { analyticsApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { LoadingSpinner, EmptyState } from "@/components/ui";
import {
  LineChart, Line, XAxis, YAxis, Tooltip, ResponsiveContainer,
  CartesianGrid, Legend
} from "recharts";

export default function AnalyticsPage() {
  const { data: weekly, isLoading: loadWeekly } = useQuery({
  queryKey: ["weekly"],
  queryFn: () => analyticsApi.getWeeklyReport()
});

const { data: recs, isLoading: loadRecs } = useQuery({
  queryKey: ["recommendations"],
  queryFn: () => analyticsApi.getRecommendations()
});
  return (
    <AppShell>
      <h1 className="text-2xl font-bold mb-6">📊 Analytics</h1>

      {/* Weekly Chart */}
      <div className="card mb-6">
        <h2 className="text-lg font-semibold mb-4">7-Day Score Trends</h2>
        {loadWeekly && <div className="flex justify-center py-8"><LoadingSpinner /></div>}
        {weekly && (
          <ResponsiveContainer width="100%" height={280}>
            <LineChart data={weekly.dailyScores}
                       margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="date" tick={{ fill: "#64748b", fontSize: 11 }}
                     tickFormatter={d => d.slice(5)} />
              <YAxis domain={[0, 100]} tick={{ fill: "#64748b", fontSize: 11 }} />
              <Tooltip
                contentStyle={{ background: "#0f172a", border: "1px solid #334155", borderRadius: 8 }}
                labelStyle={{ color: "#94a3b8" }} />
              <Legend />
              <Line type="monotone" dataKey="healthScore"       stroke="#ef4444" strokeWidth={2} dot={false} name="Health" />
              <Line type="monotone" dataKey="productivityScore" stroke="#6366f1" strokeWidth={2} dot={false} name="Productivity" />
              <Line type="monotone" dataKey="moodScore"         stroke="#22c55e" strokeWidth={2} dot={false} name="Mood" />
              <Line type="monotone" dataKey="overallScore"      stroke="#f59e0b" strokeWidth={2} dot={false} name="Overall" strokeDasharray="4 4" />
            </LineChart>
          </ResponsiveContainer>
        )}
      </div>

      {/* Weekly Averages */}
      {weekly && (
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-6">
          {[
            { label: "Avg Health",       value: weekly.averageHealthScore,       icon: "❤️" },
            { label: "Avg Productivity", value: weekly.averageProductivityScore, icon: "🎯" },
            { label: "Avg Mood",         value: weekly.averageMoodScore,         icon: "😊" },
            { label: "Avg Overall",      value: weekly.averageOverallScore,      icon: "⚡" },
          ].map(({ label, value, icon }) => (
            <div key={label} className="card text-center">
              <span className="text-2xl">{icon}</span>
              <p className="text-2xl font-bold mt-2">{Math.round(value as number)}</p>
              <p className="text-xs text-slate-500 mt-1">{label}</p>
            </div>
          ))}
        </div>
      )}

      {/* Insights */}
      {weekly?.insights && weekly.insights.length > 0 && (
        <div className="card mb-6">
          <h2 className="text-lg font-semibold mb-3">💡 Weekly Insights</h2>
          <ul className="space-y-2">
            {weekly.insights.map((ins, i) => (
              <li key={i} className="flex items-start gap-2 text-sm">
                <span className="text-indigo-400 font-bold shrink-0">[{ins.type}]</span>
                <span className="text-slate-300">{ins.message}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {/* Recommendations */}
      <div className="card">
        <h2 className="text-lg font-semibold mb-4">🤖 AI Recommendations</h2>
        {loadRecs && <div className="flex justify-center py-4"><LoadingSpinner /></div>}
        {recs && recs.recommendations.length === 0 && (
          <p className="text-slate-500 text-sm">No recommendations right now — your scores look great!</p>
        )}
        {recs && recs.recommendations.map(rec => (
          <div key={rec.id} className="border border-slate-800 rounded-xl p-4 mb-3">
            <div className="flex items-center gap-2 mb-1">
              <span className={`text-xs font-bold px-2 py-0.5 rounded-full ${
                rec.priority === "HIGH" ? "bg-red-900/40 text-red-400" :
                rec.priority === "MEDIUM" ? "bg-amber-900/40 text-amber-400" :
                "bg-slate-800 text-slate-400"
              }`}>{rec.priority}</span>
              <span className="text-xs text-slate-500">{rec.category}</span>
              <span className="text-xs text-slate-600 ml-auto">+{rec.estimatedImpact}pt impact</span>
            </div>
            <p className="font-medium text-sm text-slate-200">{rec.action}</p>
            <p className="text-xs text-slate-500 mt-1">{rec.rationale}</p>
          </div>
        ))}
      </div>
    </AppShell>
  );
}
