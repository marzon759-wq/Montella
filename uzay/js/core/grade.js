// Her dünyanın "film stoğu": gölge/ışık renk ayrımı, kontrast, doygunluk ve alçak sis.
// shadow/high: 1 = nötr çarpan. contrast 1 = nötr. rays: ışık huzmesi. mist: [yoğunluk, yükseklik m, taban y]
const D = { shadow: [1, 1, 1], high: [1, 1, 1], contrast: 1.06, saturation: 1.06, rays: .5, mist: [0, 8, 0], halo: .5 };
const G = {
  space: { shadow: [.93, .98, 1.1], high: [1.03, 1, .97], contrast: 1.05, rays: .55, halo: .6 },
  mercury: { shadow: [.92, .97, 1.1], high: [1.05, 1.01, .94], contrast: 1.12, rays: .5 },
  venus: { shadow: [1.02, .95, .95], high: [1.06, 1.02, .88], contrast: 1.1, saturation: .94, rays: .5, mist: [.55, 14, 0] },
  earth: { shadow: [.93, .99, 1.13], high: [1.06, 1.01, .95], contrast: 1.12, saturation: 1.05, rays: .7, mist: [.42, 7, 1], halo: .55 },
  moon: { shadow: [.93, .98, 1.09], high: [1.03, 1.01, .97], contrast: 1.12, saturation: .9, rays: .4 },
  mars: { shadow: [.88, .97, 1.16], high: [1.07, 1.01, .92], contrast: 1.1, saturation: .97, rays: .75, mist: [.42, 10, 0] },
  io: { shadow: [.92, .96, 1.14], high: [1.05, 1.02, .9], contrast: 1.12, saturation: .95, rays: .4 },
  europa: { shadow: [.86, .98, 1.18], high: [1.05, 1.01, .96], contrast: 1.12, rays: .4 },
  titan: { shadow: [.8, 1, 1.3], high: [1.08, 1.02, .86], contrast: 1.04, saturation: .88, rays: .8, mist: [.75, 11, -3], halo: .8 },
  enceladus: { shadow: [.86, .98, 1.18], high: [1.04, 1.01, .97], contrast: 1.1, rays: .5 },
  pluto: { shadow: [.88, .97, 1.16], high: [1.1, 1.02, .9], contrast: 1.12, rays: .6, mist: [.5, 16, 0], halo: .8 },
  trappist1b: { shadow: [.86, .92, 1.2], high: [1.06, 1, .9], contrast: 1.12, saturation: .97, rays: .6, mist: [.4, 9, -6], halo: .8 },
  trappist1e: { shadow: [.86, .95, 1.2], high: [1.08, 1.01, .92], contrast: 1.08, rays: .9, mist: [.7, 8, 1], halo: .8 },
  jupiter: { shadow: [.88, .95, 1.16], high: [1.05, 1.01, .93], contrast: 1.12, rays: .28, halo: .4 },
  saturn: { shadow: [.88, .98, 1.14], high: [1.05, 1.01, .94], contrast: 1.12, rays: .22, halo: .35 },
};
export const gradeOf = (id) => ({ ...D, ...(G[id] || G.space) });
