create table if not exists salons(
 constraint valid_settings check(counter is not null and counter>=0 and zone is not null and gst is not null and prefix is not null),
 id bigserial primary key, name varchar(100) not null, active boolean not null default true,
 address varchar(300) default '', logo text default '', zone text default 'Asia/Kolkata',
 gst numeric(5,2) default 0 check(gst between 0 and 100), prefix varchar(12) default 'INV', counter bigint default 0);
create table if not exists accounts(
 unique(salon_id,id),
 id bigserial primary key, salon_id bigint unique references salons, mobile varchar(10) unique not null,
 hash text not null, version bigint not null default 0);
create table if not exists staff(
 id bigserial primary key,salon_id bigint not null references salons, full_name varchar(100) not null,
 mobile_number varchar(10) not null,address varchar(300),specialization varchar(100),joining_date date not null,
 status text not null default 'ACTIVE' check(status in ('ACTIVE','INACTIVE')),
 created_at timestamptz default now(),updated_at timestamptz default now(),unique(salon_id,id));
create table if not exists customers(
 id bigserial primary key,salon_id bigint not null references salons,name varchar(100) not null,
 mobile varchar(10) not null,address varchar(300), archived boolean default false,unique(salon_id,id));
create table if not exists services(
 id bigserial primary key,salon_id bigint not null references salons,name varchar(100) not null,
 price numeric(14,2) not null check(price>=0), archived boolean default false,

 unique(salon_id,id));
create table if not exists products(
 constraint valid_stock check(stock is not null and threshold is not null),
 id bigserial primary key,salon_id bigint not null references salons,name varchar(100) not null,
 price numeric(14,2) not null check(price>=0), archived boolean default false,
 stock integer default 0 check(stock>=0),threshold integer default 5 check(threshold>=0),
 unique(salon_id,id));
create table if not exists appointments(
 constraint booking_status check(status is not null),
 id bigserial primary key,salon_id bigint not null references salons, customer_id bigint not null,service_id bigint not null,
 staff_id bigint not null, starts timestamptz not null,status text check(status in ('BOOKED','COMPLETED','CANCELLED')),
 foreign key(salon_id,customer_id) references customers(salon_id,id),
 foreign key(salon_id,staff_id) references staff(salon_id,id),
 foreign key(salon_id,service_id) references services(salon_id,id));
create table if not exists expenses(
 id bigserial primary key,salon_id bigint not null references salons,name varchar(100) not null,
 amount numeric(14,2) not null check(amount>0),created_at timestamptz default now());
create table if not exists invoices(
 constraint invoice_amounts check(discount is not null and discount>=0 and net is not null and net>=0 and gst is not null and gst>=0 and total is not null and total=net+gst and paid is not null and paid between 0 and total),
 cancel_reason varchar(250),cancelled_at timestamptz,
 id bigserial primary key,salon_id bigint not null references salons,number text not null,request_id uuid not null,
 customer_id bigint,customer text not null,status text not null default 'COMPLETED' check(status in ('COMPLETED','CANCELLED')),
 created_at timestamptz default now(),discount numeric(16,2),net numeric(16,2),gst numeric(16,2),total numeric(16,2),
 paid numeric(16,2) default 0 check(paid between 0 and total),
 unique(salon_id,id),unique(salon_id,number),unique(salon_id,request_id),
 foreign key(salon_id,customer_id) references customers(salon_id,id));
create table if not exists invoice_items(
 constraint line_amounts check(price is not null and discount is not null and share is not null and net is not null and price>=0 and discount>=0 and share>=0 and net>=0 and net=price*quantity-discount-share),
 id bigserial primary key,salon_id bigint not null,invoice_id bigint not null,kind text not null,
 item_id bigint not null,name text not null, staff_id bigint,staff_name text,
 quantity integer not null check(quantity>0),price numeric(14,2),discount numeric(16,2),share numeric(16,2),net numeric(16,2),
 foreign key(salon_id,invoice_id) references invoices(salon_id,id) on delete restrict,
 constraint assigned_staff foreign key(salon_id,staff_id) references staff(salon_id,id) on delete restrict,
 constraint valid_assignment check((kind='SERVICE' and staff_id is not null) or (kind='PRODUCT' and staff_id is null)));
create table if not exists inventory(
 constraint movement_actor foreign key(salon_id,created_by) references accounts(salon_id,id),
 constraint movement_audit check(movement_type is not null and reference_type is not null and reference_id is not null and created_by is not null and
 ((movement_type='ADJUSTMENT' and reference_type='PRODUCT' and reference_id=product_id) or
 (movement_type='SALE' and quantity<0 and reference_type='INVOICE') or
 (movement_type='CANCELLATION' and quantity>0 and reference_type='INVOICE'))),
 movement_type text,reference_type text,reference_id bigint,created_by bigint,
 id bigserial primary key,salon_id bigint not null,product_id bigint not null,quantity int not null check(quantity<>0),
 reason varchar(100) not null,created_at timestamptz default now(),foreign key(salon_id,product_id) references products(salon_id,id));
create table if not exists payments(
 constraint payment_direction check(method is not null and transaction_type is not null and
 ((transaction_type='PAYMENT' and amount>0) or (transaction_type='REFUND' and amount<0))),
 transaction_type text,
 id bigserial primary key,salon_id bigint not null,invoice_id bigint not null,method text check(method in ('CASH','UPI','CARD')),
 amount numeric(16,2) not null,created_at timestamptz default now(),foreign key(salon_id,invoice_id) references invoices(salon_id,id));

create table if not exists service_components(
 salon_id bigint not null, combo_id bigint not null, service_id bigint not null,
 primary key(salon_id,combo_id,service_id), check(combo_id<>service_id),
 foreign key(salon_id,combo_id) references services(salon_id,id),
 foreign key(salon_id,service_id) references services(salon_id,id));


alter table salons
 add column if not exists mobile text default '',
 add column if not exists gstin text default '',
 add column if not exists website text default '',
 add column if not exists instagram text default '',
 add column if not exists facebook text default '',
 add column if not exists social text default '',
 add column if not exists signature text default '',
 add column if not exists terms text default '';
