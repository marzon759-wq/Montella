// Issues a short-lived presigned URL so the app uploads the video straight to Cloudflare R2.
// R2 credentials never leave the server.
import { handler, HttpError, json, readJson, UUID_RE } from "../_shared/http.ts";
import { admin, requireUser } from "../_shared/supabase.ts";
import { presignPut } from "../_shared/r2.ts";
import { ALLOWED_TYPES, MAX_VIDEO_BYTES, UPLOAD_URL_TTL_SEC } from "../_shared/limits.ts";

interface Body {
  episode_id: string;
  content_type: string;
  size_bytes: number;
}

Deno.serve(handler(async (req) => {
  const user = await requireUser(req);
  if (user.isRestricted) throw new HttpError("account_restricted", 403);

  const body = await readJson<Body>(req);
  if (!UUID_RE.test(body.episode_id ?? "")) throw new HttpError("invalid_episode");
  const ext = ALLOWED_TYPES[body.content_type];
  if (!ext) throw new HttpError("unsupported_format");
  if (!Number.isFinite(body.size_bytes) || body.size_bytes <= 0) throw new HttpError("invalid_size");
  if (body.size_bytes > MAX_VIDEO_BYTES) throw new HttpError("file_too_large");

  const { data: ep } = await admin
    .from("episodes")
    .select("id, series_id, status, series:series_id(creator_id, status)")
    .eq("id", body.episode_id)
    .single();
  // deno-lint-ignore no-explicit-any
  const series = ep?.series as any;
  if (!ep || series?.creator_id !== user.id) throw new HttpError("invalid_episode", 404);
  if (series.status === "removed") throw new HttpError("series_removed", 403);
  if (!["draft", "rejected"].includes(ep.status)) throw new HttpError("episode_locked", 409);

  const key = `videos/${ep.series_id}/${ep.id}/${crypto.randomUUID()}.${ext}`;
  const uploadUrl = await presignPut(key, body.content_type, UPLOAD_URL_TTL_SEC);
  return json({ upload_url: uploadUrl, key, expires_in: UPLOAD_URL_TTL_SEC });
}));
