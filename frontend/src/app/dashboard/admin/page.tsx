"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export default function AdminPage() {
  const dash = useQuery({
    queryKey: ["admin-dash"],
    queryFn: () => api<Record<string, unknown>>("/api/v1/admin/dashboard"),
    retry: false,
  });
  if (dash.error) {
    return <p className="text-sm text-muted-foreground">Admin access is required.</p>;
  }
  return (
    <div className="space-y-6">
      <h1 className="font-serif text-4xl">Admin</h1>
      <div className="grid gap-4 md:grid-cols-3">
        {Object.entries(dash.data ?? {}).map(([key, value]) => (
          <Card key={key}>
            <CardHeader><CardTitle className="text-sm">{key}</CardTitle></CardHeader>
            <CardContent className="font-serif text-3xl">{String(value)}</CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
