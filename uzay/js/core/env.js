import * as THREE from 'three';
import { gradeOf } from './grade.js';
// Yüzey/bulut dünyalarının paylaştığı ortam durumu. Uniform'lar referansla paylaşılır: material.uniforms = {...env.u, kendi}
export function createEnv(body) {
  const s = body.surface || {}, c = (h) => new THREE.Color(h ?? 0);
  const u = {
    uSunDir: { value: new THREE.Vector3(.5, .45, -.6).normalize() }, // güneşe doğru birim vektör (gökyüzü modülü günceller)
    uSunColor: { value: c(s.sunColor ?? 0xffffff).multiplyScalar(s.sunIntensity ?? 3) }, // HDR, gece 0'a iner
    uAmbient: { value: c(s.skyHorizon ?? 0x101418).multiplyScalar(.35) },
    uFogColor: { value: c(s.fogColor) }, uFogDensity: { value: s.fogDensity || 0 },
    uTime: { value: 0 }, uFlash: { value: 0 }, uDust: { value: 0 }, uNight: { value: 0 },
    uMist: { value: new THREE.Vector3(...gradeOf(body.id).mist) }, // alçak sis: yoğunluk, yükseklik, taban y
  };
  return { u, body, wind: new THREE.Vector3(s.wind || 0, 0, (s.wind || 0) * .35), // m/s
    dayTime: .32, // 0..1; .25 doğuş, .5 öğle, .75 batış (gökyüzü modülü ilerletir)
    shake: 0,     // kamera sarsıntısı 0..1 (olay modülü yazar, main uygular ve söndürür)
    heat: 0,      // ekran ısı serabı 0..1
    baseFog: s.fogDensity || 0 };
}
