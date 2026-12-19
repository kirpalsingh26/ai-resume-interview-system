"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";

type Estimate = {
  id: string;
  title: string;
  status: string;
  quotedTotal?: number;
  payload: { items?: Array<{ name?: string; quantity?: number; unit_price?: number }> };
};

export default function EstimatesPage() {
  const client = useQueryClient();
  const [prompt, setPrompt] = useState("Create an estimate for 10 AC installations including copper piping, transportation and one-year service.");
  const list = useQuery({ queryKey: ["estimates"], queryFn: () => api<{ content: Estimate[] }>("/api/v1/estimates") });
  const generate = useMutation({
    mutationFn: () => api<Estimate>("/api/v1/estimates/generate", { method: "POST", body: JSON.stringify({ prompt }) }),
    onSuccess: () => client.invalidateQueries({ queryKey: ["estimates"] }),
  });
  const items = list.data?.content ?? [];

  return (
    <div className="space-y-6">
      <h1 className="font-serif text-4xl">Estimate builder</h1>
      <Card>
        <CardHeader><CardTitle>AI draft</CardTitle></CardHeader>
        <CardContent className="space-y-3">
          <Input value={prompt} onChange={(e) => setPrompt(e.target.value)} aria-label="Generation prompt" />
          <Button onClick={() => generate.mutate()} disabled={generate.isPending}>Generate structure</Button>
          <p className="text-xs text-muted-foreground">Prices are not invented. Edit unit prices; the backend recalculates GST and totals.</p>
        </CardContent>
      </Card>
      <div className="grid gap-3">
        {items.map((estimate) => (
          <Card key={estimate.id}>
            <CardHeader><CardTitle>{estimate.title}</CardTitle></CardHeader>
            <CardContent className="text-sm text-muted-foreground">
              {estimate.status} · quoted {estimate.quotedTotal ?? "—"} · {(estimate.payload?.items ?? []).length} lines
            </CardContent>
          </Card>
        ))}
        {!items.length && <p className="text-sm text-muted-foreground">No estimates yet.</p>}
      </div>
    </div>
  );
}
