"use client";
// src/app/settings/page.tsx
import { useState } from "react";
import { useMutation } from "react-query";
import { userApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { useAuthStore } from "@/store/authStore";
import type { UpdateProfileRequest } from "@/types";

export default function SettingsPage() {
  const { user, setUser } = useAuthStore();
  const [form, setForm] = useState<UpdateProfileRequest>({
    firstName: user?.firstName ?? "",
    lastName:  user?.lastName  ?? "",
    age:       user?.age       ?? undefined,
    weightKg:  user?.weightKg  ?? undefined,
    heightCm:  user?.heightCm  ?? undefined,
  });
  const [saved, setSaved] = useState(false);

  const mutation = useMutation(userApi.updateMe, {
    onSuccess: (updated) => {
      setUser(updated);
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    }
  });

  function field(k: keyof UpdateProfileRequest, numeric?: boolean) {
    return (e: React.ChangeEvent<HTMLInputElement>) => {
      const v = numeric ? parseFloat(e.target.value) || undefined : e.target.value;
      setForm(f => ({ ...f, [k]: v }));
    };
  }

  return (
    <AppShell>
      <h1 className="text-2xl font-bold mb-6">⚙️ Settings</h1>

      <div className="card max-w-lg">
        <h2 className="text-lg font-semibold mb-4">Profile</h2>
        <p className="text-slate-500 text-sm mb-4">{user?.email}</p>

        {saved && (
          <div className="bg-green-900/30 border border-green-800 rounded-lg px-4 py-3 text-green-400 text-sm mb-4">
            ✓ Profile updated!
          </div>
        )}

        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="label">First name</label>
              <input className="input" value={form.firstName ?? ""} onChange={field("firstName")} />
            </div>
            <div>
              <label className="label">Last name</label>
              <input className="input" value={form.lastName ?? ""} onChange={field("lastName")} />
            </div>
          </div>
          <div>
            <label className="label">Age</label>
            <input className="input" type="number" min={1} max={150}
                   value={form.age ?? ""} onChange={field("age", true)} />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="label">Weight (kg)</label>
              <input className="input" type="number" step="0.1"
                     value={form.weightKg ?? ""} onChange={field("weightKg", true)} />
            </div>
            <div>
              <label className="label">Height (cm)</label>
              <input className="input" type="number"
                     value={form.heightCm ?? ""} onChange={field("heightCm", true)} />
            </div>
          </div>
          <button onClick={() => mutation.mutate(form)}
                  disabled={mutation.isLoading}
                  className="btn-primary w-full py-3">
            {mutation.isLoading ? "Saving…" : "Save Changes"}
          </button>
        </div>
      </div>
    </AppShell>
  );
}
