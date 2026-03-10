"use client";
// src/app/auth/register/page.tsx
import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useAuthStore } from "@/store/authStore";

export default function RegisterPage() {
  const [form, setForm] = useState({
    email: "", password: "", firstName: "", lastName: "",
  });
  const [error, setError]      = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string,string>>({});
  const { register, isLoading } = useAuthStore();
  const router = useRouter();

  function onChange(field: string) {
    return (e: React.ChangeEvent<HTMLInputElement>) => {
      setForm(f => ({ ...f, [field]: e.target.value }));
      setFieldErrors(fe => ({ ...fe, [field]: "" }));
    };
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setFieldErrors({});
    try {
      await register(form);
      router.replace("/dashboard");
    } catch (err: unknown) {
      const data = (err as { response?: { data?: { message?: string; fieldErrors?: Record<string,string> } } })
        ?.response?.data;
      if (data?.fieldErrors) setFieldErrors(data.fieldErrors);
      else setError(data?.message ?? "Registration failed. Please try again.");
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-slate-950">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <span className="text-4xl">⚡</span>
          <h1 className="text-2xl font-bold mt-2">Create your account</h1>
          <p className="text-slate-500 text-sm mt-1">Start your wellness journey</p>
        </div>

        <form onSubmit={handleSubmit} className="card space-y-5">
          {error && (
            <div className="bg-red-900/30 border border-red-800 rounded-lg px-4 py-3 text-red-400 text-sm">
              {error}
            </div>
          )}

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="label">First name</label>
              <input className="input" placeholder="Alice"
                     value={form.firstName} onChange={onChange("firstName")} required />
              {fieldErrors.firstName && <p className="text-red-400 text-xs mt-1">{fieldErrors.firstName}</p>}
            </div>
            <div>
              <label className="label">Last name</label>
              <input className="input" placeholder="Smith"
                     value={form.lastName} onChange={onChange("lastName")} required />
            </div>
          </div>

          <div>
            <label className="label">Email address</label>
            <input className="input" type="email" placeholder="you@example.com"
                   value={form.email} onChange={onChange("email")} required />
            {fieldErrors.email && <p className="text-red-400 text-xs mt-1">{fieldErrors.email}</p>}
          </div>

          <div>
            <label className="label">Password</label>
            <input className="input" type="password"
                   placeholder="Min 8 chars, uppercase, number, special"
                   value={form.password} onChange={onChange("password")} required />
            {fieldErrors.password && <p className="text-red-400 text-xs mt-1">{fieldErrors.password}</p>}
          </div>

          <button type="submit" disabled={isLoading} className="btn-primary w-full py-3">
            {isLoading ? "Creating account…" : "Create account"}
          </button>

          <p className="text-center text-sm text-slate-500">
            Already have an account?{" "}
            <Link href="/auth/login" className="text-indigo-400 hover:text-indigo-300 font-medium">
              Sign in
            </Link>
          </p>
        </form>
      </div>
    </div>
  );
}
