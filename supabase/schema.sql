-- GestionBudget: database schema for Supabase (PostgreSQL).
-- Run this once: Supabase dashboard > SQL Editor > New query > paste > Run.

-- ---------- Tables ----------
-- Each row belongs to one user (user_id). Times are milliseconds since 1970 (bigint),
-- the same numbers the app uses, so nothing gets lost converting time zones.

create table if not exists public.transactions (
  id           text primary key,
  user_id      uuid not null references auth.users (id) on delete cascade default auth.uid(),
  amount       double precision not null check (amount >= 0),
  is_income    boolean not null,
  category     text,
  note         text not null default '',
  occurred_at  bigint not null,
  updated_at   bigint not null,
  deleted      boolean not null default false,
  synced_at    bigint
);

create table if not exists public.bills (
  id          text primary key,
  user_id     uuid not null references auth.users (id) on delete cascade default auth.uid(),
  name        text not null,
  amount      double precision not null check (amount >= 0),
  due_day     int not null check (due_day between 1 and 31),
  updated_at  bigint not null,
  deleted     boolean not null default false,
  synced_at   bigint
);

-- Indexes make "give me my rows changed since X" fast even with thousands of rows.
create index if not exists transactions_user_synced on public.transactions (user_id, synced_at);
create index if not exists bills_user_synced on public.bills (user_id, synced_at);

-- ---------- synced_at: stamped by the SERVER on every write ----------
-- The app downloads "rows with synced_at newer than last time". Because the server's clock
-- sets it (not the phone's), a phone with a wrong clock can't make us miss changes.
create or replace function public.stamp_synced_at()
returns trigger language plpgsql as $$
begin
  new.synced_at := (extract(epoch from clock_timestamp()) * 1000)::bigint;
  return new;
end;
$$;

drop trigger if exists transactions_stamp on public.transactions;
create trigger transactions_stamp before insert or update on public.transactions
  for each row execute function public.stamp_synced_at();

drop trigger if exists bills_stamp on public.bills;
create trigger bills_stamp before insert or update on public.bills
  for each row execute function public.stamp_synced_at();

-- ---------- Row Level Security: the most important part ----------
-- The app's key is public (it ships inside the APK), so the DATABASE must decide who sees what.
-- With these policies, a signed-in user can only read and write rows where user_id is their own id.

alter table public.transactions enable row level security;
alter table public.bills enable row level security;

drop policy if exists "own transactions" on public.transactions;
create policy "own transactions" on public.transactions
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

drop policy if exists "own bills" on public.bills;
create policy "own bills" on public.bills
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

-- =============================================================================================
-- Added in step 9: profile + profile photo sync. Safe to run again on an existing project.
-- =============================================================================================

-- ---------- Profile: one row per user ----------
create table if not exists public.profiles (
  user_id        uuid primary key references auth.users (id) on delete cascade default auth.uid(),
  name           text not null default '',
  gender         text,
  age_range      text,
  occupation     text,
  income         text,
  living         text,
  transport      text,
  categories     text[] not null default '{}',
  photo_version  bigint not null default 0,   -- 0 = no photo; changes every time a new photo is uploaded
  updated_at     bigint not null
);

alter table public.profiles enable row level security;

drop policy if exists "own profile" on public.profiles;
create policy "own profile" on public.profiles
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

-- ---------- Profile photos: Supabase Storage ----------
-- A private bucket. Each user gets a folder named after their id: avatars/<user id>/avatar.jpg
insert into storage.buckets (id, name, public)
values ('avatars', 'avatars', false)
on conflict (id) do nothing;

-- storage.foldername(name)[1] = the first folder of the file path = must be YOUR id.
drop policy if exists "own avatar read" on storage.objects;
create policy "own avatar read" on storage.objects
  for select to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists "own avatar write" on storage.objects;
create policy "own avatar write" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists "own avatar update" on storage.objects;
create policy "own avatar update" on storage.objects
  for update to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists "own avatar delete" on storage.objects;
create policy "own avatar delete" on storage.objects
  for delete to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

-- =============================================================================================
-- Table privileges. Newer Supabase projects no longer give the app's roles access to new tables
-- automatically ("permission denied for table ..."). RLS above decides WHICH rows; these GRANTs
-- decide whether the signed-in role may touch the table at all. Both are needed.
-- =============================================================================================
grant usage on schema public to authenticated;
grant select, insert, update, delete on table public.transactions, public.bills, public.profiles to authenticated;

-- =============================================================================================
-- Update 2 (also in update-2-plan.sql): paid bills, savings goals, income sources, money plan.

-- Transactions: which bill it pays, which goal it moves money to, where income came from.
alter table public.transactions add column if not exists bill_id text;
alter table public.transactions add column if not exists goal_id text;
alter table public.transactions add column if not exists source  text;

-- Bills: what paying them counts as (Housing, Phone & internet...).
alter table public.bills add column if not exists category text;

-- Savings goals.
create table if not exists public.goals (
  id            text primary key,
  user_id       uuid not null references auth.users (id) on delete cascade default auth.uid(),
  name          text not null,
  target        double precision not null check (target >= 0),
  deadline      bigint,
  monthly_auto  double precision not null default 0 check (monthly_auto >= 0),
  created_at    bigint not null,
  updated_at    bigint not null,
  deleted       boolean not null default false,
  synced_at     bigint
);

drop trigger if exists goals_stamp on public.goals;
create trigger goals_stamp before insert or update on public.goals
  for each row execute function public.stamp_synced_at();

alter table public.goals enable row level security;
drop policy if exists "own goals" on public.goals;
create policy "own goals" on public.goals
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

grant select, insert, update, delete on table public.goals to authenticated;

-- The money plan, stored with the profile so it follows you to any phone.
alter table public.profiles add column if not exists currency        text;
alter table public.profiles add column if not exists monthly_budget  double precision;
alter table public.profiles add column if not exists category_limits jsonb not null default '{}'::jsonb;
alter table public.profiles add column if not exists payday          int check (payday between 1 and 31);
alter table public.profiles add column if not exists expected_income double precision;
