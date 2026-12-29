package dev.rev.denji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

@EventBusSubscriber(
    modid = "denji"
)
public final class Trials {
    private static final Map<Integer, Trials.Step[]> OF = new HashMap<>();
    private static final int[][] LADDER = Mori.ladder(
        new int[][]{
            new int[0],
            {1, 2, 3},
            {11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24},
            {31, 32, 33},
            {41, 42, 43, 44, 45, 46, 47, 48, 49},
            {50, 52, 53, 54, 51, 55, 57, 56, 58, 59},
            {60, 61, 62},
            {70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 81, 82},
            {63, 64, 65, 66, 67, 68},
            {90, 91, 92, 93, 94, 95, 96, 97}
        }
    );
    private static final Map<UUID, Integer> TURN = new HashMap<>();
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();
    private static final Map<UUID, Double> RAN = new HashMap<>();
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    private static final Map<UUID, Integer> KNOWN = new HashMap<>();

    private static void put(int form, Object... s) {
        Trials.Step[] all = new Trials.Step[s.length / 2];

        for (int i = 0; i < all.length; i++) {
            all[i] = new Trials.Step((Trials.Kind)s[i * 2], (Integer)s[i * 2 + 1]);
        }

        OF.put(form, all);
    }

    private Trials() {
    }

    static int family(int f) {
        for (int b = 1; b < LADDER.length; b++) {
            for (int x : LADDER[b]) {
                if (x == f) {
                    return b;
                }
            }
        }

        return 0;
    }

    static int required(int f) {
        int[] l = LADDER[family(f)];

        for (int i = 0; i < l.length; i++) {
            if (l[i] == f) {
                return i;
            }
        }

        return 0;
    }

    static int top(int bound) {
        return Math.max(0, LADDER[bound].length - 1);
    }

    static int rank(ServerPlayer p, int bound) {
        if (bound >= 1 && bound < LADDER.length) {
            return p.isCreative() ? top(bound) : Math.min(top(bound), tag(p, bound).getInt("rank"));
        } else {
            return 0;
        }
    }

    static boolean open(ServerPlayer p, int f) {
        return rank(p, family(f)) >= required(f);
    }

    static int next(int bound, int rank) {
        return bound >= 1 && bound < LADDER.length && rank < top(bound) ? LADDER[bound][rank + 1] : 0;
    }

    private static CompoundTag tag(ServerPlayer p, int bound) {
        CompoundTag all = Ichigo.progress(p);
        if (!all.contains("CrossedTrials", 10)) {
            all.put("CrossedTrials", new CompoundTag());
        }

        CompoundTag t = all.getCompound("CrossedTrials");
        String k = "b" + bound;
        if (!t.contains(k, 10)) {
            t.put(k, new CompoundTag());
        }

        return t.getCompound(k);
    }

    private static Denji.Key key(int f) {
        if (f <= 3) {
            return f == 1 ? Denji.Key.HUMAN : (f == 2 ? Denji.Key.HYBRID : Denji.Key.AWAKEN);
        } else if (Ichigo.is(f)) {
            return Denji.Key.valueOf("FORM_" + f);
        } else if (f >= 31 && f <= 33) {
            return Denji.Key.valueOf("PRISM_" + f);
        } else if (Nine.is(f)) {
            return Denji.Key.valueOf("ORBIT_" + f);
        } else {
            int i = Luffy.is(f) ? f - 50 : (Jin.is(f) ? f - 60 : (Wang.is(f) ? f - 63 : (Garou.is(f) ? f - 90 : Sung.idx(f))));
            return Denji.Key.values()[Denji.Key.FORM_11.ordinal() + i];
        }
    }

    private static int[] menu(int bound) {
        return (int[])LADDER[bound].clone();
    }

