// Deletes a creator's own episode or whole series, including the video files in R2.
import { handler, HttpError, json, readJson, UUID_RE } from "../_shared/http.ts";
import { admin, requireUser } from "../_shared/supabase.ts";
import { deleteObject } from "../_shared/r2.ts";

interface Body {
  type: "episode" | "series";
  id: string;
}

Deno.serve(handler(async (req) => {
  const user = await requireUser(req);
  const body = await readJson<Body>(req);
  if (!UUID_RE.test(body.id ?? "")) throw new HttpError("invalid_id");

  if (body.type === "episode") {
    const { data: ep } = await admin.from("episodes")
      .select("id, video_key, series:series_id(creator_id)").eq("id", body.id).single();
    // deno-lint-ignore no-explicit-any
    if (!ep || ((ep.series as any)?.creator_id !== user.id && user.role !== "admin")) throw new HttpError("not_found", 404);
    if (ep.video_key) await deleteObject(ep.video_key);
    await admin.from("episodes").delete().eq("id", ep.id);
  } else if (body.type === "series") {
    const { data: s } = await admin.from("series").select("id, creator_id, status").eq("id", body.id).single();
    if (!s || (s.creator_id !== user.id && user.role !== "admin")) throw new HttpError("not_found", 404);
    // A creator cannot erase evidence of a removed series; only admins may purge it.
    if (s.status === "removed" && user.role !== "admin") throw new HttpError("series_removed", 403);
    const { data: eps } = await admin.from("episodes").select("video_key").eq("series_id", s.id);
    for (const e of eps ?? []) if (e.video_key) await deleteObject(e.video_key);
    await admin.from("series").delete().eq("id", s.id);
  } else {
    throw new HttpError("invalid_type");
  }
  return json({ ok: true });
}));
