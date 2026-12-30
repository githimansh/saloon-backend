-- Installed only for the split-role deployment. Also runs on a no-op migrate.
-- The runtime role never needs access to Flyway history.
REVOKE ALL ON TABLE public.flyway_schema_history FROM salon_app;
GRANT SELECT, INSERT, UPDATE ON TABLE
    public.salons, public.accounts, public.staff, public.customers,
    public.services, public.products, public.appointments, public.expenses,
    public.invoices TO salon_app;
GRANT SELECT, INSERT ON TABLE
    public.invoice_items, public.inventory, public.payments, public.service_components TO salon_app;
GRANT DELETE ON TABLE public.service_components TO salon_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO salon_app;
-- In this dedicated schema future migration-owned sequences are for generated IDs.
-- Grant future table DML explicitly here alongside each new migration.
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE ON SEQUENCES TO salon_app;
