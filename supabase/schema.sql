-- Fade Client: pega TODO esto en Supabase > SQL Editor > Run

-- ========== Tablas ==========
create table if not exists public.profiles (
  id         uuid primary key references auth.users(id) on delete cascade,
  username   text not null,
  last_seen  timestamptz not null default now()
);
create unique index if not exists profiles_username_key on public.profiles (lower(username));
alter table public.profiles enable row level security;   -- sin policies: solo se accede por las funciones de abajo

create table if not exists public.friendships (
  user_id    uuid not null references public.profiles(id) on delete cascade,
  friend_id  uuid not null references public.profiles(id) on delete cascade,
  status     text not null check (status in ('pending','accepted')),
  created_at timestamptz not null default now(),
  primary key (user_id, friend_id),
  check (user_id <> friend_id)
);
create index if not exists friendships_friend_idx on public.friendships (friend_id);
alter table public.friendships enable row level security; -- sin policies

-- ========== Crear perfil automáticamente al registrarse ==========
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
declare uname text := new.raw_user_meta_data->>'username';
begin
  if uname is null or uname !~ '^[A-Za-z0-9_]{3,16}$' then
    raise exception 'Nombre de usuario inválido';
  end if;
  insert into public.profiles (id, username) values (new.id, uname);
  return new;
end $$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users
  for each row execute function public.handle_new_user();

-- ========== Usuarios en línea (visto en los últimos 60 s) ==========
create or replace function public.online_count() returns int
language sql stable security definer set search_path = public as $$
  select count(*)::int from public.profiles where last_seen > now() - interval '60 seconds';
$$;

create or replace function public.heartbeat() returns int
language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'Inicia sesión de nuevo'; end if;
  update public.profiles set last_seen = now() where id = auth.uid();
  return public.online_count();
end $$;

-- ========== Amigos ==========
create or replace function public.list_friends() returns jsonb
language sql stable security definer set search_path = public as $$
  select jsonb_build_object(
    'friends', coalesce((
      select jsonb_agg(jsonb_build_object('username', p.username, 'online', p.last_seen > now() - interval '60 seconds') order by p.last_seen desc)
      from public.friendships f
      join public.profiles p on p.id = case when f.user_id = auth.uid() then f.friend_id else f.user_id end
      where (f.user_id = auth.uid() or f.friend_id = auth.uid()) and f.status = 'accepted'), '[]'::jsonb),
    'incoming', coalesce((
      select jsonb_agg(jsonb_build_object('username', p.username))
      from public.friendships f join public.profiles p on p.id = f.user_id
      where f.friend_id = auth.uid() and f.status = 'pending'), '[]'::jsonb),
    'outgoing', coalesce((
      select jsonb_agg(jsonb_build_object('username', p.username))
      from public.friendships f join public.profiles p on p.id = f.friend_id
      where f.user_id = auth.uid() and f.status = 'pending'), '[]'::jsonb)
  );
$$;

create or replace function public.send_friend_request(target text) returns text
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); t uuid; ex record;
begin
  if me is null then raise exception 'Inicia sesión de nuevo'; end if;
  select id into t from public.profiles where lower(username) = lower(target);
  if t is null then raise exception 'No existe ese usuario'; end if;
  if t = me then raise exception 'No puedes agregarte a ti mismo'; end if;
  select user_id, status into ex from public.friendships
    where (user_id = me and friend_id = t) or (user_id = t and friend_id = me);
  if found then
    if ex.status = 'accepted' then raise exception 'Ya son amigos'; end if;
    if ex.user_id = me then raise exception 'Ya enviaste una solicitud a este usuario'; end if;
    update public.friendships set status = 'accepted' where user_id = t and friend_id = me;
    return 'accepted';
  end if;
  insert into public.friendships (user_id, friend_id, status) values (me, t, 'pending');
  return 'pending';
end $$;

create or replace function public.accept_friend(target text) returns text
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); t uuid; n int;
begin
  if me is null then raise exception 'Inicia sesión de nuevo'; end if;
  select id into t from public.profiles where lower(username) = lower(target);
  if t is null then raise exception 'No existe ese usuario'; end if;
  update public.friendships set status = 'accepted' where user_id = t and friend_id = me and status = 'pending';
  get diagnostics n = row_count;
  if n = 0 then raise exception 'No hay solicitud pendiente de ese usuario'; end if;
  return 'accepted';
end $$;

-- Elimina un amigo, rechaza una solicitud o cancela una enviada
create or replace function public.remove_friend(target text) returns text
language plpgsql security definer set search_path = public as $$
declare me uuid := auth.uid(); t uuid;
begin
  if me is null then raise exception 'Inicia sesión de nuevo'; end if;
  select id into t from public.profiles where lower(username) = lower(target);
  if t is null then raise exception 'No existe ese usuario'; end if;
  delete from public.friendships where (user_id = me and friend_id = t) or (user_id = t and friend_id = me);
  return 'ok';
end $$;

-- ========== Permisos ==========
revoke execute on function public.heartbeat(), public.list_friends(), public.send_friend_request(text),
  public.accept_friend(text), public.remove_friend(text) from public, anon;
grant execute on function public.heartbeat(), public.list_friends(), public.send_friend_request(text),
  public.accept_friend(text), public.remove_friend(text) to authenticated;
grant execute on function public.online_count() to anon, authenticated;
