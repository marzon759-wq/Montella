-- =====================================================================
-- DRAMIX - initial schema
-- Tables, Row Level Security, column-level grants, counters, triggers,
-- notifications, moderation RPCs, discovery RPCs.
-- Run with:  supabase db push   (or paste into the SQL editor)
-- =====================================================================

create extension if not exists pgcrypto;
create extension if not exists pg_trgm;

-- ---------------------------------------------------------------------
-- Enums
-- ---------------------------------------------------------------------
create type public.series_category as enum ('romance', 'drama', 'action', 'fantasy', 'horror', 'thriller');
create type public.review_status   as enum ('draft', 'pending', 'approved', 'rejected', 'removed');
create type public.upload_status   as enum ('waiting', 'uploaded');
create type public.user_role       as enum ('user', 'admin');
create type public.report_target   as enum ('series', 'episode', 'comment', 'user');
create type public.report_reason   as enum ('inappropriate', 'impersonation', 'copyright', 'spam', 'violence', 'minor_safety', 'other');
create type public.report_status   as enum ('open', 'resolved', 'dismissed');
create type public.notification_type as enum (
  'follow', 'comment', 'like', 'new_episode',
  'series_approved', 'series_rejected', 'series_removed',
  'episode_approved', 'episode_rejected', 'account_restricted', 'account_unrestricted'
);

-- ---------------------------------------------------------------------
-- Profiles (1:1 with auth.users)
-- ---------------------------------------------------------------------
create table public.profiles (
  id              uuid primary key references auth.users (id) on delete cascade,
  username        text not null unique
                  check (username ~ '^[a-z0-9_.]{3,24}$'),
  display_name    text not null default '' check (char_length(display_name) <= 50),
  bio             text not null default '' check (char_length(bio) <= 300),
  avatar_url      text,
  role            public.user_role not null default 'user',
  is_restricted   boolean not null default false,
  restricted_reason text,
  followers_count integer not null default 0,
  following_count integer not null default 0,
  created_at      timestamptz not null default now()
);

-- ---------------------------------------------------------------------
-- Series & episodes
-- ---------------------------------------------------------------------
create table public.series (
  id               uuid primary key default gen_random_uuid(),
  creator_id       uuid not null references public.profiles (id) on delete cascade,
  title            text not null check (char_length(title) between 2 and 80),
  description      text not null default '' check (char_length(description) <= 1000),
  cover_url        text,
  category         public.series_category not null,
  language         text not null default 'tr' check (language ~ '^[a-z]{2}$'),
  status           public.review_status not null default 'draft',
  rejection_reason text,
  -- creator declares they own the rights / have consent of any real person shown
  rights_confirmed boolean not null default false,
  ai_generated     boolean not null default true,
  views_count      bigint not null default 0,
  likes_count      bigint not null default 0,
  episodes_count   integer not null default 0,       -- approved episodes
  saves_count      integer not null default 0,
  -- monetization-ready (not used by v1 clients)
  monetization_model text not null default 'free' check (monetization_model in ('free', 'premium', 'paid_episodes', 'creator_subscription')),
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now(),
  submitted_at     timestamptz,
  published_at     timestamptz
);
create index series_public_idx on public.series (status, published_at desc);
create index series_creator_idx on public.series (creator_id);
create index series_title_trgm on public.series using gin (title gin_trgm_ops);

create table public.episodes (
  id               uuid primary key default gen_random_uuid(),
  series_id        uuid not null references public.series (id) on delete cascade,
  number           integer not null check (number between 1 and 999),
  title            text not null check (char_length(title) between 1 and 80),
  status           public.review_status not null default 'draft',
  rejection_reason text,
  upload_status    public.upload_status not null default 'waiting',
  video_key        text,
  video_url        text,
  duration_sec     integer check (duration_sec between 60 and 180),
  width            integer,
  height           integer,
  size_bytes       bigint,
  views_count      bigint not null default 0,
  likes_count      bigint not null default 0,
  comments_count   integer not null default 0,
  -- monetization-ready
  is_paid          boolean not null default false,
  created_at       timestamptz not null default now(),
  published_at     timestamptz,
  unique (series_id, number)
);
create index episodes_series_idx on public.episodes (series_id, number);
create index episodes_status_idx on public.episodes (status);

