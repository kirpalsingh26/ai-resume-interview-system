# Frontend

Next.js App Router application with TypeScript, Tailwind CSS, shadcn-style primitives, TanStack Query, React Hook Form, Zod, Framer Motion, and a command palette (`⌘K` / `Ctrl+K`).

## Setup

```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```

`BACKEND_URL` is used by Next.js rewrites so the browser calls same-origin `/api/*` and receives httpOnly cookies.

## Phase 1 screens

- Register, login, forgot/reset password, email verification
- Dashboard with plan, credits, remaining comparisons, empty states
- Settings account summary
- Dark/light theme

## Tests

```bash
npm test
```
