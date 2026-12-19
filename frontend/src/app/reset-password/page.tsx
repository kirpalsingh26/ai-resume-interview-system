"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { api, ApiRequestError } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

const schema = z.object({ password: z.string().min(10) });

function ResetForm() {
  const token = useSearchParams().get("token") ?? "";
  const form = useForm<z.infer<typeof schema>>({ resolver: zodResolver(schema) });
  const done = form.formState.isSubmitSuccessful;

  async function onSubmit(values: z.infer<typeof schema>) {
    try {
      await api("/api/v1/auth/reset-password", {
        method: "POST",
        body: JSON.stringify({ token, password: values.password }),
      });
    } catch (error) {
      form.setError("root", {
        message: error instanceof ApiRequestError ? error.message : "Unable to reset password.",
      });
    }
  }

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle>Choose a new password</CardTitle>
      </CardHeader>
      <CardContent>
        {done ? (
          <p className="text-sm">Password updated. You can sign in with your new password.</p>
        ) : (
          <form className="space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
            <div className="space-y-2">
              <Label htmlFor="password">New password</Label>
              <Input id="password" type="password" {...form.register("password")} />
            </div>
            {form.formState.errors.root && <p className="text-sm text-destructive">{form.formState.errors.root.message}</p>}
            <Button className="w-full" type="submit" disabled={!token}>
              Update password
            </Button>
          </form>
        )}
      </CardContent>
    </Card>
  );
}

export default function ResetPasswordPage() {
  return (
    <main className="mx-auto flex min-h-screen max-w-md items-center px-4">
      <Suspense>
        <ResetForm />
      </Suspense>
    </main>
  );
}
