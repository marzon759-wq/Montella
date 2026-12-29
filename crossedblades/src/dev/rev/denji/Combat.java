package dev.rev.denji;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class Combat {
    static final Map<ServerPlayer, Combat> players = new WeakHashMap<>();
    Denji.Move move = Denji.Move.IDLE;
    int form;
    int age;
    int blood;
    int chain;
    int nextReset;
    int safeUntil;
    int target = -1;
    int lastInput = -1;
    boolean queued;
    int drive;
    int finisherReady;
    int lastDrive = -10;
    int clashUntil;
    int parriedUntil;
    int guardUntil;
    int parryReady;
    int energy = 100;
    int nextForm;
    int savedForm = 12;
    int lastDuel = -300;
    int lastReward = -20;
    int masterySeen = -1;
    int airSteps;
    int airReady;
    int blutReady;
    Denji.Key next;
    int nextAt;
    UUID chase;
    int chaseUntil;
    int finish;
    int mark = -1;
    int hunted = -1;
    int lostSight;
    Vec3 path;
    Vec3 pushed = Vec3.ZERO;
    Vec3 shotOrigin;
    Vec3 shotAim;
    double rangeLimit;
    Signature art;
    int styleReady;
    int bound;
    int prismForm = 31;
    int orbitForm = 41;
    int wardUntil = -1;
    final Map<UUID, Integer> hypnotized = new HashMap<>();
    float absorbedPressure;
    boolean parryUsed;
    int guardAt;
    int counterUntil = -1;
    int lastInputWasGuard = -1;
    static final AttributeModifier SPRINT = new AttributeModifier(
        UUID.fromString("12ae4b50-63c0-4dd4-b40a-f2d267052a92"), "Denji sprint", 0.445, Operation.MULTIPLY_TOTAL
    );
    static final Denji.Move[] COMBO = new Denji.Move[]{Denji.Move.SLASH1, Denji.Move.SLASH2, Denji.Move.SLASH3, Denji.Move.SLASH4, Denji.Move.SLASH5};
    final int[] readyAt = new int[CombatBar.SIZE];
    final Set<Integer> struck = new HashSet<>();
    Vec3 facing = Vec3.ZERO;
    static final String LINKS = "CrossedBladesLinks";
    static final String SELECTED = "CrossedBladesSelected";
    int lastSwitch = -20;
    int lockId = -1;
    int obscured;
    UUID lockUUID;
    UUID finishId;
    int lastImpact = -100;
    UUID pursued = new UUID(0L, 0L);
    int pursuitFrom;
    int pursuitUntil = -1;
    int pursuitReady;
    int pursuits;
    int thrownAt = -1;
    int techUntil = -1;
    int groundedUntil = -1;
    int techBuffer = -100;
    Denji.Key techKey = Denji.Key.DODGE_BACK;
    int untouchable = -1;
    boolean held;
    int lastGuard = -100;
    int streak;
    int streakAt = -100;
    static final AttributeModifier STRIDE = new AttributeModifier(
        UUID.fromString("5a1f6d0e-2c57-4b8c-9d1b-7a7f0b6f2c11"), "Denji stride", 0.55, Operation.ADDITION
    );
    static final List<Combat.Bolt> BOLTS = new ArrayList<>();
    int wish = -1;

    public Combat() {
    }

    static int current(ServerPlayer var0) {
        Combat var1 = players.get(var0);
        return var1 != null && var1.bound != 0 ? var1.form : 0;
    }

    void gain(ServerPlayer var1, int var2) {
        if (this.move != Denji.Move.EXECUTION
            && this.move != Denji.Move.AWAKEN
            && this.move != Denji.Move.OVERDRIVE
            && var1.tickCount - this.lastDrive >= 3
            && this.drive < 100) {
            this.drive = Math.min(100, this.drive + var2);
            this.lastDrive = var1.tickCount;
            Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), this.state(var1));
        }
    }

    boolean orbit() {
        return Nine.is(this.form);
    }

    void focus(ServerPlayer var1, int var2) {
        if (!Mori.active(this)) {
            if (Garou.is(this.form)) {
                Garou.earn(var1, var2);
            } else if (Wang.is(this.form)) {
                Wang.earn(var1, var2);
            } else if (Sung.is(this.form)) {
                Sung.earn(var1, var2);
            } else if (Jin.is(this.form)) {
                Jin.earn(var1, var2);
            } else if (Luffy.is(this.form)) {
                Luffy.earn(var1, var2);
            } else {
                if (this.orbit()) {
                    Nine.reward(var1, var2);
                } else {
                    Mirror.reward(var1, var2);
                }
            }
        }
    }

    boolean mirror() {
        if (Sung.is(this.form)) {
            return true;
        } else {
            return Jin.is(this.form) ? true : Luffy.is(this.form) || Mirror.is(this.form);
        }
    }

    boolean ichi() {
        return Ichigo.is(this.form);
    }

    int mastery(ServerPlayer var1) {
        return Trials.rank(var1, this.bound);
    }

    void sprint(ServerPlayer var1) {
        AttributeInstance step = var1.getAttribute((Attribute)ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) {
            boolean wide = this.bound != 0 && this.form != 0 && !var1.isCrouching() && !var1.isPassenger();
            if (wide && !step.hasModifier(STRIDE)) {
                step.addTransientModifier(STRIDE);
            } else if (!wide && step.hasModifier(STRIDE)) {
                step.removeModifier(STRIDE.getId());
            }
        }

        AttributeInstance var2 = var1.getAttribute(Attributes.MOVEMENT_SPEED);
        if (var2 != null) {
            boolean var3 = Ichigo.armed(this.form)
                && Ichigo.speed(this.form) > 0.0
                && var1.isSprinting()
                && this.move == Denji.Move.IDLE
                && !var1.isCrouching()
                && !var1.isInWaterOrBubble()
                && !var1.isPassenger()
                && !var1.getAbilities().flying
                && !var1.isFallFlying()
                && !var1.isSpectator()
                && var1.isAlive();
            AttributeModifier var4 = var2.getModifier(SPRINT.getId());
            if (var4 != null && (!var3 || var4.getAmount() != Ichigo.speed(this.form))) {
                var2.removeModifier(SPRINT.getId());
                var4 = null;
            }

            if (var3 && var4 == null) {
                var2.addTransientModifier(Ichigo.speedModifier(this.form));
            }
        }
    }

    Denji.State state(ServerPlayer var1) {
        int[] var2 = new int[CombatBar.SIZE];

        for (int var3 = 0; var3 < var2.length; var3++) {
            var2[var3] = Math.max(0, this.readyAt[var3] - var1.tickCount);
        }

        return new Denji.State(
            var1.getId(),
            this.form,
            this.move,
            this.age,
            this.blood,
            this.target,
            Math.max(0, this.counterUntil - var1.tickCount),
            this.mastery(var1),
            this.energy,
            var1.isCreative() ? 100 : this.drive,
            Math.max(0, this.finisherReady - var1.tickCount),
            var2
        );
    }

    void sync(ServerPlayer var1) {
        if (!Garou.simulated(this)) {
            Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var1), this.state(var1));
        }
    }

    @SubscribeEvent
    public static void tracking(StartTracking var0) {
        if (var0.getEntity() instanceof ServerPlayer var1 && var0.getTarget() instanceof ServerPlayer var2) {
            Combat var5 = players.get(var2);
            if (var5 != null) {
                Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), var5.state(var2));
            }
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerChangedDimensionEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1 && players.containsKey(var1)) {
            Combat var3 = players.get(var1);
            var3.deactivate(var1);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerRespawnEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1) {
            players.remove(var1);
            Combat var3 = players.computeIfAbsent(var1, var0x -> new Combat());
            var3.sync(var1);
        }
    }

    @SubscribeEvent
    public static void leave(PlayerLoggedOutEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1) {
            players.remove(var1);
        }
    }

    @SubscribeEvent
    public static void command(RegisterCommandsEvent var0) {
        LiteralArgumentBuilder var1 = Commands.literal("denji");

        for (Denji.Key var5 : new Denji.Key[]{
            Denji.Key.START,
            Denji.Key.SLASH,
            Denji.Key.DASH,
            Denji.Key.CYCLONE,
            Denji.Key.DIVE,
            Denji.Key.RIP,
            Denji.Key.HOOK,
            Denji.Key.GUARD,
            Denji.Key.RELEASE,
            Denji.Key.SMASH,
            Denji.Key.DODGE,
            Denji.Key.DODGE_LEFT,
            Denji.Key.DODGE_RIGHT,
            Denji.Key.DODGE_FORWARD,
            Denji.Key.DODGE_BACK,
            Denji.Key.HUMAN,
            Denji.Key.HYBRID,
            Denji.Key.LUNGE,
            Denji.Key.FLURRY,
            Denji.Key.SIGNATURE,
            Denji.Key.ULTIMATE
        }) {
            String var6 = var5 == Denji.Key.START ? "transform" : var5.name().toLowerCase(Locale.ROOT);
            Denji.Key var7 = var5 == Denji.Key.CYCLONE ? Denji.Key.RIP : (var5 == Denji.Key.RIP ? Denji.Key.FLURRY : var5);
            var1.then(Commands.literal(var6).executes(var1x -> {
                input(((CommandSourceStack)var1x.getSource()).getPlayerOrException(), var7);
                return 1;
            }));
        }

        var1.then(Commands.literal("throw").executes(var0x -> {
            input(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), Denji.Key.CYCLONE);
            return 1;
        }));
        var1.then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("forms").requires(x -> x.hasPermission(2)))
                    .then(Commands.literal("unlock").executes(x -> Trials.grant(((CommandSourceStack)x.getSource()).getPlayerOrException(), true))))
                .then(Commands.literal("reset").executes(x -> Trials.grant(((CommandSourceStack)x.getSource()).getPlayerOrException(), false)))
        );
        var1.then(Commands.literal("apex").executes(var0x -> {
            input(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), Denji.Key.AWAKEN);
            return 1;
        }));
        var1.then(Commands.literal("execution").executes(var0x -> {
            input(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), Denji.Key.EXECUTION);
            return 1;
        }));
        var0.getDispatcher().register(var1);
        var0.getDispatcher()
            .register(
                (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ichigo")
                                .executes(var0x -> {
                                    ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                                    if (!knows(var1x, 2)) {
                                        hint(var1x);
                                        return 0;
                                    } else {
                                        Combat var2 = players.computeIfAbsent(var1x, var0xx -> new Combat());
                                        if (var2.bound != 2) {
                                            var2.activate(var1x, 2);
                                        }

                                        return 1;
                                    }
                                }))
                            .then(Commands.literal("signature").executes(var0x -> {
                                input(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), Denji.Key.SIGNATURE);
                                return 1;
                            })))
                        .then(Commands.literal("form").then(Commands.argument("id", IntegerArgumentType.integer(11, 24)).executes(var0x -> {
                            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                            int var2 = IntegerArgumentType.getInteger(var0x, "id");
                            if (!knows(var1x, 2)) {
                                hint(var1x);
                                return 0;
                            } else {
                                Combat var3 = players.computeIfAbsent(var1x, var0xx -> new Combat());
                                if (var3.bound != 2) {
                                    var3.activate(var1x, 2);
                                }

                                if (!((CommandSourceStack)var0x.getSource()).hasPermission(2) && !var1x.isCreative()) {
                                    var3.change(var1x, var2);
                                    return 1;
                                } else {
                                    var3.clearAction();
                                    if (var1x.isCreative()) {
                                        var3.readyAt[10] = 0;
                                    }

                                    var3.choose(var1x, var2);
                                    return 1;
                                }
                            }
                        }))))
                    .then(Commands.literal("off").executes(var0x -> {
                        input(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), Denji.Key.OFF);
                        return 1;
                    }))
            );
        LiteralArgumentBuilder var8 = Commands.literal("duel");
        var8.then(Commands.literal("stop").executes(var0x -> {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
            List<Rival> var2 = var1x.level().getEntitiesOfClass(Rival.class, var1x.getBoundingBox().inflate(68.0), var1xxx -> var1xxx.ownedBy(var1x));
            var2.forEach(Entity::discard);
            return var2.size();
        }));
        var8.then(Commands.literal("apex").executes(var0x -> summon(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), 3)));
        var8.then(Commands.literal("denji").executes(var0x -> summon(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), 2)));
        var8.then(
            ((LiteralArgumentBuilder)Commands.literal("ichigo").executes(var0x -> summon(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), 13)))
                .then(
                    Commands.argument("id", IntegerArgumentType.integer(11, 24))
                        .executes(var0x -> summon(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(var0x, "id")))
                )
        );
        var0.getDispatcher().register(var8);
    }

    static int summon(ServerPlayer var0, int var1) {
        Combat var2 = players.computeIfAbsent(var0, var0x -> new Combat());
        if (!var0.isAlive() || var0.isSpectator() || var0.tickCount - var2.lastDuel < 40) {
            return 0;
        } else if (Rival.spawn(var0, var1) == null) {
            var0.displayClientMessage(Component.translatable("ichi.no_space"), true);
            return 0;
        } else {
            var2.lastDuel = var0.tickCount;
            return 1;
        }
    }

    static void hint(ServerPlayer var0) {
        var0.displayClientMessage(Component.translatable("relic.hint"), true);
    }

    void clearAction() {
        this.hypnotized.clear();
        this.move = Denji.Move.IDLE;
        this.age = 0;
        this.chain = 0;
        this.queued = false;
        this.target = -1;
        this.nextForm = 0;
        this.counterUntil = -1;
        this.wardUntil = -1;
        this.guardUntil = -1;
        this.guardAt = -1;
        this.safeUntil = -1;
        this.parryUsed = true;
        this.lastInput = -1;
        this.next = null;
        this.chase = null;
        this.finish = 0;
        this.shotOrigin = null;
        this.shotAim = null;
        this.art = null;
        this.struck.clear();
        this.facing = Vec3.ZERO;
    }

    static boolean knows(ServerPlayer var0, int var1) {
        return var1 >= 1 && var1 <= 10 && (Ichigo.progress(var0).getInt("CrossedBladesLinks") & 1 << var1) != 0;
    }

    static boolean useRelic(ServerPlayer var0, ItemStack var1) {
        if (var0.isAlive() && !var0.isSpectator() && !var0.isSleeping() && !var0.isPassenger() && !var0.isFallFlying() && var0.getMainHandItem() == var1) {
            int var2 = Relics.held(var0);
            if (var2 == 0) {
                return false;
            } else {
                Combat var3 = players.computeIfAbsent(var0, var0x -> new Combat());
                if ((var3.bound != var2 || var3.form == 0) && var3.move == Denji.Move.IDLE) {
                    CompoundTag var4 = Ichigo.progress(var0);
                    var4.putInt("CrossedBladesLinks", var4.getInt("CrossedBladesLinks") | 1 << var2);
                    var4.putInt("CrossedBladesSelected", var2);
                    var1.shrink(1);
                    var0.getInventory().setChanged();
                    var3.activate(var0, var2);
                    var0.displayClientMessage(Component.translatable("relic.bound14"), true);
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    void deactivate(ServerPlayer var1) {
        Sung.off(this, var1);
        this.clearAction();
        this.bound = 0;
        this.form = 0;
        this.unlock(var1);
        this.sprint(var1);
        this.sync(var1);
    }

    void align(ServerPlayer var1) {
        if (this.bound != 0 && (var1.isSpectator() || !var1.isAlive() || !knows(var1, this.bound))) {
            this.deactivate(var1);
        }
    }

    void activate(ServerPlayer var1, int var2) {
        if (Mori.linked(var2)) {
            Mori.activate(this, var1);
        } else if (var2 == 9) {
            Garou.activate(this, var1);
        } else if (var2 == 8) {
            Wang.activate(this, var1);
        } else if (Sung.link(var2)) {
            Sung.activate(this, var1);
        } else if (Jin.isLink(var2)) {
            Jin.activate(this, var1);
        } else if (var2 == 5) {
            Luffy.activate(this, var1);
        } else {
            if (knows(var1, var2) && !var1.isPassenger() && !var1.isFallFlying()) {
                this.clearAction();
                this.bound = var2;
                this.form = 0;
                this.sprint(var1);
                this.lastSwitch = var1.tickCount;
                if (var2 == 4) {
                    this.form = 41;
                    this.nextForm = Math.min(this.orbitForm, Nine.last(Nine.mastery(var1)));
                    this.begin(var1, Denji.Move.SHIFT);
                } else if (var2 == 3) {
                    this.form = 31;
                    this.nextForm = Math.min(this.prismForm, Mirror.last(Mirror.mastery(var1)));
                    this.begin(var1, Denji.Move.SHIFT);
                } else if (var2 == 1) {
                    this.form = 1;
                    this.begin(var1, Denji.Move.TRANSFORM);
                } else {
                    int var3 = Math.min(this.savedForm, Ichigo.unlocked(Ichigo.mastery(var1)));
                    this.form = 11;
                    this.nextForm = var3;
                    this.begin(var1, Denji.Move.SHIFT);
                }
            }
        }
    }

    void choose(ServerPlayer var1, int var2) {
        this.form = var2;
        this.chain = 0;
        this.counterUntil = -1;
        this.queued = false;
        this.target = -1;
        this.age = 0;
        this.nextForm = 0;
        if (this.ichi()) {
            this.savedForm = this.form;
        }

        this.sprint(var1);
        this.sync(var1);
    }

    void change(ServerPlayer var1, int var2) {
        if (this.ichi() && Ichigo.is(var2) && var2 != this.form && this.move == Denji.Move.IDLE && !var1.isPassenger() && !var1.isFallFlying()) {
            int var3 = this.mastery(var1);
            if (var3 < Ichigo.required(var2)) {
                var1.displayClientMessage(Component.translatable("ichi.locked", new Object[]{Ichigo.name(var2), var3, Ichigo.required(var2)}), true);
            } else {
                this.nextForm = var2;
                this.chain = 0;
                this.counterUntil = -1;
                this.begin(var1, Denji.Move.SHIFT);
            }
        }
    }

    static void input(ServerPlayer var0, Denji.Key var1) {
        var1 = Trials.gate(var0, players.get(var0), var1);
        if (var1 != null) {
            if (!Sung.change(var0, var1)) {
                if (!Jin.change(var0, var1)) {
                    if (!Luffy.change(var0, var1)) {
                        if (Saga.busy(var0)) {
                            Combat held = players.get(var0);
                            if (held != null && held.bound != 0) {
                                Saga.answer(var0, var1);
                            }
                        } else {
                            if (var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && !var0.isSleeping()) {
                                Combat var2 = players.computeIfAbsent(var0, var0x -> new Combat());
                                var2.align(var0);
                                if (var1 == Denji.Key.OFF) {
                                    if (var2.bound != 0) {
                                        var2.deactivate(var0);
                                    }
                                } else if (var1 == Denji.Key.NEXT_LINK) {
                                    if (var2.move == Denji.Move.IDLE && var0.tickCount - var2.lastSwitch >= 12 && !var0.isPassenger() && !var0.isFallFlying()) {
                                        int var6 = Ichigo.progress(var0).getInt("CrossedBladesSelected");

                                        for (int var4 = 1; var4 <= 10; var4++) {
                                            int var5 = 1 + Math.floorMod(var6 - 1 + var4, 10);
                                            if (knows(var0, var5)) {
                                                if (var5 == var2.bound) {
                                                    return;
                                                }

                                                Ichigo.progress(var0).putInt("CrossedBladesSelected", var5);
                                                if (var2.bound != 0) {
                                                    var2.deactivate(var0);
                                                }

                                                var2.activate(var0, var5);
                                                return;
                                            }
                                        }

                                        hint(var0);
                                    }
                                } else if (var2.bound == 0) {
                                    if (var1 == Denji.Key.START) {
                                        int var3 = Ichigo.progress(var0).getInt("CrossedBladesSelected");
                                        if (knows(var0, var3)) {
                                            if (var0.tickCount - var2.lastSwitch >= 10) {
                                                var2.activate(var0, var3);
                                            }

                                            return;
                                        }
                                    }

                                    if (var1 == Denji.Key.START
                                        || var1 == Denji.Key.BACK
                                        || var1 == Denji.Key.ICHIGO
                                        || var1 == Denji.Key.SKIN
                                        || var1 == Denji.Key.HYBRID
                                        || var1 == Denji.Key.HUMAN) {
                                        hint(var0);
                                    }
                                } else if (var1 != Denji.Key.ICHIGO
                                    && var1 != Denji.Key.SKIN
                                    && var1 != Denji.Key.OFF
                                    && var1 != Denji.Key.FORMS
                                    && (var2.bound == 1 || var1 != Denji.Key.HUMAN && var1 != Denji.Key.HYBRID && var1 != Denji.Key.AWAKEN)
                                    && (var2.bound == 4 || !var1.name().startsWith("ORBIT_"))
                                    && (var2.bound == 3 || !var1.name().startsWith("PRISM_"))
                                    && (var2.bound == 2 || !var1.name().startsWith("FORM_"))) {
                                    if (var1 == Denji.Key.RELEASE) {
                                        var2.held = false;
                                        if (var2.move == Denji.Move.GUARD) {
                                            var2.move = Denji.Move.IDLE;
                                            var2.age = 0;
                                            var2.sync(var0);
                                        }
                                    } else if (var2.lastInput != var0.tickCount || var2.lastInputWasGuard == var0.tickCount && var1 != Denji.Key.GUARD) {
                                        var2.lastInputWasGuard = var1 == Denji.Key.GUARD ? var0.tickCount : -1;
                                        var2.lastInput = var0.tickCount;
                                        var2.handle(var0, var1);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    void handle(ServerPlayer var1, Denji.Key var2) {
        if (!Wang.still(var1)) {
            if (!Sung.exchange(this, var1, var2)) {
                boolean fresh = true;
                if (var2 == Denji.Key.GUARD) {
                    fresh = !this.held || var1.tickCount - this.lastGuard > 12;
                    this.held = true;
                    this.lastGuard = var1.tickCount;
                }

                if (var2.name().startsWith("DODGE")) {
                    this.techKey = var2 == Denji.Key.DODGE ? Denji.Key.DODGE_BACK : var2;
                    if (var1.tickCount < this.techUntil && this.tech(var1)) {
                        return;
                    }

                    if (Flow.escape(this, var1)) {
                        return;
                    }

                    if (this.thrownAt >= 0) {
                        this.techBuffer = var1.tickCount;
                        return;
                    }

                    if (this.move == Denji.Move.PARRY && this.age >= 2 && var1.onGround() && var1.tickCount >= this.readyAt[6]) {
                        this.move = Denji.Move.IDLE;
                        this.queued = false;
                    }
                }

                if (var2 == Denji.Key.GUARD && fresh && (this.move == Denji.Move.PARRY && this.age >= 1 || this.move == Denji.Move.COUNTER && this.age >= 9)
                    || this.move.dodge() && this.age >= 6 && (var2 == Denji.Key.SLASH || var2 == Denji.Key.GUARD && fresh)) {
                    this.move = Denji.Move.IDLE;
                    this.age = 0;
                    this.queued = false;
                }

                if (!Flow.hold(this, var1, var2)) {
                    if (var2 == Denji.Key.AIR) {
                        if ((this.ichi() || this.mirror())
                            && this.form >= 12
                            && var1.tickCount >= this.airReady
                            && !var1.onGround()
                            && this.move == Denji.Move.IDLE
                            && !var1.isPassenger()
                            && !var1.isFallFlying()
                            && !var1.isInWaterOrBubble()
                            && !var1.getAbilities().flying
                            && this.airSteps
                                < (this.mirror() ? (this.form == 47 ? 3 : (this.form != 42 && this.form != 32 ? 1 : 2)) : (this.form < 14 ? 1 : 2))) {
                            this.airSteps++;
                            this.airReady = var1.tickCount + 5;
                            Vec3 var8 = Vec3.directionFromRotation(0.0F, var1.getYRot());
                            Vec3 var15 = var1.getDeltaMovement().multiply(0.42, 0.0, 0.42).add(var8.scale(var1.isSprinting() ? 0.41 : 0.15));
                            var1.setDeltaMovement(var15.add(0.0, 0.53, 0.0));
                            var1.hurtMarked = true;
                            this.safeUntil = var1.tickCount + 28;
                            var1.fallDistance = 0.0F;
                            var1.level()
                                .playSound(
                                    null,
                                    var1.getX(),
                                    var1.getY(),
                                    var1.getZ(),
                                    Ichigo.sound(this.form, "dodge"),
                                    SoundSource.PLAYERS,
                                    0.55F,
                                    1.27F
                                );

                            for (int var17 = 0; var17 < 14; var17++) {
                                double var18 = (double)var17 * Math.PI / 7.0;
                                var1.serverLevel()
                                    .sendParticles(
                                        ParticleTypes.END_ROD,
                                        var1.getX() + Math.sin(var18) * 0.49,
                                        var1.getY() + 0.04,
                                        var1.getZ() + Math.cos(var18) * 0.49,
                                        1,
                                        0.0,
                                        0.01,
                                        0.0,
                                        0.015
                                    );
                            }
                        }
                    } else if (var2 == Denji.Key.SLASH && this.pursue(var1)) {
                        this.queued = false;
                    } else if (var1.tickCount >= this.parriedUntil || var2 == Denji.Key.GUARD || var2.name().startsWith("DODGE")) {
                        boolean var3 = var2.name().startsWith("DODGE");
                        if (var3) {
                            int var14 = 6;
                            if (Ichigo.armed(this.form)
                                && !var1.isPassenger()
                                && !var1.isFallFlying()
                                && !var1.isInWaterOrBubble()
                                && var1.tickCount >= this.readyAt[var14]
                                && (var1.onGround() || var1.getAbilities().flying || Flow.aloft(this, var1))
                                && (
                                    this.move == Denji.Move.IDLE
                                        || this.move == Denji.Move.GUARD
                                        || this.move.clip.startsWith("slash") && this.age >= this.touch() + 1
                                )) {
                                Denji.Move var16 = var2 == Denji.Key.DODGE ? Denji.Move.DODGE_BACK : Denji.Move.valueOf(var2.name());
                                this.readyAt[var14] = var1.tickCount + CombatBar.cooldown(this.form, var16);
                                this.counterUntil = -1;
                                this.begin(var1, var16);
                            }
                        } else {
                            if (var2 == Denji.Key.GUARD && Ichigo.armed(this.form) && this.move.clip.startsWith("slash") && this.age >= this.touch() + 1) {
                                this.move = Denji.Move.IDLE;
                                this.queued = false;
                            }

                            if (this.move.clip.startsWith("slash")
                                && this.age >= this.touch() + 2
                                && (
                                    var2 == Denji.Key.DASH
                                        || var2 == Denji.Key.SMASH
                                        || var2 == Denji.Key.EXECUTION
                                        || var2 == Denji.Key.FLURRY
                                        || var2 == Denji.Key.SIGNATURE
                                        || var2 == Denji.Key.LUNGE
                                )) {
                                this.queued = false;
                                this.move = Denji.Move.IDLE;
                                this.age = 0;
                                this.sync(var1);
                            }

                            if (this.move == Denji.Move.PARRY && var2 == Denji.Key.SLASH) {
                                this.queued = true;
                            } else {
                                if (this.move == Denji.Move.GUARD) {
                                    if (var2 == Denji.Key.GUARD) {
                                        this.guardUntil = var1.tickCount + 12;
                                        return;
                                    }

                                    if (var2 != Denji.Key.SLASH
                                        && var2 != Denji.Key.START
                                        && var2 != Denji.Key.OFF
                                        && var2 != Denji.Key.SKIN
                                        && var2 != Denji.Key.SMASH
                                        && var2 != Denji.Key.EXECUTION) {
                                        return;
                                    }

                                    this.move = Denji.Move.IDLE;
                                    this.age = 0;
                                    this.sync(var1);
                                }

                                if (this.move != Denji.Move.IDLE) {
                                    if (var2 == Denji.Key.EXECUTION && this.move != Denji.Move.EXECUTION && this.wish < var1.tickCount) {
                                        this.wish = var1.tickCount + 24;
                                    }

                                    if (var2 == Denji.Key.SLASH
                                        && this.age >= this.moveDuration() - 6
                                        && Ichigo.armed(this.form)
                                        && this.move != Denji.Move.REVERT) {
                                        this.queued = true;
                                    }
                                } else if (!var1.isPassenger() && !var1.isFallFlying()) {
                                    if (!this.orbit() || var2 != Denji.Key.START && var2 != Denji.Key.BACK && !var2.name().startsWith("ORBIT_")) {
                                        if (this.orbit()
                                            || !this.mirror()
                                            || var2 != Denji.Key.START && var2 != Denji.Key.BACK && !var2.name().startsWith("PRISM_")) {
                                            if (!this.ichi() || var2 != Denji.Key.START && var2 != Denji.Key.BACK && !var2.name().startsWith("FORM_")) {
                                                if (!this.ichi()
                                                    && !this.mirror()
                                                    && (
                                                        var2 == Denji.Key.START
                                                            || var2 == Denji.Key.BACK
                                                            || var2 == Denji.Key.HUMAN
                                                            || var2 == Denji.Key.HYBRID
                                                            || var2 == Denji.Key.AWAKEN
                                                    )) {
                                                    int var11 = switch (var2) {
                                                        case HUMAN -> 1;
                                                        case HYBRID -> 2;
                                                        case AWAKEN -> 3;
                                                        case BACK -> this.form == 2 ? 1 : 2;
                                                        default -> this.form == 2 ? 3 : 2;
                                                    };
                                                    if (var11 == this.form) {
                                                        return;
                                                    }

                                                    this.chain = 0;
                                                    this.counterUntil = -1;
                                                    if (var11 == 1) {
                                                        this.begin(var1, Denji.Move.REVERT);
                                                        return;
                                                    }

                                                    if (var11 == 2) {
                                                        if (this.form == 1) {
                                                            this.begin(var1, Denji.Move.TRANSFORM);
                                                        } else {
                                                            this.form = 2;
                                                            this.cloud(var1, ParticleTypes.LARGE_SMOKE, 15);
                                                            play(var1, "revert", 0.8F);
                                                            this.sync(var1);
                                                        }

                                                        return;
                                                    }

                                                    if (this.form != 2) {
                                                        var1.displayClientMessage(Component.translatable("relic.hybrid_first"), true);
                                                        return;
                                                    }

                                                    var2 = Denji.Key.ULTIMATE;
                                                }

                                                if (Ichigo.armed(this.form) || this.form == 1 && var2 == Denji.Key.EXECUTION) {
                                                    if (var2 == Denji.Key.EXECUTION) {
                                                        if (var1.tickCount < this.finisherReady) {
                                                            var1.displayClientMessage(
                                                                Component.translatable("v5.wait", new Object[]{(this.finisherReady - var1.tickCount + 19) / 20}),
                                                                true
                                                            );
                                                        } else {
                                                            LivingEntity var13 = this.finishTarget(var1);
                                                            if (var13 == null) {
                                                                var1.displayClientMessage(
                                                                    Component.translatable("finale.denji.aim", new Object[]{Finale.get(this.form).reach()}), true
                                                                );
                                                            } else if (elusive(var13)) {
                                                                if (this.wish < var1.tickCount) {
                                                                    this.wish = var1.tickCount + 60;
                                                                }
                                                            } else if (this.spend(var1, 70)) {
                                                                this.wish = -1;
                                                                this.target = var13.getId();
                                                                this.finishId = var13.getUUID();
                                                                this.chain = 0;
                                                                this.counterUntil = -1;
                                                                this.finisherReady = var1.tickCount + Denji.Move.EXECUTION.cooldown;
                                                                this.lostSight = 0;
                                                                if (!this.film(var1, var13, 0, var1.getRandom().nextInt(4))) {
                                                                    this.begin(var1, Denji.Move.EXECUTION);
                                                                }
                                                            }
                                                        }
                                                    } else if (var2 == Denji.Key.GUARD) {
                                                        this.guardUntil = var1.tickCount + 12;
                                                        this.guardAt = var1.tickCount;
                                                        this.parryUsed = var1.tickCount < this.parryReady || !fresh;
                                                        if (!this.parryUsed) {
                                                            this.parryReady = var1.tickCount + 19;
                                                        }

                                                        this.begin(var1, Denji.Move.GUARD);
                                                    } else if (var2 != Denji.Key.SLASH) {
                                                        int var12 = CombatBar.index(var2);
                                                        if (var12 >= 0 && var1.tickCount >= this.readyAt[var12]) {
                                                            Denji.Move var5 = CombatBar.skill(this.form, var12);
                                                            if (var5 != Denji.Move.IDLE) {
                                                                if (var5 == Denji.Move.HOOK || var5 == Denji.Move.GRIP || Nine.needsAim(this.form, var5)) {
                                                                    this.target = this.acquire(var1);
                                                                    if (this.target < 0) {
                                                                        var1.displayClientMessage(Component.translatable("message.denji.aim"), true);
                                                                        return;
                                                                    }
                                                                }

                                                                int var6 = CombatBar.cost(this.form, var5);
                                                                if (!this.ichi() && !this.mirror()) {
                                                                    if (var6 > 0 && !this.spend(var1, var6)) {
                                                                        return;
                                                                    }
                                                                } else {
                                                                    if (!var1.isCreative() && this.energy < var6) {
                                                                        var1.displayClientMessage(Component.translatable("ichi.low", new Object[]{var6}), true);
                                                                        return;
                                                                    }

                                                                    if (!var1.isCreative()) {
                                                                        this.energy -= var6;
                                                                    }
                                                                }

                                                                this.readyAt[var12] = var1.tickCount + CombatBar.cooldown(this.form, var5);
                                                                this.chain = 0;
                                                                this.counterUntil = -1;
                                                                this.begin(var1, var5);
                                                            }
                                                        }
                                                    } else if (var1.tickCount < this.counterUntil) {
                                                        this.counterUntil = -1;
                                                        this.chain = 0;
                                                        this.begin(var1, Denji.Move.COUNTER);
                                                    } else {
                                                        if (var1.tickCount > this.nextReset) {
                                                            this.chain = 0;
                                                        }

                                                        this.begin(var1, COMBO[this.chain]);
                                                        this.chain = (this.chain + 1) % 5;
                                                        this.nextReset = var1.tickCount + this.move.length + 14;
                                                    }
                                                }
                                            } else {
                                                int var10 = var2 == Denji.Key.START
                                                    ? (this.form == 24 ? 11 : this.form + 1)
                                                    : (
                                                        var2 == Denji.Key.BACK
                                                            ? (this.form == 11 ? Ichigo.unlocked(this.mastery(var1)) : this.form - 1)
                                                            : var2.ordinal() - Denji.Key.FORM_11.ordinal() + 11
                                                    );
                                                this.change(var1, var10);
                                            }
                                        } else {
                                            int var9 = var2 == Denji.Key.START
                                                ? (this.form == 33 ? 31 : this.form + 1)
                                                : (
                                                    var2 == Denji.Key.BACK
                                                        ? (this.form == 31 ? Mirror.last(this.mastery(var1)) : this.form - 1)
                                                        : 31 + var2.ordinal() - Denji.Key.PRISM_31.ordinal()
                                                );
                                            if (Mirror.is(var9) && var9 != this.form) {
                                                if (this.mastery(var1) < Mirror.required(var9)) {
                                                    var1.displayClientMessage(
                                                        Component.translatable(
                                                            "ichi.locked",
                                                            new Object[]{Component.translatable("ichi.mirror." + var9), this.mastery(var1), Mirror.required(var9)}
                                                        ),
                                                        true
                                                    );
                                                } else {
                                                    this.nextForm = var9;
                                                    this.chain = 0;
                                                    this.counterUntil = -1;
                                                    this.begin(var1, Denji.Move.SHIFT);
                                                }
                                            }
                                        }
                                    } else {
                                        int var4 = var2 == Denji.Key.START
                                            ? (this.form == 49 ? 41 : this.form + 1)
                                            : (
                                                var2 == Denji.Key.BACK
                                                    ? (this.form == 41 ? Nine.last(this.mastery(var1)) : this.form - 1)
                                                    : 41 + var2.ordinal() - Denji.Key.ORBIT_41.ordinal()
                                            );
                                        if (Nine.is(var4) && var4 != this.form) {
                                            if (this.mastery(var1) < Nine.required(var4)) {
                                                var1.displayClientMessage(
                                                    Component.translatable(
                                                        "ichi.locked",
                                                        new Object[]{Component.translatable("ichi.mirror." + var4), this.mastery(var1), Nine.required(var4)}
                                                    ),
                                                    true
                                                );
                                            } else {
                                                this.nextForm = var4;
                                                this.chain = 0;
                                                this.counterUntil = -1;
                                                this.begin(var1, Denji.Move.SHIFT);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    boolean spend(ServerPlayer var1, int var2) {
        if (var1.isCreative()) {
            return true;
        } else if (this.drive < var2) {
            var1.displayClientMessage(Component.translatable("v5.low", new Object[]{this.drive, var2}), true);
            return false;
        } else {
            this.drive -= var2;
            return true;
        }
    }

    static void thrown(ServerPlayer p, LivingEntity by) {
        Combat c = players.get(p);
        if (c != null
            && c.bound != 0
            && p.tickCount >= c.groundedUntil
            && Ichigo.armed(c.form)
            && !p.isPassenger()
            && !Saga.busy(p)
            && c.move != Denji.Move.SHIFT
            && c.move != Denji.Move.TRANSFORM
            && c.move != Denji.Move.AWAKEN) {
            c.thrownAt = p.tickCount;
            c.techBuffer = -100;
            c.techUntil = -1;
            c.safeUntil = p.tickCount + 70;
            c.counterUntil = -1;
            c.clearAction();
            c.sync(p);
            Saga.Gap.send(p, by, 4, 60, Vec3.ZERO);
        }
    }

    static void floored(ServerPlayer p, LivingEntity by) {
        Combat c = players.get(p);
        if (c != null && c.bound != 0 && Ichigo.armed(c.form)) {
            c.down(p, by, 15);
        }
    }

    void down(ServerPlayer p, LivingEntity by, int ticks) {
        this.thrownAt = -1;
        this.techUntil = p.tickCount + ticks;
        this.groundedUntil = p.tickCount + ticks + 60;
        this.parriedUntil = Math.max(this.parriedUntil, p.tickCount + ticks - 3);
        if (p.tickCount - this.techBuffer > 6 || !this.tech(p)) {
            p.setDeltaMovement(p.getDeltaMovement().multiply(0.3, 1.0, 0.3));
            p.hurtMarked = true;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks - 2, 5, false, false, false));
            Saga.Gap.send(p, by, 5, ticks, p.position());
        }
    }

    boolean tech(ServerPlayer p) {
        if (!p.isPassenger() && !p.isInWaterOrBubble() && Ichigo.armed(this.form)) {
            this.techUntil = -1;
            this.thrownAt = -1;
            this.techBuffer = -100;
            this.parriedUntil = 0;
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            this.begin(p, Denji.Move.valueOf(this.techKey.name()));
            this.readyAt[6] = p.tickCount + 12;
            this.untouchable = p.tickCount + 8;
            this.counterUntil = p.tickCount + 26;
            this.launch(p, 1.12, 0.06);
            if (this.ichi() || this.mirror()) {
                this.energy = Math.min(100, this.energy + 10);
            }

            this.gain(p, 14);
            this.sync(p);
            Saga.Gap.send(p, null, 6, 10, p.position());
            return true;
        } else {
            return false;
        }
    }

    static boolean helpless(LivingEntity e) {
        if (e instanceof ServerPlayer p && players.get(p) != null && players.get(p).techUntil > p.tickCount) {
            return true;
        }

        return false;
    }

    static void countered(ServerPlayer p, int ticks) {
        Combat c = players.get(p);
        if (c != null) {
            c.clearAction();
            c.begin(p, Denji.Move.PARRY);
            c.parriedUntil = p.tickCount + ticks;
            c.counterUntil = -1;
            c.pursuitUntil = -1;
            c.sync(p);
        }
    }

    static void answered(ServerPlayer p, boolean blade) {
        Combat c = players.get(p);
        if (c != null) {
            c.clearAction();
            c.untouchable = p.tickCount + 12;
            c.safeUntil = p.tickCount + 40;
            if (blade) {
                c.begin(p, Denji.Move.PARRY);
            } else {
                play(p, "dodge", 1.0F);
            }

            c.counterUntil = p.tickCount + 32;
            c.energy = Math.min(100, c.energy + 20);
            c.lastDrive = -10;
            c.gain(p, 25);
            c.sync(p);
        }
    }

    static int incoming(ServerPlayer p, LivingEntity at) {
        Combat c = players.get(p);
        if (c != null && c.move != Denji.Move.IDLE) {
            int when = contactTime(c.move);
            if (Garou.is(c.form)) {
                for (int b : GarouArt.beats(c.form, c.move)) {
                    if (b > c.age) {
                        return faces(p, at) ? b - c.age : -1;
                    }
                }

                return -1;
            } else {
                if (when < 0) {
                    when = switch (c.move) {
                        case HOOK, DASH -> 5;
                        case FLURRY, CYCLONE, RIP -> 4;
                        case GRIP -> 7;
                        case WAVE, SIGNATURE -> 8;
                        case CROSS -> 11;
                        case BURST -> 12;
                        case DIVE, PLUNGE -> 14;
                        case CERO -> 16;
                        case ULTIMATE -> 23;
                        default -> -1;
                    };
                }

                return when > c.age && faces(p, at) ? when - c.age : -1;
            }
        } else {
            return -1;
        }
    }

    static boolean casting(ServerPlayer p) {
        Combat c = players.get(p);
        return c != null && contactTime(c.move) < 0;
    }

    static boolean faces(LivingEntity who, LivingEntity at) {
        return at.position().subtract(who.position()).multiply(1.0, 0.0, 1.0).normalize().dot(Vec3.directionFromRotation(0.0F, who.getYRot())) > 0.3;
    }

    boolean mid(int slack) {
        return this.off() <= slack;
    }

    static boolean clash(Rival r, ServerPlayer p) {
        Combat c = players.get(p);
        return c != null && Ichigo.armed(c.form) && c.mid(2) && faces(p, r) && p.tickCount >= c.clashUntil && r.distanceToSqr(p) < 25.0 && c.cross(p, r);
    }

    boolean cross(ServerPlayer p, Rival r) {
        boolean speak = p.tickCount >= this.clashUntil + 40;
        this.clashUntil = p.tickCount + 14;
        Vec3 way = r.position().subtract(p.position()).multiply(1.0, 0.0, 1.0).normalize();
        Denji.effect(p, r.getId(), p.position().lerp(r.position(), 0.5).add(0.0, 1.25, 0.0), way.add(0.0, 0.5, 0.0), 5);
        if (!this.orbit() && speak) {
            Drama.start(p, this.form, "clash");
        } else {
            play(p, "parry", 0.85F);
        }

        this.queued = false;
        this.begin(p, Denji.Move.PARRY);
        this.counterUntil = -1;
        this.gain(p, 10);
        p.setDeltaMovement(way.scale(-0.42).add(0.0, 0.12, 0.0));
        p.hurtMarked = true;
        this.sync(p);
        GarouArt.clashed(this, p, p.position().lerp(r.position(), 0.5).add(0.0, 1.25, 0.0), way);
        r.crossed();
        return true;
    }

    static boolean cleaves(LivingEntity by, ServerPlayer p) {
        Combat c = players.get(p);
        if (c != null && Ichigo.armed(c.form) && c.mid(3) && faces(p, by)) {
            Vec3 way = by.position().subtract(p.position()).multiply(1.0, 0.0, 1.0).normalize();
            Denji.effect(p, by.getId(), p.position().add(way.scale(1.3)).add(0.0, 1.2, 0.0), way.add(0.0, 0.3, 0.0), 5);
            play(p, "deflect", 0.9F);
            p.setDeltaMovement(way.scale(-0.3).add(0.0, 0.05, 0.0));
            p.hurtMarked = true;
            c.gain(p, 16);
            return true;
        } else {
            return false;
        }
    }

    boolean met(ServerPlayer p, Vec3 a, Vec3 b, double wide, boolean beam) {
        long now = p.level().getGameTime();
        BOLTS.removeIf(xx -> now > xx.until || xx.by.level() != p.level() || xx.by.isRemoved());

        for (Combat.Bolt x : BOLTS) {
            if (x.by != p && this.valid(p, x.by)) {
                for (int i = 0; i <= 12; i++) {
                    Vec3 q = a.lerp(b, (double)i / 12.0);
                    Vec3 d = x.b.subtract(x.a);
                    double k = d.lengthSqr() < 0.01 ? 0.0 : Mth.clamp(q.subtract(x.a).dot(d) / d.lengthSqr(), 0.0, 1.0);
                    if (x.a.add(d.scale(k)).distanceTo(q) < wide + x.wide) {
                        x.of.rangeLimit = 0.0;
                        BOLTS.remove(x);
                        Denji.effect(p, x.by.getId(), q, b.subtract(a).normalize(), 5);
                        Destruction.impact(p, q, new Vec3(0.0, -1.0, 0.0), 0.9);
                        play(p, "impact_heavy", 1.0F);

                        for (ServerPlayer near : List.of(p, x.by)) {
                            Vec3 away = near.position().subtract(q).multiply(1.0, 0.0, 1.0);
                            if (away.lengthSqr() < 64.0) {
                                near.setDeltaMovement(away.normalize().scale(0.7).add(0.0, 0.25, 0.0));
                                near.hurtMarked = true;
                            }
                        }

                        return true;
                    }
                }
            }
        }

        BOLTS.add(new Combat.Bolt(p, this, a, b, wide, now + (long)(beam ? 6 : 1)));
        return false;
    }

    boolean seize(ServerPlayer p, LivingEntity v, int variant) {
        return v != null && v.isAlive() && this.valid(p, v) && this.film(p, v, 2, variant);
    }

    LivingEntity ahead(ServerPlayer p, double reach) {
        Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot());
        LivingEntity best = null;
        double least = Double.MAX_VALUE;

        for (LivingEntity e : this.nearby(p, reach)) {
            Vec3 d = e.position().subtract(p.position()).multiply(1.0, 0.0, 1.0);
            double score = d.length() - (e.getId() == this.lockId ? 20.0 : 0.0);
            if (score < least && p.hasLineOfSight(e) && (d.lengthSqr() < 0.6 || d.normalize().dot(look) > 0.5)) {
                best = e;
                least = score;
            }
        }

        return best;
    }

    int touch() {
        if (!Garou.is(this.form)) {
            return contactTime(this.move);
        } else {
            int[] b = GarouArt.cut(this.move) < 0 && this.move != Denji.Move.SMASH && this.move != Denji.Move.LUNGE
                ? null
                : GarouArt.beats(this.form, this.move);
            return b == null ? -100 : b[0];
        }
    }

    int off() {
        if (!Garou.is(this.form)) {
            return Math.abs(this.age - contactTime(this.move));
        } else {
            int best = 100;
            if (this.touch() > 0) {
                for (int b : GarouArt.beats(this.form, this.move)) {
                    best = Math.min(best, Math.abs(this.age - b));
                }
            }

            return best;
        }
    }

    static int contactTime(Denji.Move var0) {
        return switch (var0) {
            case SLASH1, SLASH2 -> 4;
            case SLASH3, COUNTER -> 7;
            case SLASH4 -> 5;
            case SLASH5 -> 9;
            case SMASH -> 13;
            case LUNGE -> 6;
            default -> -100;
        };
    }

    int moveDuration() {
        return this.move == Denji.Move.SHIFT
            ? Release.length(this.target)
            : (
                this.move == Denji.Move.EXECUTION
                    ? (Wang.live(this.form) || Kata.is(this.form) ? Wang.length(this.form, this.move) : Math.min(44, Finale.end(this.form) + 9))
                    : Wang.length(this.form, this.move)
            );
    }

    void begin(ServerPlayer var1, Denji.Move var2) {
        this.move = var2;
        Trials.began(this, var1, var2);
        this.chase = null;
        this.finish = 0;
        this.mark = -1;
        this.age = 0;
        this.shotOrigin = null;
        this.queued = false;
        this.struck.clear();
        if ((!this.mirror() || this.move != Denji.Move.ULTIMATE)
            && (this.move != Denji.Move.BURST || this.form != 42)
            && (this.move != Denji.Move.SIGNATURE || this.form != 49)) {
            if (this.move == Denji.Move.SHIFT) {
                this.target = this.nextForm;
            } else if (this.move != Denji.Move.HOOK
                && this.move != Denji.Move.GRIP
                && this.move != Denji.Move.EXECUTION
                && !Nine.needsAim(this.form, this.move)) {
                this.target = -1;
            }
        } else {
            this.target = this.acquire(var1);
        }

        this.facing = Vec3.directionFromRotation(0.0F, var1.getYRot());
        this.art = var2 == Denji.Move.SIGNATURE && this.ichi() ? new Signature(var1, this.form, this.facing) : null;
        if (var2 != Denji.Move.PUNCH) {
            var1.stopUsingItem();
            if (this.form != 1 || this.move != Denji.Move.EXECUTION) {
                Drama.start(var1, this.move == Denji.Move.SHIFT ? this.nextForm : this.form, this.move.clip);
            }

            if (this.move != Denji.Move.GUARD && this.move != Denji.Move.EXECUTION && this.move != Denji.Move.AWAKEN) {
                play(var1, CombatBar.cue(this.form, this.move), 1.0F);
            }
        }

        if (this.move == Denji.Move.EXECUTION) {
            this.safeUntil = var1.tickCount + 40;
        }

        if (this.move == Denji.Move.PLUNGE) {
            this.launch(var1, 0.38, 0.52);
            this.safeUntil = var1.tickCount + 28;
        }

        if (this.move == Denji.Move.DIVE) {
            this.launch(var1, 0.48, 0.72);
            this.safeUntil = var1.tickCount + 32;
        }

        if (this.mirror() && this.move == Denji.Move.ULTIMATE) {
            this.shotOrigin = this.prismEnd(var1, var1.getEyePosition(), this.facing, 6.0);
            this.shotOrigin = new Vec3(this.shotOrigin.x, var1.getY(), this.shotOrigin.z);
        }

        if (this.move == Denji.Move.DASH) {
            this.launch(
                var1,
                this.orbit()
                    ? 0.86 + Nine.speed(this.form)
                    : (this.mirror() ? (this.form == 32 ? 1.7 : 1.28) : (this.ichi() ? (this.form >= 14 ? 1.58 : 1.25) : (this.form == 3 ? 1.47 : 1.12))),
                0.09
            );
        }

        if (this.move.dodge()) {
            this.facing = switch (this.move) {
                case DODGE_RIGHT -> new Vec3(-this.facing.z, 0.0, this.facing.x);
                case DODGE_LEFT -> new Vec3(this.facing.z, 0.0, -this.facing.x);
                case DODGE_BACK -> this.facing.scale(-1.0);
                default -> this.facing;
            };
            this.launch(var1, 0.89, Math.min(0.0, var1.getDeltaMovement().y));
            this.cloud(var1, ParticleTypes.SMOKE, 6);
        }

        this.sync(var1);
        Luffy.began(this, var1, var2);
        Jin.began(this, var1, var2);
        Sung.began(this, var1, var2);
        Audio30.begin(this, var1, var2);
    }

    void launch(ServerPlayer var1, double var2, double var4) {
        var1.setDeltaMovement(this.facing.scale(var2).add(0.0, var4, 0.0));
        var1.hurtMarked = true;
    }

    static void play(ServerPlayer var0, String var1, float var2) {
        if (!Sung.sound(var0, var1, var2)) {
            if (!Jin.sound(var0, var1, var2)) {
                if (!Luffy.sound(var0, var1, var2)) {
                    Combat var3 = players.get(var0);
                    if (var3 != null && var3.orbit()) {
                        int var7 = var1.equals("shift") && Nine.is(var3.nextForm) ? var3.nextForm : var3.form;
                        String var5 = AizenCues.attack(var7, var1);
                        if (var5 != null) {
                            float var6 = 1.0F + (Nine.pitch(var7) - 1.0F) * 0.34F;
                            AizenCues.emit(var0, var5, var2 * (var1.equals("dash") ? 0.68F : 0.91F), var6);
                        } else {
                            var0.level()
                                .playSound(
                                    null,
                                    var0.getX(),
                                    var0.getY() + 1.0,
                                    var0.getZ(),
                                    Nine.sound(var7, var1),
                                    SoundSource.PLAYERS,
                                    var2,
                                    Nine.pitch(var7)
                                );
                        }
                    } else if (var3 != null && var3.mirror()) {
                        var0.level()
                            .playSound(
                                null,
                                var0.getX(),
                                var0.getY() + 1.0,
                                var0.getZ(),
                                Mirror.sound(var1),
                                SoundSource.PLAYERS,
                                var2,
                                var1.equals("shift") ? 1.0F : (var3.form == 32 ? 1.16F : (var3.form == 33 ? 0.86F : 1.04F))
                            );
                    } else if (var3 != null && var3.ichi()) {
                        String var4 = var1.equals("parry") ? "guard" : var1;
                        var0.level()
                            .playSound(
                                null,
                                var0.getX(),
                                var0.getY() + 1.0,
                                var0.getZ(),
                                Ichigo.sound(var1.equals("shift") ? var3.nextForm : var3.form, var4),
                                SoundSource.PLAYERS,
                                var1.equals("shift") ? 0.86F : var2,
                                !var1.equals("shift") && !var1.equals("signature") ? 0.97F + var0.getRandom().nextFloat() * 0.06F : 1.0F
                            );
                    } else {
                        var0.level()
                            .playSound(
                                null,
                                var0.getX(),
                                var0.getY() + 1.0,
                                var0.getZ(),
                                Denji.sound(var1),
                                SoundSource.PLAYERS,
                                var2,
                                0.97F + var0.getRandom().nextFloat() * 0.06F
                            );
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void vanilla(AttackEntityEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1) {
            Combat var3 = players.get(var1);
            if (var3 != null) {
                var3.align(var1);
                if (var3.form == 1 && var3.move == Denji.Move.EXECUTION) {
                    var0.setCanceled(true);
                } else if (Ichigo.armed(var3.form)) {
                    var0.setCanceled(true);
                    input(var1, Denji.Key.SLASH);
                } else if (var3.form == 1 && var3.move == Denji.Move.IDLE) {
                    var3.begin(var1, Denji.Move.PUNCH);
                }
            }
        }
    }

    static boolean frontal(ServerPlayer var0, LivingEntity var1) {
        Vec3 var2 = Vec3.directionFromRotation(0.0F, var0.getYRot());
        Vec3 var3 = var1.position().subtract(var0.position()).multiply(1.0, 0.0, 1.0).normalize();
        return var1 != var0 && var1.distanceToSqr(var0) <= 25.0 && var3.dot(var2) > 0.12;
    }

    @SubscribeEvent
    public static void avoid(LivingAttackEvent var0) {
        if (!Jin.wall(var0) && !Wang.avoid(var0) && !GarouArt.avoid(var0)) {
            if (var0.getEntity() instanceof ServerPlayer var1 && !(var0.getAmount() <= 0.0F) && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                Combat var8 = players.get(var1);
                if (var8 != null && Ichigo.armed(var8.form) && var8.bound != 0) {
                    Entity var3 = var0.getSource().getDirectEntity();
                    if (var1.tickCount >= var8.untouchable || Saga.busy(var1) || !(var3 instanceof LivingEntity) && !(var3 instanceof Projectile)) {
                        if (var8.form == 41
                            && var8.move == Denji.Move.BURST
                            && var8.age >= 6
                            && var8.age <= 23
                            && (var3 instanceof LivingEntity || var3 instanceof Projectile)) {
                            Vec3 var4 = Vec3.directionFromRotation(0.0F, var1.getYRot());
                            Vec3 var5 = var3 instanceof Projectile ? var3.getDeltaMovement().scale(-1.0) : var3.position().subtract(var1.position());
                            if (var5.multiply(1.0, 0.0, 1.0).normalize().dot(var4) > 0.38) {
                                var0.setCanceled(true);
                                if (var8.struck.add(-var3.getId())) {
                                    var8.restore(var1, 4);
                                    Denji.effect(var1, var3.getId(), var1.getEyePosition().add(var4.scale(1.5)), var4, 5);
                                    play(var1, "guard", 0.65F);
                                }

                                return;
                            }
                        }

                        if ((var8.form == 41 || var8.form == 42 || var8.form == 49)
                            && (var3 instanceof LivingEntity || var3 instanceof Projectile)
                            && var0.getSource().getEntity() instanceof LivingEntity var9
                            && var8.hypnotized.getOrDefault(var9.getUUID(), -1) > var1.tickCount) {
                            var8.hypnotized.remove(var9.getUUID());
                            var0.setCanceled(true);
                            var8.counterUntil = var1.tickCount + 20;
                            var8.cloud(var1, ParticleTypes.SMOKE, 8);
                            if (var9 instanceof Rival var17) {
                                var17.stagger(6);
                            }

                            Denji.effect(var1, var9.getId(), var1.getEyePosition(), var9.position().subtract(var1.position()), 5);
                            play(var1, "deflect", 0.8F);
                            var8.sync(var1);
                            return;
                        }

                        if (Luffy.specialParry(var8)
                            && (!var8.orbit() || var8.form == 41)
                            && var8.move == Denji.Move.SIGNATURE
                            && var8.age <= 14
                            && (var3 instanceof LivingEntity || var3 instanceof Projectile)
                            && var0.getSource().getEntity() instanceof LivingEntity var10
                            && var10 != var1
                            && var10.isAlive()) {
                            var0.setCanceled(true);
                            var8.counterUntil = var1.tickCount + 20;
                            var8.energy = Math.min(100, var8.energy + (var8.form == 31 ? 26 : 12));
                            var8.focus(var1, 4);
                            var8.begin(var1, Denji.Move.PARRY);
                            Vec3 var16 = var1.getEyePosition().add(0.0, -0.34, 0.0);
                            Denji.effect(var1, var10.getId(), var16, var10.position().subtract(var1.position()), 5);
                            if (var10.distanceToSqr(var1) <= 484.0 && var8.valid(var1, var10)) {
                                if (var8.form == 41) {
                                    if (var10 instanceof Rival var18) {
                                        var18.stagger(9);
                                    }

                                    if (var10 instanceof Mob var19 && var19.getTarget() == var1) {
                                        var19.setTarget(null);
                                    }

                                    var8.hit(var1, var10, 12.0F, 0.18);
                                } else {
                                    var8.hit(var1, var10, Math.min(20.0F, 6.0F + var0.getAmount() * 1.15F), 0.76);
                                }
                            }

                            return;
                        }

                        if (var8.move != Denji.Move.SIGNATURE
                            || var8.art == null
                            || (!(var3 instanceof LivingEntity var11) || !var8.art.brace(var1, var11, var8.age))
                                && (!(var3 instanceof LivingEntity) && !(var3 instanceof Projectile) || !Signature.dodge(var8.form, var8.age))) {
                            if ((!var8.move.dodge() || var8.age >= 6)
                                    && (!var8.ichi() && !var8.mirror() || var8.move != Denji.Move.DASH || var8.age < 1 || var8.age > 4)
                                || !(var3 instanceof Projectile) && !(var3 instanceof LivingEntity)) {
                                if (var8.move == Denji.Move.GUARD
                                    && !var8.parryUsed
                                    && var1.tickCount - var8.guardAt <= 5
                                    && var3 instanceof LivingEntity var12
                                    && (frontal(var1, var12) || var1.distanceToSqr(var12) > 25.0 && faces(var1, var12))) {
                                    var0.setCanceled(true);
                                    var8.parryUsed = true;
                                    var8.parryReady = var1.tickCount;
                                    var8.streak = var1.tickCount - var8.streakAt < 50 ? var8.streak + 1 : 1;
                                    var8.streakAt = var1.tickCount;
                                    Vec3 var15 = Vec3.directionFromRotation(0.0F, var1.getYRot());
                                    var12.knockback(0.24 + 0.14 * (double)Math.min(3, var8.streak - 1), -var15.x, -var15.z);
                                    if (var12 instanceof Rival rival) {
                                        rival.parried(var8.streak);
                                    }

                                    if (var8.mirror()) {
                                        var8.energy = Math.min(100, var8.energy + 18);
                                        var8.focus(var1, 4);
                                    } else if (var8.ichi()) {
                                        var8.energy = Math.min(100, var8.energy + 18);
                                        Ichigo.earn(var1, 4);
                                    } else {
                                        var8.blood = Math.min(100, var8.blood + 10);
                                    }

                                    var8.lastDrive = -10;
                                    var8.gain(var1, 25);
                                    if (var12 instanceof ServerPlayer var6 && players.get(var6) != null) {
                                        Combat var7 = players.get(var6);
                                        if (var7.move == Denji.Move.EXECUTION) {
                                            var7.target = -2;
                                        }

                                        var7.parriedUntil = var6.tickCount + (var8.streak >= 3 ? 18 : 6);
                                    }

                                    var8.counterUntil = var1.tickCount + 20;
                                    var8.begin(var1, Denji.Move.PARRY);
                                    Denji.effect(
                                        var1,
                                        var12.getId(),
                                        var1.position().add(var15.scale(0.57)).add(0.0, 1.3, 0.0),
                                        var15.add(0.0, 0.45, 0.0),
                                        5
                                    );
                                    return;
                                }

                                return;
                            }

                            if (var8.ichi() && var1.tickCount - var8.lastReward > 8) {
                                var8.lastReward = var1.tickCount;
                                Ichigo.earn(var1, 2);
                            }

                            if (var8.mirror() && var1.tickCount - var8.lastReward > 8) {
                                var8.lastReward = var1.tickCount;
                                var8.focus(var1, 2);
                            }

                            var8.gain(var1, 12);
                            var0.setCanceled(true);
                            return;
                        }

                        var0.setCanceled(true);
                        return;
                    }

                    var0.setCanceled(true);
                    return;
                }

                return;
            }
        }
    }

    @SubscribeEvent
    public static void defend(LivingHurtEvent var0) {
        Luffy.armor(var0);
        if (var0.getAmount() > 0.0F && var0.getSource().getDirectEntity() instanceof ServerPlayer var1) {
            Combat var6 = players.get(var1);
            if (var6 != null && var6.bound != 0 && var6.form == 1 && var6.move != Denji.Move.EXECUTION && var6.valid(var1, var0.getEntity())) {
                var6.gain(var1, 12);
            }
        }

        if (var0.getEntity() instanceof ServerPlayer var5 && !(var0.getAmount() <= 0.0F)) {
            Combat var8 = players.get(var5);
            if (var8 != null && var8.bound == 0) {
                return;
            }

            if (var8 != null && Ichigo.armed(var8.form) && var0.getSource().getEntity() instanceof LivingEntity) {
                var8.gain(var5, 5);
                if (var8.form == 45 && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                    boolean var3 = var5.tickCount < var8.wardUntil;
                    if (var3) {
                        var8.absorbedPressure = Math.min(12.0F, var8.absorbedPressure + var0.getAmount() * 0.74F);
                    }

                    var0.setAmount(var0.getAmount() * (var3 ? 0.26F : 0.8F));
                }

                if (var8.form == 33) {
                    var0.setAmount(var0.getAmount() * 0.82F);
                }

                if (var8.form == 3) {
                    var0.setAmount(var0.getAmount() * 0.76F);
                }
            }

            if (var8 != null && var8.ichi() && var8.form >= 14 && var0.getSource().getEntity() instanceof LivingEntity) {
                var0.setAmount(var0.getAmount() * (var8.form != 17 && var8.form != 19 ? 0.9F : 0.76F));
            }

            if (var8 != null
                && var8.ichi()
                && var8.form >= 21
                && var8.energy >= 20
                && var8.blutReady <= var5.tickCount
                && var5.getHealth() <= var5.getMaxHealth() * 0.5F
                && var8.move != Denji.Move.GUARD
                && var0.getSource().getEntity() instanceof LivingEntity
                && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                var8.blutReady = var5.tickCount + 240;
                var8.energy -= 20;
                var0.setAmount(var0.getAmount() * 0.45F);
                var5.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, var5.getX(), var5.getY(0.56), var5.getZ(), 21, 0.33, 0.56, 0.33, 0.027);
                play(var5, "guard", 0.84F);
                var5.displayClientMessage(Component.literal("§bBlut Vene"), true);
                var8.sync(var5);
            }

            if (var8 != null
                && Ichigo.armed(var8.form)
                && var8.move == Denji.Move.GUARD
                && var0.getSource().getDirectEntity() instanceof LivingEntity var9
                && frontal(var5, var9)) {
                Vec3 var10 = Vec3.directionFromRotation(0.0F, var5.getYRot());
                var0.setAmount(var0.getAmount() * (var8.mirror() ? (var8.form == 31 ? 0.2F : 0.34F) : (var8.ichi() ? 0.3F : 0.4F)));
                Denji.effect(var5, var9.getId(), var5.position().add(var10.scale(0.57)).add(0.0, 1.3, 0.0), var10.add(0.0, 0.45, 0.0), 5);
                play(var5, "parry", 0.7F);
                return;
            }

            return;
        }
    }

    @SubscribeEvent
    public static void brace(LivingKnockBackEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1) {
            Combat var4 = players.get(var1);
            if (var4 != null && var4.bound != 0 && Ichigo.armed(var4.form) && var4.move == Denji.Move.GUARD) {
                Vec3 var3 = new Vec3(var0.getRatioX(), 0.0, var0.getRatioZ()).normalize();
                if (var3.dot(Vec3.directionFromRotation(0.0F, var1.getYRot())) > 0.12) {
                    var0.setStrength(var0.getStrength() * 0.32F);
                }
            }
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1 && players.containsKey(var1)) {
            Combat var3 = players.get(var1);
            if (Ichigo.armed(var3.form) && var3.bound != 0 && var1.tickCount <= var3.safeUntil) {
                var0.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent var0) {
        if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
            Combat var3 = players.get(var1);
            if (var3 != null) {
                var3.align(var1);
                if (var3.lockId >= 0) {
                    var3.checkLock(var1);
                }

                var3.sprint(var1);
                if (var1.onGround()) {
                    var3.airSteps = 0;
                }

                if (var3.form != 0) {
                    if (var3.move != Denji.Move.IDLE) {
                        GarouArt.aloft(var1);
                        if (var1.level().getEntity(var3.target) instanceof ServerPlayer held) {
                            GarouArt.aloft(held);
                        }
                    }

                    var3.update(var1);
                }

                if (var3.wish >= var1.tickCount && var1.tickCount % 2 == 0) {
                    if (Saga.busy(var1)) {
                        var3.wish = -1;
                    } else {
                        input(var1, Denji.Key.EXECUTION);
                    }
                }
            }
        }
    }

    boolean film(final ServerPlayer p, LivingEntity v, final int kind, int variant) {
        if (Mori.active(this) || kind == 0 && Kata.is(this.form)) {
            return false;
        } else if (!Wang.is(this.form) && !Garou.is(this.form)) {
            if ((kind == 0 || !defending(v, p)) && !elusive(v)) {
                final int form = this.form;
                final Finale.Pattern pattern = Finale.get(form);
                final float total = kind == 1 ? 17.0F : (kind == 2 ? (variant == 1 ? 21.0F : 18.0F) : (float)((double)pattern.damage() * 1.35));
                final float[] spent = new float[]{0.0F};
                boolean rolling = Saga.start(kind, form, variant, p, v, new Saga.Host() {
                    @Override
                    public void strike(LivingEntity victim, float share, boolean last) {
                        boolean end = last || kind != 0 && spent[0] + share >= 0.74F;
                        float amount = end ? total * Math.max(0.2F, 1.0F - spent[0]) : total * share;
                        if (kind == 0 || end || !(amount * Ichigo.multiplier(form) * (victim instanceof Player ? 0.39F : 1.0F) >= victim.getHealth() - 0.5F)) {
                            spent[0] = spent[0] + share;
                            if (victim.isAlive()) {
                                Toll.closing = end && kind == 0;
                                Combat.this.hit(p, victim, amount, 0.0);
                                Toll.closing = false;
                            }

                            if (end) {
                                if (kind == 0) {
                                    Feats.finish(Combat.this, p, victim);
                                }

                                double wide = kind == 2 ? 1.8 : (kind == 1 ? 3.4 : 3.5 + pattern.width() * 0.7);

                                for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(wide))) {
                                    if (e != victim && !Saga.busy(e) && Combat.this.valid(p, e) && Combat.this.hit(p, e, total * 0.4F, 0.0)) {
                                        Vec3 away = e.position().subtract(victim.position()).multiply(1.0, 0.0, 1.0).normalize();
                                        double weight = 1.0 - Math.min(1.0, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                                        e.setDeltaMovement(away.scale(1.25 * weight).add(0.0, 0.62 * weight, 0.0));
                                        e.hurtMarked = true;
                                    }
                                }
                            }
                        }
                    }

                    @Override
                    public void done(boolean complete) {
                        Combat.this.move = Denji.Move.IDLE;
                        Combat.this.age = 0;
                        Combat.this.target = -1;
                        Combat.this.safeUntil = p.tickCount + 30;
                        if (kind == 0) {
                            Combat.this.finisherReady = p.tickCount + Denji.Move.EXECUTION.cooldown;
                        }

                        if (Combat.players.get(p) == Combat.this && !p.hasDisconnected()) {
                            Combat.this.sync(p);
                        }
                    }
                });
                if (!rolling) {
                    return false;
                } else {
                    this.move = Denji.Move.EXECUTION;
                    this.age = 100;
                    this.queued = false;
                    this.struck.clear();
                    this.target = v.getId();
                    this.pursuitUntil = -1;
                    Flight.forget(v);
                    if (v instanceof Rival r) {
                        r.stagger(3);
                    }

                    if (v instanceof ServerPlayer q && players.get(q) != null) {
                        Combat other = players.get(q);
                        other.move = Denji.Move.IDLE;
                        other.age = 0;
                        other.queued = false;
                        other.sync(q);
                    }

                    if (kind == 0) {
                        if (form != 1) {
                            Drama.start(p, form, "execution");
                        }

                        finishCue(p, form, 1);
                        if (kind == 0) {
                            Audio30.finish(this, p);
                        }
                    }

                    this.sync(p);
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    boolean evading() {
        return this.move.dodge() && this.age < 6;
    }

    static boolean elusive(LivingEntity e) {
        return e instanceof Rival r && (r.changing() || r.slipping()) || slipping(e);
    }

    static boolean slipping(LivingEntity e) {
        if (e instanceof ServerPlayer p && players.get(p) != null && (players.get(p).evading() || p.tickCount < players.get(p).untouchable)) {
            return true;
        }

        return false;
    }

    boolean pursue(ServerPlayer p) {
        if (p.tickCount < this.pursuitUntil
            && p.tickCount >= this.pursuitFrom
            && p.tickCount >= this.pursuitReady
            && Ichigo.armed(this.form)
            && !p.isPassenger()
            && !p.isFallFlying()) {
            this.pursuitUntil = -1;
            if (!(p.serverLevel().getEntity(this.pursued) instanceof LivingEntity v) || !v.isAlive() || p.distanceToSqr(v) > 900.0) {
                return false;
            }

            if (v instanceof Player o && !p.canHarmPlayer(o)) {
                return false;
            }

            if (!Flow.chase(this, p, v)) {
                return false;
            } else {
                this.chain = 0;
                return true;
            }
        } else {
            return false;
        }
    }

    void update(ServerPlayer var1) {
        if (!Saga.busy(var1) && !Wang.still(var1)) {
            Wang.pulse(this, var1);
            GarouArt.pulse(this, var1);
            if (this.thrownAt >= 0) {
                int air = var1.tickCount - this.thrownAt;
                if (air >= 3 && var1.onGround()) {
                    this.down(var1, null, 12);
                } else if (air > 70 || var1.isInWaterOrBubble() || var1.isPassenger() || var1.getAbilities().flying) {
                    this.thrownAt = -1;
                }
            }

            if (!this.hypnotized.isEmpty() && var1.tickCount % 20 == 0) {
                this.hypnotized.values().removeIf(var1xx -> var1xx <= var1.tickCount);
            }

            if (this.form == 45 && var1.tickCount < this.wardUntil && (this.wardUntil - var1.tickCount) % 16 == 0) {
                if (var1.getHealth() < var1.getMaxHealth()) {
                    var1.heal(1.0F);
                }

                this.cloud(var1, ParticleTypes.END_ROD, 4);
            }

            if (this.ichi() || this.mirror()) {
                boolean var2 = this.masterySeen != this.mastery(var1);
                if (this.energy < 100 && var1.tickCount % 4 == 0) {
                    this.energy = Math.min(100, this.energy + (this.form >= 21 ? 3 : 2));
                    var2 = true;
                }

                if (var2) {
                    this.masterySeen = this.mastery(var1);
                    Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), this.state(var1));
                }
            }

            if ((this.form == 2 || this.form == 3) && this.blood >= 10 && var1.tickCount % 15 == 0 && var1.getHealth() < var1.getMaxHealth()) {
                this.blood -= 10;
                var1.heal(this.form == 3 ? 2.3F : 1.5F);
                Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), this.state(var1));
            }

            if (!Flow.release(this, var1)) {
                if (this.move != Denji.Move.IDLE) {
                    int var9 = ++this.age;
                    Feats.step(this, var1, var9);
                    if (this.move.clip.startsWith("slash") && this.chase == null) {
                        Flow.close(this, var1, var9, this.touch());
                    }

                    if (this.chase == null || !Flow.hunt(this, var1)) {
                        if (this.move == Denji.Move.GUARD) {
                            if (var1.tickCount > this.guardUntil || var1.isPassenger() || var1.isFallFlying()) {
                                this.move = Denji.Move.IDLE;
                                this.age = 0;
                                this.sync(var1);
                            } else if (var9 == 32) {
                                this.age = 0;
                            }
                        } else {
                            if (!this.mirror() || (this.orbit() ? !this.orbitMove(var1, var9) : !this.prismMove(var1, var9))) {
                                switch (this.move) {
                                    case HOOK:
                                        if (var9 == 5
                                            && var1.level().getEntity(this.target) instanceof LivingEntity held
                                            && var1.distanceToSqr(held) <= 225.0
                                            && this.seize(var1, held, 0)) {
                                            return;
                                        }

                                        if (var9 == 5
                                            && var1.level().getEntity(this.target) instanceof LivingEntity var3
                                            && this.valid(var1, var3)
                                            && var1.distanceToSqr(var3) <= 225.0
                                            && this.hit(var1, var3, 5.0F, 0.0)) {
                                            Vec3 var15 = var1.position().subtract(var3.position());
                                            var3.setDeltaMovement(var15.scale(Math.min(0.18, 2.4 / Math.max(1.0, var15.length()))).add(0.0, 0.33, 0.0));
                                            var3.hurtMarked = true;
                                        }

                                        if (var9 == 13) {
                                            this.cut(var1, 3.25, 0.05, 6.0F, 0.25, false);
                                        }
                                        break;
                                    case DASH:
                                        if (this.ichi()) {
                                            if (var9 >= 2 && var9 <= 5 && !var1.horizontalCollision) {
                                                this.launch(var1, this.form >= 14 ? 1.4 : 1.07, Math.min(0.01, var1.getDeltaMovement().y));
                                            }

                                            if (var9 >= 2 && var9 <= 8) {
                                                this.cut(var1, 2.3, -1.0, this.form < 12 ? 5.0F : 10.0F, 0.66, true);
                                            }

                                            if (var9 % 2 == 0 && var9 < 9) {
                                                this.cloud(var1, ParticleTypes.SMOKE, 3);
                                            }
                                        } else {
                                            if (var9 >= 2 && var9 <= 7 && !var1.horizontalCollision) {
                                                this.launch(var1, 1.07, Math.min(0.04, var1.getDeltaMovement().y));
                                            }

                                            if (var9 <= 10) {
                                                this.cut(var1, 2.15, -1.0, 10.0F, 0.62, true);
                                                this.cloud(var1, ParticleTypes.SMOKE, 4);
                                            }
                                        }
                                        break;
                                    case FLURRY:
                                        if (var9 >= 4 && var9 <= 20 && var9 % 4 == 0) {
                                            this.cut(var1, 4.0, 0.04, var9 == 20 ? 9.0F : 4.0F, var9 == 20 ? 0.94 : 0.035, false);
                                        }
                                        break;
                                    case CYCLONE:
                                        if (var9 == 4 || var9 == 12 || var9 == 20) {
                                            this.cut(var1, 4.3, -1.0, 6.0F, var9 == 20 ? 0.95 : 0.09, false);
                                            this.ring(var1, 3.6);
                                        }
                                        break;
                                    case RIP:
                                        if (var9 >= 4 && var9 <= 24 && var9 % 4 == 0) {
                                            this.cut(var1, 3.45, 0.27, var9 == 24 ? 9.0F : 3.5F, var9 == 24 ? 1.05 : 0.0, false);
                                        }
                                        break;
                                    case GRIP:
                                        if (var9 == 6
                                            && var1.level().getEntity(this.target) instanceof LivingEntity held
                                            && var1.distanceToSqr(held) <= 225.0
                                            && this.seize(var1, held, 0)) {
                                            return;
                                        }

                                        if (var9 == 6
                                            && var1.level().getEntity(this.target) instanceof LivingEntity var11
                                            && this.valid(var1, var11)
                                            && var1.distanceToSqr(var11) <= 225.0) {
                                            Vec3 var18 = var1.getEyePosition().add(0.0, -0.3, 0.0);
                                            Vec3 var5 = var11.getEyePosition().subtract(var18);

                                            for (int var6 = 1; var6 <= 22; var6++) {
                                                Vec3 var7 = var18.add(var5.scale((double)var6 / 22.0));
                                                var1.serverLevel()
                                                    .sendParticles(ParticleTypes.END_ROD, var7.x, var7.y, var7.z, 1, 0.045, 0.045, 0.045, 0.0);
                                            }

                                            if (this.hit(var1, var11, 7.0F, 0.0) && !defending(var11, var1) && !var11.isPassenger()) {
                                                double var23 = 1.0 - Math.min(1.0, var11.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                                                Vec3 var8 = var1.position().subtract(var11.position()).multiply(1.0, 0.0, 1.0);
                                                if (var23 > 0.01) {
                                                    var11.setDeltaMovement(
                                                        var8.normalize()
                                                            .scale(var23 * Math.min(1.85, Math.max(0.0, var8.length() - 1.7) * 0.3))
                                                            .add(0.0, 0.2 * var23, 0.0)
                                                    );
                                                    var11.hurtMarked = true;
                                                    var11.hasImpulse = true;
                                                }
                                            }
                                        }

                                        if (var9 == 11) {
                                            this.cut(var1, 3.85, 0.1, 8.0F, 0.37, false);
                                        }
                                        break;
                                    case WAVE:
                                    case CROSS:
                                    case CERO:
                                    case ULTIMATE:
                                        this.ranged(var1, var9);
                                        break;
                                    case SIGNATURE:
                                        this.special(var1, var9);
                                        break;
                                    case BURST:
                                        this.pressure(var1, var9);
                                        break;
                                    case DIVE:
                                        if (var9 <= 16) {
                                            var1.fallDistance = 0.0F;
                                        }

                                        if (var9 == 10) {
                                            this.launch(var1, 0.34, -1.32);
                                        }

                                        if (var9 == 15
                                            && (var1.onGround() || var1.verticalCollision || !var1.level().noCollision(var1, var1.getBoundingBox().move(0.0, -1.0, 0.0)))) {
                                            this.cut(var1, 5.0, -1.0, 17.0F, 1.2, false);
                                            Destruction.impact(var1, var1.position(), new Vec3(0.0, -1.0, 0.0), 1.0);
                                            this.ring(var1, 4.5);
                                            this.cloud(var1, ParticleTypes.SMOKE, 23);
                                        }
                                        break;
                                    case PLUNGE:
                                        if (var9 <= 14) {
                                            var1.fallDistance = 0.0F;
                                        }

                                        if (var9 == 9) {
                                            this.launch(var1, 0.38, -1.15);
                                        }

                                        if (var9 == 13
                                            && (var1.onGround() || var1.verticalCollision || !var1.level().noCollision(var1, var1.getBoundingBox().move(0.0, -1.2, 0.0)))) {
                                            this.cut(var1, 4.2, -1.0, 16.0F, 1.08, false);
                                            this.ring(var1, 3.7);
                                            this.cloud(var1, ParticleTypes.END_ROD, 14);
                                        }
                                        break;
                                    case SLASH1:
                                    case SLASH2:
                                    case SLASH3:
                                    case SLASH4:
                                    case SLASH5:
                                        int var14 = contactTime(this.move);
                                        if (var9 == var14) {
                                            switch (this.move) {
                                                case SLASH1:
                                                    this.cut(var1, 3.45, 0.02, 7.0F, 0.1, false);
                                                    break;
                                                case SLASH2:
                                                    this.cut(var1, 3.5, -0.12, 8.0F, 0.09, false);
                                                    break;
                                                case SLASH3:
                                                    this.cut(var1, 3.8, -0.28, 11.0F, 0.15, false);
                                                case COUNTER:
                                                default:
                                                    break;
                                                case SLASH4:
                                                    this.cut(var1, 3.65, -0.06, 9.0F, 0.14, false);
                                                    break;
                                                case SLASH5:
                                                    this.cut(var1, 4.2, -0.55, 17.0F, 1.28, false);
                                            }
                                        }
                                        break;
                                    case COUNTER:
                                        if (var9 == 3 && !var1.horizontalCollision && var1.onGround()) {
                                            this.launch(var1, 0.36, 0.0);
                                        }

                                        if (var9 == 7) {
                                            this.cut(var1, 4.8, -0.1, 21.0F, 1.38, false);
                                        }
                                        break;
                                    case SMASH:
                                        if (var9 == 13) {
                                            this.cut(var1, 4.65, 0.02, 23.0F, 1.6, false);
                                            Vec3 var13 = Vec3.directionFromRotation(0.0F, var1.getYRot());
                                            Vec3 var19 = var1.position().add(0.0, 1.22, 0.0);
                                            Vec3 var21 = var1.position().add(var13.scale(2.6)).add(0.0, -0.58, 0.0);
                                            BlockHitResult var24 = var1.level().clip(new ClipContext(var19, var21, Block.COLLIDER, Fluid.NONE, var1));
                                            if (var24.getType() == Type.BLOCK) {
                                                Vec3 var26 = var24.getDirection().getAxis().isVertical() ? new Vec3(0.0, -1.0, 0.0) : var13;
                                                Destruction.impact(var1, var24.getLocation(), var26, 0.84);
                                            }
                                        }
                                        break;
                                    case LUNGE:
                                        if (var9 <= 4 && !var1.horizontalCollision) {
                                            this.launch(var1, 0.58, Math.min(0.02, var1.getDeltaMovement().y));
                                        }

                                        if (var9 == 6) {
                                            this.cut(var1, 4.65, 0.4, 13.0F, 0.67, false);
                                        }
                                        break;
                                    case DODGE_RIGHT:
                                    case DODGE_LEFT:
                                    case DODGE_BACK:
                                    case DODGE_FORWARD:
                                        if (var9 >= 2 && var9 <= 6 && !var1.horizontalCollision) {
                                            double var12 = switch (var9) {
                                                case 2 -> 0.84;
                                                case 3 -> 0.77;
                                                case 4 -> 0.56;
                                                case 5 -> 0.35;
                                                default -> 0.15;
                                            };
                                            this.launch(var1, var12, Math.min(0.0, var1.getDeltaMovement().y));
                                        }

                                        if (var9 == 4) {
                                            this.cloud(var1, ParticleTypes.SMOKE, 4);
                                        }
                                        break;
                                    case AWAKEN:
                                        if (var9 == 17) {
                                            this.form = 3;
                                            this.cloud(var1, ParticleTypes.LARGE_SMOKE, 12);
                                            this.sync(var1);
                                        }

                                        if (var9 == 29) {
                                            this.cut(var1, 5.2, -1.0, 13.0F, 1.22, false);
                                            this.ring(var1, 4.0);
                                            this.cloud(var1, ParticleTypes.ELECTRIC_SPARK, 16);
                                        }
                                        break;
                                    case EXECUTION:
                                        this.execute(var1, var9);
                                        break;
                                    case SHIFT:
                                        if (var9 == Release.reveal(this.target) && Ichigo.is(this.nextForm)) {
                                            this.form = this.nextForm;
                                            this.savedForm = this.form;
                                            this.nextForm = 0;
                                            this.ring(var1, 1.8);
                                            this.cloud(var1, ParticleTypes.ELECTRIC_SPARK, 18);
                                            this.sync(var1);
                                        }
                                        break;
                                    case SAW_THROW:
                                        this.sawShot(var1, var9);
                                        break;
                                    case REV_RUSH:
                                        if (var9 < 9 && !var1.horizontalCollision) {
                                            this.launch(var1, var9 < 4 ? 0.83 : 0.41, Math.min(0.01, var1.getDeltaMovement().y));
                                        }

                                        if (var9 == 4 || var9 == 7 || var9 == 10) {
                                            this.cut(var1, 3.5, -0.15, 4.0F, 0.03, false);
                                            this.cloud(var1, ParticleTypes.ELECTRIC_SPARK, 6);
                                        }

                                        if (var9 == 12) {
                                            play(var1, "slash5", 0.9F);
                                        }

                                        if (var9 == 21) {
                                            this.cut(var1, 4.65, -0.45, 15.0F, 1.26, false);
                                        }
                                        break;
                                    case OVERDRIVE:
                                        if ((var9 == 2 || var9 == 12) && var1.onGround() && !var1.horizontalCollision) {
                                            this.launch(var1, 0.43, 0.02);
                                        }

                                        if (var9 == 10) {
                                            play(var1, "slash2", 0.96F);
                                        }

                                        if (var9 == 20) {
                                            play(var1, "smash", 1.0F);
                                        }

                                        if (var9 == 4 || var9 == 14) {
                                            this.cut(var1, 4.4, -0.35, 7.0F, 0.06, false);
                                        }

                                        if (var9 == 33) {
                                            this.cut(var1, this.ichi() ? 5.2 : 6.2, -1.0, this.ichi() ? 18.0F : 23.0F, 1.52, false);
                                            this.ring(var1, this.ichi() ? 4.9 : 5.9);
                                            this.cloud(var1, this.ichi() ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, 32);
                                        }
                                        break;
                                    case TRANSFORM:
                                        Denji.ignition(var1, var9);
                                        if (var9 == 17 || var9 == 24 || var9 == 32 || var9 == 42) {
                                            var1.serverLevel()
                                                .sendParticles(
                                                    ParticleTypes.ELECTRIC_SPARK,
                                                    var1.getX(),
                                                    var1.getY() + 1.37,
                                                    var1.getZ(),
                                                    var9 == 24 ? 10 : 5,
                                                    0.18,
                                                    0.12,
                                                    0.18,
                                                    0.12
                                                );
                                        }

                                        if (var9 != 46) {
                                            break;
                                        }

                                        this.ring(var1, 1.5);

                                        for (LivingEntity var16 : this.nearby(var1, 2.4)) {
                                            var16.knockback(0.46, var1.getX() - var16.getX(), var1.getZ() - var16.getZ());
                                        }
                                        break;
                                    case REVERT:
                                        if (var9 == 12) {
                                            this.cloud(var1, ParticleTypes.SMOKE, 5);
                                        }
                                }
                            }

                            if (this.age >= this.moveDuration()
                                || this.queued && this.move.clip.startsWith("slash") && this.move != Denji.Move.SLASH5 && this.age >= this.moveDuration() - 2) {
                                if (this.move == Denji.Move.TRANSFORM) {
                                    this.form = 2;
                                }

                                if (this.move == Denji.Move.REVERT) {
                                    this.form = 1;
                                }

                                this.move = Denji.Move.IDLE;
                                this.age = 0;
                                this.target = -1;
                                if (this.queued && Ichigo.armed(this.form) && !var1.isPassenger() && !var1.isFallFlying()) {
                                    this.queued = false;
                                    this.handle(var1, Denji.Key.SLASH);
                                } else {
                                    this.sync(var1);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    LivingEntity finishTarget(ServerPlayer var1) {
        double var2 = Finale.get(this.form).reach();
        if (this.lockId >= 0) {
            return this.around(var1, this.lockId, this.lockUUID, var2);
        } else {
            int var4 = this.acquire(var1);
            if (var4 >= 0 && var1.level().getEntity(var4) instanceof LivingEntity var15) {
                return this.valid(var1, var15) && !var15.isInvisibleTo(var1) && var1.distanceToSqr(var15) <= var2 * var2 ? var15 : null;
            } else {
                LivingEntity var5 = null;
                double var16 = Double.MAX_VALUE;

                for (LivingEntity var9 : this.nearby(var1, var2)) {
                    if (!var9.isInvisibleTo(var1)) {
                        Vec3 var10 = var9.getBoundingBox().getCenter().subtract(var1.getEyePosition());
                        double var11 = var10.normalize().dot(var1.getLookAngle());
                        double var13 = var10.length() + var2 * (1.0 - var11);
                        if (var11 > 0.55 && var13 < var16) {
                            var5 = var9;
                            var16 = var13;
                        }
                    }
                }

                if (var5 == null && var1.getLastHurtByMob() != null && var1.tickCount - var1.getLastHurtByMobTimestamp() < 100) {
                    var5 = this.around(var1, var1.getLastHurtByMob().getId(), null, var2);
                }

                if (var5 == null && var1.getLastHurtMob() != null && var1.tickCount - var1.getLastHurtMobTimestamp() < 100) {
                    var5 = this.around(var1, var1.getLastHurtMob().getId(), null, var2);
                }

                if (var5 == null) {
                    var5 = this.nearby(var1, var2)
                        .stream()
                        .filter(e -> {
                            if (e instanceof Mob m && m.getTarget() == var1) {
                                return true;
                            }

                            return false;
                        })
                        .map(e -> this.around(var1, e.getId(), null, var2))
                        .filter(Objects::nonNull)
                        .min(Comparator.comparingDouble(var1::distanceToSqr))
                        .orElse(null);
                }

                return var5;
            }
        }
    }

    private LivingEntity around(ServerPlayer p, int id, UUID who, double reach) {
        if (p.level().getEntity(id) instanceof LivingEntity e
            && (who == null || e.getUUID().equals(who))
            && this.valid(p, e)
            && !e.isInvisibleTo(p)
            && p.distanceToSqr(e) <= reach * reach
            && p.hasLineOfSight(e)) {
            return e;
        }

        return null;
    }

    static void finishCue(LivingEntity var0, int var1, int var2) {
        if (!var0.isSilent()) {
            Finale.Pattern var3 = Finale.get(var1);
            String var4 = var2 == 1 ? var3.opening() : (var2 == Finale.charge(var1) ? var3.charge() : (var2 == Finale.end(var1) ? var3.crash() : null));
            if (var4 != null) {
                var0.level()
                    .playSound(
                        null,
                        var0.getX(),
                        var0.getY(0.62),
                        var0.getZ(),
                        Denji.sound(var4),
                        SoundSource.PLAYERS,
                        var2 == 1 ? 0.74F : (var2 == Finale.end(var1) ? 1.05F : 0.83F),
                        1.0F
                    );
            }
        }
    }

    void execute(ServerPlayer var1, int var2) {
        if (Kata.is(this.form)) {
            Kata.step(this, var1, var2);
        } else if (this.target == -2) {
            this.move = Denji.Move.IDLE;
            this.age = 0;
            this.target = -1;
            this.queued = false;
            this.sync(var1);
        } else {
            int var3 = Finale.start(this.form);
            int var4 = Finale.end(this.form);
            if (var2 <= var4) {
                if (++this.lostSight > 9) {
                    this.clearAction();
                    this.sync(var1);
                    return;
                }

                finishCue(var1, this.form, var2);
                if (var1.level().getEntity(this.target) instanceof LivingEntity var5 && var5.getUUID().equals(this.finishId) && this.valid(var1, var5)) {
                    Finale.Pattern var21 = Finale.get(this.form);
                    Vec3 var7 = var5.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0);
                    Vec3 var8 = var7.lengthSqr() < 0.001 ? this.facing : var7.normalize();
                    double var9 = var7.length();
                    double var11 = var21.reach();
                    if (!(var7.lengthSqr() > (var11 + 2.0) * (var11 + 2.0))) {
                        this.lostSight = 0;
                        int var13 = Finale.index(this.form, var2);
                        boolean var14 = Finale.cast(this.form);
                        boolean var15 = var2 == var4;
                        Flow.rush(this, var1, var5, var2);
                        if (var2 == var4 - 4 && var5 instanceof Rival gap && var1.getRandom().nextFloat() < gap.reads(0) * 0.7F) {
                            gap.answered(var1, var1.getRandom().nextBoolean() ? 1 : -1);
                            this.finisherReady = var1.tickCount + 120;
                            countered(var1, 10);
                            return;
                        }

                        if (var13 < 0) {
                            return;
                        }

                        if (var14 || !(var9 > Math.min(var11, this.form != 1 && this.form != 11 ? 5.4 : 4.0)) || var15 && this.form != 1 && this.form != 11) {
                            if (!this.hit(var1, var5, Finale.damage(this.form, var13), var15 ? var21.force() : 0.0)) {
                                if (var5 instanceof Rival var25 && var25.move().equals("parry")) {
                                    this.target = -2;
                                }

                                return;
                            }

                            if (this.target != -2 && !defending(var5, var1)) {
                                if (!var15 && var5.isAlive()) {
                                    if (var5 instanceof Rival var22) {
                                        var22.stagger(Math.min(7, Finale.beats(this.form)[var13 + 1] - var2 + 1));
                                    }

                                    switch (this.form) {
                                        case 1:
                                            if (var13 == 2) {
                                                slow(var1, var5, 9, 1);
                                            }
                                            break;
                                        case 2:
                                            drawIn(var5, var1.position().add(var8.scale(1.95)), 0.22, 0.06);
                                            break;
                                        case 3:
                                            if (var13 == 4) {
                                                lift(var5, 0.45);
                                            }
                                        case 4:
                                        case 5:
                                        case 6:
                                        case 7:
                                        case 8:
                                        case 9:
                                        case 10:
                                        case 25:
                                        case 26:
                                        case 27:
                                        case 28:
                                        case 29:
                                        case 30:
                                        case 34:
                                        case 35:
                                        case 36:
                                        case 37:
                                        case 38:
                                        case 39:
                                        case 40:
                                        default:
                                            break;
                                        case 11:
                                            if (var13 == 3) {
                                                lift(var5, 0.32);
                                            }
                                            break;
                                        case 12:
                                            if (var13 == 1) {
                                                lift(var5, 0.23);
                                            }
                                            break;
                                        case 13:
                                            if (var13 == 0) {
                                                lift(var5, 0.39);
                                            }
                                            break;
                                        case 14:
                                            if (var13 == 4) {
                                                slow(var1, var5, 11, 2);
                                            }
                                            break;
                                        case 15:
                                            if (var13 == 0) {
                                                drawIn(var5, var1.position().add(var8.scale(1.72)), 0.31, 0.13);
                                            }
                                            break;
                                        case 16:
                                            if (var13 == 0) {
                                                slow(var1, var5, 23, 2);
                                            }
                                            break;
                                        case 17:
                                            slow(var1, var5, 21, 3);
                                            break;
                                        case 18:
                                            if (var13 == 1) {
                                                darken(var1, var5, 18);
                                            }
                                            break;
                                        case 19:
                                            if (var13 == 2) {
                                                drawIn(var5, var1.position(), 0.39, 0.16);
                                            }
                                            break;
                                        case 20:
                                            if (var13 == 3) {
                                                lift(var5, 0.3);
                                            }
                                            break;
                                        case 21:
                                            if (var13 == 2) {
                                                slow(var1, var5, 10, 3);
                                            }
                                            break;
                                        case 22:
                                            if (var13 == 2) {
                                                lift(var5, 0.26);
                                            }
                                            break;
                                        case 23:
                                            if (var13 == 1) {
                                                slow(var1, var5, 12, 1);
                                            }
                                            break;
                                        case 24:
                                            if (var13 == 2) {
                                                lift(var5, 0.5);
                                            }
                                            break;
                                        case 31:
                                            if (var13 == 1) {
                                                bindRods(var1, var5, 15);
                                            }
                                            break;
                                        case 32:
                                            if (var13 == 2) {
                                                darken(var1, var5, 16);
                                            }
                                            break;
                                        case 33:
                                            if (var13 == 2) {
                                                drawIn(var5, var5.position(), 0.0, -0.7);
                                            }
                                            break;
                                        case 41:
                                            if (var13 == 0) {
                                                this.mislead(var1, var5, 32);
                                            }
                                            break;
                                        case 42:
                                            if (var13 == 1) {
                                                this.mislead(var1, var5, 28);
                                            }
                                            break;
                                        case 43:
                                            if (var13 == 0) {
                                                bindRods(var1, var5, 24);
                                                darken(var1, var5, 25);
                                            }
                                            break;
                                        case 44:
                                            if (var13 == 1) {
                                                bindRods(var1, var5, 22);
                                            }
                                            break;
                                        case 45:
                                            if (var13 == 1) {
                                                this.wardUntil = Math.max(this.wardUntil, var1.tickCount + 16);
                                            }
                                            break;
                                        case 46:
                                            if (var13 == 1) {
                                                slow(var1, var5, 18, 3);
                                            }
                                            break;
                                        case 47:
                                            if (var13 == 1) {
                                                lift(var5, 0.3);
                                            }

                                            if (var13 == 3) {
                                                drawIn(var5, var5.position(), 0.0, -0.45);
                                            }
                                            break;
                                        case 48:
                                            if (var13 % 2 == 1) {
                                                slow(var1, var5, 8, 2);
                                            }
                                            break;
                                        case 49:
                                            if (var13 == 2) {
                                                darken(var1, var5, 21);
                                            }
                                    }
                                }

                                if (var5.isAlive()) {
                                    Flow.dealt(var1, var5, this.form, var13, var15);
                                }

                                if (!var15) {
                                    return;
                                }

                                if (this.form == 12 && var5.isAlive()) {
                                    bindRods(var1, var5, 13);
                                }

                                if (this.form == 19 || this.form == 45) {
                                    this.restore(var1, 10);
                                }

                                if (this.form == 41 || this.form == 42) {
                                    this.mislead(var1, var5, 30);
                                }

                                if (this.form == 43 && var5.isAlive()) {
                                    drawIn(var5, var5.position(), 0.0, -0.63);
                                }

                                if (var21.shape() == Finale.Shape.SOLO) {
                                    return;
                                }

                                int var24 = 0;

                                for (LivingEntity var28 : this.nearby(var1, Math.min(14.0, var11 + var21.width()))) {
                                    if (var28 != var5 && var5.hasLineOfSight(var28) && !(Math.abs(var28.getY() - var5.getY()) > 3.3)) {
                                        Vec3 var19 = var28.position().subtract(var1.position());
                                        if (Finale.covers(this.form, var19.dot(var8), var19.cross(var8).y, (double)var28.distanceTo(var5), var9)) {
                                            if (this.hit(var1, var28, var21.damage() * 0.295F, var21.force() * 0.63)) {
                                                if (++var24 >= 5) {
                                                    break;
                                                }
                                            }

                                            if (this.target == -2) {
                                                break;
                                            }
                                        }
                                    }
                                }

                                if (var21.shape() == Finale.Shape.CRATER) {
                                    Vec3 var27 = var5.position().add(0.0, 0.42, 0.0);
                                    BlockHitResult var29 = var1.level()
                                        .clip(new ClipContext(var27, var27.add(0.0, -2.5, 0.0), Block.COLLIDER, Fluid.NONE, var1));
                                    if (var29.getType() == Type.BLOCK) {
                                        Destruction.impact(var1, var29.getLocation(), new Vec3(0.0, -1.0, 0.0), 0.95);
                                    }
                                }

                                return;
                            }

                            return;
                        }

                        return;
                    }

                    return;
                }
            }
        }
    }

    static boolean defending(LivingEntity var0, LivingEntity var1) {
        if (var0 instanceof Rival var3) {
            return var3.move().equals("guard");
        } else {
            if (var0 instanceof ServerPlayer var2 && players.containsKey(var2) && players.get(var2).move == Denji.Move.GUARD && frontal(var2, var1)) {
                return true;
            }

            return false;
        }
    }

    Vec3 prismEnd(ServerPlayer var1, Vec3 var2, Vec3 var3, double var4) {
        Vec3 var6 = var2.add(var3.scale(var4));
        BlockHitResult var7 = var1.level().clip(new ClipContext(var2, var6, Block.COLLIDER, Fluid.NONE, var1));
        return var7.getType() == Type.MISS ? var6 : var7.getLocation();
    }

    void prismShot(ServerPlayer var1, boolean var2) {
        Vec3 var3 = var2 ? Vec3.directionFromRotation(0.0F, var1.getYRot()) : var1.getLookAngle();
        Vec3 var4 = var1.getEyePosition().add(0.0, var2 ? -0.5 : -0.21, 0.0);
        double var5 = var2 ? 14.0 : 22.0;
        Vec3 var7 = this.prismEnd(var1, var4, var3, var5);
        List<LivingEntity> var8 = this.nearby(var1, var5 + 1.0);
        var8.sort(Comparator.comparingDouble(var1xx -> var1xx.distanceToSqr(var1)));
        int var9 = 0;

        for (LivingEntity var11 : var8) {
            AABB var12 = var11.getBoundingBox().inflate(var2 ? 1.26 : (this.form == 33 ? 0.84 : 0.42));
            if ((var12.contains(var4) || !var12.clip(var4, var7).isEmpty())
                && this.hit(var1, var11, var2 ? 17.0F : (this.form == 31 ? 13.0F : 11.0F), var2 ? 1.08 : 0.39)) {
                var9++;
                if (!defending(var11, var1)) {
                    if (this.form == 32) {
                        var11.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 2, false, true), var1);
                    }

                    if (this.form == 31 && var2) {
                        this.energy = Math.min(100, this.energy + 8);
                    }

                    if (this.form == 33 && var2) {
                        var11.push(0.0, 0.48, 0.0);
                        var11.hurtMarked = true;
                    }
                }

                if (var9 >= 8 || !var2 && this.form != 31) {
                    break;
                }
            }
        }
    }

    boolean prismMove(ServerPlayer var1, int var2) {
        if (Sung.is(this.form)) {
            return Sung.step(this, var1, var2);
        } else if (Jin.is(this.form)) {
            return Jin.step(this, var1, var2);
        } else if (Luffy.is(this.form)) {
            return Luffy.step(this, var1, var2);
        } else {
            switch (this.move) {
                case DASH:
                    if (var2 >= 2 && var2 <= 5 && !var1.horizontalCollision) {
                        this.launch(var1, this.form == 32 ? 1.39 : 1.03, Math.min(0.01, var1.getDeltaMovement().y));
                    }

                    if (var2 >= 2 && var2 <= 8) {
                        this.cut(var1, 2.16, -1.0, 8.0F, 0.23, true);
                    }

                    if (var2 == 2 || var2 == 7) {
                        this.cloud(var1, ParticleTypes.REVERSE_PORTAL, 9);
                    }

                    if (var2 == 2 && this.form == 32) {
                        for (LivingEntity var4 : this.nearby(var1, 7.0)) {
                            if (var4 instanceof Mob) {
                                Mob var5 = (Mob)var4;
                                if (var5.getTarget() == var1) {
                                    var5.setTarget(null);
                                }
                            }
                        }
                    }
                    break;
                case FLURRY:
                case CYCLONE:
                case RIP:
                case DIVE:
                case PLUNGE:
                case CERO:
                case SLASH1:
                case SLASH2:
                case SLASH3:
                case COUNTER:
                case SLASH4:
                case SLASH5:
                case SMASH:
                case LUNGE:
                case DODGE_RIGHT:
                case DODGE_LEFT:
                case DODGE_BACK:
                case DODGE_FORWARD:
                case AWAKEN:
                case EXECUTION:
                case SAW_THROW:
                case REV_RUSH:
                case OVERDRIVE:
                case TRANSFORM:
                case REVERT:
                default:
                    return false;
                case GRIP:
                    if (var2 == 6
                        && var1.level().getEntity(this.target) instanceof LivingEntity held
                        && var1.distanceToSqr(held) <= 225.0
                        && this.seize(var1, held, 0)) {
                        return true;
                    }

                    if (var2 == 8
                        && var1.level().getEntity(this.target) instanceof LivingEntity var11
                        && var1.distanceToSqr(var11) < 256.0
                        && this.valid(var1, var11)
                        && this.hit(var1, var11, 7.0F, 0.0)
                        && !defending(var11, var1)) {
                        Vec3 var15 = var11.getDeltaMovement();
                        var11.setDeltaMovement(0.0, var15.y, 0.0);
                        var11.hurtMarked = true;
                        var11.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, this.form == 32 ? 40 : 30, 6, false, true), var1);
                        var1.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, var11.getX(), var11.getY(0.5), var11.getZ(), 20, 0.4, 0.75, 0.4, 0.04);
                    }
                    break;
                case WAVE:
                    if (var2 == 9) {
                        this.prismShot(var1, false);
                    }
                    break;
                case SIGNATURE:
                    if (var2 == 15) {
                        this.cut(var1, 3.6, 0.02, 8.0F, 0.56, false);
                        this.cloud(var1, ParticleTypes.END_ROD, 8);
                    }
                    break;
                case CROSS:
                    if (var2 == 13) {
                        this.prismShot(var1, true);
                    }
                    break;
                case BURST:
                    if (var2 == 12) {
                        double var10 = this.form == 33 ? 6.2 : 4.65;
                        if (this.form == 32) {
                            for (LivingEntity var18 : this.nearby(var1, var10)) {
                                if (this.hit(var1, var18, 8.0F, 0.0) && !defending(var18, var1)) {
                                    Vec3 var19 = var1.position().subtract(var18.position()).normalize().scale(0.8);
                                    var18.push(var19.x, 0.16, var19.z);
                                    var18.hurtMarked = true;
                                }
                            }
                        } else {
                            this.cut(var1, var10, -1.0, this.form == 31 ? 11.0F : 17.0F, this.form == 31 ? 1.58 : 0.84, false);
                        }

                        this.ring(var1, var10);
                        this.cloud(var1, ParticleTypes.END_ROD, 14);
                    }

                    if (this.form == 32 && var2 == 19) {
                        this.cut(var1, 3.65, -1.0, 9.0F, 0.72, false);
                    }

                    if (this.form == 33 && var2 == 18) {
                        this.cut(var1, 6.2, -1.0, 6.0F, 0.5, false);
                    }
                    break;
                case ULTIMATE:
                    if (var2 == 26) {
                        Vec3 var9 = this.shotOrigin;
                        if (this.target >= 0) {
                            if (!(var1.level().getEntity(this.target) instanceof LivingEntity var12)
                                || !this.valid(var1, var12)
                                || var12.distanceToSqr(var1) > 324.0) {
                                return true;
                            }

                            var9 = var12.position();
                        }

                        if (var9 == null) {
                            return true;
                        }

                        double var13 = this.form == 33 ? 5.35 : 4.15;
                        int var6 = 0;

                        for (LivingEntity var8 : this.nearby(var1, 23.0)) {
                            if (!(var8.distanceToSqr(var9) > var13 * var13) && this.hit(var1, var8, this.form == 33 ? 29.0F : 24.0F, this.form == 33 ? 1.35 : 0.78)) {
                                if (this.form == 31) {
                                    this.energy = Math.min(100, this.energy + 10);
                                }

                                if (this.form == 32 && !defending(var8, var1)) {
                                    var8.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 28, 0, false, false), var1);
                                }

                                if (++var6 >= 12) {
                                    break;
                                }
                            }
                        }

                        var1.serverLevel().sendParticles(ParticleTypes.END_ROD, var9.x, var9.y + 1.0, var9.z, 36, 0.8, 1.0, 0.8, 0.18);
                        var1.level().playSound(null, var9.x, var9.y + 1.0, var9.z, Mirror.sound("hit"), SoundSource.PLAYERS, 1.1F, 0.62F);
                    }
                    break;
                case SHIFT:
                    if (var2 == 16 && Mirror.is(this.nextForm)) {
                        this.prismForm = this.form = this.nextForm;
                        this.nextForm = 0;
                        this.ring(var1, 1.9);
                        this.cloud(var1, ParticleTypes.END_ROD, 18);
                        this.sync(var1);
                    }
            }

            return true;
        }
    }

    boolean orbitMove(ServerPlayer var1, int var2) {
        AizenCues.beat(var1, this.form, this.move, this.target, var2);
        switch (this.move) {
            case DASH:
                if (var2 >= 2 && var2 <= 5 && !var1.horizontalCollision) {
                    this.launch(var1, 0.58 + Nine.speed(this.form), Math.min(0.01, var1.getDeltaMovement().y));
                }

                if (var2 >= 2 && var2 <= 8) {
                    this.cut(var1, 2.3, -1.0, this.form == 45 ? 11.0F : 8.0F, this.form == 45 ? 0.85 : 0.23, true);
                }

                if (var2 == 2 || var2 == 7) {
                    this.cloud(var1, ParticleTypes.REVERSE_PORTAL, 9);
                }

                if (this.form == 42 && var2 == 2) {
                    this.losePursuit(var1, 8.0);
                }
                break;
            case FLURRY:
            case CYCLONE:
            case RIP:
            case DIVE:
            case PLUNGE:
            case CERO:
            case SLASH1:
            case SLASH2:
            case SLASH3:
            case COUNTER:
            case SLASH4:
            case SLASH5:
            case SMASH:
            case LUNGE:
            case DODGE_RIGHT:
            case DODGE_LEFT:
            case DODGE_BACK:
            case DODGE_FORWARD:
            case AWAKEN:
            case EXECUTION:
            case SAW_THROW:
            case REV_RUSH:
            case OVERDRIVE:
            case TRANSFORM:
            case REVERT:
            default:
                return false;
            case GRIP:
                if (var2 == 5 && var1.level().getEntity(this.target) instanceof LivingEntity held && var1.distanceToSqr(held) <= 225.0 && this.seize(var1, held, 0)) {
                    return true;
                }

                if (var2 == 8
                    && var1.level().getEntity(this.target) instanceof LivingEntity var3
                    && var1.distanceToSqr(var3) <= 225.0
                    && this.valid(var1, var3)
                    && this.hit(var1, var3, 7.0F, 0.0)
                    && !defending(var3, var1)) {
                    switch (this.form) {
                        case 41:
                            bindRods(var1, var3, 30);
                            return true;
                        case 42:
                            this.mislead(var1, var3, 46);
                            slow(var1, var3, 20, 2);
                            return true;
                        case 43:
                            drawIn(var3, var3.position(), 0.0, -0.66);
                            slow(var1, var3, 25, 3);
                            return true;
                        case 44:
                            drawIn(var3, var1.position(), 0.82, 0.07);
                            slow(var1, var3, 39, 5);
                            return true;
                        case 45:
                            bindRods(var1, var3, 24);
                            if (var1.tickCount < this.wardUntil) {
                                this.restore(var1, 7);
                            }

                            return true;
                        case 46:
                            bindRods(var1, var3, 32);
                            if (var3 instanceof Rival var5) {
                                var5.stagger(9);
                            }

                            return true;
                        case 47:
                            lift(var3, 0.83);
                            this.safeUntil = var1.tickCount + 42;
                            return true;
                        case 48:
                            drawIn(var3, var1.position(), 1.57, 0.24);
                            this.restore(var1, 5);
                            return true;
                        case 49:
                            bindRods(var1, var3, 44);
                            darken(var1, var3, 25);
                    }
                }
                break;
            case WAVE:
                if (var2 == 9) {
                    this.orbitRay(var1, false);
                }
                break;
            case SIGNATURE:
                this.orbitArt(var1, var2);
                break;
            case CROSS:
                if (var2 == 5 && (this.form == 41 || this.form == 42 || this.form >= 45 && this.form <= 47) && this.seize(var1, this.ahead(var1, 7.5), 1)) {
                    return true;
                }

                if (var2 == 13) {
                    this.orbitRay(var1, true);
                }
                break;
            case BURST:
                if (var2 == 12 || var2 == 19 && (this.form == 42 || this.form == 46 || this.form == 48)) {
                    this.orbitPulse(var1, var2);
                }
                break;
            case ULTIMATE:
                this.orbitFinal(var1, var2);
                break;
            case SHIFT:
                if (var2 == Release.reveal(this.nextForm) && Nine.is(this.nextForm)) {
                    this.orbitForm = this.form = this.nextForm;
                    this.nextForm = 0;
                    this.wardUntil = -1;
                    this.hypnotized.clear();
                    this.sync(var1);
                }
        }

        return true;
    }

    static void slow(ServerPlayer var0, LivingEntity var1, int var2, int var3) {
        var1.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, var2, var3, false, true), var0);
    }

    static void lift(LivingEntity var0, double var1) {
        if (!var0.isPassenger()) {
            var0.push(0.0, var1 * (1.0 - var0.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            var0.hurtMarked = true;
        }
    }

    static void drawIn(LivingEntity var0, Vec3 var1, double var2, double var4) {
        if (!var0.isPassenger()) {
            double var6 = 1.0 - Math.min(1.0, var0.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (!(var6 <= 0.0)) {
                Vec3 var8 = var1.subtract(var0.position()).multiply(1.0, 0.0, 1.0);
                Vec3 var9 = var8.normalize().scale(Math.min(var2, var8.length() * 0.33)).add(0.0, var4, 0.0);
                var0.setDeltaMovement(var0.getDeltaMovement().lerp(var9, var6));
                var0.hurtMarked = true;
            }
        }
    }

    void losePursuit(ServerPlayer var1, double var2) {
        for (LivingEntity var5 : this.nearby(var1, var2)) {
            if (var5 instanceof Mob) {
                Mob var6 = (Mob)var5;
                if (var6.getTarget() == var1) {
                    var6.setTarget(null);
                }
            }
        }
    }

    void restore(ServerPlayer var1, int var2) {
        this.energy = Math.min(100, this.energy + var2);
        Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), this.state(var1));
    }

    static void bindRods(ServerPlayer var0, LivingEntity var1, int var2) {
        drawIn(var1, var1.position(), 0.0, -0.05);
        slow(var0, var1, var2, 6);
        var1.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, var2, 0, false, true), var0);
    }

    static void darken(ServerPlayer var0, LivingEntity var1, int var2) {
        var1.addEffect(new MobEffectInstance(MobEffects.DARKNESS, var2, 0, false, false), var0);
    }

    void mislead(ServerPlayer var1, LivingEntity var2, int var3) {
        if (var2.isAlive() && !defending(var2, var1)) {
            this.hypnotized.merge(var2.getUUID(), var1.tickCount + var3, Math::max);
            if (var2 instanceof Mob var4 && var4.getTarget() == var1) {
                var4.setTarget(null);
                var4.getNavigation().stop();
            }
        }
    }

    void deceiveObserver(ServerPlayer var1, double var2, int var4) {
        if (this.target >= 0 && var1.level().getEntity(this.target) instanceof LivingEntity var5) {
            double var8 = var1.distanceToSqr(var5);
            if (var8 > var2 * var2 && var8 <= 196.0 && this.valid(var1, var5) && var5.hasLineOfSight(var1)) {
                this.mislead(var1, var5, var4);
            }
        }
    }

    void fragor(ServerPlayer var1, LivingEntity var2) {
        ServerLevel var3 = var1.serverLevel();
        var3.sendParticles(ParticleTypes.DRAGON_BREATH, var2.getX(), var2.getY(0.5), var2.getZ(), 25, 0.42, 0.52, 0.42, 0.085);
        List<LivingEntity> var4 = var3.getEntitiesOfClass(
            LivingEntity.class,
            var2.getBoundingBox().inflate(3.0),
            var3x -> var3x != var2 && var3x.distanceToSqr(var2) <= 9.0 && this.valid(var1, var3x) && var2.hasLineOfSight(var3x)
        );
        var4.sort(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(var2)));
        int var5 = 0;

        for (LivingEntity var7 : var4) {
            if (this.hit(var1, var7, 7.0F, 0.0) && !defending(var7, var1)) {
                drawIn(var7, var2.position(), 0.62, 0.17);
            }

            if (++var5 >= 5) {
                break;
            }
        }
    }

    void orbitRay(ServerPlayer var1, boolean var2) {
        boolean var3 = var2 && (this.form == 41 || this.form == 42 || this.form == 45 || this.form == 47);
        Vec3 var4 = var2 ? Vec3.directionFromRotation(0.0F, var1.getYRot()) : var1.getLookAngle();
        Vec3 var5 = var1.getEyePosition().add(0.0, var2 ? -0.5 : -0.21, 0.0);
        double var6 = var3 ? 6.0 : (var2 ? 14.0 : 22.0);
        Vec3 var8 = this.prismEnd(var1, var5, var4, var6);
        List<LivingEntity> var9 = this.nearby(var1, var6 + 1.0);
        var9.sort(Comparator.comparingDouble(var1xx -> var1xx.distanceToSqr(var1)));
        int var10 = 0;

        for (LivingEntity var12 : var9) {
            if (var3) {
                Vec3 var13 = var12.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0);
                if (var1.distanceToSqr(var12) > 36.0 || var13.lengthSqr() > 0.4 && var13.normalize().dot(var4) < 0.462) {
                    continue;
                }
            } else {
                AABB var17 = var12.getBoundingBox().inflate(var2 ? 1.26 : 0.42);
                if (!var17.contains(var5) && var17.clip(var5, var8).isEmpty()) {
                    continue;
                }
            }
            double var18 = switch (this.form) {
                case 42 -> 0.12;
                default -> var2 ? 0.8 : 0.26;
                case 45 -> var2 ? 1.66 : 1.0;
                case 48, 49 -> 0.0;
            };
            boolean var15 = this.form == 42 && this.hypnotized.getOrDefault(var12.getUUID(), -1) > var1.tickCount;
            float var16 = var2 ? 16.0F : 11.0F;
            if (var15 && var2) {
                var16 += 5.0F;
            }

            if (this.form == 47 && !var12.onGround()) {
                var16 += 4.0F;
            }

            if (this.hit(var1, var12, var16, var18)) {
                var10++;
                if (!defending(var12, var1)) {
                    switch (this.form) {
                        case 41:
                            if (var10 == 1) {
                                this.restore(var1, var2 ? 9 : 5);
                            }
                            break;
                        case 42:
                            if (var2 && var15) {
                                this.hypnotized.remove(var12.getUUID());
                                this.restore(var1, 8);
                            }

                            if (!var2) {
                                this.mislead(var1, var12, 38);
                            }

                            slow(var1, var12, var2 ? 26 : 16, 2);
                            break;
                        case 43:
                            if (var2) {
                                if (!var12.fireImmune()) {
                                    var12.setSecondsOnFire(3);
                                }
                            } else {
                                drawIn(var12, var12.position(), 0.0, -0.61);
                                slow(var1, var12, 23, 2);
                            }
                            break;
                        case 44:
                            if (var2) {
                                if (!var12.fireImmune()) {
                                    var12.setSecondsOnFire(2);
                                }
                            } else {
                                slow(var1, var12, 17, 2);
                            }
                            break;
                        case 45:
                            if (var2) {
                                var12.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false), var1);
                            }
                            break;
                        case 46:
                            if (var10 == 1) {
                                this.readyAt[10] = Math.max(var1.tickCount, this.readyAt[10] - (var2 ? 24 : 13));
                            }
                            break;
                        case 47:
                            lift(var12, var2 ? 0.57 : 0.45);
                            break;
                        case 48:
                            if (!var2) {
                                this.fragor(var1, var12);
                                lift(var12, 0.55);
                            } else {
                                drawIn(var12, var1.position(), 1.3, 0.16);
                            }
                            break;
                        case 49:
                            drawIn(var12, var12.position(), 0.0, var2 ? -0.6 : 0.0);
                            slow(var1, var12, var2 ? 37 : 20, 4);
                    }
                }

                if (var10 >= 8 || !var2 && this.form != 41 && this.form != 44 && this.form != 46) {
                    break;
                }
            }
        }
    }

    void orbitPulse(ServerPlayer var1, int var2) {
        double var3 = Nine.radius(this.form);
        boolean var5 = var2 == 19;
        if (this.form == 42 && !var5) {
            this.losePursuit(var1, var3);
            this.deceiveObserver(var1, var3, 34);
        }

        Vec3 var6 = Vec3.directionFromRotation(0.0F, var1.getYRot());
        int var7 = 0;

        for (LivingEntity var9 : this.nearby(var1, var3)) {
            if (this.form != 41 || !(var9.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0).normalize().dot(var6) < 0.38)) {
                float var10 = switch (this.form) {
                    case 41 -> 6.0F;
                    case 42 -> var5 ? 9.0F : 6.0F;
                    default -> 13.0F;
                    case 45 -> var1.tickCount < this.wardUntil ? 15.0F + this.absorbedPressure * 0.66F : 12.0F;
                    case 46 -> var5 ? 7.0F : 8.0F;
                    case 48 -> var5 ? 11.0F : 5.0F;
                    case 49 -> 11.0F;
                };

                double var11 = switch (this.form) {
                    case 41 -> 1.45;
                    case 42, 46, 48 -> var5 ? 0.85 : 0.0;
                    default -> 0.33;
                    case 45 -> 1.7;
                    case 49 -> 0.0;
                };
                if (this.hit(var1, var9, var10, var11)) {
                    var7++;
                    if (!defending(var9, var1)) {
                        switch (this.form) {
                            case 41:
                                if (var7 == 1) {
                                    this.restore(var1, 8);
                                }
                                break;
                            case 42:
                                if (!var5) {
                                    slow(var1, var9, 15, 4);
                                    this.mislead(var1, var9, 34);
                                }
                                break;
                            case 43:
                                drawIn(var9, var1.position(), 0.71, 0.15);
                                slow(var1, var9, 22, 3);
                                break;
                            case 44:
                                bindRods(var1, var9, 26);
                                drawIn(var9, var9.position(), 0.0, -0.8);
                                if (var7 == 1) {
                                    this.restore(var1, 6);
                                }
                            case 45:
                            default:
                                break;
                            case 46:
                                if (!var5) {
                                    drawIn(var9, var1.position(), 0.46, 0.14);
                                }
                                break;
                            case 47:
                                lift(var9, 0.67);
                                break;
                            case 48:
                                if (!var5) {
                                    drawIn(var9, var1.position(), 0.92, 0.12);
                                }
                                break;
                            case 49:
                                drawIn(var9, var9.position(), 0.0, 0.02);
                                slow(var1, var9, 40, 5);
                        }
                    }

                    if (var7 >= 12) {
                        break;
                    }
                }
            }
        }

        if (this.form == 45 && var7 > 0) {
            this.absorbedPressure = 0.0F;
        }
    }

    void orbitArt(ServerPlayer var1, int var2) {
        if (this.form == 42 && var2 >= 10 && var2 <= 13 && !var1.horizontalCollision) {
            if (var2 == 10) {
                this.losePursuit(var1, 8.0);
            }

            this.launch(var1, 1.06, 0.009);
            this.cut(var1, 1.92, -1.0, 14.0F, 0.34, true);
        }

        if (var2 == 14) {
            double var3 = Nine.radius(this.form);
            switch (this.form) {
                case 41:
                    int var11 = 0;

                    for (LivingEntity var15 : this.nearby(var1, 10.0)) {
                        if (!(var15.getLookAngle().dot(var1.getEyePosition().subtract(var15.getEyePosition()).normalize()) < 0.35)) {
                            if (!defending(var15, var1)) {
                                this.mislead(var1, var15, 62);
                            }

                            if (++var11 == 10) {
                                break;
                            }
                        }
                    }

                    this.cut(var1, var3, -0.1, 8.0F, 0.18, false);
                    break;
                case 42:
                    this.cut(var1, 3.45, -1.0, 14.0F, 0.73, true);
                    this.cloud(var1, ParticleTypes.SMOKE, 5);
                    break;
                case 43:
                default:
                    int var10 = 0;
                    if (this.form == 49) {
                        this.deceiveObserver(var1, var3, 45);
                    }

                    if (this.form == 47) {
                        this.safeUntil = var1.tickCount + 50;
                        var1.fallDistance = 0.0F;
                        if (!var1.getAbilities().flying) {
                            this.launch(var1, 0.25, 0.77);
                        }
                    }

                    Vec3 var13 = Vec3.directionFromRotation(0.0F, var1.getYRot());

                    for (LivingEntity var8 : this.nearby(var1, this.form == 43 ? 7.0 : var3)) {
                        Vec3 var9 = var8.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0);
                        if ((this.form != 43 || !(var9.lengthSqr() > 0.18) || !(var9.normalize().dot(var13) < 0.766))
                            && this.hit(var1, var8, this.form == 43 ? 18.0F : (this.form == 49 ? 10.0F : 14.0F), this.form == 43 ? 0.33 : 0.0)) {
                            var10++;
                            if (!defending(var8, var1)) {
                                switch (this.form) {
                                    case 43:
                                        lift(var8, 0.73);
                                        slow(var1, var8, 25, 3);
                                    case 44:
                                    case 45:
                                    case 46:
                                    default:
                                        break;
                                    case 47:
                                        drawIn(var8, var8.position(), 0.0, 0.85);
                                        slow(var1, var8, 25, 2);
                                        break;
                                    case 48:
                                        drawIn(var8, var1.position(), 1.03, 0.23);
                                        if (var10 <= 3) {
                                            this.restore(var1, 5);
                                            var1.heal(0.8F);
                                        }
                                        break;
                                    case 49:
                                        drawIn(var8, var8.position(), 0.0, 0.015);
                                        slow(var1, var8, 50, 6);
                                        this.mislead(var1, var8, 45);
                                        var8.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 48, 0, false, true), var1);
                                }
                            }

                            if (var10 >= 10) {
                                return;
                            }
                        }
                    }
                    break;
                case 44:
                    if (var1.level().getEntity(this.target) instanceof LivingEntity var5
                        && var1.distanceToSqr(var5) <= 225.0
                        && this.valid(var1, var5)
                        && this.hit(var1, var5, 11.0F, 0.0)
                        && !defending(var5, var1)) {
                        bindRods(var1, var5, 54);
                        if (var5 instanceof Rival var12) {
                            var12.stagger(11);
                        }

                        this.restore(var1, 9);
                    }
                    break;
                case 45:
                    this.wardUntil = var1.tickCount + 64;
                    this.absorbedPressure = 0.0F;
                    this.cut(var1, var3, -1.0, 8.0F, 1.45, false);
                    var1.displayClientMessage(Component.translatable("ichi.orbit.ward"), true);
                    break;
                case 46:
                    this.chainArc(var1);
            }
        }
    }

    void chainArc(ServerPlayer var1) {
        if (var1.level().getEntity(this.target) instanceof LivingEntity var2 && !(var1.distanceToSqr(var2) > 225.0) && this.valid(var1, var2)) {
            List<LivingEntity> var13 = this.nearby(var1, 22.0);
            LivingEntity var4 = var2;

            for (int var5 = 0; var5 < 5 && this.hit(var1, var4, (float)(16 - 2 * var5), 0.13) && !defending(var4, var1); var5++) {
                slow(var1, var4, 17, 3);
                if (var4 instanceof Rival var6) {
                    var6.stagger(4);
                }

                var1.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, var4.getX(), var4.getY(0.58), var4.getZ(), 12, 0.24, 0.38, 0.24, 0.12);
                var13.remove(var4);
                LivingEntity var14 = null;
                double var7 = 25.0;

                for (LivingEntity var10 : var13) {
                    double var11 = var10.distanceToSqr(var4);
                    if (var11 < var7 && var4.hasLineOfSight(var10)) {
                        var7 = var11;
                        var14 = var10;
                    }
                }

                if (var14 == null) {
                    break;
                }

                var4 = var14;
            }

            return;
        }
    }

    void orbitFinal(ServerPlayer var1, int var2) {
        if (Nine.finalBeat(this.form, var2) && this.shotOrigin != null) {
            label215:
            if (var2 <= 26 && this.target >= 0) {
                if (var1.level().getEntity(this.target) instanceof LivingEntity var4 && var4.isAlive()) {
                    if (!this.valid(var1, var4) || var1.distanceToSqr(var4) > 324.0) {
                        this.shotOrigin = null;
                        return;
                    }

                    this.shotOrigin = var4.position();
                    break label215;
                }

                if (this.struck.isEmpty()) {
                    this.shotOrigin = null;
                    return;
                }
            }

            if (!(var1.distanceToSqr(this.shotOrigin) > 484.0)) {
                double var17 = Nine.radius(this.form);
                int var5 = 0;
                List<LivingEntity> var6 = this.nearby(var1, 28.0);
                var6.sort(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(this.shotOrigin)));

                for (LivingEntity var8 : var6) {
                    double var9 = var8.distanceToSqr(this.shotOrigin);
                    if (var9 > var17 * var17) {
                        break;
                    }

                    boolean var11 = var8.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    boolean var12 = var1.tickCount < this.wardUntil;

                    float var13 = switch (this.form) {
                        case 41 -> var2 == 26 ? 10.0F : 9.0F;
                        case 42 -> var2 == 18 ? 4.0F : (this.hypnotized.getOrDefault(var8.getUUID(), -1) > var1.tickCount ? 25.0F : 20.0F);
                        case 43 -> var2 < 26 ? 4.0F : (var9 < 4.0 ? 26.0F : 17.0F);
                        case 44 -> var11 ? 8.0F : 6.0F;
                        case 45 -> var12 ? 25.0F + this.absorbedPressure : 23.0F;
                        case 46 -> var2 == 26 ? 16.0F : 14.0F;
                        case 47 -> var2 == 20 ? 4.0F : (var2 == 26 ? 12.0F : (var2 == 30 ? 8.0F : 10.0F));
                        case 48 -> var2 < 26 ? 3.0F : (float)(28.0 - 9.0 * Math.sqrt(var9) / var17);
                        case 49 -> var2 == 34 ? 11.0F : (var2 >= 26 ? 6.0F : 5.0F);
                        default -> 0.0F;
                    };

                    double var14 = switch (this.form) {
                        case 41 -> var2 == 32 ? 1.03 : 0.0;
                        case 42 -> var2 == 26 ? 0.85 : 0.0;
                        default -> 0.0;
                        case 45 -> var12 ? 1.95 : 1.65;
                        case 46 -> var2 == 32 ? 1.11 : 0.0;
                        case 48 -> var2 == 26 ? 1.54 : 0.0;
                    };
                    if (this.hit(var1, var8, var13, var14)) {
                        this.struck.add(var8.getId());
                        var5++;
                        if (!defending(var8, var1)) {
                            switch (this.form) {
                                case 41:
                                    if (var2 == 26) {
                                        this.mislead(var1, var8, 55);
                                    }

                                    if (var2 < 32) {
                                        drawIn(var8, this.shotOrigin, 0.52, 0.05);
                                    }
                                    break;
                                case 42:
                                    if (var2 == 18) {
                                        this.mislead(var1, var8, 60);
                                        drawIn(var8, this.shotOrigin, 1.0, 0.05);
                                    } else {
                                        slow(var1, var8, 24, 3);
                                    }
                                    break;
                                case 43:
                                case 47:
                                    if (var2 < 26) {
                                        drawIn(var8, this.shotOrigin, 1.1, 0.04);
                                        darken(var1, var8, 34);
                                        slow(var1, var8, 25, 5);
                                    } else {
                                        drawIn(var8, this.shotOrigin, 0.66, -0.68);
                                        slow(var1, var8, 22, 4);
                                        if (var8 instanceof Rival var20) {
                                            var20.stagger(6);
                                        }
                                    }
                                    break;
                                case 44:
                                    bindRods(var1, var8, var2 == 29 ? 45 : 14);
                                    if (var2 == 29 && var8 instanceof Rival var16) {
                                        var16.stagger(10);
                                    }
                                case 45:
                                default:
                                    break;
                                case 46:
                                    if (var2 == 26) {
                                        slow(var1, var8, 12, 4);
                                        drawIn(var8, this.shotOrigin, 0.6, 0.14);
                                    }
                                    break;
                                case 48:
                                    if (var2 < 26) {
                                        drawIn(var8, this.shotOrigin, 0.93, 0.12);
                                    } else if (var5 <= 3) {
                                        this.restore(var1, 6);
                                    }
                                    break;
                                case 49:
                                    if (var2 < 34) {
                                        drawIn(var8, this.shotOrigin, 0.88, var2 == 26 ? 0.38 : 0.075);
                                        slow(var1, var8, 20, 4);
                                    } else {
                                        drawIn(var8, this.shotOrigin, 0.34, -0.82);
                                        slow(var1, var8, 32, 5);
                                    }
                            }
                        }

                        if (var5 >= 12) {
                            break;
                        }
                    }
                }

                if (this.form == 45 && var5 > 0 && var1.tickCount < this.wardUntil) {
                    var1.heal(Math.min(4.0F, this.absorbedPressure * 0.35F));
                    this.absorbedPressure = 0.0F;
                }

                if (var2 == 26) {
                    Vec3 var18 = this.shotOrigin;

                    String var19 = switch (this.form) {
                        case 41, 42 -> "cut";
                        case 43, 47 -> "collapse";
                        case 44 -> "pierce";
                        case 45 -> "field";
                        case 46, 48 -> "fragor";
                        default -> "pressure";
                    };
                    var1.level()
                        .playSound(
                            null,
                            var18.x,
                            var18.y + 1.0,
                            var18.z,
                            Denji.sound("aizen_" + var19),
                            SoundSource.PLAYERS,
                            1.02F,
                            this.form == 47 ? 0.86F : 1.0F
                        );
                }
            }
        }
    }

    void pressure(ServerPlayer var1, int var2) {
        Pressure.Pulse var3 = Pressure.pulse(this.form, var2);
        if (var3 != null) {
            int var4 = 0;

            for (LivingEntity var6 : this.nearby(var1, var3.outer())) {
                double var7 = (double)var1.distanceTo(var6);
                if (var3.contains(var7) && this.hit(var1, var6, Pressure.damage(this.form, var3, var7), var3.force())) {
                    if (!defending(var6, var1)) {
                        Pressure.apply(var1, var6, var3);
                    }

                    if (++var4 == 10) {
                        break;
                    }
                }
            }

            if (var4 > 0) {
                if (this.form == 19) {
                    this.energy = Math.min(100, this.energy + Math.min(var4 * 6, 18));
                    this.sync(var1);
                }

                if (this.form == 15) {
                    var1.heal(1.5F);
                }
            }

            if (var2 == 12) {
                this.ring(var1, var3.outer() * 0.83);
            }
        }
    }

    void special(ServerPlayer var1, int var2) {
        if (this.art != null && this.form == this.art.form && !var1.isPassenger() && !var1.isFallFlying()) {
            this.art.step(var1, var2);
            Signature.Beat var3 = this.art.beat(var2);
            if (var3 != null) {
                int var4 = 0;

                for (LivingEntity var6 : this.nearby(var1, var3.reach() + 1.5)) {
                    if (this.art.touches(var1, var6, var3) && this.hit(var1, var6, var3.damage(), var3.force())) {
                        boolean var7 = defending(var6, var1);
                        if (!var7) {
                            this.art.after(var1, var6, var3);
                        }

                        if (this.form == 19 && var3.id() == 2 && !this.art.refunded) {
                            this.art.refunded = true;
                            this.energy = Math.min(100, this.energy + 14);
                            this.sync(var1);
                        }

                        if (++var4 >= 10) {
                            break;
                        }
                    }
                }
            }
        }
    }

    void sawShot(ServerPlayer var1, int var2) {
        if (var2 >= 5 && var2 <= 14) {
            if (var2 == 5) {
                this.shotOrigin = var1.getEyePosition().add(0.0, -0.27, 0.0);
                this.shotAim = var1.getLookAngle().normalize();
                this.rangeLimit = 16.0;
            }

            double var3 = (double)(var2 - 5) * 1.6;
            if (this.shotOrigin != null && !(var3 >= this.rangeLimit)) {
                Vec3 var5 = this.shotOrigin.add(this.shotAim.scale(var3));
                Vec3 var6 = this.shotOrigin.add(this.shotAim.scale(Math.min(this.rangeLimit, var3 + 1.6)));
                BlockHitResult var7 = var1.level().clip(new ClipContext(this.shotOrigin, var6, Block.COLLIDER, Fluid.NONE, var1));
                if (var7.getType() == Type.BLOCK) {
                    var6 = var7.getLocation();
                    this.rangeLimit = this.shotOrigin.distanceTo(var6);
                    if (var3 > this.rangeLimit) {
                        return;
                    }
                }

                Vec3 var8 = new Vec3(-this.facing.z, 0.0, this.facing.x).normalize();
                Vec3 var9 = this.shotAim.cross(var8).normalize();

                for (int var10 = 0; var10 < 13; var10++) {
                    double var11 = (double)var10 * Math.PI * 2.0 / 13.0 + (double)var2 * 0.8;
                    double var13 = (var10 & 1) == 0 ? 0.68 : 0.51;
                    Vec3 var15 = var6.add(var8.scale(var13 * Math.cos(var11))).add(var9.scale(var13 * Math.sin(var11)));
                    var1.serverLevel()
                        .sendParticles(
                            var10 % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME,
                            var15.x,
                            var15.y,
                            var15.z,
                            1,
                            0.0,
                            0.0,
                            0.0,
                            0.005
                        );
                }

                for (LivingEntity var17 : var1.level().getEntitiesOfClass(LivingEntity.class, new AABB(var5, var6).inflate(0.77), var2x -> this.valid(var1, var2x))) {
                    if (this.struck.size() >= 9) {
                        break;
                    }

                    AABB var12 = var17.getBoundingBox().inflate(0.75);
                    if ((var12.contains(var5) || var12.clip(var5, var6).isPresent()) && this.struck.add(var17.getId())) {
                        this.hit(var1, var17, 13.0F, 0.72);
                    }
                }
            }
        }
    }

    void ranged(ServerPlayer var1, int var2) {
        int var3 = switch (this.move) {
            case WAVE -> 8;
            case CROSS -> 11;
            case CERO -> 16;
            default -> 23;
        };
        int var4 = var2 - var3;
        boolean var5 = this.move == Denji.Move.CERO || this.move == Denji.Move.ULTIMATE;
        if (var4 >= 0 && var4 < (var5 ? 1 : 10)) {
            double var6 = switch (this.move) {
                case WAVE -> 2.0;
                case CROSS -> 2.3;
                case CERO -> 28.0;
                default -> 31.0;
            };
            if (var4 == 0) {
                this.shotOrigin = var1.getEyePosition().add(0.0, -0.22, 0.0);
                this.shotAim = var1.getLookAngle().normalize();
                this.rangeLimit = var6 * (double)(var5 ? 1 : 10);
            }

            if (this.shotOrigin != null && !((double)var4 * var6 >= this.rangeLimit)) {
                Vec3 var8 = this.shotOrigin.add(this.shotAim.scale((double)var4 * var6));
                Vec3 var9 = this.shotOrigin.add(this.shotAim.scale(Math.min(this.rangeLimit, (double)(var4 + 1) * var6)));
                BlockHitResult var10 = var1.level().clip(new ClipContext(this.shotOrigin, var9, Block.COLLIDER, Fluid.NONE, var1));
                if (var10.getType() == Type.BLOCK) {
                    var9 = var10.getLocation();
                    this.rangeLimit = var9.distanceTo(this.shotOrigin);
                    if (this.rangeLimit < (double)var4 * var6) {
                        return;
                    }

                    if (var5 || this.move == Denji.Move.CROSS) {
                        Destruction.impact(var1, var9, this.shotAim, this.move == Denji.Move.ULTIMATE ? 1.0 : 0.69);
                    }
                }
                double var11 = switch (this.move) {
                    case WAVE -> 1.15;
                    case CROSS -> 1.65;
                    case CERO -> 1.0;
                    default -> 2.5;
                };
                if (this.met(var1, var8, var9, var11, var5)) {
                    this.rangeLimit = 0.0;
                    return;
                }

                for (LivingEntity var14 : var1.level().getEntitiesOfClass(LivingEntity.class, new AABB(var8, var9).inflate(var11), var2x -> this.valid(var1, var2x))) {
                    if (this.struck.size() >= 18) {
                        break;
                    }

                    if (!this.struck.contains(var14.getId())) {
                        AABB var15 = var14.getBoundingBox().inflate(var11);
                        if (var15.contains(var8) || !var15.clip(var8, var9).isEmpty()) {
                            this.struck.add(var14.getId());

                            float var16 = switch (this.move) {
                                case WAVE -> this.form <= 12 ? 9.0F : (this.form == 19 ? 12.0F : (this.form >= 14 ? 15.0F : 13.0F));
                                case CROSS -> 21.0F;
                                case CERO -> this.form >= 22 ? 26.0F : 22.0F;
                                default -> 38.0F;
                            };
                            this.hit(var1, var14, var16, var5 ? 1.38 : (this.move == Denji.Move.CROSS ? 1.01 : 0.8));
                        }
                    }
                }
            }
        }
    }

    boolean valid(ServerPlayer var1, LivingEntity var2) {
        if (Shade.friendly(var1, var2)) {
            return false;
        } else if (var2 != var1 && var2.isAlive() && !var2.isSpectator() && !(var2 instanceof Ally) && !(var2 instanceof ArmorStand) && !var1.isAlliedTo(var2)) {
            if (var2 instanceof TamableAnimal var3 && (var3.isOwnedBy(var1) || var3.isTame())) {
                return false;
            }

            if (var2 instanceof Player var4 && (!var1.canHarmPlayer(var4) || var4.isCreative())) {
                return false;
            }

            return var1.hasLineOfSight(var2);
        } else {
            return false;
        }
    }

    List<LivingEntity> nearby(ServerPlayer var1, double var2) {
        return var1.level().getEntitiesOfClass(LivingEntity.class, var1.getBoundingBox().inflate(var2), var4 -> var4.distanceToSqr(var1) <= var2 * var2 && this.valid(var1, var4));
    }

    void unlock(ServerPlayer var1) {
        if (this.lockId >= 0) {
            Denji.NET.send(PacketDistributor.PLAYER.with(() -> var1), new Denji.Marked(-1));
        }

        this.lockId = -1;
        this.lockUUID = null;
        this.obscured = 0;
    }

    static void lock(ServerPlayer var0, int var1) {
        Combat var2 = players.get(var0);
        if (var2 != null
            && var1 >= 0
            && var2.form != 0
            && var0.isAlive()
            && !var0.isSpectator()
            && var0.level().getEntity(var1) instanceof LivingEntity var3
            && var2.valid(var0, var3)
            && !var3.isInvisibleTo(var0)
            && var0.distanceToSqr(var3) <= 576.0) {
            var2.lockId = var1;
            var2.lockUUID = var3.getUUID();
            Mori.lock(var0);
            Audio30.lock(var0);
            var2.obscured = 0;
            Denji.NET.send(PacketDistributor.PLAYER.with(() -> var0), new Denji.Marked(var1));
        } else if (var2 != null && var2.lockId >= 0) {
            var2.unlock(var0);
        } else {
            Denji.NET.send(PacketDistributor.PLAYER.with(() -> var0), new Denji.Marked(-1));
        }
    }

    void checkLock(ServerPlayer var1) {
        if (this.form == 0
            || !(var1.level().getEntity(this.lockId) instanceof LivingEntity var2)
            || !var2.isAlive()
            || !var2.getUUID().equals(this.lockUUID)
            || var1.distanceToSqr(var2) > 1024.0
            || var2.isInvisibleTo(var1)) {
            this.unlock(var1);
        } else if (this.valid(var1, var2)) {
            this.obscured = 0;
        } else if (++this.obscured > 10) {
            this.unlock(var1);
        }
    }

    int acquire(ServerPlayer var1) {
        if (this.lockId >= 0
            && var1.level().getEntity(this.lockId) instanceof LivingEntity var2
            && var2.getUUID().equals(this.lockUUID)
            && var1.distanceToSqr(var2) <= 196.0
            && !var2.isInvisibleTo(var1)
            && this.valid(var1, var2)
            && var1.getLookAngle().dot(var2.getBoundingBox().getCenter().subtract(var1.getEyePosition()).normalize()) > 0.36) {
            return this.lockId;
        } else {
            Vec3 var11 = var1.getEyePosition();
            Vec3 var12 = var11.add(var1.getLookAngle().scale(14.0));
            BlockHitResult var4 = var1.level().clip(new ClipContext(var11, var12, Block.COLLIDER, Fluid.NONE, var1));
            if (var4.getType() != Type.MISS) {
                var12 = var4.getLocation();
            }

            int var5 = -1;
            double var6 = Double.MAX_VALUE;

            for (LivingEntity var9 : this.nearby(var1, 14.5)) {
                Optional var10 = var9.getBoundingBox().inflate(0.6).clip(var11, var12);
                if (var10.isPresent() && var11.distanceToSqr((Vec3)var10.get()) < var6) {
                    var6 = var11.distanceToSqr((Vec3)var10.get());
                    var5 = var9.getId();
                }
            }

            return var5;
        }
    }

    void cut(ServerPlayer var1, double var2, double var4, float var6, double var7, boolean var9) {
        Vec3 var10 = Vec3.directionFromRotation(0.0F, var1.getYRot());
        int var11 = 0;

        for (LivingEntity var13 : this.nearby(var1, var2)) {
            Vec3 var14 = var13.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0);
            if ((!(var14.lengthSqr() > 0.18) || !(var14.normalize().dot(var10) < var4)) && (!var9 || this.struck.add(var13.getId()))) {
                if (this.hit(var1, var13, var6, var7)) {
                    var11++;
                }

                if (this.move == Denji.Move.PARRY || var11 >= 12) {
                    break;
                }
            }
        }
    }

    void impact(ServerPlayer var1, LivingEntity var2, int var3) {
        if (Sung.is(this.form)) {
            Sung.impact(this, var1, var2, var3);
        } else if (Jin.is(this.form)) {
            Jin.impact(this, var1, var2, var3);
        } else if (Luffy.is(this.form)) {
            Luffy.impact(this, var1, var2, var3);
        } else {
            if (this.lastImpact != var1.tickCount && !defending(var2, var1)) {
                this.lastImpact = var1.tickCount;
                boolean var4 = var3 == 3;
                String var5 = this.orbit() ? "aizen_" : (!this.ichi() && !this.mirror() ? "" : "ichi_");
                String var6 = var5 + (var4 ? "impact_heavy" : "hit");
                float var7 = var4 ? 0.87F : 0.72F;
                if (this.orbit() && this.move == Denji.Move.ULTIMATE) {
                    if (this.age == 26) {
                        return;
                    }

                    if (this.form == 43 || this.form == 47 || this.form == 44) {
                        var6 = "aizen_pierce";
                    }

                    var7 = 0.7F;
                }

                if (this.move == Denji.Move.FLURRY || this.move == Denji.Move.CYCLONE || this.move == Denji.Move.RIP || this.move == Denji.Move.REV_RUSH) {
                    var7 *= 0.78F;
                }

                var1.level()
                    .playSound(
                        null,
                        var2.getX(),
                        var2.getY(0.58),
                        var2.getZ(),
                        Denji.sound(var6),
                        SoundSource.PLAYERS,
                        var7,
                        0.975F + var1.getRandom().nextFloat() * 0.05F
                    );
            }
        }
    }

    boolean hit(ServerPlayer var1, LivingEntity var2, float var3, double var4) {
        if (var2 instanceof ServerPlayer var6 && this.clash(var1, var6)) {
            return false;
        }

        if (var2 instanceof Rival r && this.mid(1) && var1.tickCount >= this.clashUntil && faces(var1, r) && r.meets(var1) && this.cross(var1, r)) {
            return false;
        }

        if (this.move != Denji.Move.WAVE && (this.move != Denji.Move.CROSS || this.mirror())
            || (!(var2 instanceof ServerPlayer q) || !cleaves(var1, q)) && (!(var2 instanceof Rival r) || !r.cleaves(var1))) {
            var3 *= Ichigo.multiplier(this.form);
            if (var2 instanceof Player) {
                var3 *= 0.39F;
            }

            boolean heavy = var4 >= 1.0
                && this.move != Denji.Move.EXECUTION
                && Ichigo.armed(this.form)
                && var1.tickCount >= this.pursuitReady
                && !Saga.busy(var2);
            if (heavy && !(var2 instanceof Player) && var2.getHealth() > 3.0F && var3 >= var2.getHealth()) {
                var3 = var2.getHealth() - 1.0F;
            }

            int var11 = var2.invulnerableTime;
            if ((
                    this.orbit() && this.move == Denji.Move.ULTIMATE
                        || this.move == Denji.Move.GRIP
                        || this.move == Denji.Move.REV_RUSH
                        || this.move == Denji.Move.OVERDRIVE
                        || this.move == Denji.Move.BURST
                        || this.move == Denji.Move.SIGNATURE
                        || this.move == Denji.Move.EXECUTION
                        || this.move == Denji.Move.FLURRY
                        || this.move.clip.startsWith("slash")
                        || this.move == Denji.Move.RIP
                        || this.move == Denji.Move.CYCLONE
                        || this.move == Denji.Move.HOOK
                        || this.move == Denji.Move.SLASH4
                        || this.move == Denji.Move.SLASH5
                        || this.move == Denji.Move.COUNTER
                        || this.move == Denji.Move.SMASH
                )
                && var2.getLastHurtByMob() == var1) {
                var2.invulnerableTime = 0;
            }

            if (!var2.hurt(var1.damageSources().playerAttack(var1), var3)) {
                var2.invulnerableTime = var11;
                return false;
            } else {
                if (this.form == 42 && this.move == Denji.Move.SIGNATURE) {
                    this.mislead(var1, var2, 40);
                }

                if (heavy && var2.isAlive() && !defending(var2, var1)) {
                    this.pursued = var2.getUUID();
                    this.pursuitFrom = var1.tickCount + 3;
                    this.pursuitUntil = var1.tickCount + 34;
                }

                Combat var7 = var2 instanceof ServerPlayer var8 ? players.get(var8) : null;
                if (var7 != null) {
                    Drama.exchange(var1, var2, false);
                }

                if ((var7 != null || var2 instanceof Rival) && var2.getHealth() <= var2.getMaxHealth() * 0.38F) {
                    Drama.exchange(var1, var2, true);
                }

                if (var7 == null || var7.move != Denji.Move.GUARD || !frontal((ServerPlayer)var2, var1)) {
                    Flight.strike(var1, var2, this.move, var4, var3);
                    Rubber.struck(var1, var2, var4);
                    if (this.move != Denji.Move.EXECUTION) {
                        Flow.hang(this, var1, var2, var4);
                    }

                    if (var4 >= 0.8 && var2 instanceof ServerPlayer flying && var2.isAlive()) {
                        thrown(flying, var1);
                    }
                }
                int var12 = switch (this.move) {
                    case DASH, SLASH3, SLASH4 -> 2;
                    default -> 1;
                    case CROSS, DIVE, CERO, ULTIMATE, COUNTER, SLASH5, SMASH -> 3;
                };
                if (this.move == Denji.Move.EXECUTION) {
                    var12 = this.age == Finale.end(this.form) ? 3 : 2;
                }

                if (this.move == Denji.Move.AWAKEN || this.move == Denji.Move.PLUNGE) {
                    var12 = 3;
                }

                if (this.move == Denji.Move.SAW_THROW || this.move == Denji.Move.GRIP) {
                    var12 = 2;
                }

                if (this.move == Denji.Move.OVERDRIVE || this.move == Denji.Move.REV_RUSH) {
                    var12 = var4 >= 1.0 ? 3 : 2;
                }

                if (this.move == Denji.Move.SIGNATURE || this.move == Denji.Move.BURST) {
                    var12 = var4 >= 0.85 ? 3 : 2;
                }

                if (!Kata.live(this)) {
                    this.impact(var1, var2, var12);
                    Denji.strikeEffect(var1, var2, CombatBar.clip(this.form, this.move, (float)this.age), var12);
                }
                this.gain(var1, this.move == Denji.Move.COUNTER ? 22 : (var12 == 3 ? 17 : 11));
                if (this.ichi()) {
                    if (Ichigo.cost(this.move) == 0) {
                        this.energy = Math.min(100, this.energy + 5);
                    }

                    if (var1.tickCount >= this.styleReady) {
                        int var9 = switch (this.form) {
                            case 11 -> this.move == Denji.Move.SLASH2 ? 6 : -1;
                            case 12 -> this.move == Denji.Move.COUNTER ? 10 : -1;
                            case 13 -> this.move == Denji.Move.SMASH ? 1 : -1;
                            case 14 -> this.move == Denji.Move.DASH ? 7 : -1;
                            case 15 -> this.move == Denji.Move.SLASH5 ? 4 : -1;
                            case 16 -> this.move == Denji.Move.CERO ? 3 : -1;
                            case 17 -> this.move == Denji.Move.LUNGE ? 5 : -1;
                            case 18 -> this.move == Denji.Move.BURST ? 9 : -1;
                            case 19 -> this.move == Denji.Move.FLURRY ? 0 : -1;
                            case 20 -> this.move == Denji.Move.DASH ? 8 : -1;
                            case 21 -> this.move == Denji.Move.SLASH3 ? 2 : -1;
                            case 22 -> this.move == Denji.Move.CROSS ? 4 : -1;
                            case 23 -> this.move == Denji.Move.SMASH ? 9 : -1;
                            case 24 -> this.move == Denji.Move.CERO ? 10 : -1;
                            default -> -1;
                        };
                        if (var9 >= 0 && this.readyAt[var9] > var1.tickCount) {
                            this.readyAt[var9] = Math.max(var1.tickCount, this.readyAt[var9] - (var9 == 9 ? 60 : (var9 == 10 ? 44 : 32)));
                            this.styleReady = var1.tickCount + 18;
                            this.sync(var1);
                        }
                    }

                    if (var1.tickCount - this.lastReward >= 3) {
                        this.lastReward = var1.tickCount;
                        Ichigo.earn(var1, var2.isAlive() ? 2 : 5);
                        if (Ichigo.hollow(this.form) && var1.getHealth() < var1.getMaxHealth()) {
                            var1.heal(0.55F);
                        }
                    }
                } else if (this.mirror()) {
                    if (Mirror.cost(this.move) == 0) {
                        this.energy = Math.min(100, this.energy + 5);
                    }

                    if (var1.tickCount - this.lastReward >= 3) {
                        this.lastReward = var1.tickCount;
                        this.focus(var1, var2.isAlive() ? 2 : 5);
                    }
                } else {
                    this.blood = Math.min(100, this.blood + (var2.isAlive() ? 7 : 20));
                }

                return true;
            }
        } else {
            return false;
        }
    }

    boolean clash(ServerPlayer var1, ServerPlayer var2) {
        Combat var3 = players.get(var2);
        if (var3 != null
            && Ichigo.armed(var3.form)
            && frontal(var1, var2)
            && frontal(var2, var1)
            && var1.tickCount >= this.clashUntil
            && var2.tickCount >= var3.clashUntil
            && !Saga.busy(var1)
            && this.off() <= 1
            && var3.off() <= 2) {
            this.clashUntil = var1.tickCount + 15;
            var3.clashUntil = var2.tickCount + 15;
            Vec3 var4 = var2.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 var5 = var1.position().lerp(var2.position(), 0.5).add(0.0, 1.25, 0.0);
            Denji.effect(var1, var2.getId(), var5, var4.add(0.0, 0.5, 0.0), 5);
            if (this.orbit()) {
                AizenCues.emit(var1, "deflect", 0.95F, 1.0F);
            } else {
                Drama.start(var1, this.form, "clash");
            }

            Drama.exchange(var1, var2, false);

            for (ServerPlayer var7 : List.of(var1, var2)) {
                Combat var8 = players.get(var7);
                var8.queued = false;
                var8.chain = 0;
                var8.move = Denji.Move.PARRY;
                var8.age = 0;
                var8.counterUntil = -1;
                var8.gain(var7, 14);
                var7.setDeltaMovement(var4.scale(var7 == var1 ? -0.54 : 0.54).add(0.0, 0.22, 0.0));
                var7.hurtMarked = true;
                var8.sync(var7);
                GarouArt.clashed(var8, var7, var5, var4);
            }

            return true;
        } else {
            return false;
        }
    }

    void cloud(ServerPlayer var1, SimpleParticleType var2, int var3) {
        var1.serverLevel().sendParticles(var2, var1.getX(), var1.getY() + 0.46, var1.getZ(), var3, 0.45, 0.38, 0.45, 0.13);
    }

    void ring(ServerPlayer var1, double var2) {
        for (int var4 = 0; var4 < 10; var4++) {
            double var5 = (double)var4 * Math.PI / 5.0;
            var1.serverLevel()
                .sendParticles(
                    ParticleTypes.SMOKE,
                    var1.getX() + var2 * Math.sin(var5),
                    var1.getY() + 0.13,
                    var1.getZ() + var2 * Math.cos(var5),
                    1,
                    0.01,
                    0.03,
                    0.01,
                    0.04
                );
        }
    }

    static record Bolt(ServerPlayer by, Combat of, Vec3 a, Vec3 b, double wide, long until) {
    }
}
