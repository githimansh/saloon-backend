-- Run through psql against a compatible installation. Keep old service rows intact.
\set ON_ERROR_STOP on
begin;
\ir schema.sql
alter table invoice_items add column if not exists staff_id bigint;
alter table invoice_items add column if not exists staff_name text;
alter table invoices add column if not exists cancel_reason varchar(250);
alter table invoices add column if not exists cancelled_at timestamptz;
alter table inventory add column if not exists movement_type text;
alter table inventory add column if not exists reference_type text;
alter table inventory add column if not exists reference_id bigint;
alter table inventory add column if not exists created_by bigint;
alter table payments add column if not exists transaction_type text;
create unique index if not exists accounts_salon_id_id_key on accounts(salon_id,id);
do $$
begin
if not exists(select 1 from pg_constraint where conrelid='invoices'::regclass and conname='invoice_amounts') then
 alter table invoices add constraint invoice_amounts check(discount is not null and discount>=0 and net is not null and net>=0 and gst is not null and gst>=0 and total is not null and total=net+gst and paid is not null and paid between 0 and total) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='invoice_items'::regclass and conname='line_amounts') then
 alter table invoice_items add constraint line_amounts check(price is not null and discount is not null and share is not null and net is not null and price>=0 and discount>=0 and share>=0 and net>=0 and net=price*quantity-discount-share) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='inventory'::regclass and conname='movement_audit') then
 alter table inventory add constraint movement_audit check(movement_type is not null and reference_type is not null and reference_id is not null and created_by is not null and
 ((movement_type='ADJUSTMENT' and reference_type='PRODUCT' and reference_id=product_id) or
 (movement_type='SALE' and quantity<0 and reference_type='INVOICE') or
 (movement_type='CANCELLATION' and quantity>0 and reference_type='INVOICE'))) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='payments'::regclass and conname='payment_direction') then
 alter table payments add constraint payment_direction check(method is not null and transaction_type is not null and
 ((transaction_type='PAYMENT' and amount>0) or (transaction_type='REFUND' and amount<0))) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='products'::regclass and conname='valid_stock') then
 alter table products add constraint valid_stock check(stock is not null and threshold is not null) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='appointments'::regclass and conname='booking_status') then
 alter table appointments add constraint booking_status check(status is not null) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='salons'::regclass and conname='valid_settings') then
 alter table salons add constraint valid_settings check(counter is not null and counter>=0 and zone is not null and gst is not null and prefix is not null) not valid;
end if;
if not exists(select 1 from pg_constraint where conrelid='inventory'::regclass and conname='movement_actor') then
 alter table inventory add constraint movement_actor foreign key(salon_id,created_by) references accounts(salon_id,id) not valid;
end if;
 if not exists(select from pg_constraint where conrelid='invoice_items'::regclass and conname='assigned_staff') then
 alter table invoice_items add constraint assigned_staff foreign key(salon_id,staff_id) references staff(salon_id,id) on delete restrict not valid;
 end if;
 if not exists(select from pg_constraint where conrelid='invoice_items'::regclass and conname='valid_assignment') then
 alter table invoice_items add constraint valid_assignment check((kind='SERVICE' and staff_id is not null) or (kind='PRODUCT' and staff_id is null)) not valid;
 end if;
end $$;
\ir indexes.sql
select l.salon_id,l.invoice_id,l.id,l.staff_id from invoice_items l left join staff s on (s.salon_id,s.id)=(l.salon_id,l.staff_id)
where (l.kind='SERVICE' and s.id is null) or (l.kind='PRODUCT' and l.staff_id is not null);
select conrelid::regclass as table_name,conname as pending_check from pg_constraint
where conrelid in ('invoices'::regclass,'invoice_items'::regclass,'inventory'::regclass,'payments'::regclass,'products'::regclass,'appointments'::regclass,'salons'::regclass) and not convalidated;
commit;