-- ---------------------------------------------------------------------
-- Social
-- ---------------------------------------------------------------------
create table public.likes (
  user_id    uuid not null references public.profiles (id) on delete cascade,
  episode_id uuid not null references public.episodes (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, episode_id)
);
create index likes_episode_idx on public.likes (episode_id);

create table public.comments (
  id         uuid primary key default gen_random_uuid(),
  episode_id uuid not null references public.episodes (id) on delete cascade,
  user_id    uuid not null references public.profiles (id) on delete cascade,
  body       text not null check (char_length(btrim(body)) between 1 and 500),
  is_hidden  boolean not null default false,
  created_at timestamptz not null default now()
);
create index comments_episode_idx on public.comments (episode_id, created_at desc);

create table public.follows (
  follower_id uuid not null references public.profiles (id) on delete cascade,
  followee_id uuid not null references public.profiles (id) on delete cascade,
  created_at  timestamptz not null default now(),
  primary key (follower_id, followee_id),
  check (follower_id <> followee_id)
);
create index follows_followee_idx on public.follows (followee_id);

create table public.saved_series (
  user_id    uuid not null references public.profiles (id) on delete cascade,
  series_id  uuid not null references public.series (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, series_id)
);

create table public.watch_history (
  user_id     uuid not null references public.profiles (id) on delete cascade,
  episode_id  uuid not null references public.episodes (id) on delete cascade,
  series_id   uuid not null references public.series (id) on delete cascade,
  position_ms bigint not null default 0,
  completed   boolean not null default false,
  updated_at  timestamptz not null default now(),
  primary key (user_id, episode_id)
);
create index watch_history_user_idx on public.watch_history (user_id, updated_at desc);

-- ---------------------------------------------------------------------
-- Moderation
-- ---------------------------------------------------------------------
create table public.reports (
  id              uuid primary key default gen_random_uuid(),
  reporter_id     uuid not null references public.profiles (id) on delete cascade,
  target_type     public.report_target not null,
  target_id       uuid not null,
  reason          public.report_reason not null,
  details         text not null default '' check (char_length(details) <= 2000),
  -- copyright (DMCA-style) notice fields
  claimant_name   text check (char_length(claimant_name) <= 120),
  claimant_email  text check (char_length(claimant_email) <= 200),
  original_work_url text check (char_length(original_work_url) <= 500),
  good_faith_statement boolean not null default false,
  status          public.report_status not null default 'open',
  resolution_note text,
  resolved_by     uuid references public.profiles (id),
  created_at      timestamptz not null default now(),
  resolved_at     timestamptz,
  check (reason <> 'copyright' or (claimant_name is not null and claimant_email is not null and good_faith_statement))
);
create index reports_status_idx on public.reports (status, created_at desc);

create table public.moderation_log (
  id         bigint generated always as identity primary key,
  admin_id   uuid references public.profiles (id) on delete set null,
  action     text not null,
  target_type text not null,
  target_id  uuid not null,
  note       text,
  created_at timestamptz not null default now()
);

create table public.notifications (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles (id) on delete cascade,
  type       public.notification_type not null,
  actor_id   uuid references public.profiles (id) on delete cascade,
  series_id  uuid references public.series (id) on delete cascade,
  episode_id uuid references public.episodes (id) on delete cascade,
  message    text,
  is_read    boolean not null default false,
  created_at timestamptz not null default now()
);
create index notifications_user_idx on public.notifications (user_id, created_at desc);

-- Monetization-ready (unused by v1 clients): server-granted entitlements
create table public.entitlements (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles (id) on delete cascade,
  kind       text not null check (kind in ('premium', 'episode', 'creator_subscription')),
  target_id  uuid,
  source     text not null,            -- e.g. 'google_play'
  purchase_token text,
  expires_at timestamptz,
  created_at timestamptz not null default now()
);

-- ---------------------------------------------------------------------
-- Helper functions
-- ---------------------------------------------------------------------
create or replace function public.is_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.profiles where id = auth.uid() and role = 'admin');
$$;

create or replace function public.is_restricted() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select is_restricted from public.profiles where id = auth.uid()), true);
$$;

create or replace function public.series_is_public(p_series uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.series where id = p_series and status = 'approved');
$$;

create or replace function public.owns_series(p_series uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.series where id = p_series and creator_id = auth.uid());
$$;

create or replace function public.episode_is_public(p_episode uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.episodes e join public.series s on s.id = e.series_id
    where e.id = p_episode and e.status = 'approved' and s.status = 'approved'
  );
$$;

