export const MAX_VIDEO_BYTES = 1024 * 1024 * 1024; // 1 GiB
export const MIN_DURATION_SEC = 60;
export const MAX_DURATION_SEC = 180;
export const ALLOWED_TYPES: Record<string, string> = {
  "video/mp4": "mp4",
  "video/quicktime": "mov",
};
export const UPLOAD_URL_TTL_SEC = 60 * 60; // 1 hour
