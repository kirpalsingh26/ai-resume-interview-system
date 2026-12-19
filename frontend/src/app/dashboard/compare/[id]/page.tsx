"use client";

import { useMutation, useQuery } from "@tanstack/react-query";
import { useParams } from "next/navigation";
import { useState } from "react";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";

type Session = {
  id: string;
  status: string;
  progressStep?: string;
  scoringVersion?: string;
  estimateCount: number;
  analysisPayload: {
    estimates?: Array<Record<string, unknown>>;
    scores?: Array<Record<string, unknown>>;
    recommendations?: Record<string, { vendorName?: string; score?: number; reason?: string; realCost?: number }>;
    risks?: Array<{ vendorName?: string; summary?: string }>;
    missingItems?: string[];
    disclaimer?: string;
  };
};

export default function AnalysisPage() {
  const { id } = useParams<{ id: string }>();
  const [question, setQuestion] = useState("Is the cheapest estimate actually the best value?");
  const query = useQuery({
    queryKey: ["comparison", id],
    queryFn: () => api<Session>(`/api/v1/comparisons/${id}`),
    refetchInterval: (q) => (q.state.data?.status === "READY" || q.state.data?.status === "FAILED" ? false : 1500),
  });
  const assistant = useMutation({
    mutationFn: () => api<{ answer: string }>(`/api/v1/comparisons/${id}/assistant`, {
      method: "POST",
      body: JSON.stringify({ question }),
    }),
  });
  const session = query.data;
  const rec = session?.analysisPayload?.recommendations?.bestOverallValue;
  const estimates = session?.analysisPayload?.estimates ?? [];

  return (
    <div className="space-y-8">
      <div>
        <p className="text-xs uppercase tracking-[0.22em] text-muted-foreground">AI estimate analysis</p>
        <h1 className="mt-2 font-serif text-4xl">{session?.estimateCount ?? "—"} estimates compared</h1>
        <p className="mt-2 text-sm text-muted-foreground">{session?.progressStep} · {session?.status}</p>
      </div>
      {session?.status === "FAILED" && <p className="text-destructive">{session.progressStep}</p>}
      {rec && (
        <Card>
          <CardHeader>
            <CardTitle>Best overall value</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 md:grid-cols-3">
            <div>
              <p className="text-sm text-muted-foreground">Company</p>
              <p className="font-serif text-3xl">{rec.vendorName}</p>
            </div>
            <div>
              <p className="text-sm text-muted-foreground">Score</p>
              <p className="font-serif text-3xl">{String(rec.score ?? "—")}/100</p>
            </div>
            <div>
              <p className="text-sm text-muted-foreground">Estimated real cost</p>
              <p className="font-serif text-3xl">₹{String(rec.realCost ?? "—")}</p>
            </div>
            <p className="md:col-span-3 text-sm text-muted-foreground">{rec.reason}</p>
          </CardContent>
        </Card>
      )}
      <div className="overflow-x-auto rounded-2xl border border-border">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="sticky top-0 bg-card">
            <tr>
              <th className="p-3">Category</th>
              {estimates.map((estimate) => (
                <th key={String(estimate.vendorName)} className="p-3">{String(estimate.vendorName)}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {["quotedTotal", "realCost", "warranty", "support", "delivery", "overallScore"].map((row) => (
              <tr key={row} className="border-t border-border">
                <td className="p-3 capitalize text-muted-foreground">{row}</td>
                {estimates.map((estimate) => (
                  <td key={`${estimate.vendorName}-${row}`} className="p-3">{format(estimate[row])}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader><CardTitle>Risks & missing items</CardTitle></CardHeader>
          <CardContent className="space-y-2 text-sm">
            {(session?.analysisPayload?.risks ?? []).map((risk, i) => <p key={i}>{risk.vendorName}: {risk.summary}</p>)}
            {(session?.analysisPayload?.missingItems ?? []).map((item) => <p key={item}>{item}</p>)}
            {!session?.analysisPayload?.risks?.length && <p className="text-muted-foreground">No risks recorded yet.</p>}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>Ask the analysis</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            <Input value={question} onChange={(e) => setQuestion(e.target.value)} aria-label="Question" />
            <Button onClick={() => assistant.mutate()} disabled={session?.status !== "READY"}>Ask</Button>
            {assistant.data && <p className="text-sm leading-6">{assistant.data.answer}</p>}
          </CardContent>
        </Card>
      </div>
      {session?.status === "READY" && (
        <div className="flex gap-3">
          <Button variant="outline" asChild>
            <a href={`/api/v1/comparisons/${id}/export.pdf`}>Export PDF</a>
          </Button>
          <Button variant="outline" asChild>
            <a href={`/api/v1/comparisons/${id}/export.xlsx`}>Export Excel</a>
          </Button>
        </div>
      )}
      <p className="text-xs text-muted-foreground">{session?.analysisPayload?.disclaimer} Scoring {session?.scoringVersion}</p>
    </div>
  );
}

function format(value: unknown) {
  if (value == null) return "Not provided in estimate";
  if (typeof value === "object") return JSON.stringify(value);
  return String(value);
}
