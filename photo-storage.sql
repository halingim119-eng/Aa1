-- 기존 schema.sql 실행 후 한 번 실행하세요.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('messenger-photos', 'messenger-photos', false, 5242880, array['image/jpeg'])
on conflict (id) do nothing;
create policy "messenger photo uploads" on storage.objects for insert to authenticated
with check (bucket_id = 'messenger-photos' and (storage.foldername(name))[1] = (select auth.uid())::text
 and public.messenger_same_room(((storage.foldername(name))[2])::uuid));
create policy "messenger photo participants" on storage.objects for select to authenticated
using (bucket_id = 'messenger-photos' and ((storage.foldername(name))[1] = (select auth.uid())::text or (storage.foldername(name))[2] = (select auth.uid())::text));
