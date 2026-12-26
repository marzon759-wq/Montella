package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.world.WorldImpact;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AnimeMoves {
    private AnimeMoves() {
    }

    private static Vec3 pos(Entity e) {
        return e.position();
    }

    static void zone(BeybladeEntity e, int type, double r, int life) {
        zone(e, e.position(), type, r, life);
    }

    static void zone(BeybladeEntity e, Vec3 at, int type, double r, int life) {
        if (e.level() instanceof ServerLevel l) {
            GroundMarkEntity.mark(l, at, type, r, life, e);
        }
    }

    static void tick(BeybladeEntity e, int ab, int t) {
        if (e.level() instanceof ServerLevel l) {
            if (t == 1) {
                e.prevDiving = false;
            }

            if (e.prevDiving && !e.diving) {
                landed(e, l);
            }

            e.prevDiving = e.diving;
            Vec3 c = pos(e);
            if (e.diving) {
                Px.send(l, ParticleTypes.FIREWORK, c.x, c.y + 0.4, c.z, 3, 0.15, 0.3, 0.15, 0.02);
            }

            if (e instanceof CommonBeybladeEntity) {
                if (ab == 3 && t == 6) {
                    WorldImpact.shockwave(l, e, c, 5.0);
                    zone(e, 4, 2.5, 900);
                }
            } else {
                String var5 = e.kindId();
                switch (var5) {
                    case "ldrago":
                    case "lightning":
                        if (e.kindId().equals("lightning")) {
                            LightningEntity.arena(e, l, ab, t, c);
                        }

                        if (ab == 2 && t == 12) {
                            zone(e, 4, 4.0, 1000);
                        }

                        if (ab == 4 && t == 2) {
                            zone(e, 2, 4.5, 1200);
                        }

                        if (ab == 2 && t > 10 && t < 90) {
                            WorldImpact.tornado(l, e, c, 4.5, 6.0, 0.9, false, t);
                        } else if (ab == 4) {
                            WorldImpact.field(l, c, 3.0, WorldImpact.Style.FIRE, 3);
                            WorldImpact.pillar(l, c, 1.2, 3.0, WorldImpact.Style.FIRE, t);
                        } else if (ab == 5 && t == 40) {
                            WorldImpact.shockwave(l, e, c, 10.0);
                            WorldImpact.crater(l, c, 3.0, 1.5, WorldImpact.Style.FIRE);
                            zone(e, 2, 6.5, 1400);
                            zone(e, 3, 4.0, 1400);
                        }
                        break;
                    case "leone":
                        if (ab == 2 && t == 4) {
                            zone(e, 4, 3.6, 1200);
                        } else if (ab == 3 && t == 2) {
                            zone(e, 4, 2.6, 900);
                        } else if ((ab == 5 || ab == 6) && t == 10) {
                            zone(e, 4, ab == 6 ? 7.0 : 5.0, 1400);
                        }

                        if (ab == 3 && t < 30) {
                            WorldImpact.tornado(l, e, c, 3.5, 5.0, 1.0, true, t);
                        } else if (ab == 4 && t > 4 && (t - 5) % 20 == 0 && t < 80) {
                            WorldImpact.shockwave(l, e, c, 5.0 + (double)((t - 5) / 20) * 2.0);
                            if (t == 5) {
                                WorldImpact.crater(l, c, 3.0, 2.0, WorldImpact.Style.EARTH);
                                zone(e, 4, 6.5, 1400);
                                zone(e, 3, 3.2, 1400);
                            }
                        } else if (ab == 5) {
                            WorldImpact.tornado(l, e, c, 5.5, 14.0, 1.1, false, t);
                        } else if (ab == 6) {
                            WorldImpact.tornado(l, e, c, 8.0, 22.0, 1.3, false, t);
                        }
                        break;
                    case "eagle":
                        if ((ab == 2 || ab == 5) && t == 10) {
                            zone(e, 4, ab == 5 ? 5.0 : 3.0, 1000);
                        }

                        if (ab == 2) {
                            WorldImpact.tornado(l, e, c, 3.0, 6.0, 0.8, false, t);
                        } else if (ab == 5) {
                            WorldImpact.tornado(l, e, c, 6.0, 16.0, 1.2, false, t);
                        }
                        break;
                    case "beffal":
                        if (ab == 3 && t == 10) {
                            zone(e, 4, 3.0, 900);
                        }

                        if (ab == 3) {
                            WorldImpact.tornado(l, e, c, 4.0, 8.0, 0.7, false, t);
                        }
                        break;
                    case "tempo":
                        if (ab == 3 && t == 10) {
                            zone(e, 4, 4.0, 900);
                        }

                        if (ab == 1) {
                            timeStop(e, l);
                        }
                    case "variares":
                    case "pegasus":
                        break;
                    default:
                        if (ab == 1 && t == 2) {
                            zone(e, 1, 3.5, 700);
                        }

                        if (ab == 3 && t == 2) {
                            StadiumEntity st = StadiumEntity.near(e);
                            if (st != null) {
                                st.addZone(1, st.getX(), st.getZ(), 11.0, 240, e);
                            } else {
                                zone(e, 1, 6.5, 240);
                            }
                        }

                        if (ab == 1) {
                            for (int p : BeybladeEntity.WAVE_PULSES) {
                                if (t == p) {
                                    WorldImpact.shockwave(l, e, c, 4.0 + (double)p * 0.25);
                                }
                            }
                        } else if (ab == 3) {
                            if (t < 24) {
                                WorldImpact.field(l, c, 4.0, WorldImpact.Style.SAND, 4);
                                WorldImpact.pillar(l, c, 1.0, 2.0 + (double)t * 0.15, WorldImpact.Style.SAND, t);
                            } else if (t < 52) {
                                Vec3 base = new Vec3(c.x, e.abilityBaseY, c.z);
                                WorldImpact.pillar(l, base, 2.4, 9.0, WorldImpact.Style.SAND, t);
                                WorldImpact.tornado(l, e, base, 3.5, 9.0, 0.8, false, t);
                            }
                        } else if (ab == 5 && t == 86) {
                            WorldImpact.shockwave(l, e, c, 12.0);
                            WorldImpact.crater(l, c, 2.5, 1.2, WorldImpact.Style.STAR);
                            zone(e, 4, 7.0, 1400);
                            zone(e, 3, 3.5, 1400);
                        }
                }
            }
        }
    }

    static void buff(BeybladeEntity e) {
        if (e.level() instanceof ServerLevel l) {
            if (e.kindId().equals("leone") && e.isShielded()) {
                WorldImpact.tornado(l, e, pos(e), 3.2, 4.0, 0.9, true, e.tickCount);
            }
        }
    }

    static void landed(BeybladeEntity e, ServerLevel l) {
        Vec3 c = pos(e);
        zone(e, 3, 3.6, 1400);
        zone(
            e,
            e.kindId().equals("libra") ? 1 : (!e.kindId().equals("ldrago") && !e.kindId().equals("lightning") ? 4 : 2),
            5.5,
            e.kindId().equals("libra") ? 240 : 1400
        );
        String var3 = e.kindId();
        switch (var3) {
            case "pegasus":
                WorldImpact.crater(l, c, 4.5, 2.5, WorldImpact.Style.STAR);
                WorldImpact.shockwave(l, e, c, 9.0);
                break;
            case "ldrago":
            case "lightning":
                WorldImpact.crater(l, c, 4.5, 2.5, WorldImpact.Style.FIRE);
                WorldImpact.field(l, c, 6.0, WorldImpact.Style.FIRE, 30);
                WorldImpact.shockwave(l, e, c, 8.0);
                break;
            case "libra":
                WorldImpact.crater(l, c, 4.0, 2.0, WorldImpact.Style.SAND);
                WorldImpact.shockwave(l, e, c, 8.0);
                break;
            default:
                WorldImpact.crater(l, c, 3.5, 2.0, WorldImpact.Style.EARTH);
                WorldImpact.shockwave(l, e, c, 7.0);
        }
    }

    static void slam(BeybladeEntity e, double radius, WorldImpact.Style style) {
        if (e.level() instanceof ServerLevel l) {
            zone(e, 3, radius * 0.9, 1400);
            zone(e, 4, radius * 1.6, 1200);
            WorldImpact.crater(l, pos(e), radius, radius * 0.55, style);
            WorldImpact.shockwave(l, e, pos(e), radius * 2.0);
        }
    }

    static void swordStrike(BeybladeEntity e, Vec3 at) {
        if (e.level() instanceof ServerLevel l) {
            zone(e, at, 3, 3.4, 1400);
            zone(e, at, 4, 6.0, 1200);
            WorldImpact.crater(l, at, 4.0, 2.5, WorldImpact.Style.STORM);
            WorldImpact.shockwave(l, e, at, 9.0);
        }
    }

    static void requiem(BeybladeEntity e, Vec3 at) {
        if (e.level() instanceof ServerLevel l) {
            zone(e, at, 3, 2.6, 1200);
            zone(e, at, 4, 5.0, 1200);
            WorldImpact.shockwave(l, e, at, 8.0);
            WorldImpact.crater(l, at, 2.5, 1.2, WorldImpact.Style.EARTH);
        }
    }

    private static void timeStop(BeybladeEntity e, ServerLevel l) {
        Player owner = e.getOwner();

        for (Entity x : l.getEntities(e, new AABB(e.blockPosition()).inflate(14.0), xx -> xx != owner)) {
            if (!(x instanceof BeybladeEntity)) {
                x.setDeltaMovement(Vec3.ZERO);
                x.hurtMarked = true;
                if (x instanceof LivingEntity le) {
                    le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false));
                    le.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10, 10, false, false));
                }

                if (l.getGameTime() % 4L == 0L) {
                    Px.send(l, ParticleTypes.REVERSE_PORTAL, x.getX(), x.getY() + (double)x.getBbHeight() * 0.5, x.getZ(), 2, 0.2, 0.3, 0.2, 0.0);
                }
            }
        }
    }
}
