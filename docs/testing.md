# Testing

## Backend

`mvn test` runs API tests for register/login/dashboard, JWT/password hashing, token hashing, and health.

## AI model

`pytest` covers health and settings.

## Frontend

`npm test` (Vitest) covers login schema validation.

End-to-end journey tests (upload → compare → Razorpay) are added as those phases land. Do not mark them passing with stubs.
