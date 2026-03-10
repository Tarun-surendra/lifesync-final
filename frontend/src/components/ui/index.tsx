"use client";
// src/components/ui/index.tsx  — reusable UI primitives

import { ReactNode } from "react";
import { ScoreCategory, TrendDirection, CATEGORY_COLORS } from "@/types";
import clsx from "clsx";

// ── ScoreRing ─────────────────────────────────────────────────────────────────

export function ScoreRing({ score, category, size = 120 }: {
  score: number; category?: ScoreCategory; size?: number;
}) {
  const r          = (size / 2) - 10;
  const circ       = 2 * Math.PI * r;
  const offset     = circ - (score / 100) * circ;
  const color      = category ? CATEGORY_COLORS[category] : "#6366f1";
  const fontSize   = size * 0.22;

  return (
    <svg width={size} height={size} className="rotate-[-90deg]">
      <circle cx={size/2} cy={size/2} r={r} fill="none"
              stroke="#1e293b" strokeWidth={10} />
      <circle cx={size/2} cy={size/2} r={r} fill="none"
              stroke={color} strokeWidth={10}
              strokeDasharray={circ} strokeDashoffset={offset}
              strokeLinecap="round"
              style={{ transition: "stroke-dashoffset 0.6s ease" }} />
      <text x={size/2} y={size/2} textAnchor="middle" dominantBaseline="middle"
            fill="#f8fafc" fontSize={fontSize} fontWeight="700"
            style={{ transform: `rotate(90deg)`, transformOrigin: `${size/2}px ${size/2}px` }}>
        {score}
      </text>
    </svg>
  );
}

// ── ScoreCard ─────────────────────────────────────────────────────────────────

export function ScoreCard({ title, score, category, trend, icon }: {
  title: string; score: number; category: ScoreCategory;
  trend?: TrendDirection; icon?: string;
}) {
  return (
    <div className="card flex flex-col items-center gap-3 py-8">
      {icon && <span className="text-3xl">{icon}</span>}
      <ScoreRing score={score} category={category} size={100} />
      <div className="text-center">
        <p className="text-slate-400 text-sm font-medium">{title}</p>
        <CategoryBadge category={category} />
      </div>
      {trend && <TrendBadge trend={trend} />}
    </div>
  );
}

// ── CategoryBadge ─────────────────────────────────────────────────────────────

export function CategoryBadge({ category }: { category: ScoreCategory }) {
  const cls = {
    EXCELLENT: "badge-excellent",
    GOOD:      "badge-good",
    FAIR:      "badge-fair",
    POOR:      "badge-poor",
  }[category];
  return (
    <span className={clsx("inline-block text-xs font-semibold px-2 py-0.5 rounded-full mt-1", cls)}>
      {category}
    </span>
  );
}

// ── TrendBadge ────────────────────────────────────────────────────────────────

const TREND_META: Record<TrendDirection, { icon: string; label: string; color: string }> = {
  IMPROVING:        { icon: "↑", label: "Improving",   color: "text-green-400" },
  DECLINING:        { icon: "↓", label: "Declining",   color: "text-red-400"   },
  STABLE:           { icon: "→", label: "Stable",      color: "text-slate-400" },
  VOLATILE:         { icon: "⟺", label: "Volatile",    color: "text-amber-400" },
  INSUFFICIENT_DATA:{ icon: "?", label: "No data",     color: "text-slate-500" },
};

export function TrendBadge({ trend }: { trend: TrendDirection }) {
  const { icon, label, color } = TREND_META[trend] ?? TREND_META.STABLE;
  return (
    <span className={clsx("text-xs font-medium", color)}>
      {icon} {label}
    </span>
  );
}

// ── StatCard ──────────────────────────────────────────────────────────────────

export function StatCard({ label, value, unit, icon }: {
  label: string; value: string | number; unit?: string; icon?: string;
}) {
  return (
    <div className="card">
      <p className="text-slate-500 text-xs font-medium uppercase tracking-wide mb-1">
        {icon && <span className="mr-1">{icon}</span>}{label}
      </p>
      <p className="text-2xl font-bold text-slate-100">
        {value}
        {unit && <span className="text-sm text-slate-400 font-normal ml-1">{unit}</span>}
      </p>
    </div>
  );
}

// ── LoadingSpinner ────────────────────────────────────────────────────────────

export function LoadingSpinner({ size = 24 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className="animate-spin text-indigo-500"
         fill="none" stroke="currentColor" strokeWidth={2}>
      <circle cx={12} cy={12} r={10} strokeOpacity={0.25} />
      <path d="M12 2a10 10 0 0 1 10 10" strokeLinecap="round" />
    </svg>
  );
}

// ── PageLoader ────────────────────────────────────────────────────────────────

export function PageLoader() {
  return (
    <div className="min-h-screen flex items-center justify-center">
      <div className="flex flex-col items-center gap-4">
        <LoadingSpinner size={40} />
        <p className="text-slate-500 text-sm">Loading LifeSync...</p>
      </div>
    </div>
  );
}

// ── EmptyState ────────────────────────────────────────────────────────────────

export function EmptyState({ icon, title, description, action }: {
  icon?: string; title: string; description?: string;
  action?: ReactNode;
}) {
  return (
    <div className="card flex flex-col items-center py-12 text-center gap-3">
      {icon && <span className="text-4xl">{icon}</span>}
      <h3 className="font-semibold text-slate-200">{title}</h3>
      {description && <p className="text-slate-500 text-sm max-w-xs">{description}</p>}
      {action && <div className="mt-2">{action}</div>}
    </div>
  );
}

// ── Modal ─────────────────────────────────────────────────────────────────────

export function Modal({ open, onClose, title, children }: {
  open: boolean; onClose: () => void; title: string; children: ReactNode;
}) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4"
         onClick={onClose}>
      <div className="absolute inset-0 bg-black/70 backdrop-blur-sm" />
      <div className="relative bg-slate-900 border border-slate-800 rounded-2xl
                      shadow-2xl w-full max-w-md p-6"
           onClick={e => e.stopPropagation()}>
        <div className="flex items-center justify-between mb-6">
          <h2 className="text-lg font-bold">{title}</h2>
          <button onClick={onClose}
                  className="text-slate-500 hover:text-slate-300 transition-colors">✕</button>
        </div>
        {children}
      </div>
    </div>
  );
}
