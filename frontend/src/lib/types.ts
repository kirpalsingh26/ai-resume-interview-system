export type User = {
  id: string;
  email: string;
  fullName: string;
  phone?: string | null;
  emailVerified: boolean;
  status: string;
  companyId?: string | null;
  companyName?: string | null;
  roles: string[];
  createdAt: string;
};

export type Dashboard = {
  fullName: string;
  emailVerified: boolean;
  plan: {
    code: string;
    name: string;
    period: string;
    comparisonsPerPeriod: number;
    maxEstimatesPerComparison: number;
    priceMonthly: number;
    currency: string;
  };
  availableCredits: number;
  comparisonsThisWeek: number;
  remainingComparisons: number;
  totalEstimates: number;
  aiRequestsThisMonth: number;
  recentComparisons: { id: string; title: string; status: string; createdAt: string }[];
  recentEstimates: { id: string; title: string; status: string; createdAt: string }[];
};