-- New auth user -> profile row (username from sign-up metadata, made unique)
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  base text;
  candidate text;
  n int := 0;
begin
  base := lower(regexp_replace(coalesce(new.raw_user_meta_data ->> 'username', split_part(new.email, '@', 1)), '[^a-zA-Z0-9_.]', '', 'g'));
  if char_length(base) < 3 then base := base || 'user'; end if;
  base := left(base, 20);
  candidate := base;
  while exists (select 1 from public.profiles where username = candidate) loop
    n := n + 1;
    candidate := left(base, 20) || n::text;
  end loop;
  insert into public.profiles (id, username, display_name)
  values (new.id, candidate, left(coalesce(new.raw_user_meta_data ->> 'display_name', candidate), 50));
  return new;
end $$;

create trigger on_auth_user_created after insert on auth.users
  for each row execute function public.handle_new_user();

create or replace function public.touch_updated_at() returns trigger
language plpgsql as $$ begin new.updated_at := now(); return new; end $$;
create trigger series_touch before update on public.series
  for each row execute function public.touch_updated_at();

-- A series that is already public goes back to review when its title/cover/description change
create or replace function public.series_rereview_on_edit() returns trigger
language plpgsql as $$
begin
  if not public.is_admin() and old.status = 'approved'
     and (new.title is distinct from old.title or new.description is distinct from old.description
          or new.cover_url is distinct from old.cover_url) then
    new.status := 'pending';
    new.submitted_at := now();
  end if;
  return new;
end $$;
create trigger series_rereview before update on public.series
  for each row execute function public.series_rereview_on_edit();

-- ---------------------------------------------------------------------
-- Counters
-- ---------------------------------------------------------------------
create or replace function public.on_like_change() returns trigger
language plpgsql security definer set search_path = public as $$
declare d int := case when tg_op = 'INSERT' then 1 else -1 end;
        ep public.episodes;
begin
  select * into ep from public.episodes where id = coalesce(new.episode_id, old.episode_id);
  if ep.id is null then return null; end if;
  update public.episodes set likes_count = greatest(0, likes_count + d) where id = ep.id;
  update public.series   set likes_count = greatest(0, likes_count + d) where id = ep.series_id;
  return null;
end $$;
create trigger likes_count after insert or delete on public.likes
  for each row execute function public.on_like_change();

create or replace function public.on_comment_change() returns trigger
language plpgsql security definer set search_path = public as $$
declare owner uuid; sid uuid;
begin
  if tg_op = 'INSERT' then
    update public.episodes set comments_count = comments_count + 1 where id = new.episode_id
      returning series_id into sid;
    select creator_id into owner from public.series where id = sid;
    if owner is not null and owner <> new.user_id then
      insert into public.notifications (user_id, type, actor_id, series_id, episode_id, message)
      values (owner, 'comment', new.user_id, sid, new.episode_id, left(new.body, 120));
    end if;
  else
    update public.episodes set comments_count = greatest(0, comments_count - 1) where id = old.episode_id;
  end if;
  return null;
end $$;
create trigger comments_count after insert or delete on public.comments
  for each row execute function public.on_comment_change();

create or replace function public.on_follow_change() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    update public.profiles set following_count = following_count + 1 where id = new.follower_id;
    update public.profiles set followers_count = followers_count + 1 where id = new.followee_id;
    insert into public.notifications (user_id, type, actor_id) values (new.followee_id, 'follow', new.follower_id);
  else
    update public.profiles set following_count = greatest(0, following_count - 1) where id = old.follower_id;
    update public.profiles set followers_count = greatest(0, followers_count - 1) where id = old.followee_id;
  end if;
  return null;
end $$;
create trigger follows_count after insert or delete on public.follows
  for each row execute function public.on_follow_change();

create or replace function public.on_save_change() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    update public.series set saves_count = saves_count + 1 where id = new.series_id;
  else
    update public.series set saves_count = greatest(0, saves_count - 1) where id = old.series_id;
  end if;
  return null;
end $$;
create trigger saves_count after insert or delete on public.saved_series
  for each row execute function public.on_save_change();

create or replace function public.refresh_episode_count(p_series uuid) returns void
language sql security definer set search_path = public as $$
  update public.series set episodes_count =
    (select count(*) from public.episodes where series_id = p_series and status = 'approved')
  where id = p_series;
$$;

create or replace function public.on_episode_change() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  perform public.refresh_episode_count(coalesce(new.series_id, old.series_id));
  return null;
