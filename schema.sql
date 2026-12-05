-- Run once in Supabase > SQL Editor
create table profiles(
  id uuid primary key references auth.users on delete cascade,
  name text, code text unique default upper(substr(md5(random()::text),1,6)),
  partner_id uuid, anniv date, mood text, battery int, updated timestamptz default now());
create table messages(
  id bigserial primary key, sender uuid default auth.uid(), receiver uuid,
  kind text default 'text', body text, seen boolean default false, created timestamptz default now());
create table items(
  id bigserial primary key, owner uuid default auth.uid(), kind text, body text,
  meta jsonb default '{}', shared boolean default true, created timestamptz default now());

create function handle_new_user() returns trigger language plpgsql security definer as $$
begin insert into profiles(id,name) values(new.id, coalesce(new.raw_user_meta_data->>'name','Love')); return new; end $$;
create trigger on_signup after insert on auth.users for each row execute function handle_new_user();

create function pair(c text) returns void language plpgsql security definer as $$
declare p uuid;
begin
  select id into p from profiles where code=upper(c) and partner_id is null and id<>auth.uid();
  if p is null then raise exception 'Invalid or already used code'; end if;
  update profiles set partner_id=p where id=auth.uid();
  update profiles set partner_id=auth.uid() where id=p;
end $$;

alter table profiles enable row level security;
alter table messages enable row level security;
alter table items enable row level security;

create policy p_sel on profiles for select using (id=auth.uid() or partner_id=auth.uid());
create policy p_upd on profiles for update using (id=auth.uid());

create policy m_sel on messages for select using (sender=auth.uid() or receiver=auth.uid());
create policy m_ins on messages for insert with check (sender=auth.uid());
create policy m_upd on messages for update using (receiver=auth.uid());
create policy m_del on messages for delete using (sender=auth.uid());

create policy i_sel on items for select using (owner=auth.uid() or (shared and owner=(select partner_id from profiles where id=auth.uid())));
create policy i_ins on items for insert with check (owner=auth.uid());
create policy i_upd on items for update using (owner=auth.uid() or (shared and owner=(select partner_id from profiles where id=auth.uid())));
create policy i_del on items for delete using (owner=auth.uid());

alter publication supabase_realtime add table messages, items, profiles;

-- v2 update (run this if you already ran the first version)
alter table profiles add column if not exists lat double precision, add column if not exists lng double precision;
alter table messages add column if not exists react text;
drop policy if exists m_upd on messages;
create policy m_upd on messages for update using (receiver=auth.uid() or sender=auth.uid());

-- v3 (wellbeing)
alter table profiles add column if not exists wb boolean default false;
