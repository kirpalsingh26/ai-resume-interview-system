"use client";

import { useMutation } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, ApiRequestError } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export default function ComparePage() {
  const router = useRouter();
  const [files, setFiles] = useState<File[]>([]);
  const [error, setError] = useState<string | null>(null);
  const mutation = useMutation({
    mutationFn: async () => {
      const data = new FormData();
      files.forEach((file) => data.append("files", file));
      return api<{ id: string }>("/api/v1/comparisons", { method: "POST", body: data });
    },
    onSuccess: (session) => router.push(`/dashboard/compare/${session.id}`),
    onError: (err) => setError(err instanceof ApiRequestError ? err.message : "Upload failed"),
  });

  return (
    <div className="space-y-6">
      <div>
        <p className="text-xs uppercase tracking-[0.22em] text-muted-foreground">Analyzer</p>
        <h1 className="mt-2 font-serif text-4xl">Compare estimates</h1>
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Upload 2–6 vendor files. The backend enforces plan limits and credits. AI reads documents; scores stay deterministic.
        </p>
      </div>
      <Card>
        <CardHeader>
          <CardTitle>Documents</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <input
            type="file"
            multiple
            accept=".pdf,.xlsx,.xls,.csv,.jpg,.jpeg,.png,.docx"
            aria-label="Estimate files"
            onChange={(event) => setFiles(Array.from(event.target.files ?? []))}
          />
          <ul className="text-sm text-muted-foreground">
            {files.map((file) => (
              <li key={file.name}>{file.name}</li>
            ))}
          </ul>
          {error && <p className="text-sm text-destructive" role="alert">{error}</p>}
          <Button disabled={files.length < 2 || mutation.isPending} onClick={() => mutation.mutate()}>
            {mutation.isPending ? "Uploading…" : "Start analysis"}
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
