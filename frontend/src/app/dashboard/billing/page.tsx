"use client";

import { useQuery } from "@tanstack/react-query";
import { api, ApiRequestError } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

type Plan = { code: string; name: string; description: string; priceMonthly: number; comparisonsPerPeriod: number; period: string; maxEstimatesPerComparison: number };

export default function BillingPage() {
  const credits = useQuery({ queryKey: ["credits"], queryFn: () => api<{ balance: number }>("/api/v1/credits") });
  const plans = useQuery({ queryKey: ["plans"], queryFn: () => api<Plan[]>("/api/v1/subscriptions/plans") });
  const tx = useQuery({ queryKey: ["credit-tx"], queryFn: () => api<{ content: Array<{ type: string; amount: number; balanceAfter: number }> }>("/api/v1/credits/transactions") });

  async function buy(creditsCount: number) {
    try {
      await api("/api/v1/credits/purchase", { method: "POST", body: JSON.stringify({ credits: creditsCount }) });
    } catch (error) {
      alert(error instanceof ApiRequestError ? error.message : "Payment is not configured.");
    }
  }

  return (
    <div className="space-y-6">
      <h1 className="font-serif text-4xl">Billing</h1>
      <Card>
        <CardHeader><CardTitle>Credits</CardTitle></CardHeader>
        <CardContent className="flex items-center justify-between">
          <p className="font-serif text-4xl">{credits.data?.balance ?? 0}</p>
          <Button onClick={() => buy(20)}>Buy 20 credits</Button>
        </CardContent>
      </Card>
      <div className="grid gap-4 md:grid-cols-2">
        {(plans.data ?? []).map((plan) => (
          <Card key={plan.code}>
            <CardHeader><CardTitle>{plan.name}</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              <p>{plan.description}</p>
              <p>₹{plan.priceMonthly} / {plan.period.toLowerCase()}</p>
              <p>{plan.comparisonsPerPeriod} comparisons · max {plan.maxEstimatesPerComparison} files</p>
              {plan.code !== "FREE" && (
                <Button variant="outline" onClick={async () => {
                  try {
                    await api("/api/v1/subscriptions/subscribe", { method: "POST", body: JSON.stringify({ planCode: plan.code }) });
                  } catch (error) {
                    alert(error instanceof ApiRequestError ? error.message : "Payment is not configured.");
                  }
                }}>Upgrade</Button>
              )}
            </CardContent>
          </Card>
        ))}
      </div>
      <Card>
        <CardHeader><CardTitle>Ledger</CardTitle></CardHeader>
        <CardContent className="text-sm space-y-1">
          {(tx.data?.content ?? []).map((row, i) => (
            <p key={i}>{row.type} {row.amount} → {row.balanceAfter}</p>
          ))}
          {!tx.data?.content?.length && <p className="text-muted-foreground">No credit movements yet.</p>}
        </CardContent>
      </Card>
    </div>
  );
}
