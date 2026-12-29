import * as THREE from 'three';
import { createStarfield } from './cosmos-sky.js';
import { createStar } from './cosmos-star.js';
import { createBlackHole } from './cosmos-hole.js';
import { createPulsar } from './cosmos-pulsar.js';
import { seedOf } from '../core/util.js';
export { createStarfield, eqToScene, kelvin } from './cosmos-sky.js';

export function createCosmos(ctx, system) {
  const group = new THREE.Group(), def = ctx.BODIES[system.star], parts = [];
  if (def.kind === 'blackhole') parts.push(createBlackHole(ctx, def, system.sky)); // göğü de kendisi çizer (merceklenmiş)
  else {
    parts.push(createStarfield(ctx, { sky: system.sky, seed: seedOf(system.id) }));
    parts.push(def.kind === 'pulsar' ? createPulsar(ctx, def) : createStar(ctx, def, system.star));
  }
  parts.forEach((p) => group.add(p.group));
  return { group, update(dt, t) { for (const p of parts) p.update(dt, t); }, dispose() { parts.forEach((p) => p.dispose()); } };
}
