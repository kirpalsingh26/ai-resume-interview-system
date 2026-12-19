"use client";

import { useQuery } from "@tanstack/react-query";
import { motion } from "framer-motion";
import { ArrowUpRight, Coins, FileText, Gauge, Sparkles } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { api, ApiRequestError } from "@/lib/api";
import type { Dashboard } from "@/lib/types";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

export default function DashboardPage() {
  const router = useRouter();
  const query = useQuery({
    queryKey: ["dashboard"],
    queryFn: () => api<Dashboard>("/api/v1/dashboard"),
    retry: false,
  });

  useEffect(() => {
    if (query.error instanceof ApiRequestError && query.error.status === 401) {
      router.replace("/login");
    }
  }, [query.error, router]);

  if (query.isLoading) {
    return (
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <Skeleton key={i} className="h-32" />
        ))}
      </div>
    );
  }

  if (!query.data) {
    return <p className="text-sm text-muted-foreground">Unable to load dashboard.</p>;
  }

  const data = query.data;
  const metrics = [
    { label: "Comparisons this week", value: data.comparisonsThisWeek, icon: Gauge },
    { label: "Remaining comparisons", value: data.remainingComparisons, icon: Sparkles },
    { label: "Available credits", value: data.availableCredits, icon: Coins },
    { label: "Total estimates", value: data.totalEstimates, icon: FileText },
  ];

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs uppercase tracking-[0.22em] text-muted-foreground">Workspace</p>
          <h1 className="mt-2 font-serif text-4xl tracking-tight">Good to see you, {data.fullName.split(" ")[0]}</h1>
          <p className="mt-2 max-w-xl text-sm text-muted-foreground">
            Compare vendor estimates with explainable scoring, or generate a new estimate from your own data.
          </p>
        </div>
        <div className="rounded-full border border-border px-4 py-2 text-sm">
          Current plan <span className="font-medium">{data.plan.name}</span>
        </div>
      </div>

      {!data.emailVerified && (
        <div className="rounded-xl border border-border bg-muted/50 px-4 py-3 text-sm" role="status">
          Please verify your email to keep this workspace fully active. Check your inbox for the confirmation link.
        </div>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        {metrics.map((metric, index) => (
          <motion.div key={metric.label} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * 0.05 }}>
            <Card>
              <CardHeader className="flex flex-row items-center justify-between">
                <p className="text-sm text-muted-foreground">{metric.label}</p>
                <metric.icon className="h-4 w-4 text-accent" aria-hidden />
              </CardHeader>
              <CardContent>
                <p className="font-serif text-4xl">{metric.value}</p>
              </CardContent>
            </Card>
          </motion.div>
        ))}
      </div>

      <div className="grid gap-4 lg:grid-cols-[1.4fr_1fr]">
        <Card>
          <CardHeader>
            <CardTitle>Quick actions</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-3 sm:grid-cols-2">
            {[
              ["Compare estimates", "/dashboard/compare"],
              ["Create estimate", "/dashboard/estimates"],
              ["Upload dataset", "/dashboard/datasets"],
              ["Buy credits", "/dashboard/billing"],
              ["Upgrade plan", "/dashboard/billing"],
            ].map(([label, href]) => (
              <Button key={label} variant="outline" asChild>
                <Link href={href}>
                  {label}
                  <ArrowUpRight className="h-4 w-4" />
                </Link>
              </Button>
            ))}
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>AI usage</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="font-serif text-4xl">{data.aiRequestsThisMonth}</p>
            <p className="mt-2 text-sm text-muted-foreground">Requests this month. Usage metering is recorded by the backend as comparisons go live.</p>
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <EmptyList title="Recent comparisons" message="No comparisons yet. Upload two estimates to run your first analysis." />
        <EmptyList title="Recent estimates" message="No estimates yet. Create one manually or generate it with AI." />
      </div>
    </div>
  );
}

function EmptyList({ title, message }: { title: string; message: string }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
      </CardHeader>
      <CardContent>
        <p className="text-sm text-muted-foreground">{message}</p>
      </CardContent>
    </Card>
  );
}
