"use client";
// src/app/health/page.tsx
import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "react-query";
import { healthApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { StatCard, EmptyState, LoadingSpinner } from "@/components/ui";
import type { LogHealthMetricsRequest } from "@/types";

export default function HealthPage() {
  const qc = useQueryClient();
  const [form, setForm] = useState<LogHealthMetricsRequest>({
    sleepHours: 0, stepsPerDay: 0, heartRateBpm: 0, waterIntakeLiters: 0,
  });
  const [saved, setSaved] = useState(false);

  const { data: today, isLoading } = useQuery("health-today", healthApi.getToday, {
    onSuccess: (d) => {
      if (d) setForm({
        sleepHours: d.sleepHours, stepsPerDay: d.stepsPerDay,
        heartRateBpm: d.heartRateBpm, waterIntakeLiters: d.waterIntakeLiters,
      });
    }
  });

  const mutation = useMutation(healthApi.log, {
    onSuccess: () => {
      qc.invalidateQueries("health-today");
      qc.invalidateQueries("dashboard");
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    }
  });

  function field(k: keyof LogHealthMetricsRequest) {
    return (e: React.ChangeEvent<HTMLInputElement>) =>
      setForm(f => ({ ...f, [k]: parseFloat(e.target.value) || 0 }));
  }

  return (
    <AppShell>
      <h1 className="text-2xl font-bold mb-6">❤️ Health Metrics</h1>

      {isLoading && <LoadingSpinner />}

      {/* Stats */}
      {today && (
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-8">
          <StatCard label="Sleep"       value={today.sleepHours}       unit="hrs"  icon="😴" />
          <StatCard label="Steps"       value={today.stepsPerDay.toLocaleString()} icon="👟" />
          <StatCard label="Heart Rate"  value={today.heartRateBpm}    unit="bpm"  icon="💓" />
          <StatCard label="Water"       value={today.waterIntakeLiters} unit="L"  icon="💧" />
        </div>
      )}

      {/* Form */}
      <div className="card max-w-lg">
        <h2 className="text-lg font-semibold mb-4">Log today's metrics</h2>

        {saved && (
          <div className="bg-green-900/30 border border-green-800 rounded-lg px-4 py-3 text-green-400 text-sm mb-4">
            ✓ Metrics saved successfully!
          </div>
        )}

        <div className="space-y-4">
          {[
            { key: "sleepHours",       label: "Sleep (hours)",  step: "0.5", min: 0, max: 24  },
            { key: "stepsPerDay",      label: "Steps",          step: "100", min: 0, max: 100000 },
            { key: "heartRateBpm",     label: "Heart Rate (bpm)", step: "1", min: 30, max: 220 },
            { key: "waterIntakeLiters",label: "Water (liters)", step: "0.1", min: 0, max: 20  },
          ].map(({ key, label, step, min, max }) => (
            <div key={key}>
              <label className="label">{label}</label>
              <input className="input" type="number" step={step} min={min} max={max}
                     value={form[key as keyof LogHealthMetricsRequest] as number}
                     onChange={field(key as keyof LogHealthMetricsRequest)} />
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
