// KayKit (CC0) paketlerinden oyun modellerini hazırlar.  node tools/bake-models.mjs <kaykit klasörü>
import { NodeIO, Document } from '@gltf-transform/core';
import { prune, dedup, mergeDocuments, resample, flatten, join, weld, unpartition, quantize } from '@gltf-transform/functions';
import { KHRONOS_EXTENSIONS } from '@gltf-transform/extensions';
import fs from 'fs'; import path from 'path';
const ROOT = process.argv[2], OUT = 'www/assets/models/';
const io = new NodeIO().registerExtensions(KHRONOS_EXTENSIONS);
const A = ROOT + '/kaykit-character-pack-adventures-1.0/addons/kaykit_character_pack_adventures/';
const S = ROOT + '/kaykit-character-pack-skeletons-1.0/addons/kaykit_character_pack_skeletons/';
const D = ROOT + '/kaykit-dungeon-remastered-1.0/addons/kaykit_dungeon_remastered/Assets/gltf/';
const H = ROOT + '/kaykit-halloween-bits-1.0/addons/kaykit_halloween_bits/Assets/gltf/';
const M = ROOT + '/kaykit-medieval-hexagon-pack-1.0/';
const find = (d, n) => { for (const e of fs.readdirSync(d, { withFileTypes: true })) { if (e.name === '.git') continue; const p = path.join(d, e.name); if (e.isDirectory()) { const r = find(p, n); if (r) return r } else if (e.name === n) return p } return null };

const ANIMS = `1H_Melee_Attack_Chop 1H_Melee_Attack_Slice_Diagonal 1H_Melee_Attack_Slice_Horizontal 1H_Melee_Attack_Stab 1H_Melee_Attack_Jump_Chop
2H_Melee_Attack_Chop 2H_Melee_Attack_Slice 2H_Melee_Attack_Spin 2H_Melee_Attack_Spinning 2H_Melee_Idle 2H_Ranged_Aiming 2H_Ranged_Shoot 2H_Ranged_Reload
Block Block_Hit Blocking Cheer Death_A Death_A_Pose Death_B Death_B_Pose Death_C_Skeletons Dodge_Forward Dodge_Backward Dodge_Left Dodge_Right Hit_A Hit_B
Idle Idle_B Idle_Combat Interact Jump_Full_Short Jump_Idle Jump_Land Lie_Down Lie_Idle Lie_StandUp PickUp Running_A Running_B Running_C
Sit_Chair_Idle Sit_Floor_Down Sit_Floor_Idle Sit_Floor_StandUp Skeletons_Awaken_Floor Skeletons_Awaken_Floor_Long Skeletons_Awaken_Standing Skeletons_Inactive_Floor_Pose Skeleton_Inactive_Standing_Pose
Spawn_Ground Spawn_Ground_Skeletons Spellcast_Long Spellcast_Raise Spellcast_Shoot Spellcast_Summon Spellcasting Taunt Taunt_Longer Throw Unarmed_Idle
Unarmed_Melee_Attack_Kick Unarmed_Melee_Attack_Punch_A Use_Item Walking_A Walking_B Walking_C Walking_D_Skeletons Walking_Backwards Dualwield_Melee_Attack_Slice Dualwield_Melee_Attack_Chop`.split(/\s+/);

