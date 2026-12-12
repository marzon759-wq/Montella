-- Behavioural test of RLS, grants, triggers and RPCs. Any failed assertion aborts with an error.
\set ON_ERROR_STOP on
insert into auth.users (id, email, raw_user_meta_data) values
  ('11111111-1111-1111-1111-111111111111', 'creator@x.com', '{"username":"Creator"}'),
  ('22222222-2222-2222-2222-222222222222', 'viewer@x.com', '{"username":"viewer"}'),
  ('33333333-3333-3333-3333-333333333333', 'admin@x.com', '{"username":"viewer"}');
update public.profiles set role = 'admin' where id = '33333333-3333-3333-3333-333333333333';
do $$ begin
  assert (select username from public.profiles where id = '33333333-3333-3333-3333-333333333333') = 'viewer1', 'unique username';
  assert (select username from public.profiles where id = '11111111-1111-1111-1111-111111111111') = 'creator', 'lowercased';
end $$;

-- creator creates a series + episode
set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
insert into public.series (id, creator_id, title, category, language, rights_confirmed, cover_url)
  values ('aaaaaaaa-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Gece Yarısı', 'romance', 'tr', true, 'https://x/c.jpg');
insert into public.episodes (id, series_id, number, title)
  values ('eeeeeeee-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000001', 1, 'Başlangıç');
-- cannot self-approve (column grant)
do $$ begin
  begin update public.series set status = 'approved' where id = 'aaaaaaaa-0000-0000-0000-000000000001';
        raise exception 'status update should be denied';
  exception when insufficient_privilege then null; end;
  begin update public.episodes set video_url = 'x' where id = 'eeeeeeee-0000-0000-0000-000000000001';
        raise exception 'video_url update should be denied';
  exception when insufficient_privilege then null; end;
  begin perform public.submit_series_for_review('aaaaaaaa-0000-0000-0000-000000000001');
        raise exception 'submit without upload should fail';
  exception when raise_exception then
    if sqlerrm <> 'no_uploaded_episodes' then raise; end if;
  end;
end $$;
reset role;
-- edge function (service role) marks upload done
update public.episodes set upload_status = 'uploaded', video_url = 'https://cdn/v.mp4', duration_sec = 90
  where id = 'eeeeeeee-0000-0000-0000-000000000001';

set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
select public.submit_series_for_review('aaaaaaaa-0000-0000-0000-000000000001');

-- viewer cannot see pending content
set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
do $$ begin
  assert (select count(*) from public.series) = 0, 'pending series hidden';
  assert (select count(*) from public.episodes) = 0, 'pending episode hidden';
  begin perform public.admin_review_series('aaaaaaaa-0000-0000-0000-000000000001', true, null);
        raise exception 'non-admin approve should fail';
  exception when raise_exception then if sqlerrm <> 'forbidden' then raise; end if; end;
end $$;
insert into public.follows (follower_id, followee_id) values ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111');

-- admin approves
set request.jwt.claim.sub = '33333333-3333-3333-3333-333333333333';
select public.admin_review_series('aaaaaaaa-0000-0000-0000-000000000001', true, null);

-- viewer watches, likes, comments, saves, reports
set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
select public.record_progress('eeeeeeee-0000-0000-0000-000000000001', 5000, false);
select public.record_progress('eeeeeeee-0000-0000-0000-000000000001', 15000, false);
insert into public.likes (user_id, episode_id) values ('22222222-2222-2222-2222-222222222222', 'eeeeeeee-0000-0000-0000-000000000001');
insert into public.comments (episode_id, user_id, body) values ('eeeeeeee-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222222', 'Harika!');
insert into public.saved_series (user_id, series_id) values ('22222222-2222-2222-2222-222222222222', 'aaaaaaaa-0000-0000-0000-000000000001');
insert into public.reports (reporter_id, target_type, target_id, reason, details)
  values ('22222222-2222-2222-2222-222222222222', 'series', 'aaaaaaaa-0000-0000-0000-000000000001', 'spam', 'test');
do $$ begin
  assert (select status from public.series) = 'approved';
  assert (select views_count from public.series) = 1, 'one view counted';
  assert (select likes_count from public.series) = 1, 'like counted';
  assert (select comments_count from public.episodes) = 1, 'comment counted';
  assert (select saves_count from public.series) = 1;
  assert (select episodes_count from public.series) = 1;
  assert (select count(*) from public.popular_series(10, 0)) = 1;
  assert (select count(*) from public.recommended_series(10)) = 0, 'watched series excluded';
  assert (select followers_count from public.profiles where id = '11111111-1111-1111-1111-111111111111') = 1;
  begin
    insert into public.reports (reporter_id, target_type, target_id, reason) values
      ('22222222-2222-2222-2222-222222222222', 'series', 'aaaaaaaa-0000-0000-0000-000000000001', 'copyright');
    raise exception 'copyright report without claimant should fail';
  exception when check_violation then null; end;
  begin
    insert into public.likes (user_id, episode_id) values ('11111111-1111-1111-1111-111111111111', 'eeeeeeee-0000-0000-0000-000000000001');
    raise exception 'liking as someone else should fail';
  exception when insufficient_privilege then null; end;
end $$;

-- creator sees notifications (follow, comment, approval); a new episode goes through review again
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
do $$ begin
  assert (select count(*) from public.notifications) = 3, 'creator notifications';
  assert (select count(*) from public.reports) = 0, 'cannot read others reports';
  assert (select series_count from public.creator_stats('11111111-1111-1111-1111-111111111111')) = 1;
end $$;
insert into public.episodes (id, series_id, number, title)
  values ('eeeeeeee-0000-0000-0000-000000000002', 'aaaaaaaa-0000-0000-0000-000000000001', 2, 'İkinci');
reset role;
update public.episodes set upload_status = 'uploaded' where id = 'eeeeeeee-0000-0000-0000-000000000002';
set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
select public.submit_series_for_review('aaaaaaaa-0000-0000-0000-000000000001');
do $$ begin assert (select status from public.series) = 'approved', 'series stays public'; end $$;
set request.jwt.claim.sub = '33333333-3333-3333-3333-333333333333';
select public.admin_review_episode('eeeeeeee-0000-0000-0000-000000000002', true, null);
set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
do $$ begin
  assert (select count(*) from public.episodes) = 2, 'viewer sees both episodes';
  assert (select count(*) from public.notifications where type = 'new_episode') = 1, 'follower notified';
end $$;

-- admin restricts the creator -> their series disappears and they can no longer post
set request.jwt.claim.sub = '33333333-3333-3333-3333-333333333333';
select public.admin_set_restricted('11111111-1111-1111-1111-111111111111', true, 'impersonation');
set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
do $$ begin assert (select count(*) from public.series) = 0, 'removed series hidden'; end $$;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
do $$ begin
  begin
    insert into public.series (creator_id, title, category) values ('11111111-1111-1111-1111-111111111111', 'Yeni', 'drama');
    raise exception 'restricted user insert should fail';
  exception when insufficient_privilege then null; end;
end $$;
-- anonymous visitors can browse but not write
set role anon;
reset request.jwt.claim.sub;
do $$ begin
  assert (select count(*) from public.profiles) = 3;
  begin insert into public.follows values ('22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333');
        raise exception 'anon write should fail';
  exception when insufficient_privilege then null; end;
end $$;
reset role;
select 'ALL RLS TESTS PASSED' as result;
