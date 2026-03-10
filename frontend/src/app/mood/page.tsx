"use client";
// src/app/mood/page.tsx
import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "react-query";
import { moodApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { EmptyState, LoadingSpinner } from "@/components/ui";
import { MOOD_LABELS, MoodLevel } from "@/types";
import clsx from "clsx";

const MOOD_ENTRIES = Object.entries(MOOD_LABELS) as [MoodLevel, string][];

export default function MoodPage() {
  const qc = useQueryClient();
  const [selected, setSelected] = useState<MoodLevel | null>(null);
  const [note, setNote]         = useState("");
  const [saved, setSaved]       = useState(false);

  const { data: latest, isLoading } = useQuery("mood-latest", moodApi.getLatest);

  const mutation = useMutation(moodApi.log, {
    onSuccess: () => {
      qc.invalidateQueries("mood-latest");
      qc.invalidateQueries("dashboard");
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    }
  });

  return (
    <AppShell>
      <h1 className="text-2xl font-bold mb-6">😊 Mood Tracker</h1>

      {isLoading && <LoadingSpinner />}

      {/* Latest mood */}
      {latest && (
        <div className="card mb-6">
          <p className="text-slate-400 text-sm mb-1">Latest mood</p>
          <p className="text-xl font-semibold">{MOOD_LABELS[latest.moodLevel]}</p>
          {latest.journalNote && (
            <p className="text-slate-400 text-sm mt-2 italic">"{latest.journalNote}"</p>
          )}
        </div>
      )}

      {/* Log form */}
      <div className="card max-w-lg">
        <h2 className="text-lg font-semibold mb-4">How are you feeling?</h2>

        {saved && (
          <div className="bg-green-900/30 border border-green-800 rounded-lg px-4 py-3 text-green-400 text-sm mb-4">
            ✓ Mood logged!
          </div>
        )}

        {/* Mood selector */}
        <div className="grid grid-cols-3 gap-2 mb-4">
          {MOOD_ENTRIES.map(([level, label]) => (
            <button key={level} onClick={() => setSelected(level)}
                    className={clsx(
                      "py-3 px-2 rounded-xl text-sm font-medium border transition-all",
                      selected === level
                        ? "bg-indigo-600/30 border-indigo-500 text-indigo-200"
                        : "border-slate-700 text-slate-400 hover:border-slate-500 hover:text-slate-200"
                    )}>
              {label}
            </button>
          ))}
        </div>

        {/* Journal */}
        <div className="mb-4">
          <label className="label">Journal note (optional)</label>
          <textarea
            className="input resize-none"
            rows={4}
            placeholder="What's on your mind today?"
            value={note}
            onChange={e => setNote(e.target.value)}
          />
        </div>

        <button
          onClick={() => selected && mutation.mutate({ moodLevel: selected, journalNote: note || undefined })}
          disabled={!selected || mutation.isLoading}
          className="btn-primary w-full py-3">
          {mutation.isLoading ? "Saving…" : "Log Mood"}
        </button>
      </div>
    </AppShell>
  );
}
