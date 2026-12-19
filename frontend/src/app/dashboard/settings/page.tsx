"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";
import type { User } from "@/lib/types";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export default function SettingsPage() {
  const query = useQuery({ queryKey: ["me"], queryFn: () => api<User>("/api/v1/users/me") });
  const user = query.data;

  return (
    <Card>
      <CardHeader>
        <CardTitle>Account</CardTitle>
      </CardHeader>
      <CardContent className="space-y-2 text-sm">
        <p><span className="text-muted-foreground">Name</span> {user?.fullName ?? "—"}</p>
        <p><span className="text-muted-foreground">Email</span> {user?.email ?? "—"}</p>
        <p><span className="text-muted-foreground">Company</span> {user?.companyName ?? "Not set"}</p>
        <p><span className="text-muted-foreground">Roles</span> {user?.roles.join(", ") ?? "—"}</p>
      </CardContent>
    </Card>
  );
}
