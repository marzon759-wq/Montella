import { createClient, SupabaseClient } from "npm:@supabase/supabase-js@2.47.10";
import { HttpError } from "./http.ts";

const url = Deno.env.get("SUPABASE_URL")!;
const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

/** Service-role client: bypasses RLS. Only used after the caller has been authorised. */
export const admin: SupabaseClient = createClient(url, serviceKey, {
  auth: { persistSession: false, autoRefreshToken: false },
});

export interface Caller {
  id: string;
  role: "user" | "admin";
  isRestricted: boolean;
}

/** Verifies the caller's JWT with Supabase Auth and loads their profile. */
export async function requireUser(req: Request): Promise<Caller> {
  const header = req.headers.get("Authorization") ?? "";
  const token = header.replace(/^Bearer\s+/i, "");
  if (!token) throw new HttpError("unauthorized", 401);
  const { data, error } = await admin.auth.getUser(token);
  if (error || !data.user) throw new HttpError("unauthorized", 401);
  const { data: profile } = await admin
    .from("profiles").select("id, role, is_restricted").eq("id", data.user.id).single();
  if (!profile) throw new HttpError("unauthorized", 401);
  return { id: profile.id, role: profile.role, isRestricted: profile.is_restricted };
}