for (const [f, n] of [['Knight', A], ['Barbarian', A], ['Mage', A], ['Rogue', A], ['Rogue_Hooded', A], ['Skeleton_Warrior', S], ['Skeleton_Mage', S], ['Skeleton_Minion', S], ['Skeleton_Rogue', S]]) {
  const d = await io.read(n + 'Characters/gltf/' + f + '.glb');
  d.getRoot().listAnimations().forEach(a => a.dispose());
  await d.transform(prune({ keepLeaves: true }), dedup());
  await io.write(OUT + f + '.glb', d);
}
{ // ortak animasyon kütüphanesi (tüm karakterler aynı iskeleti kullanır)
  const d = await io.read(S + 'Characters/gltf/Skeleton_Warrior.glb');
  const have = new Set(d.getRoot().listAnimations().map(a => a.getName()));
  ANIMS.forEach(a => have.has(a) || console.log('ANIM YOK', a));
  d.getRoot().listAnimations().forEach(a => { if (!ANIMS.includes(a.getName())) return a.dispose();
    a.listChannels().forEach(c => { const n = c.getTargetNode()?.getName() || ''; if (c.getTargetPath() === 'scale' || /IK|control|roll/i.test(n)) c.dispose() }); });
  d.getRoot().listNodes().forEach(n => { if (n.getMesh()) n.setMesh(null); n.setSkin(null) });
  await d.transform(prune({ keepLeaves: true }), resample({ tolerance: 1e-3 }), dedup(), unpartition());
  await io.write(OUT + 'anims.glb', d);
}
async function pack(out, items) {
  const main = new Document(); main.createBuffer(); const scene = main.createScene('s');
  for (const [name, file] of items) {
    if (!file) { console.log('YOK', name); continue }
    const d = await io.read(file);
    await d.transform(flatten(), join({ keepNamed: false }));
    const before = new Set(main.getRoot().listScenes());
    mergeDocuments(main, d);
    for (const s of main.getRoot().listScenes()) if (!before.has(s)) {
      const g = main.createNode(name); s.listChildren().forEach((c, i) => { s.removeChild(c); c.setName(name + '_' + i); g.addChild(c) }); scene.addChild(g); s.dispose();
    }
  }
  await main.transform(dedup(), prune({ keepLeaves: true }), unpartition());
  await io.write(OUT + out, main);
  console.log(out, (fs.statSync(OUT + out).size / 1e6).toFixed(2) + 'MB', main.getRoot().listMaterials().length + ' mat', main.getRoot().listTextures().length + ' tex');
}
const dun = `wall wall_cracked wall_broken wall_corner wall_arched wall_gated wall_pillar wall_half wall_endcap wall_doorway wall_window_open wall_archedwindow_gated wall_Tsplit wall_crossing wall_shelves
floor_tile_large floor_tile_large_rocks floor_tile_small_broken_A floor_tile_small_decorated floor_tile_big_grate floor_dirt_large floor_wood_large floor_wood_large_dark pillar pillar_decorated column stairs stairs_wide
barrel_large barrel_large_decorated barrel_small_stack box_large box_stacked crates_stacked chest chest_gold table_long table_long_decorated_A table_long_broken table_medium table_medium_decorated_A table_small_decorated_B chair stool
torch_mounted torch_lit candle_triple candle_lit keg bed_frame bed_decorated shelves shelf_small_candles rubble_large rubble_half barrier barrier_column barrier_corner banner_red banner_triple_red banner_patternA_red banner_shield_red banner_blue banner_patternB_blue banner_thin_red banner_white
sword_shield sword_shield_gold sword_shield_broken key coin_stack_large trunk_large_A trunk_medium_A bottle_A_brown plate_food_A scaffold`.split(/\s+/).filter(x => x !== 'scaffold');
await pack('dungeon.glb', dun.map(n => [n, [D + n + '.gltf.glb', D + n + '.glb'].find(fs.existsSync)]));
const hal = fs.readdirSync(H).filter(f => f.endsWith('.gltf') && !/pumpkin|floor_dirt/.test(f)).map(f => f.slice(0, -5));
await pack('grave.glb', hal.map(n => [n, H + n + '.gltf']));
const med = `building_home_A_blue building_home_B_blue building_tavern_blue building_church_blue building_blacksmith_blue building_market_blue building_well_blue building_windmill_blue building_tower_A_blue building_tower_B_blue building_castle_blue building_barracks_blue building_destroyed building_scaffolding building_grain wall_straight wall_straight_gate wall_corner_A_outside fence_wood_straight fence_stone_straight building_bridge_A
mountain_A mountain_B mountain_C rock_single_A rock_single_B rock_single_C rock_single_D rock_single_E tree_single_A tree_single_B tree_single_A_cut trees_A_large trees_B_large`.split(/\s+/);
await pack('village.glb', med.map(n => [n, find(M, n + '.gltf')]));
const wp = [['sword1', A, 'sword_1handed'], ['sword2', A, 'sword_2handed'], ['sword2c', A, 'sword_2handed_color'], ['axe1', A, 'axe_1handed'], ['axe2', A, 'axe_2handed'], ['staff', A, 'staff'], ['crossbow', A, 'crossbow_2handed'], ['arrow', A, 'arrow'], ['shield_badge', A, 'shield_badge_color'], ['shield_square', A, 'shield_square_color'], ['shield_spikes', A, 'shield_spikes_color'], ['shield_round', A, 'shield_round_color'], ['dagger', A, 'dagger'], ['book', A, 'spellbook_open'], ['mug', A, 'mug_full'],
['sk_blade', S, 'Skeleton_Blade'], ['sk_axe', S, 'Skeleton_Axe'], ['sk_staff', S, 'Skeleton_Staff'], ['sk_crossbow', S, 'Skeleton_Crossbow'], ['sk_shieldL', S, 'Skeleton_Shield_Large_A'], ['sk_shieldLB', S, 'Skeleton_Shield_Large_B'], ['sk_shieldS', S, 'Skeleton_Shield_Small_A']];
await pack('weapons.glb', wp.map(([n, b, f]) => [n, b + 'Assets/gltf/' + f + '.gltf']));
