"use client";
// src/app/productivity/page.tsx
import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "react-query";
import { productivityApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { StatCard, LoadingSpinner } from "@/components/ui";
import type { LogProductivityMetricsRequest } from "@/types";

export default function ProductivityPage() {
  const qc = useQueryClient();
  const [form, setForm] = useState<LogProductivityMetricsRequest>({
    focusTimeMinutes: 0, tasksCompleted: 0, deepWorkSessions: 0, distractionsCount: 0,
  });
  const [saved, setSaved] = useState(false);

  const { data: today, isLoading } = useQuery("productivity-today", productivityApi.getToday, {
    onSuccess: (d) => {
      if (d) setForm({
        focusTimeMinutes: d.focusTimeMinutes, tasksCompleted: d.tasksCompleted,
        deepWorkSessions: d.deepWorkSessions, distractionsCount: d.distractionsCount,
      });
    }
  });

  const mutation = useMutation(productivityApi.log, {
    onSuccess: () => {
      qc.invalidateQueries("productivity-today");
      qc.invalidateQueries("dashboard");
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    }
  });

  function field(k: keyof LogProductivityMetricsRequest) {
    return (e: React.ChangeEvent<HTMLInputElement>) =>
      setForm(f => ({ ...f, [k]: parseInt(e.target.value) || 0 }));
  }

  return (
    <AppShell>
      <h1 className="text-2xl font-bold mb-6">🎯 Productivity Metrics</h1>

      {isLoading && <LoadingSpinner />}

      {today && (
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-8">
          <StatCard label="Focus Time"   value={Math.round(today.focusTimeMinutes / 60 * 10) / 10} unit="hrs" icon="⏱️" />
          <StatCard label="Tasks Done"   value={today.tasksCompleted}  icon="✅" />
          <StatCard label="Deep Work"    value={today.deepWorkSessions} unit="sessions" icon="🧠" />
          <StatCard label="Distractions" value={today.distractionsCount} icon="📵" />
        </div>
      )}

      <div className="card max-w-lg">
        <h2 className="text-lg font-semibold mb-4">Log today's productivity</h2>

        {saved && (
          <div className="bg-green-900/30 border border-green-800 rounded-lg px-4 py-3 text-green-400 text-sm mb-4">
            ✓ Metrics saved!
          </div>
        )}

        <div className="space-y-4">
          {[
            { key: "focusTimeMinutes",  label: "Focus Time (minutes)", max: 1440 },
            { key: "tasksCompleted",    label: "Tasks Completed",       max: 100  },
            { key: "deepWorkSessions",  label: "Deep Work Sessions",    max: 20   },
            { key: "distractionsCount", label: "Distractions Count",    max: 200  },
          ].map(({ key, label, max }) => (
            <div key={key}>
              <label className="label">{label}</label>
              <input className="input" type="number" min={0} max={max}
                     value={form[key as keyof LogProductivityMetricsRequest] as number}
                     onChange={field(key as keyof LogProductivityMetricsRequest)} />
            </div>
          ))}

          <button onClick={() => mutation.mutate(form)}
                  disabled={mutation.isLoading}
                  className="btn-primary w-full py-3 mt-2">
            {mutation.isLoading ? "Saving…" : "Save Metrics"}
          </button>
        </div>
      </div>
    </AppShell>
  );
}
