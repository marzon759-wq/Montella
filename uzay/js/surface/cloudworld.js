import { createGasWorld } from './cloudworld-gas.js';
import { createStarWorld } from './cloudworld-star.js';
// Gaz devlerinin içi (hacimsel bulut katedrali) ve yıldız fotosferinin üstü (ısı kalkanı simülasyonu).
export function createCloudWorld(ctx, env, body) {
  return body.land === 'star' ? createStarWorld(ctx, env, body) : createGasWorld(ctx, env, body);
}
