import { AwsClient } from "npm:aws4fetch@1.0.20";

const accountId = Deno.env.get("R2_ACCOUNT_ID")!;
const bucket = Deno.env.get("R2_BUCKET")!;
/** Public CDN origin in front of the bucket, e.g. https://videos.dramix.app (R2 custom domain). */
export const cdnBase = (Deno.env.get("VIDEO_CDN_BASE_URL") ?? "").replace(/\/+$/, "");

const r2 = new AwsClient({
  accessKeyId: Deno.env.get("R2_ACCESS_KEY_ID")!,
  secretAccessKey: Deno.env.get("R2_SECRET_ACCESS_KEY")!,
  service: "s3",
  region: "auto",
});

function objectUrl(key: string): string {
  const path = key.split("/").map(encodeURIComponent).join("/");
  return `https://${accountId}.r2.cloudflarestorage.com/${bucket}/${path}`;
}

/** Presigned PUT URL. The signed Content-Type must be sent unchanged by the uploader. */
export async function presignPut(key: string, contentType: string, expiresSec: number): Promise<string> {
  const url = new URL(objectUrl(key));
  url.searchParams.set("X-Amz-Expires", String(expiresSec));
  const signed = await r2.sign(
    new Request(url, { method: "PUT", headers: { "Content-Type": contentType } }),
    { aws: { signQuery: true, allHeaders: true } },
  );
  return signed.url;
}

export async function headObject(key: string): Promise<{ size: number; contentType: string } | null> {
  const res = await r2.fetch(objectUrl(key), { method: "HEAD" });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`R2 HEAD failed: ${res.status}`);
  return {
    size: Number(res.headers.get("Content-Length") ?? "0"),
    contentType: res.headers.get("Content-Type") ?? "",
  };
}

export async function deleteObject(key: string): Promise<void> {
  const res = await r2.fetch(objectUrl(key), { method: "DELETE" });
  if (!res.ok && res.status !== 404) throw new Error(`R2 DELETE failed: ${res.status}`);
}

export function publicUrl(key: string): string {
  return `${cdnBase}/${key}`;
}
