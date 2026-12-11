create table if not exists public.restore_requests (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    shop_name text not null,
    phone text not null,
    whatsapp_number text not null,
    contact_number text not null,
    recovery_email text not null,
    address text not null default '',
    status text not null default 'pending'
        check (status in ('pending', 'approved', 'rejected', 'completed')),
    created_at timestamptz not null default now()
);

alter table public.restore_requests enable row level security;

drop policy if exists "restore_requests_own_insert" on public.restore_requests;
create policy "restore_requests_own_insert"
on public.restore_requests for insert
to authenticated
with check (auth.uid() = user_id);

drop policy if exists "restore_requests_own_select" on public.restore_requests;
create policy "restore_requests_own_select"
on public.restore_requests for select
to authenticated
using (auth.uid() = user_id);