end $$;
create trigger episodes_count after insert or update of status or delete on public.episodes
  for each row execute function public.on_episode_change();

-- ---------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------
alter table public.profiles       enable row level security;
alter table public.series         enable row level security;
alter table public.episodes       enable row level security;
alter table public.likes          enable row level security;
alter table public.comments       enable row level security;
alter table public.follows        enable row level security;
alter table public.saved_series   enable row level security;
alter table public.watch_history  enable row level security;
alter table public.reports        enable row level security;
alter table public.moderation_log enable row level security;
alter table public.notifications  enable row level security;
alter table public.entitlements   enable row level security;

-- Start from zero privileges and grant only what the app needs.
revoke all on all tables in schema public from anon, authenticated;

-- profiles
grant select on public.profiles to anon, authenticated;
grant update (username, display_name, bio, avatar_url) on public.profiles to authenticated;
create policy profiles_read on public.profiles for select using (true);
create policy profiles_update_self on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid());

-- series
grant select on public.series to anon, authenticated;
grant insert (id, creator_id, title, description, cover_url, category, language, rights_confirmed, ai_generated)
  on public.series to authenticated;
grant update (title, description, cover_url, category, language, rights_confirmed, ai_generated)
  on public.series to authenticated;
-- deletion goes through the delete-content Edge Function so the videos in R2 are removed too
create policy series_read on public.series for select
  using (status = 'approved' or creator_id = auth.uid() or public.is_admin());
create policy series_insert on public.series for insert to authenticated
  with check (creator_id = auth.uid() and not public.is_restricted());
create policy series_update on public.series for update to authenticated
  using (creator_id = auth.uid() and status <> 'removed' and not public.is_restricted())
  with check (creator_id = auth.uid());

-- episodes (video_key/url/upload_status are written only by the upload Edge Function)
grant select on public.episodes to anon, authenticated;
grant insert (id, series_id, number, title) on public.episodes to authenticated;
grant update (number, title) on public.episodes to authenticated;
create policy episodes_read on public.episodes for select
  using ((status = 'approved' and public.series_is_public(series_id))
         or public.owns_series(series_id) or public.is_admin());
create policy episodes_insert on public.episodes for insert to authenticated
  with check (public.owns_series(series_id) and not public.is_restricted());
create policy episodes_update on public.episodes for update to authenticated
  using (public.owns_series(series_id) and status in ('draft', 'rejected'))
  with check (public.owns_series(series_id));

-- likes
grant select, insert, delete on public.likes to authenticated;
create policy likes_read on public.likes for select to authenticated using (user_id = auth.uid());
create policy likes_insert on public.likes for insert to authenticated
  with check (user_id = auth.uid() and public.episode_is_public(episode_id));
create policy likes_delete on public.likes for delete to authenticated using (user_id = auth.uid());

-- comments
grant select on public.comments to anon, authenticated;
grant insert (episode_id, user_id, body) on public.comments to authenticated;
grant delete on public.comments to authenticated;
create policy comments_read on public.comments for select
  using ((not is_hidden and public.episode_is_public(episode_id)) or user_id = auth.uid() or public.is_admin());
create policy comments_insert on public.comments for insert to authenticated
  with check (user_id = auth.uid() and not public.is_restricted() and public.episode_is_public(episode_id));
create policy comments_delete on public.comments for delete to authenticated
  using (user_id = auth.uid() or public.is_admin()
         or exists (select 1 from public.episodes e where e.id = episode_id and public.owns_series(e.series_id)));

-- follows
grant select on public.follows to anon, authenticated;
grant insert, delete on public.follows to authenticated;
create policy follows_read on public.follows for select using (true);
create policy follows_insert on public.follows for insert to authenticated with check (follower_id = auth.uid());
create policy follows_delete on public.follows for delete to authenticated using (follower_id = auth.uid());

-- saved
grant select, insert, delete on public.saved_series to authenticated;
create policy saved_all on public.saved_series for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- watch history (written through record_progress RPC; user can read/clear their own)
grant select, delete on public.watch_history to authenticated;
create policy history_read on public.watch_history for select to authenticated using (user_id = auth.uid());
create policy history_delete on public.watch_history for delete to authenticated using (user_id = auth.uid());

-- reports
grant insert (reporter_id, target_type, target_id, reason, details, claimant_name, claimant_email, original_work_url, good_faith_statement)
  on public.reports to authenticated;
