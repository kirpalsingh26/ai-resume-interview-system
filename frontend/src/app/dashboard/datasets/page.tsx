"use client";

import { useMutation, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export default function DatasetsPage() {
  const [file, setFile] = useState<File | null>(null);
  const list = useQuery({ queryKey: ["datasets"], queryFn: () => api<Array<{ id: string; name: string; status: string; rowCount: number }>>("/api/v1/datasets") });
  const preview = useMutation({
    mutationFn: async () => {
      const data = new FormData();
      if (file) data.append("file", file);
      return api<{ datasetId: string; headers: string[]; suggestedMap: Record<string, string> }>("/api/v1/datasets", { method: "POST", body: data });
    },
  });

  return (
    <div className="space-y-6">
      <h1 className="font-serif text-4xl">Historical datasets</h1>
      <Card>
        <CardHeader><CardTitle>Import wizard</CardTitle></CardHeader>
        <CardContent className="space-y-3">
          <input type="file" accept=".xlsx,.xls,.csv" onChange={(e) => setFile(e.target.files?.[0] ?? null)} aria-label="Spreadsheet" />
          <Button disabled={!file} onClick={() => preview.mutate()}>Preview columns</Button>
          {preview.data && (
            <div className="text-sm">
              <p>Suggested mapping</p>
              <pre className="mt-2 overflow-auto rounded-lg bg-muted p-3 text-xs">{JSON.stringify(preview.data.suggestedMap, null, 2)}</pre>
            </div>
          )}
        </CardContent>
      </Card>
      {(list.data ?? []).map((dataset) => (
        <p key={dataset.id} className="text-sm">{dataset.name} · {dataset.status} · {dataset.rowCount} rows</p>
      ))}
    </div>
  );
}
