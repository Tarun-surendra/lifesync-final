"use client";
// src/components/layout/Sidebar.tsx
import Link from "next/link";
import { usePathname } from "next/navigation";
import clsx from "clsx";
import { useAuthStore } from "@/store/authStore";

const NAV = [
  { href: "/dashboard",    icon: "⚡", label: "Dashboard"    },
  { href: "/health",       icon: "❤️", label: "Health"       },
  { href: "/productivity", icon: "🎯", label: "Productivity" },
  { href: "/mood",         icon: "😊", label: "Mood"         },
  { href: "/tasks",        icon: "✅", label: "Tasks"        },
  { href: "/analytics",   icon: "📊", label: "Analytics"    },
  { href: "/settings",    icon: "⚙️", label: "Settings"     },
];

export function Sidebar() {
  const pathname = usePathname();
  const { user, logout } = useAuthStore();

  return (
    <aside className="fixed left-0 top-0 h-screen w-60 bg-slate-900 border-r
                      border-slate-800 flex flex-col z-40">
      {/* Logo */}
      <div className="px-6 py-5 border-b border-slate-800">
        <span className="text-xl font-bold text-indigo-400">⚡ LifeSync</span>
        <p className="text-xs text-slate-500 mt-0.5">AI Wellness Platform</p>
      </div>

      {/* Nav */}
      <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto">
        {NAV.map(({ href, icon, label }) => {
          const active = pathname === href || pathname.startsWith(href + "/");
          return (
            <Link key={href} href={href}
                  className={clsx(
                    "flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors",
                    active
                      ? "bg-indigo-600/20 text-indigo-300 border border-indigo-700/30"
                      : "text-slate-400 hover:text-slate-200 hover:bg-slate-800"
                  )}>
              <span>{icon}</span>
              {label}
            </Link>
          );
        })}
      </nav>

      {/* User + Logout */}
      <div className="px-4 py-4 border-t border-slate-800">
        {user && (
          <p className="text-xs text-slate-500 mb-2 truncate">
            {user.firstName} {user.lastName}
          </p>
        )}
        <button onClick={logout}
                className="w-full text-left text-sm text-slate-500 hover:text-red-400
                           transition-colors px-1 py-1">
          ← Logout
        </button>
      </div>
    </aside>
  );
}