grant select on public.reports to authenticated;
create policy reports_insert on public.reports for insert to authenticated with check (reporter_id = auth.uid());
create policy reports_read on public.reports for select to authenticated
  using (reporter_id = auth.uid() or public.is_admin());

-- moderation log: admins only
grant select on public.moderation_log to authenticated;
create policy modlog_read on public.moderation_log for select to authenticated using (public.is_admin());

-- notifications
grant select, delete on public.notifications to authenticated;
grant update (is_read) on public.notifications to authenticated;
create policy notif_read on public.notifications for select to authenticated using (user_id = auth.uid());
create policy notif_update on public.notifications for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy notif_delete on public.notifications for delete to authenticated using (user_id = auth.uid());

-- entitlements: read own; written only by a future billing backend (service role)
grant select on public.entitlements to authenticated;
create policy ent_read on public.entitlements for select to authenticated using (user_id = auth.uid());

-- ---------------------------------------------------------------------
-- Creator RPCs
-- ---------------------------------------------------------------------
-- Send a series (and its uploaded draft/rejected episodes) to moderation.
create or replace function public.submit_series_for_review(p_series uuid) returns void
language plpgsql security definer set search_path = public as $$
declare s public.series;
begin
  select * into s from public.series where id = p_series;
  if s.id is null or s.creator_id <> auth.uid() then raise exception 'not_found'; end if;
  if public.is_restricted() then raise exception 'account_restricted'; end if;
  if s.status = 'removed' then raise exception 'series_removed'; end if;
  if not s.rights_confirmed then raise exception 'rights_not_confirmed'; end if;
  if s.cover_url is null then raise exception 'cover_required'; end if;
  if not exists (select 1 from public.episodes where series_id = p_series and upload_status = 'uploaded') then
    raise exception 'no_uploaded_episodes';
  end if;
  update public.episodes set status = 'pending', rejection_reason = null
    where series_id = p_series and upload_status = 'uploaded' and status in ('draft', 'rejected');
  if s.status in ('draft', 'rejected') then
    update public.series set status = 'pending', rejection_reason = null, submitted_at = now() where id = p_series;
  end if;
end $$;

-- ---------------------------------------------------------------------
-- Viewer RPCs
-- ---------------------------------------------------------------------
-- Saves playback position; counts a view the first time (or after 30 minutes).
create or replace function public.record_progress(p_episode uuid, p_position_ms bigint, p_completed boolean)
returns void language plpgsql security definer set search_path = public as $$
declare ep public.episodes; prev timestamptz;
begin
  if auth.uid() is null then return; end if;
  select * into ep from public.episodes where id = p_episode;
  if ep.id is null or not public.episode_is_public(p_episode) then return; end if;
  select updated_at into prev from public.watch_history where user_id = auth.uid() and episode_id = p_episode;
  if prev is null or prev < now() - interval '30 minutes' then
    update public.episodes set views_count = views_count + 1 where id = p_episode;
    update public.series set views_count = views_count + 1 where id = ep.series_id;
  end if;
  insert into public.watch_history (user_id, episode_id, series_id, position_ms, completed, updated_at)
  values (auth.uid(), p_episode, ep.series_id, greatest(0, p_position_ms), p_completed, now())
  on conflict (user_id, episode_id) do update
    set position_ms = excluded.position_ms,
        completed = public.watch_history.completed or excluded.completed,
        updated_at = now();
end $$;

-- Personalised: categories & languages the user watched/liked, excluding finished series.
create or replace function public.recommended_series(p_limit int default 20)
returns setof public.series language sql stable security definer set search_path = public as $$
  with taste as (
    select s.category, count(*) * 2 as w from public.watch_history h join public.series s on s.id = h.series_id
      where h.user_id = auth.uid() group by s.category
    union all
    select s.category, count(*) * 3 from public.likes l join public.episodes e on e.id = l.episode_id
      join public.series s on s.id = e.series_id where l.user_id = auth.uid() group by s.category
  ), cat as (select category, sum(w) as w from taste group by category),
  seen as (select distinct series_id from public.watch_history where user_id = auth.uid())
  select s.* from public.series s
  left join cat on cat.category = s.category
  where s.status = 'approved' and s.episodes_count > 0
    and s.creator_id <> coalesce(auth.uid(), '00000000-0000-0000-0000-000000000000')
    and s.id not in (select series_id from seen)
  order by coalesce(cat.w, 0) desc,
           (s.likes_count * 3 + s.views_count) / power(extract(epoch from now() - coalesce(s.published_at, s.created_at)) / 3600 + 2, 1.2) desc
  limit least(p_limit, 50);
