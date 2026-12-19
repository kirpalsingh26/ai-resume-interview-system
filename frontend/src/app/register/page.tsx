"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { api, ApiRequestError } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

const schema = z.object({
  fullName: z.string().min(2),
  email: z.string().email(),
  password: z.string().min(10, "Use at least 10 characters with letters and numbers"),
  companyName: z.string().optional(),
});

export default function RegisterPage() {
  const router = useRouter();
  const form = useForm<z.infer<typeof schema>>({ resolver: zodResolver(schema) });

  async function onSubmit(values: z.infer<typeof schema>) {
    try {
      await api("/api/v1/auth/register", { method: "POST", body: JSON.stringify(values) });
      router.push("/dashboard");
    } catch (error) {
      form.setError("root", {
        message: error instanceof ApiRequestError ? error.message : "Unable to create account.",
      });
    }
  }

  return (
    <main className="mx-auto flex min-h-screen max-w-md items-center px-4 py-10">
      <Card className="w-full">
        <CardHeader>
          <p className="text-xs uppercase tracking-[0.2em] text-muted-foreground">EstimateAI</p>
          <CardTitle className="mt-2">Create your workspace</CardTitle>
        </CardHeader>
        <CardContent>
          <form className="space-y-4" onSubmit={form.handleSubmit(onSubmit)} noValidate>
            <div className="space-y-2">
              <Label htmlFor="fullName">Full name</Label>
              <Input id="fullName" {...form.register("fullName")} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="email">Email</Label>
              <Input id="email" type="email" {...form.register("email")} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="password">Password</Label>
              <Input id="password" type="password" {...form.register("password")} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="companyName">Company (optional)</Label>
              <Input id="companyName" {...form.register("companyName")} />
            </div>
            {form.formState.errors.root && (
              <p className="text-sm text-destructive" role="alert">
                {form.formState.errors.root.message}
              </p>
            )}
            <Button className="w-full" type="submit" disabled={form.formState.isSubmitting}>
              Create account
            </Button>
          </form>
          <p className="mt-4 text-sm text-muted-foreground">
            Already registered? <Link href="/login">Sign in</Link>
          </p>
        </CardContent>
      </Card>
    </main>
  );
}
