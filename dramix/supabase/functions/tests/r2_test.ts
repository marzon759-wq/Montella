// deno test --allow-env functions/tests
Deno.env.set("R2_ACCOUNT_ID", "acc123");
Deno.env.set("R2_BUCKET", "dramix-videos");
Deno.env.set("R2_ACCESS_KEY_ID", "AKIDEXAMPLE");
Deno.env.set("R2_SECRET_ACCESS_KEY", "secret");
Deno.env.set("VIDEO_CDN_BASE_URL", "https://videos.example.com/");

const { presignPut, publicUrl } = await import("../_shared/r2.ts");

function assert(cond: unknown, msg: string) {
  if (!cond) throw new Error(msg);
}

Deno.test("presigned PUT url targets the bucket and signs content-type", async () => {
  const url = new URL(await presignPut("videos/s/e/abc.mp4", "video/mp4", 3600));
  assert(url.host === "acc123.r2.cloudflarestorage.com", url.host);
  assert(url.pathname === "/dramix-videos/videos/s/e/abc.mp4", url.pathname);
  assert(url.searchParams.get("X-Amz-Expires") === "3600", "expiry");
  assert(url.searchParams.get("X-Amz-Algorithm") === "AWS4-HMAC-SHA256", "algorithm");
  assert(url.searchParams.get("X-Amz-Credential")?.includes("/auto/s3/aws4_request"), "scope");
  const signed = url.searchParams.get("X-Amz-SignedHeaders") ?? "";
  assert(signed.split(";").includes("content-type"), "content-type must be signed: " + signed);
  assert((url.searchParams.get("X-Amz-Signature") ?? "").length === 64, "signature");
});

Deno.test("public url uses the CDN origin", () => {
  assert(publicUrl("videos/a/b/c.mov") === "https://videos.example.com/videos/a/b/c.mov", publicUrl("videos/a/b/c.mov"));
});