$$;

-- Trending: engagement decayed by age.
create or replace function public.popular_series(p_limit int default 20, p_offset int default 0)
returns setof public.series language sql stable security definer set search_path = public as $$
  select * from public.series where status = 'approved' and episodes_count > 0
  order by (likes_count * 3 + views_count + saves_count * 5)
           / power(extract(epoch from now() - coalesce(published_at, created_at)) / 3600 + 2, 1.2) desc
  limit least(p_limit, 50) offset greatest(p_offset, 0);
$$;

create or replace function public.creator_stats(p_user uuid)
returns table (series_count bigint, total_views bigint, total_likes bigint, total_episodes bigint)
language sql stable security definer set search_path = public as $$
  select count(*), coalesce(sum(views_count), 0)::bigint, coalesce(sum(likes_count), 0)::bigint,
         coalesce(sum(episodes_count), 0)::bigint
  from public.series where creator_id = p_user and status = 'approved';
$$;

-- ---------------------------------------------------------------------
-- New-episode notifications for followers (when an episode is approved)
-- ---------------------------------------------------------------------
create or replace function public.notify_followers_new_episode(p_episode uuid) returns void
language plpgsql security definer set search_path = public as $$
declare ep public.episodes; s public.series;
begin
  select * into ep from public.episodes where id = p_episode;
  select * into s from public.series where id = ep.series_id;
  insert into public.notifications (user_id, type, actor_id, series_id, episode_id, message)
  select f.follower_id, 'new_episode', s.creator_id, s.id, ep.id, s.title
  from public.follows f where f.followee_id = s.creator_id;
end $$;

-- ---------------------------------------------------------------------
-- Admin RPCs (every one checks is_admin and writes the moderation log)
-- ---------------------------------------------------------------------
create or replace function public.admin_review_series(p_series uuid, p_approve boolean, p_reason text default null)
returns void language plpgsql security definer set search_path = public as $$
declare s public.series; ep record;
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  select * into s from public.series where id = p_series;
  if s.id is null then raise exception 'not_found'; end if;
  if p_approve then
    update public.series set status = 'approved', rejection_reason = null,
      published_at = coalesce(published_at, now()) where id = p_series;
    for ep in select id from public.episodes where series_id = p_series and status = 'pending' loop
      update public.episodes set status = 'approved', rejection_reason = null, published_at = now() where id = ep.id;
      -- followers hear about new episodes of a series that was already public
      if s.status = 'approved' then perform public.notify_followers_new_episode(ep.id); end if;
    end loop;
    insert into public.notifications (user_id, type, series_id) values (s.creator_id, 'series_approved', p_series);
  else
    update public.series set status = 'rejected', rejection_reason = p_reason where id = p_series;
    update public.episodes set status = 'rejected', rejection_reason = p_reason
      where series_id = p_series and status = 'pending';
    insert into public.notifications (user_id, type, series_id, message)
      values (s.creator_id, 'series_rejected', p_series, p_reason);
  end if;
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), case when p_approve then 'approve' else 'reject' end, 'series', p_series, p_reason);
end $$;

create or replace function public.admin_review_episode(p_episode uuid, p_approve boolean, p_reason text default null)
returns void language plpgsql security definer set search_path = public as $$
declare ep public.episodes; s public.series;
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  select * into ep from public.episodes where id = p_episode;
  if ep.id is null then raise exception 'not_found'; end if;
  select * into s from public.series where id = ep.series_id;
  if p_approve then
    update public.episodes set status = 'approved', rejection_reason = null, published_at = now() where id = p_episode;
    insert into public.notifications (user_id, type, series_id, episode_id) values (s.creator_id, 'episode_approved', s.id, p_episode);
    if s.status = 'approved' then perform public.notify_followers_new_episode(p_episode); end if;
  else
    update public.episodes set status = 'rejected', rejection_reason = p_reason where id = p_episode;
    insert into public.notifications (user_id, type, series_id, episode_id, message)
      values (s.creator_id, 'episode_rejected', s.id, p_episode, p_reason);
  end if;
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), case when p_approve then 'approve' else 'reject' end, 'episode', p_episode, p_reason);
end $$;

