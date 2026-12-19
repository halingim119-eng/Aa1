-- 기존 schema.sql 실행 이후 한 번 실행
alter table public.messenger_messages add column if not exists read_at timestamptz;
revoke update on public.messenger_messages from authenticated;
grant update (read_at) on public.messenger_messages to authenticated;
drop policy if exists message_recipient_read_update on public.messenger_messages;
create policy message_recipient_read_update on public.messenger_messages for update to authenticated using (recipient=(select auth.uid())) with check (recipient=(select auth.uid()));
create or replace function public.messenger_mark_read(p_id bigint) returns void language sql security invoker set search_path='' as $$
 update public.messenger_messages set read_at=now() where id=p_id and recipient=auth.uid() and read_at is null;
$$;
revoke all on function public.messenger_mark_read(bigint) from public,anon;
grant execute on function public.messenger_mark_read(bigint) to authenticated;
create table if not exists public.messenger_typing (user_id uuid primary key references public.messenger_profiles(id) on delete cascade, recipient uuid not null references public.messenger_profiles(id), expires_at timestamptz not null);
alter table public.messenger_typing enable row level security;
drop policy if exists typing_view on public.messenger_typing;
create policy typing_view on public.messenger_typing for select to authenticated using (user_id=(select auth.uid()) or recipient=(select auth.uid()));
drop policy if exists typing_insert on public.messenger_typing;
create policy typing_insert on public.messenger_typing for insert to authenticated with check (user_id=(select auth.uid()) and public.messenger_same_room(recipient));
drop policy if exists typing_update on public.messenger_typing;
create policy typing_update on public.messenger_typing for update to authenticated using (user_id=(select auth.uid())) with check (user_id=(select auth.uid()) and public.messenger_same_room(recipient));
grant select,insert,update on public.messenger_typing to authenticated;
create or replace function public.messenger_set_typing(p_peer uuid,p_typing boolean) returns void language sql security invoker set search_path='' as $$
 insert into public.messenger_typing(user_id,recipient,expires_at) values(auth.uid(),p_peer,case when p_typing then now()+interval '7 seconds' else now() end)
 on conflict (user_id) do update set recipient=excluded.recipient,expires_at=excluded.expires_at;
$$;
create or replace function public.messenger_is_typing(p_peer uuid) returns boolean language sql stable security invoker set search_path='' as $$
 select exists(select 1 from public.messenger_typing where user_id=p_peer and recipient=auth.uid() and expires_at>now());
$$;
revoke all on function public.messenger_set_typing(uuid,boolean),public.messenger_is_typing(uuid) from public,anon;
grant execute on function public.messenger_set_typing(uuid,boolean),public.messenger_is_typing(uuid) to authenticated;
