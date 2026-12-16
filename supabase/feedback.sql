-- Hisab app feedback (মতামত) — run in Supabase SQL Editor (project sjdzbyapwtrwbtwlkgco).
create table if not exists public.app_feedback (
    id uuid primary key default gen_random_uuid(),
    user_id uuid references auth.users(id) on delete set null,
    name text not null default '',
    shop_name text not null default '',
    phone text not null default '',
    rating int check (rating is null or rating between 1 and 5),
    message text not null check (char_length(message) between 1 and 4000),
    app_version text not null default '',
    emailed boolean not null default false,
    created_at timestamptz not null default now()
);
alter table public.app_feedback enable row level security;
-- Insert only from app (anon/authenticated); no select/update/delete for clients.
drop policy if exists "app_feedback_insert" on public.app_feedback;
create policy "app_feedback_insert" on public.app_feedback
  for insert to anon, authenticated with check (true);
grant insert on public.app_feedback to anon, authenticated;
grant select, insert, update, delete on public.app_feedback to service_role;
