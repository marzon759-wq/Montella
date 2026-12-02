import { Vector3 } from "@minecraft/server";

export const v3 = (x: number, y: number, z: number): Vector3 => ({ x, y, z });
export const add = (a: Vector3, b: Vector3): Vector3 => ({ x: a.x + b.x, y: a.y + b.y, z: a.z + b.z });
export const sub = (a: Vector3, b: Vector3): Vector3 => ({ x: a.x - b.x, y: a.y - b.y, z: a.z - b.z });
export const mul = (a: Vector3, k: number): Vector3 => ({ x: a.x * k, y: a.y * k, z: a.z * k });
export const flat = (a: Vector3): Vector3 => ({ x: a.x, y: 0, z: a.z });
export const len = (a: Vector3) => Math.sqrt(a.x * a.x + a.y * a.y + a.z * a.z);
export const hlen = (a: Vector3) => Math.sqrt(a.x * a.x + a.z * a.z);
export const norm = (a: Vector3): Vector3 => { const l = len(a); return l < 1e-6 ? { x: 1, y: 0, z: 0 } : mul(a, 1 / l); };
export const dist = (a: Vector3, b: Vector3) => len(sub(a, b));
export const hdist = (a: Vector3, b: Vector3) => hlen(sub(a, b));
export const clamp = (x: number, a: number, b: number) => Math.max(a, Math.min(b, x));
export const lerp = (a: number, b: number, t: number) => a + (b - a) * t;
export const rnd = (a = 0, b = 1) => a + Math.random() * (b - a);
