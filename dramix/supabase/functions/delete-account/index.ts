// Google Play requirement: in-app account deletion. Removes videos, images and the auth user
// (profile and all rows cascade).
import { handler, json } from "../_shared/http.ts";
import { admin, requireUser } from "../_shared/supabase.ts";
import { deleteObject } from "../_shared/r2.ts";

async function removeFolder(bucket: string, folder: string) {
  const { data } = await admin.storage.from(bucket).list(folder, { limit: 1000 });
  if (data?.length) await admin.storage.from(bucket).remove(data.map((f) => `${folder}/${f.name}`));
}

Deno.serve(handler(async (req) => {
  const user = await requireUser(req);

  const { data: series } = await admin.from("series").select("id").eq("creator_id", user.id);
  const ids = (series ?? []).map((s) => s.id);
  if (ids.length) {
    const { data: eps } = await admin.from("episodes").select("video_key").in("series_id", ids);
    for (const e of eps ?? []) if (e.video_key) await deleteObject(e.video_key);
  }
  await removeFolder("covers", user.id);
  await removeFolder("avatars", user.id);

  const { error } = await admin.auth.admin.deleteUser(user.id);
  if (error) throw error;
  return json({ ok: true });
}));
