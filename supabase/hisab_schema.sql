-- Supabase Auth stores the derived account credential using its salted password hash.
-- Never add a plaintext PIN column to this schema.
-- Configure Auth to use token-based email OTP templates,
-- and disable secure email change so only the new recovery address needs verification.
-- Disable email signup confirmation so registration returns a session immediately.
-- Login also asks for the recovery email; do not expose emails through a public phone lookup.

create table if not exists public.app_users (
    id uuid primary key references auth.users(id) on delete cascade,
    phone text not null unique check (phone ~ '^\+8801[0-9]{9}$'),
    full_name text not null check (length(btrim(full_name)) > 0),
    recovery_email text not null check (
        recovery_email ~* '^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'
    ),
    created_at timestamptz not null default now()
);

create table if not exists public.customers (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    phone text not null default '',
    village text not null default '',
    created_at bigint not null,
    updated_at bigint not null,
    primary key (owner_id, id)
);

create table if not exists public.baki_ledger_entries (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    customer_id uuid not null,
    date bigint not null,
    type text not null check (type in ('BAKI', 'JOMA')),
    amount double precision not null check (amount >= 0),
    description text not null default '',
    payment_method text not null default 'CASH',
    updated_at bigint not null,
    primary key (owner_id, id),
    foreign key (owner_id, customer_id) references public.customers(owner_id, id) on delete cascade
);

create table if not exists public.suppliers (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    phone text not null default '',
    village text not null default '',
    created_at bigint not null,
    updated_at bigint not null,
    primary key (owner_id, id)
);

create table if not exists public.dena_entries (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    supplier_id uuid not null,
    date bigint not null,
    type text not null check (type in ('DENA', 'SHODH')),
    amount double precision not null check (amount >= 0),
    description text not null default '',
    payment_method text not null default 'CASH',
    updated_at bigint not null,
    primary key (owner_id, id),
    foreign key (owner_id, supplier_id) references public.suppliers(owner_id, id) on delete cascade
);

create table if not exists public.sales (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    date bigint not null,
    amount double precision not null check (amount >= 0),
    is_baki boolean not null,
    customer_id uuid,
    description text not null default '',
    updated_at bigint not null,
    primary key (owner_id, id),
    foreign key (owner_id, customer_id) references public.customers(owner_id, id)
        on delete set null (customer_id)
);

alter table public.sales add column if not exists product text;
alter table public.baki_ledger_entries add column if not exists product text;

create table if not exists public.expenses (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    date bigint not null,
    amount double precision not null check (amount >= 0),
    description text not null default '',
    category text not null,
    updated_at bigint not null,
    primary key (owner_id, id)
);

create table if not exists public.cash_sessions (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    date bigint not null,
    expected_cash double precision not null,
    actual_cash double precision not null,
    updated_at bigint not null,
    primary key (owner_id, id)
);

create table if not exists public.halkhata_events (
    id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    date bigint not null,
    discount_percent double precision not null,
    carry_forward boolean not null,
    note text not null default '',
    updated_at bigint not null,
    primary key (owner_id, id)
);

create table if not exists public.settings (
    owner_id uuid primary key references auth.users(id) on delete cascade,
    shop_name text not null,
    shop_address text not null,
    shop_phone text not null,
    message_template text not null,
    halkhata_template text not null,
    updated_at bigint not null
);

create table if not exists public.sync_tombstones (
    owner_id uuid not null references auth.users(id) on delete cascade,
    table_name text not null check (table_name in (
        'customers', 'baki_ledger_entries', 'suppliers', 'dena_entries',
        'sales', 'expenses', 'cash_sessions', 'halkhata_events'
    )),
    record_id uuid not null,
    deleted_at bigint not null,
    primary key (owner_id, table_name, record_id)
);

create or replace function public.create_hisab_user_profile()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    insert into public.app_users (id, phone, full_name, recovery_email)
    values (
        new.id,
        coalesce(new.phone, new.raw_user_meta_data ->> 'phone', ''),
        coalesce(new.raw_user_meta_data ->> 'name', 'দোকানদার'),
        coalesce(new.raw_user_meta_data ->> 'recovery_email', new.email, '')
    )
    on conflict (id) do update set
        phone = excluded.phone,
        full_name = excluded.full_name,
        recovery_email = excluded.recovery_email;
    return new;
end;
$$;

drop trigger if exists on_hisab_auth_user_created on auth.users;
create trigger on_hisab_auth_user_created
after insert on auth.users
for each row execute function public.create_hisab_user_profile();

create or replace function public.sync_hisab_user_profile()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    update public.app_users
    set phone = coalesce(new.phone, new.raw_user_meta_data ->> 'phone', phone),
        recovery_email = coalesce(new.email, recovery_email)
    where id = new.id;
    return new;
end;
$$;

drop trigger if exists on_hisab_auth_user_updated on auth.users;
create trigger on_hisab_auth_user_updated
after update of phone, email on auth.users
for each row execute function public.sync_hisab_user_profile();

alter table public.app_users enable row level security;
alter table public.customers enable row level security;
alter table public.baki_ledger_entries enable row level security;
alter table public.suppliers enable row level security;
alter table public.dena_entries enable row level security;
alter table public.sales enable row level security;
alter table public.expenses enable row level security;
alter table public.cash_sessions enable row level security;
alter table public.halkhata_events enable row level security;
alter table public.settings enable row level security;
alter table public.sync_tombstones enable row level security;

drop policy if exists "users read own profile" on public.app_users;
drop policy if exists "customers belong to owner" on public.customers;
drop policy if exists "ledger belongs to owner" on public.baki_ledger_entries;
drop policy if exists "suppliers belong to owner" on public.suppliers;
drop policy if exists "dena belongs to owner" on public.dena_entries;
drop policy if exists "sales belong to owner" on public.sales;
drop policy if exists "expenses belong to owner" on public.expenses;
drop policy if exists "cash sessions belong to owner" on public.cash_sessions;
drop policy if exists "halkhata belongs to owner" on public.halkhata_events;
drop policy if exists "settings belong to owner" on public.settings;
drop policy if exists "tombstones belong to owner" on public.sync_tombstones;

create policy "users read own profile" on public.app_users
for select to authenticated
using (id = auth.uid());
create policy "customers belong to owner" on public.customers
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "ledger belongs to owner" on public.baki_ledger_entries
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "suppliers belong to owner" on public.suppliers
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "dena belongs to owner" on public.dena_entries
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "sales belong to owner" on public.sales
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "expenses belong to owner" on public.expenses
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "cash sessions belong to owner" on public.cash_sessions
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "halkhata belongs to owner" on public.halkhata_events
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "settings belong to owner" on public.settings
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
create policy "tombstones belong to owner" on public.sync_tombstones
for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());

revoke all on public.app_users, public.customers, public.baki_ledger_entries,
    public.suppliers, public.dena_entries, public.sales, public.expenses,
    public.cash_sessions, public.halkhata_events, public.settings,
    public.sync_tombstones from anon;
revoke all on public.app_users from authenticated;
grant select on public.app_users to authenticated;
grant select, insert, update, delete on public.customers,
    public.baki_ledger_entries, public.suppliers, public.dena_entries,
    public.sales, public.expenses, public.cash_sessions, public.halkhata_events,
    public.settings, public.sync_tombstones to authenticated;