create or replace function public.admin_remove_series(p_series uuid, p_reason text)
returns void language plpgsql security definer set search_path = public as $$
declare owner uuid;
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  update public.series set status = 'removed', rejection_reason = p_reason where id = p_series returning creator_id into owner;
  if owner is null then raise exception 'not_found'; end if;
  update public.episodes set status = 'removed' where series_id = p_series;
  insert into public.notifications (user_id, type, series_id, message) values (owner, 'series_removed', p_series, p_reason);
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), 'remove', 'series', p_series, p_reason);
end $$;

create or replace function public.admin_remove_episode(p_episode uuid, p_reason text)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  update public.episodes set status = 'removed', rejection_reason = p_reason where id = p_episode;
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), 'remove', 'episode', p_episode, p_reason);
end $$;

create or replace function public.admin_hide_comment(p_comment uuid, p_reason text default null)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  update public.comments set is_hidden = true where id = p_comment;
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), 'hide', 'comment', p_comment, p_reason);
end $$;

create or replace function public.admin_set_restricted(p_user uuid, p_restricted boolean, p_reason text default null)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  if p_user = auth.uid() then raise exception 'cannot_restrict_self'; end if;
  update public.profiles set is_restricted = p_restricted,
    restricted_reason = case when p_restricted then p_reason else null end where id = p_user;
  if p_restricted then
    -- hide everything the account has published while restricted
    update public.series set status = 'removed', rejection_reason = coalesce(p_reason, 'account_restricted')
      where creator_id = p_user and status in ('approved', 'pending');
  end if;
  insert into public.notifications (user_id, type, message)
    values (p_user, case when p_restricted then 'account_restricted'::public.notification_type else 'account_unrestricted' end, p_reason);
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), case when p_restricted then 'restrict' else 'unrestrict' end, 'user', p_user, p_reason);
end $$;

create or replace function public.admin_resolve_report(p_report uuid, p_status public.report_status, p_note text default null)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then raise exception 'forbidden'; end if;
  update public.reports set status = p_status, resolution_note = p_note, resolved_by = auth.uid(), resolved_at = now()
    where id = p_report;
  insert into public.moderation_log (admin_id, action, target_type, target_id, note)
    values (auth.uid(), 'report_' || p_status::text, 'report', p_report, p_note);
end $$;

-- Lock down RPC execution
revoke execute on all functions in schema public from public, anon;
grant execute on function public.record_progress(uuid, bigint, boolean) to authenticated;
grant execute on function public.recommended_series(int) to authenticated;
grant execute on function public.popular_series(int, int) to anon, authenticated;
grant execute on function public.creator_stats(uuid) to anon, authenticated;
grant execute on function public.submit_series_for_review(uuid) to authenticated;
grant execute on function public.admin_review_series(uuid, boolean, text) to authenticated;
grant execute on function public.admin_review_episode(uuid, boolean, text) to authenticated;
grant execute on function public.admin_remove_series(uuid, text) to authenticated;
grant execute on function public.admin_remove_episode(uuid, text) to authenticated;
grant execute on function public.admin_hide_comment(uuid, text) to authenticated;
grant execute on function public.admin_set_restricted(uuid, boolean, text) to authenticated;
grant execute on function public.admin_resolve_report(uuid, public.report_status, text) to authenticated;
-- helpers used inside RLS policies
grant execute on function public.is_admin() to anon, authenticated;
grant execute on function public.is_restricted() to anon, authenticated;
grant execute on function public.series_is_public(uuid) to anon, authenticated;
grant execute on function public.owns_series(uuid) to anon, authenticated;
grant execute on function public.episode_is_public(uuid) to anon, authenticated;

-- ---------------------------------------------------------------------
-- Storage buckets for images (videos go to Cloudflare R2)
-- ---------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('covers', 'covers', true, 5242880, array['image/jpeg', 'image/png', 'image/webp']),
       ('avatars', 'avatars', true, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

-- Users may write only inside a folder named after their own user id: <uid>/<file>
create policy images_insert on storage.objects for insert to authenticated
  with check (bucket_id in ('covers', 'avatars') and (storage.foldername(name))[1] = auth.uid()::text);
create policy images_update on storage.objects for update to authenticated
  using (bucket_id in ('covers', 'avatars') and (storage.foldername(name))[1] = auth.uid()::text);
create policy images_delete on storage.objects for delete to authenticated
  using (bucket_id in ('covers', 'avatars') and (storage.foldername(name))[1] = auth.uid()::text);