    static Denji.Key gate(ServerPlayer p, Combat c, Denji.Key k) {
        if (c != null && c.bound != 0 && c.form != 0 && !p.isCreative()) {
            int b = c.bound;
            int[] all = menu(b);
            Arrays.sort(all);
            if (k != Denji.Key.START && k != Denji.Key.BACK) {
                for (int f : all) {
                    if (k == key(f) && !open(p, f)) {
                        tell(p, b);
                        return null;
                    }
                }

                return k;
            } else {
                int at = Arrays.binarySearch(all, c.form);
                if (at < 0) {
                    return k;
                } else {
                    for (int i = 1; i < all.length; i++) {
                        int fx = all[Math.floorMod(at + (k == Denji.Key.START ? i : -i), all.length)];
                        if (open(p, fx)) {
                            return b == 1 ? k : key(fx);
                        }
                    }

                    tell(p, b);
                    return null;
                }
            }
        } else {
            return k;
        }
    }

    static void tell(ServerPlayer p, int bound) {
        int f = next(bound, rank(p, bound));
        if (f != 0) {
            p.displayClientMessage(Component.translatable("trial.locked", new Object[]{Component.literal(name(f)), line(p, bound, f)}), true);
            send(p, bound);
        }
    }

    static String name(int f) {
        return f <= 3 ? Component.translatable("ichi.denji." + f).getString() : Ichigo.name(f);
    }

    private static Component title(int f) {
        if (f <= 3) {
            return Component.translatable("ichi.denji." + f);
        } else if (Mirror.is(f)) {
            return Component.translatable("ichi.mirror." + f);
        } else {
            return Ichigo.is(f)
                ? Component.literal(Ichigo.NAME[f - 11])
                : Component.translatable((Luffy.is(f) ? "luffy.form." : (Jin.is(f) ? "jin.form." : "sung.form.")) + f);
        }
    }

    private static MutableComponent line(ServerPlayer p, int bound, int f) {
        MutableComponent m = Component.empty();
        Trials.Step[] s = OF.get(f);
        int[] n = tag(p, bound).getIntArray("steps");
        boolean first = true;

        for (int i = 0; i < s.length; i++) {
            int have = i < n.length ? n[i] : 0;
            if (have < s[i].need) {
                if (!first) {
                    m.append("  •  ");
                }

                first = false;
                m.append(Component.translatable("trial." + s[i].kind.name().toLowerCase(Locale.ROOT), new Object[]{have, s[i].need}));
            }
        }

        return m;
    }

    static void did(ServerPlayer p, Trials.Kind kind, int by) {
        Combat c = Combat.players.get(p);
        if (c != null && c.bound != 0 && c.form != 0 && !p.isCreative() && !p.isSpectator()) {
            int f = next(c.bound, rank(p, c.bound));
            if (f != 0) {
                Trials.Step[] s = OF.get(f);
                CompoundTag t = tag(p, c.bound);
                int[] n = Arrays.copyOf(t.getIntArray("steps"), s.length);

                for (int i = 0; i < s.length; i++) {
                    if (s[i].kind == kind && n[i] < s[i].need) {
                        int was = n[i];
                        n[i] = by == 0 ? 0 : Math.min(s[i].need, n[i] + by);
                        if (n[i] == was) {
                            return;
                        }

                        t.putIntArray("steps", n);
                        boolean full = n[i] >= s[i].need;
                        boolean loud = full
                            || (
                                    kind != Trials.Kind.STREAK
                                            && kind != Trials.Kind.HURT
                                            && kind != Trials.Kind.RUN
                                            && kind.ordinal() < Trials.Kind.STILL.ordinal()
                                        || n[i] / Math.max(1, s[i].need / 5) != was / Math.max(1, s[i].need / 5)
                                )
                                && by > 0;
                        if (loud) {
                            p.displayClientMessage(
                                Component.translatable(
                                    full ? "trial.step" : "trial.now",
                                    new Object[]{title(f), Component.translatable("trial." + kind.name().toLowerCase(Locale.ROOT), new Object[]{n[i], s[i].need})}
                                ),
                                true
                            );
                            if (full) {
                                p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
                            }
                        }

                        if (full || p.tickCount - SENT.getOrDefault(p.getUUID(), -99) > 20 || p.tickCount < SENT.getOrDefault(p.getUUID(), 0)) {
                            send(p, c.bound);
                        }

                        if (ready(s, n, false)) {
                            rise(p, c, f);
                        }

                        return;
                    }
                }
            }
        }
    }

