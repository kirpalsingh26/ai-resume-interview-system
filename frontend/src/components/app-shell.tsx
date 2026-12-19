"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { Command } from "cmdk";
import { Moon, Search, Sun } from "lucide-react";
import { useTheme } from "next-themes";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";

const NAV = [
  { href: "/dashboard", label: "Dashboard" },
  { href: "/dashboard/compare", label: "Compare estimates" },
  { href: "/dashboard/estimates", label: "Estimates" },
  { href: "/dashboard/datasets", label: "Datasets" },
  { href: "/dashboard/billing", label: "Billing" },
  { href: "/dashboard/admin", label: "Admin" },
  { href: "/dashboard/settings", label: "Settings" },
];

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { theme, setTheme } = useTheme();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setOpen((value) => !value);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  async function logout() {
    await api("/api/v1/auth/logout", { method: "POST" });
    router.push("/login");
  }

  return (
    <div className="min-h-screen bg-background">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-4 focus:z-50 bg-card px-3 py-2">
        Skip to content
      </a>
      <div className="grid min-h-screen lg:grid-cols-[260px_1fr]">
        <aside className="hidden border-r border-border lg:flex lg:flex-col">
          <div className="px-6 py-6">
            <p className="font-serif text-2xl tracking-tight">EstimateAI</p>
            <p className="mt-1 text-xs text-muted-foreground">Estimate intelligence</p>
          </div>
          <nav className="flex flex-1 flex-col gap-1 px-3" aria-label="Primary">
            {NAV.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                className={`rounded-lg px-3 py-2 text-sm ${
                  pathname === item.href ? "bg-muted text-foreground" : "text-muted-foreground hover:bg-muted/70"
                }`}
              >
                {item.label}
              </Link>
            ))}
          </nav>
          <div className="p-4">
            <Button variant="outline" className="w-full" onClick={logout}>
              Sign out
            </Button>
          </div>
        </aside>
        <div>
          <header className="sticky top-0 z-20 flex items-center justify-between border-b border-border bg-background/80 px-4 py-3 backdrop-blur">
            <Button variant="outline" size="sm" onClick={() => setOpen(true)} aria-label="Open command palette">
              <Search className="h-4 w-4" />
              Search
              <kbd className="hidden rounded border border-border px-1.5 text-[10px] sm:inline">⌘K</kbd>
            </Button>
            <Button
              variant="ghost"
              size="icon"
              aria-label="Toggle theme"
              onClick={() => setTheme(theme === "dark" ? "light" : "dark")}
            >
              {theme === "dark" ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </header>
          <main id="main" className="px-4 py-8 sm:px-8">
            {children}
          </main>
        </div>
      </div>
      <Command.Dialog open={open} onOpenChange={setOpen} label="Command palette" className="fixed inset-0 z-50">
        <div className="flex min-h-full items-start justify-center bg-black/40 p-4 pt-24">
          <div className="w-full max-w-lg overflow-hidden rounded-xl border border-border bg-card shadow-soft">
            <Command className="bg-transparent">
              <Command.Input placeholder="Search estimates, comparisons, billing..." className="h-12 w-full border-b border-border bg-transparent px-4 text-sm outline-none" />
              <Command.List className="max-h-72 overflow-auto p-2">
                {NAV.map((item) => (
                  <Command.Item
                    key={item.href}
                    onSelect={() => {
                      setOpen(false);
                      router.push(item.href);
                    }}
                    className="cursor-pointer rounded-md px-3 py-2 text-sm aria-selected:bg-muted"
                  >
                    {item.label}
                  </Command.Item>
                ))}
              </Command.List>
            </Command>
          </div>
        </div>
      </Command.Dialog>
    </div>
  );
}
