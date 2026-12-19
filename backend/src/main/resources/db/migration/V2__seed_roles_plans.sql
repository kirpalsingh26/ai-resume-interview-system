INSERT INTO roles (code, name, description) VALUES
    ('USER', 'User', 'Standard platform user'),
    ('BUSINESS_USER', 'Business user', 'Team member of a company tenant'),
    ('ADMIN', 'Admin', 'Platform administrator'),
    ('SUPER_ADMIN', 'Super admin', 'Full platform control');

INSERT INTO subscription_plans (
    code, name, description, price_monthly, currency,
    comparisons_per_period, period, max_estimates_per_comparison,
    advanced_analysis, estimate_builder, pdf_export, excel_export,
    team_features, company_branding, advanced_analytics, sort_order
) VALUES
    ('FREE', 'Free', '4 comparisons per week, up to 2 estimates, basic analysis', 0, 'INR',
     4, 'WEEK', 2, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, 10),
    ('STARTER', 'Starter', '30 comparisons per month, up to 4 estimates, advanced analysis', 1499.0000, 'INR',
     30, 'MONTH', 4, TRUE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, 20),
    ('PROFESSIONAL', 'Professional', '100 comparisons per month, up to 6 estimates, builder and exports', 4999.0000, 'INR',
     100, 'MONTH', 6, TRUE, TRUE, TRUE, TRUE, FALSE, FALSE, FALSE, 30),
    ('BUSINESS', 'Business', 'High usage, team features, branding, and advanced analytics', 14999.0000, 'INR',
     500, 'MONTH', 6, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, 40);

INSERT INTO scoring_weight_versions (
    version_code, price_weight, specifications_weight, quantity_weight,
    warranty_weight, support_weight, payment_terms_weight, delivery_weight, active
) VALUES (
    'v1', 0.30, 0.20, 0.15, 0.15, 0.10, 0.05, 0.05, TRUE
);