    private static boolean ready(Trials.Step[] s, int[] n, boolean butOne) {
        for (int i = 0; i < s.length; i++) {
            if (n[i] < s[i].need && (!butOne || s[i].kind != Trials.Kind.REBIRTH)) {
                return false;
            }
        }

        return true;
    }

    private static void rise(ServerPlayer p, Combat c, int f) {
        CompoundTag t = tag(p, c.bound);
        t.putInt("rank", required(f));
        t.remove("steps");
        p.sendSystemMessage(Component.translatable("trial.won", new Object[]{title(f)}).withStyle(ChatFormatting.GOLD));
        TURN.put(p.getUUID(), f);
        send(p, c.bound);
        c.sync(p);
    }

    private static void turn(ServerPlayer p, Combat c, int f) {
        if (family(f) == c.bound && c.form != 0 && c.form != f) {
            if (f == 2) {
                if (c.form == 1) {
                    c.begin(p, Denji.Move.TRANSFORM);
                }
            } else if (f == 3) {
                c.drive = 100;
                if (c.form == 1) {
                    c.begin(p, Denji.Move.TRANSFORM);
                } else {
                    c.begin(p, Denji.Move.AWAKEN);
                }
            } else if (!Luffy.is(f) && !Jin.is(f) && !Sung.is(f)) {
                c.next = null;
                c.nextForm = f;
                c.chain = 0;
                c.lastSwitch = p.tickCount;
                c.counterUntil = -1;
                c.begin(p, Denji.Move.SHIFT);
            } else {
                Jin.shift(c, p, f);
            }
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent e) {
        if (e.phase == Phase.END && e.player instanceof ServerPlayer p && p.isAlive()) {
            Combat c = Combat.players.get(p);
            if (c != null && c.bound != 0 && c.form != 0) {
                Integer f = TURN.get(p.getUUID());
                if (f != null && c.move == Denji.Move.IDLE && !Saga.busy(p) && !p.isPassenger() && !p.isFallFlying() && p.tickCount >= c.parriedUntil && c.thrownAt < 0
                    )
                 {
                    TURN.remove(p.getUUID());
                    turn(p, c, f);
                }

                Vec3 was = STOOD.put(p.getUUID(), p.position());
                if (was == null) {
                    send(p, c.bound);
                } else {
                    if (p.tickCount % 20 == 0 && !Objects.equals(KNOWN.get(p.getUUID()), state(p, c.bound))) {
                        send(p, c.bound);
                    }

                    double d = p.position().subtract(was).horizontalDistance();
                    if (p.onGround() && p.isSprinting() && d < 2.0) {
                        double ran = RAN.merge(p.getUUID(), d, Double::sum);
                        if (ran >= 5.0) {
                            RAN.put(p.getUUID(), ran - 5.0);
                            did(p, Trials.Kind.RUN, 5);
                        }
                    }

                    if (p.tickCount % 20 == 0 && p.isShiftKeyDown() && d < 0.01 && c.move == Denji.Move.IDLE) {
                        Level l = p.level();
                        BlockPos q = p.blockPosition();
                        did(p, Trials.Kind.STILL, 1);
                        if (q.getY() >= 140 && l.canSeeSky(q)) {
                            did(p, Trials.Kind.HIGH, 1);
                        }

                        if (q.getY() < 0 && l.dimension() == Level.OVERWORLD) {
                            did(p, Trials.Kind.DEEP, 1);
                        }

                        if (((Biome)l.getBiome(q).value()).coldEnoughToSnow(q)) {
                            did(p, Trials.Kind.COLD, 1);
                        }

                        if (l.dimension() == Level.OVERWORLD && l.isNight() && l.canSeeSky(q)) {
                            did(p, Trials.Kind.NIGHT, 1);
                        }

                        if (l.dimension() == Level.END) {
                            did(p, Trials.Kind.END, 1);
                        }

                        offer(p, c, Trials.Kind.EYE, Items.ENDER_EYE);
                        offer(p, c, Trials.Kind.STAR, Items.NETHER_STAR);
                    }
                }
            } else {
                STOOD.remove(p.getUUID());
            }
        }
    }

    private static void offer(ServerPlayer p, Combat c, Trials.Kind kind, Item what) {
        ItemStack s = p.getMainHandItem().is(what) ? p.getMainHandItem() : p.getOffhandItem();
        if (s.is(what)) {
            int f = next(c.bound, rank(p, c.bound));
            if (f != 0 && !p.isCreative()) {
                Trials.Step[] all = OF.get(f);
                int[] n = Arrays.copyOf(tag(p, c.bound).getIntArray("steps"), all.length);

                for (int i = 0; i < all.length; i++) {
                    if (all[i].kind == kind && n[i] < all[i].need) {
                        s.shrink(1);
                        p.serverLevel().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY(1.0), p.getZ(), 40, 0.5, 0.6, 0.5, 0.4);
                        did(p, kind, 1);
                        return;
                    }
                }
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void hurt(LivingDamageEvent e) {
        if (!(e.getAmount() <= 0.0F) && !e.isCanceled()) {
            LivingEntity v = e.getEntity();
            if (v instanceof ServerPlayer p && e.getSource().getEntity() instanceof LivingEntity a && a != p) {
                did(p, Trials.Kind.STREAK, 0);
                did(p, Trials.Kind.HURT, Math.max(1, Math.round(e.getAmount())));
            }

            if (e.getSource().getEntity() instanceof ServerPlayer p && v != p && worthy(v)) {
                did(p, Trials.Kind.STREAK, 1);
            }
        }
    }

    private static boolean worthy(LivingEntity v) {
        if (v instanceof Enemy || v instanceof Rival || v instanceof IronGolem) {
            return true;
        } else {
            if (v instanceof ServerPlayer q && Toll.fighter(q)) {
                return true;
            }

            return false;
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void fall(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Combat c = Combat.players.get(p);
            if (c != null && c.bound != 0 && c.form != 0 && !p.isCreative()) {
                int f = next(c.bound, rank(p, c.bound));
                if (f == 0) {
                    return;
                }

                Trials.Step[] s = OF.get(f);
                int[] n = Arrays.copyOf(tag(p, c.bound).getIntArray("steps"), s.length);
                if (s[s.length - 1].kind == Trials.Kind.REBIRTH && ready(s, n, true)) {
                    e.setCanceled(true);
                    p.setHealth(p.getMaxHealth());
                    p.clearFire();
                    p.removeAllEffects();
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
                    p.setDeltaMovement(0.0, 0.1, 0.0);
                    if (!Saga.busy(p)) {
                        c.clearAction();
                    }

                    ServerLevel l = p.serverLevel();

                    for (LivingEntity v : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7.0), vx -> vx != p && c.valid(p, vx))) {
                        Vec3 out = v.position().subtract(p.position()).multiply(1.0, 0.0, 1.0).normalize();
                        v.setDeltaMovement(out.scale(1.1).add(0.0, 0.5, 0.0));
                        v.hurtMarked = true;
                    }

                    Ruin.show(p, p.position(), new Vec3(0.0, 1.0, 0.0), 14.0, 8.0, 6, Ichigo.color(f));
                    p.server.getPlayerList().broadcastSystemMessage(Component.translatable("trial.reborn", new Object[]{p.getDisplayName(), title(f)}), false);
                    rise(p, c, f);
                    return;
                }

                return;
            }

            return;
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void death(LivingDeathEvent e) {
        LivingEntity v = e.getEntity();
        if (!e.isCanceled() && e.getSource().getEntity() instanceof ServerPlayer p && v != p && worthy(v)) {
            Combat c = Combat.players.get(p);
            if (c != null && c.bound != 0) {
                did(p, Trials.Kind.SLAY, 1);
                if (v.getMobType() == MobType.UNDEAD) {
                    did(p, Trials.Kind.UNDEAD, 1);
                }

                if (v instanceof EnderMan) {
                    did(p, Trials.Kind.ENDER, 1);
                }

                if (v.getMaxHealth() >= 40.0F) {
                    did(p, Trials.Kind.BIG, 1);
                }

                if (v instanceof WitherBoss || v instanceof EnderDragon || v instanceof Warden || v instanceof ElderGuardian) {
                    did(p, Trials.Kind.BOSS, 1);
                }

                if (v instanceof Rival || v instanceof ServerPlayer) {
                    did(p, Trials.Kind.RIVAL, 1);
                }

                if (v.level().dimension() == Level.NETHER) {
                    did(p, Trials.Kind.NETHERKILL, 1);
                }

                if (((Biome)v.level().getBiome(v.blockPosition()).value()).coldEnoughToSnow(v.blockPosition())) {
                    did(p, Trials.Kind.COLDKILL, 1);
                }

                if (!p.onGround() && !p.isInWater()) {
                    did(p, Trials.Kind.SKY, 1);
                }

                if (p.getHealth() <= p.getMaxHealth() * 0.35F) {
                    did(p, Trials.Kind.NIGH, 1);
                }

                if (c.move == Denji.Move.EXECUTION) {
                    did(p, Trials.Kind.FINISH, 1);
                }
            }
        }
    }

    static void began(Combat c, ServerPlayer p, Denji.Move m) {
        if (m == Denji.Move.PARRY) {
            did(p, Trials.Kind.PARRY, 1);
        } else if (m.dodge()) {
            Iterator var3 = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(7.0), vx -> worthy(vx) && vx.getTarget() == p).iterator();
            if (var3.hasNext()) {
                Mob v = (Mob)var3.next();
                did(p, Trials.Kind.DODGE, 1);
            }
        }
    }

    static int grant(ServerPlayer p, boolean all) {
        for (int b = 1; b < LADDER.length; b++) {
            CompoundTag t = tag(p, b);
            t.putInt("rank", all ? top(b) : 0);
            t.remove("steps");
        }

        Combat c = Combat.players.get(p);
        if (c != null && c.bound != 0) {
            send(p, c.bound);
            c.sync(p);
        }

        return 1;
    }

    private static int state(ServerPlayer p, int bound) {
        return (bound * 31 + rank(p, bound)) * 31 + Arrays.hashCode(tag(p, bound).getIntArray("steps"));
    }

    static void send(ServerPlayer p, int bound) {
        SENT.put(p.getUUID(), p.tickCount);
        KNOWN.put(p.getUUID(), state(p, bound));
        int f = next(bound, rank(p, bound));
        Denji.NET
            .send(
                PacketDistributor.PLAYER.with(() -> p),
                new Trials.Note(bound, f, f == 0 ? new int[0] : Arrays.copyOf(tag(p, bound).getIntArray("steps"), OF.get(f).length))
            );
    }

    static Component heading(int f) {
        return title(f);
    }

    static int[] needs(int f) {
        Trials.Step[] s = OF.get(f);
        return s == null ? new int[0] : Arrays.stream(s).mapToInt(Trials.Step::need).toArray();
    }

    static {
        put(2, Trials.Kind.SLAY, 12, Trials.Kind.REBIRTH, 1);
        put(3, Trials.Kind.SLAY, 60, Trials.Kind.BIG, 8, Trials.Kind.RIVAL, 3, Trials.Kind.REBIRTH, 1);
        put(12, Trials.Kind.SLAY, 15, Trials.Kind.UNDEAD, 8);
        put(13, Trials.Kind.DODGE, 15, Trials.Kind.PARRY, 5, Trials.Kind.BIG, 3);
        put(14, Trials.Kind.STILL, 60, Trials.Kind.STREAK, 20, Trials.Kind.RIVAL, 1);
        put(15, Trials.Kind.NIGH, 6, Trials.Kind.UNDEAD, 25, Trials.Kind.HURT, 80);
        put(16, Trials.Kind.RIVAL, 2, Trials.Kind.REBIRTH, 1);
        put(17, Trials.Kind.STILL, 180, Trials.Kind.STREAK, 30, Trials.Kind.BIG, 12);
        put(18, Trials.Kind.RIVAL, 3, Trials.Kind.BOSS, 1, Trials.Kind.FINISH, 6);
        put(19, Trials.Kind.SLAY, 40, Trials.Kind.RUN, 1500);
        put(20, Trials.Kind.PARRY, 20, Trials.Kind.HURT, 120, Trials.Kind.RIVAL, 2);
        put(21, Trials.Kind.HIGH, 90, Trials.Kind.SLAY, 60, Trials.Kind.STAR, 1);
        put(22, Trials.Kind.NIGH, 12, Trials.Kind.UNDEAD, 50, Trials.Kind.RIVAL, 3);
        put(23, Trials.Kind.BOSS, 1, Trials.Kind.STREAK, 40, Trials.Kind.RIVAL, 4);
        put(24, Trials.Kind.BOSS, 2, Trials.Kind.FINISH, 15, Trials.Kind.REBIRTH, 1);
        put(32, Trials.Kind.STREAK, 15, Trials.Kind.PARRY, 8);
        put(33, Trials.Kind.NIGHT, 90, Trials.Kind.FINISH, 6, Trials.Kind.RIVAL, 3);
        put(42, Trials.Kind.SLAY, 20, Trials.Kind.RIVAL, 1);
        put(43, Trials.Kind.NIGHT, 60, Trials.Kind.ENDER, 10);
        put(44, Trials.Kind.PARRY, 15, Trials.Kind.STREAK, 25);
        put(45, Trials.Kind.EYE, 8, Trials.Kind.HURT, 100);
        put(46, Trials.Kind.NIGH, 8, Trials.Kind.BIG, 10, Trials.Kind.STILL, 90);
        put(47, Trials.Kind.HIGH, 120, Trials.Kind.RIVAL, 3, Trials.Kind.FINISH, 8);
        put(48, Trials.Kind.STAR, 1, Trials.Kind.REBIRTH, 1);
        put(49, Trials.Kind.DEEP, 240, Trials.Kind.HURT, 250, Trials.Kind.RIVAL, 5);
        put(52, Trials.Kind.RUN, 1200, Trials.Kind.STREAK, 12);
        put(53, Trials.Kind.BIG, 5, Trials.Kind.SLAY, 30);
        put(54, Trials.Kind.UNDEAD, 40, Trials.Kind.NIGHT, 60);
        put(51, Trials.Kind.STILL, 120, Trials.Kind.DODGE, 20, Trials.Kind.PARRY, 15);
        put(55, Trials.Kind.BIG, 12, Trials.Kind.PARRY, 20, Trials.Kind.RIVAL, 2);
        put(57, Trials.Kind.DODGE, 40, Trials.Kind.STREAK, 30, Trials.Kind.RIVAL, 3);
        put(56, Trials.Kind.HURT, 200, Trials.Kind.FINISH, 8);
        put(58, Trials.Kind.RIVAL, 5, Trials.Kind.HURT, 200, Trials.Kind.REBIRTH, 1);
        put(59, Trials.Kind.BOSS, 1, Trials.Kind.FINISH, 12, Trials.Kind.STREAK, 35);
        put(61, Trials.Kind.COLD, 180, Trials.Kind.SLAY, 40, Trials.Kind.PARRY, 15);
        put(62, Trials.Kind.DEEP, 240, Trials.Kind.NIGH, 10, Trials.Kind.RIVAL, 5);
        put(71, Trials.Kind.SLAY, 6, Trials.Kind.REBIRTH, 1);
        put(72, Trials.Kind.RUN, 2500, Trials.Kind.SLAY, 30);
        put(73, Trials.Kind.BIG, 5, Trials.Kind.STREAK, 20);
        put(74, Trials.Kind.UNDEAD, 50, Trials.Kind.RIVAL, 1);
        put(75, Trials.Kind.COLDKILL, 25, Trials.Kind.COLD, 60);
        put(76, Trials.Kind.NETHERKILL, 50, Trials.Kind.BIG, 10);
        put(77, Trials.Kind.RIVAL, 3, Trials.Kind.FINISH, 8);
        put(78, Trials.Kind.BOSS, 1, Trials.Kind.REBIRTH, 1);
        put(79, Trials.Kind.SLAY, 150, Trials.Kind.RIVAL, 4, Trials.Kind.BOSS, 1);
        put(81, Trials.Kind.HURT, 300, Trials.Kind.RIVAL, 5, Trials.Kind.STAR, 1);
        put(82, Trials.Kind.END, 180, Trials.Kind.BOSS, 2);
        put(64, Trials.Kind.HURT, 60, Trials.Kind.SLAY, 25);
        put(65, Trials.Kind.BIG, 6, Trials.Kind.STREAK, 20);
        put(66, Trials.Kind.NIGH, 8, Trials.Kind.PARRY, 20, Trials.Kind.RIVAL, 2);
        put(67, Trials.Kind.HIGH, 150, Trials.Kind.STREAK, 35, Trials.Kind.FINISH, 8);
        put(68, Trials.Kind.END, 180, Trials.Kind.BOSS, 1, Trials.Kind.RIVAL, 5);
        put(91, Trials.Kind.SLAY, 25, Trials.Kind.DODGE, 15);
        put(92, Trials.Kind.HURT, 100, Trials.Kind.NIGH, 6);
        put(93, Trials.Kind.PARRY, 20, Trials.Kind.STREAK, 25, Trials.Kind.RIVAL, 1);
        put(94, Trials.Kind.BIG, 12, Trials.Kind.REBIRTH, 1);
        put(95, Trials.Kind.HURT, 200, Trials.Kind.RIVAL, 3, Trials.Kind.SLAY, 80);
        put(96, Trials.Kind.SKY, 20, Trials.Kind.HIGH, 120, Trials.Kind.RIVAL, 4);
        put(97, Trials.Kind.BOSS, 1, Trials.Kind.RIVAL, 5, Trials.Kind.REBIRTH, 1);
        put(99, Trials.Kind.SLAY, 5, Trials.Kind.RUN, 80);
        put(100, Trials.Kind.DODGE, 4, Trials.Kind.SLAY, 10);
        put(101, Trials.Kind.STREAK, 7, Trials.Kind.PARRY, 4);
        put(102, Trials.Kind.RUN, 240, Trials.Kind.DODGE, 8);
        put(103, Trials.Kind.SLAY, 18, Trials.Kind.FINISH, 3);
        put(104, Trials.Kind.SKY, 4, Trials.Kind.STREAK, 12);
        put(105, Trials.Kind.NIGH, 4, Trials.Kind.PARRY, 8);
        put(106, Trials.Kind.BIG, 3, Trials.Kind.SLAY, 30);
        put(107, Trials.Kind.BOSS, 1, Trials.Kind.FINISH, 6);
    }

    static enum Kind {
        SLAY,
        UNDEAD,
        ENDER,
        BIG,
        BOSS,
        RIVAL,
        NETHERKILL,
        COLDKILL,
        SKY,
        NIGH,
        FINISH,
        PARRY,
        DODGE,
        STREAK,
        HURT,
        RUN,
        STILL,
        HIGH,
        DEEP,
        COLD,
        NIGHT,
        END,
        EYE,
        STAR,
        REBIRTH;

        private Kind() {
        }
    }

    static record Note(int bound, int form, int[] steps) {
        static Trials.Note mine = new Trials.Note(0, 0, new int[0]);

        void write(FriendlyByteBuf b) {
            b.writeByte(this.bound);
            b.writeByte(this.form);
            b.writeVarIntArray(this.steps);
        }

        static Trials.Note read(FriendlyByteBuf b) {
            return new Trials.Note(b.readByte(), b.readByte(), b.readVarIntArray(16));
        }

        static void accept(Trials.Note n, Supplier<Context> c) {
            c.get().enqueueWork(() -> mine = n);
            c.get().setPacketHandled(true);
        }

        List<Component> lines() {
            List<Component> out = new ArrayList<>();
            Trials.Step[] s = Trials.OF.get(this.form);
            if (s == null) {
                return out;
            } else {
                for (int i = 0; i < s.length; i++) {
                    int have = i < this.steps.length ? this.steps[i] : 0;
                    out.add(
                        Component.translatable("trial." + s[i].kind.name().toLowerCase(Locale.ROOT), new Object[]{have, s[i].need})
                            .withStyle(have >= s[i].need ? ChatFormatting.GREEN : ChatFormatting.WHITE)
                    );
                }

                return out;
            }
        }
    }

    static record Step(Trials.Kind kind, int need) {
    }
}
