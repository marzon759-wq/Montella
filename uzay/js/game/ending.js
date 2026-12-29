// Final: Sagittarius A* önünde ağır ağır beliren metin.
export const ENDING = {
  reward: 'Bilinen her yolun sonuna geldin. Ufuk ise hâlâ önünde.',
  lines: [
    'Buraya kadar geldin.',
    'Önünde ışığın bile dönemediği bir sınır var. Ona yaklaştıkça saatin, evdekilerin saatinden daha yavaş işliyor.',
    'Bu ışık yola çıktığında Dünya’da buzul çağı sürüyordu. Birileri mağara duvarlarına ellerinin izini bırakıyordu.',
    'Kanındaki demir, kemiklerindeki kalsiyum, bir zamanlar yıldızların içindeydi. Sen evrenin dönüp kendine bakmasısın.',
    'Kaç dünya gördün: ateşten, buzdan, camdan ve elmastan. Hiçbirinde bir pencere ışığı yanmıyordu.',
    'Geride, küçük mavi bir noktada, yanıyor.',
    'Ufuk sonsuz. Ama artık yolu biliyorsun.',
  ],
};
const HOLD = 7.2, FADE = 1.6;
export function createEnding(ctx) {
  let box = null, line = null, t = -1, shown = -1;
  const stop = () => { if (box) { box.remove(); box = line = null; } t = -1; shown = -1; };
  return {
    lines: ENDING.lines, stop, get playing() { return t >= 0; },
    play() {
      stop(); t = 0; ctx.bus.emit('ending', { lines: ENDING.lines }); if (typeof document === 'undefined' || !ctx.ui) return;
      box = document.createElement('div'); box.setAttribute('role', 'status'); box.style.cssText = 'position:absolute;inset:0;display:grid;place-items:center;padding:0 28px 22vh;pointer-events:none;z-index:30;background:radial-gradient(ellipse at 50% 48%,rgba(0,0,0,.62),rgba(0,0,0,.12) 70%);transition:opacity 1.6s;opacity:0';
      line = document.createElement('p'); line.style.cssText = 'margin:0;max-width:24ch;text-align:center;text-wrap:balance;color:#fff4e4;font-weight:300;font-size:clamp(20px,5.4vw,32px);line-height:1.5;text-shadow:0 1px 18px #000,0 0 4px #000;opacity:0;transition:opacity 1.6s';
      box.append(line); ctx.ui.append(box); requestAnimationFrame(() => { if (box) box.style.opacity = 1; });
    },
    update(dt) {
      if (t < 0) return; t += dt; const i = Math.floor(t / HOLD); if (i >= ENDING.lines.length) { if (box) box.style.opacity = 0; if (t > ENDING.lines.length * HOLD + 1.8) stop(); return; }
      if (!line) return; if (i !== shown) { shown = i; line.textContent = ENDING.lines[i]; } line.style.opacity = t - i * HOLD < HOLD - FADE && t - i * HOLD > .1 ? 1 : 0;
    },
  };
}
