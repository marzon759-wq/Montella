// Confirms the object exists in R2, then attaches it to the episode.
import { handler, HttpError, json, readJson, UUID_RE } from "../_shared/http.ts";
import { admin, requireUser } from "../_shared/supabase.ts";
import { deleteObject, headObject, publicUrl } from "../_shared/r2.ts";
import { ALLOWED_TYPES, MAX_DURATION_SEC, MAX_VIDEO_BYTES, MIN_DURATION_SEC } from "../_shared/limits.ts";

interface Body {
  episode_id: string;
  key: string;
  duration_sec: number;
  width: number;
  height: number;
}

Deno.serve(handler(async (req) => {
  const user = await requireUser(req);
  const body = await readJson<Body>(req);
  if (!UUID_RE.test(body.episode_id ?? "")) throw new HttpError("invalid_episode");

  const { data: ep } = await admin
    .from("episodes")
    .select("id, series_id, status, video_key, series:series_id(creator_id)")
    .eq("id", body.episode_id)
    .single();
  // deno-lint-ignore no-explicit-any
  if (!ep || (ep.series as any)?.creator_id !== user.id) throw new HttpError("invalid_episode", 404);
  if (!["draft", "rejected"].includes(ep.status)) throw new HttpError("episode_locked", 409);

  // The key must be one create-upload issued for this very episode.
  const prefix = `videos/${ep.series_id}/${ep.id}/`;
  if (typeof body.key !== "string" || !body.key.startsWith(prefix) || body.key.includes("..")) {
    throw new HttpError("invalid_key");
  }

  const duration = Math.round(body.duration_sec);
  if (!(duration >= MIN_DURATION_SEC && duration <= MAX_DURATION_SEC)) throw new HttpError("invalid_duration");
  const w = Math.round(body.width), h = Math.round(body.height);
  if (!(w > 0 && h > 0) || Math.abs(w / h - 9 / 16) > 0.02) throw new HttpError("invalid_aspect_ratio");

  const head = await headObject(body.key);
  if (!head) throw new HttpError("upload_not_found", 404);
  if (head.size > MAX_VIDEO_BYTES || !ALLOWED_TYPES[head.contentType]) {
    await deleteObject(body.key);
    throw new HttpError("unsupported_format");
  }

  // Replace a previous upload of the same episode.
  if (ep.video_key && ep.video_key !== body.key) {
    await deleteObject(ep.video_key).catch((e) => console.error("old object cleanup", e));
  }

  const { error } = await admin.from("episodes").update({
    video_key: body.key,
    video_url: publicUrl(body.key),
    upload_status: "uploaded",
    duration_sec: duration,
    width: w,
    height: h,
    size_bytes: head.size,
  }).eq("id", ep.id);
  if (error) throw error;

  return json({ ok: true, video_url: publicUrl(body.key) });
}));
