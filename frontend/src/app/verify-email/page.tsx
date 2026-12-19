"use client";

import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api } from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

function Verify() {
  const token = useSearchParams().get("token") ?? "";
  const [status, setStatus] = useState("Verifying your email...");

  useEffect(() => {
    if (!token) {
      setStatus("Verification token is missing.");
      return;
    }
    api("/api/v1/auth/verify-email", { method: "POST", body: JSON.stringify({ token }) })
      .then(() => setStatus("Email verified. You can return to the dashboard."))
      .catch(() => setStatus("This verification link is invalid or expired."));
  }, [token]);

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle>Email verification</CardTitle>
      </CardHeader>
      <CardContent>
        <p className="text-sm text-muted-foreground">{status}</p>
      </CardContent>
    </Card>
  );
}

export default function VerifyEmailPage() {
  return (
    <main className="mx-auto flex min-h-screen max-w-md items-center px-4">
      <Suspense>
        <Verify />
      </Suspense>
    </main>
  );
}
