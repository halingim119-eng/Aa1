-- Supabase SQL Editor: run once after enabling anonymous sign-ins.
create schema if not exists messenger_private;
create table if not exists messenger_private.rooms (id uuid primary key default gen_random_uuid(), code text unique not null);
create table if not exists public.messenger_profiles (id uuid primary key references auth.users(id) on delete cascade, name text not null check (char_length(name) between 1 and 30), room_id uuid not null references messenger_private.rooms(id));
create table if not exists public.messenger_messages (id bigint generated always as identity primary key, sender uuid not null references public.messenger_profiles(id), recipient uuid not null references public.messenger_profiles(id), body text not null check (char_length(body) between 1 and 2000), delayed boolean not null default false, created_at timestamptz not null default now());
alter table public.messenger_profiles enable row level security;
alter table public.messenger_messages enable row level security;
create or replace function public.messenger_join(p_name text, p_code text) returns void language plpgsql security definer set search_path = '' as $$
declare rid uuid;
begin
 if auth.uid() is null then raise exception 'Sign in required'; end if;
 if length(trim(p_name)) not between 1 and 30 or length(trim(p_code)) not between 8 and 100 then raise exception 'Name or code invalid'; end if;
 insert into messenger_private.rooms(code) values (trim(p_code)) on conflict (code) do nothing;
 select id into rid from messenger_private.rooms where code=trim(p_code);
 insert into public.messenger_profiles(id,name,room_id) values(auth.uid(),trim(p_name),rid) on conflict(id) do update set name=excluded.name,room_id=excluded.room_id;
end $$;
revoke all on function public.messenger_join(text,text) from public,anon;
grant execute on function public.messenger_join(text,text) to authenticated;
create or replace function public.messenger_same_room(other_id uuid) returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from public.messenger_profiles a join public.messenger_profiles b on a.room_id=b.room_id where a.id=auth.uid() and b.id=other_id)
$$;
revoke all on function public.messenger_same_room(uuid) from public,anon;
grant execute on function public.messenger_same_room(uuid) to authenticated;
create policy profiles_room on public.messenger_profiles for select to authenticated using (public.messenger_same_room(id));
create policy messages_read on public.messenger_messages for select to authenticated using ((select auth.uid()) in (sender,recipient));
create policy messages_write on public.messenger_messages for insert to authenticated with check (sender=(select auth.uid()) and sender<>recipient and public.messenger_same_room(recipient));
grant select on public.messenger_profiles to authenticated;
grant select, insert on public.messenger_messages to authenticated;
grant usage,select on sequence public.messenger_messages_id_seq to authenticated;
