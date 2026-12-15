-- Wingit schema UPDATE 2: paid bills, savings goals, income sources, the money plan.
-- Run once in Supabase > SQL Editor > New query > paste > Run. Safe to run again.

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
