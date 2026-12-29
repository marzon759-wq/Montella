package dev.rev.denji;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Rival extends PathfinderMob {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "denji");
    private static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, "denji");
    static final RegistryObject<EntityType<Rival>> SAW = type("rival_denji");
    static final RegistryObject<EntityType<Rival>> BLADE = type("rival_ichigo");
    static final RegistryObject<EntityType<Rival>> APEX = type("rival_apex");
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ACTION = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.STRING);
    private static final Set<String> CASTS = Set.of("wave", "cross", "cero", "ultimate");
    private static final EntityDataAccessor<Integer> BEAT = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EXEC_TARGET = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.INT);
    private int energy = 55;
    private int stunUntil;
    private int clashUntil;
    private int dashLinks;
    private int finisherReady;
    private int dodgeWindow;
    private int hits;
    private int hitWindow;
    private boolean caught;
    private boolean clashRecovery;
    private boolean introduced;
    private UUID summoner;
    private int started;
    private int duration;
    private int contact;
    private int rest;
    private int defense;
    private int skill;
    private int mobility;
    private int chain;
    private int nextForm;
    private int stage;
    private int victory;
    private int comboUntil;
    private boolean connected;
    private boolean ultimateUsed;
    private Signature art;
    private int artReady = 22;
    private Vec3 aim = Vec3.ZERO;
    private LivingEntity locked;
    private int chaseAt = -1;
    private int watched;
    private int clinchReady = 90;
    private int safe = -1;

    private static RegistryObject<EntityType<Rival>> type(String var0) {
        return TYPES.register(
            var0, () -> Builder.of(Rival::new, MobCategory.MISC).sized(0.61F, 1.93F).noSave().updateInterval(1).clientTrackingRange(10).build("denji:" + var0)
        );
    }

    public static void register(IEventBus var0) {
        RegistryObject var1 = EGGS.register("rival_denji_spawn_egg", () -> new Rival.Egg(SAW, 2, 11740690, 1577497));
        RegistryObject var2 = EGGS.register("rival_ichigo_spawn_egg", () -> new Rival.Egg(BLADE, 13, 1777455, 16750651));
        RegistryObject var3 = EGGS.register("rival_apex_spawn_egg", () -> new Rival.Egg(APEX, 3, 1644062, 12202049));
        TYPES.register(var0);
        EGGS.register(var0);
        var0.addListener(
            (net.minecraftforge.event.entity.EntityAttributeCreationEvent var0x) -> {
                AttributeSupplier var1x = Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 80.0)
                    .add(Attributes.ATTACK_DAMAGE, 4.0)
                    .add(Attributes.MOVEMENT_SPEED, 0.32)
                    .add(Attributes.FOLLOW_RANGE, 36.0)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.22)
                    .add(Attributes.ARMOR, 4.0)
                    .add((Attribute)ForgeMod.STEP_HEIGHT_ADDITION.get(), 0.55)
                    .build();
                var0x.put((EntityType)SAW.get(), var1x);
                var0x.put((EntityType)APEX.get(), var1x);
                var0x.put((EntityType)BLADE.get(), var1x);
            }
        );
        var0.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent var3xx) -> {
            if (var3xx.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                var3xx.accept(var1);
                var3xx.accept(var3);
                var3xx.accept(var2);
            }
        });
    }

    public static Rival spawn(ServerPlayer var0, int var1) {
        if (var0 != null && !var0.isSpectator() && var0.isAlive() && (var1 == 2 || var1 == 3 || Ichigo.is(var1))) {
            for (double var5 : new double[]{5.5, 3.5, 2.5}) {
                for (int var10 : new int[]{0, 36, -36, 75, -75}) {
                    Vec3 var11 = var0.position().add(Vec3.directionFromRotation(0.0F, var0.getYRot() + (float)var10).scale(var5));
                    Rival var12 = place(var0, var1, BlockPos.containing(var11));
                    if (var12 != null) {
                        return var12;
                    }
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private static Rival place(ServerPlayer var0, int var1, BlockPos var2) {
        ServerLevel var3 = var0.serverLevel();
        Rival var4 = (Rival)((EntityType)(var1 == 2 ? SAW : (var1 == 3 ? APEX : BLADE)).get()).create(var3);
        if (var4 == null) {
            return null;
        } else {
            for (int var8 : new int[]{0, 1, -1, 2, -2}) {
                BlockPos var9 = var2.offset(0, var8, 0);
                if (var3.isLoaded(var9)
                    && var3.getWorldBorder().isWithinBounds(var9)
                    && var3.isInWorldBounds(var9.above())
                    && var3.getBlockState(var9.below()).isFaceSturdy(var3, var9.below(), Direction.UP)
                    && var3.getFluidState(var9).isEmpty()
                    && var3.getFluidState(var9.above()).isEmpty()) {
                    var4.moveTo(var9, var0.getYRot() + 180.0F, 0.0F);
                    if (var3.noCollision(var4) && var4.hasLineOfSight(var0)) {
                        var4.summoner = var0.getUUID();
                        var4.entityData.set(FORM, var1);
                        var4.setYBodyRot(var4.getYRot());
                        var4.setYHeadRot(var4.getYRot());
                        List<Rival> var10 = var3.getEntitiesOfClass(
                            Rival.class, var0.getBoundingBox().inflate(65.0), var2x -> var2x.blade() == var4.blade() && var0.getUUID().equals(var2x.summoner)
                        );
                        if (!var3.addFreshEntity(var4)) {
                            return null;
                        }

                        var10.forEach(Entity::discard);
                        var4.mist(16);
                        return var4;
                    }
                }
            }

            return null;
        }
    }

    int executionTarget() {
        return (Integer)this.entityData.get(EXEC_TARGET);
    }

    public Rival(EntityType<? extends Rival> var1, Level var2) {
        super(var1, var2);
        if (var1 == BLADE.get()) {
            this.entityData.set(FORM, 13);
        }

        if (var1 == APEX.get()) {
            this.entityData.set(FORM, 3);
        }

        this.setPersistenceRequired();
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FORM, 2);
        this.entityData.define(ACTION, "");
        this.entityData.define(BEAT, 0);
        this.entityData.define(CHARGE, 55);
        this.entityData.define(EXEC_TARGET, -1);
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
        super.onSyncedDataUpdated(var1);
        if (ACTION.equals(var1) || BEAT.equals(var1)) {
            this.started = this.tickCount;
        }
    }

    public void readAdditionalSaveData(CompoundTag var1) {
        super.readAdditionalSaveData(var1);
        int var2 = var1.getInt("Form");
        if (this.getType() == BLADE.get() && Ichigo.is(var2)) {
            this.entityData.set(FORM, var2);
        }

        if (this.getType() == SAW.get() && (var2 == 2 || var2 == 3)) {
            this.entityData.set(FORM, var2);
        }
    }

    public void addAdditionalSaveData(CompoundTag var1) {
        super.addAdditionalSaveData(var1);
        var1.putInt("Form", this.form());
    }

    public boolean ownedBy(ServerPlayer var1) {
        return var1 != null && var1.getUUID().equals(this.summoner);
    }

    public int form() {
        return (Integer)this.entityData.get(FORM);
    }

    public String move() {
        return (String)this.entityData.get(ACTION);
    }

    public float age(float var1) {
        return (float)(this.tickCount - this.started) + var1;
    }

    public int energy() {
        return (Integer)this.entityData.get(CHARGE);
    }

    private boolean blade() {
        return Ichigo.is(this.form());
    }

    boolean changing() {
        return Release.is(this.move()) || this.move().equals("awaken");
    }

    private void charge(int var1) {
        this.energy = Mth.clamp(this.energy + var1, 0, 100);
        int var2 = this.energy / 5 * 5;
        if (this.energy() != var2) {
            this.entityData.set(CHARGE, var2);
        }
    }

    private boolean spend(int var1) {
        if (this.energy < var1) {
            return false;
        } else {
            this.charge(-var1);
            return true;
        }
    }

    public boolean canTrample(BlockState var1, BlockPos var2, float var3) {
        return false;
    }

    protected boolean shouldDropLoot() {
        return false;
    }

    public boolean shouldDropExperience() {
        return false;
    }

    public boolean causeFallDamage(float var1, float var2, DamageSource var3) {
        return !this.move().equals("dive") && super.causeFallDamage(var1, var2, var3);
    }

    public void tick() {
        if (!this.level().isClientSide) {
            Player var1 = this.summoner == null ? null : this.level().getPlayerByUUID(this.summoner);
            if (this.tickCount >= 6000
                || this.victory > 0 && this.tickCount >= this.victory
                || this.summoner != null && (var1 == null || !var1.isAlive() || var1.distanceToSqr(this) > 4096.0)) {
                this.mist(12);
                this.discard();
                return;
            }
        }

        super.tick();
    }

    private boolean eligible(LivingEntity var1) {
        if (var1 == null || !var1.isAlive() || var1.level() != this.level() || var1.isSpectator() || var1.isRemoved()) {
            return false;
        } else if (!(var1 instanceof Rival var3)) {
            if (var1 instanceof ServerPlayer var2 && var2.getUUID().equals(this.summoner) && !var2.isCreative() && !var2.getAbilities().invulnerable) {
                return true;
            }

            return false;
        } else {
            return var3.blade() != this.blade() && var3.victory == 0;
        }
    }

    private void choose() {
        LivingEntity var1 = this.getTarget();
        if (var1 instanceof Rival var2 && var2.isDeadOrDying()) {
            this.victory = this.tickCount + 120;
            this.entityData.set(ACTION, "");
            this.setSprinting(false);
            this.locked = null;
            this.setTarget(null);
            this.getNavigation().stop();
            return;
        }

        if ((!this.eligible(var1) || !(var1 instanceof Rival) || !(this.distanceToSqr(var1) < 1024.0))
            && (this.tickCount % 8 == 0 || var1 != null && !this.eligible(var1))) {
            Rival var4 = this.level()
                .getEntitiesOfClass(
                    Rival.class,
                    this.getBoundingBox().inflate(24.0, 10.0, 24.0),
                    var1x -> this.eligible(var1x) && this.distanceToSqr(var1x) <= 576.0 && this.hasLineOfSight(var1x)
                )
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
            Object var3 = var4 != null ? var4 : (this.summoner == null ? null : this.level().getPlayerByUUID(this.summoner));
            if (!this.eligible((LivingEntity)var3)) {
                var3 = null;
            }

            if (var1 != var3) {
                this.setTarget((LivingEntity)var3);
                this.getNavigation().stop();
                if (!this.introduced && this.eligible(this.getTarget())) {
                    this.introduced = true;
                    if (Ichigo.armed(Drama.style(this.getTarget())) && Ichigo.is(Drama.style(this.getTarget())) != this.blade()) {
                        Drama.exchange(this, this.getTarget(), false);
                    } else {
                        Drama.start(this, this.form(), "duel");
                    }
                }
            }
        }
    }

    private Vec3 toward(Entity var1) {
        Vec3 var2 = var1.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        return var2.lengthSqr() > 0.001 ? var2.normalize() : Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    private void mist(int var1) {
        if (this.level() instanceof ServerLevel var2) {
            var2.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.48), this.getZ(), var1, 0.23, 0.5, 0.23, 0.07);
        }
    }

    private void begin(String var1, int var2, int var3) {
        this.begin(var1, var2, var3, true);
    }

    private void begin(String var1, int var2, int var3, boolean var4) {
        this.locked = this.getTarget();
        this.entityData.set(EXEC_TARGET, var1.equals("execution") && this.locked != null ? this.locked.getId() : -1);
        if (this.locked != null) {
            this.aim = this.toward(this.locked);
        }

        this.entityData.set(ACTION, var1.equals("shift") ? Release.clip(this.nextForm) : var1);
        this.entityData.set(BEAT, (Integer)this.entityData.get(BEAT) + 1);
        if (!var1.equals("dash")) {
            this.dashLinks = 0;
        }

        this.caught = false;
        this.started = this.tickCount;
        this.duration = var2;
        this.contact = var3;
        this.connected = false;
        this.setSprinting(false);
        this.getNavigation().stop();
        this.art = var1.equals("signature") ? new Signature(this, this.form(), this.aim) : null;
        if (var4) {
            Drama.start(this, var1.equals("shift") ? this.nextForm : this.form(), var1);
            if (!var1.equals("guard") && !var1.equals("awaken") && !var1.equals("execution")) {
                String var5 = var1.startsWith("dodge_") ? "dodge" : (var1.equals("parry") ? "deflect" : var1);
                SoundEvent var6 = this.blade() ? Ichigo.sound(var1.equals("shift") ? this.nextForm : this.form(), var5) : Denji.sound(var5);
                if (var6 != null) {
                    this.playSound(var6, 0.75F, !var1.equals("shift") && !var1.equals("signature") ? 0.96F + this.random.nextFloat() * 0.07F : 1.0F);
                }
            }
        }
    }

    public void stagger(int var1) {
        if (!this.level().isClientSide && this.isAlive() && !this.changing() && var1 >= 1) {
            this.stunUntil = Math.max(this.stunUntil, this.tickCount + Math.min(12, var1));
            this.entityData.set(ACTION, "");
            this.contact = 0;
            this.connected = false;
            this.caught = false;
            this.locked = null;
            this.setSprinting(false);
            this.getNavigation().stop();
        }
    }

    public boolean hurt(DamageSource var1, float var2) {
        if (!this.level().isClientSide && var1.getEntity() instanceof LivingEntity var3 && !var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && var2 > 0.0F) {
            if (var3 instanceof ServerPlayer var5 && !var5.getUUID().equals(this.summoner) && !var5.isCreative()) {
                return false;
            }

            if (this.eligible(var3)) {
                if (this.tickCount < this.safe && !Saga.busy(this)) {
                    return false;
                }

                if (this.changing()) {
                    var2 *= this.age(0.0F) < 19.0F ? 0.36F : 0.66F;
                }

                if (!this.move().equals("signature")
                    || this.art == null
                    || !this.art.brace(this, var3, (int)this.age(0.0F)) && !Signature.dodge(this.form(), (int)this.age(0.0F))) {
                    if (this.move().startsWith("dodge_") && this.age(0.0F) < 6.0F) {
                        if (this.dodgeWindow <= this.tickCount) {
                            this.dodgeWindow = this.tickCount + 11;
                            this.charge(12);
                            this.mist(9);
                        }

                        return false;
                    }

                    if (this.move().equals("guard") && this.aim.dot(this.toward(var3)) > 0.05) {
                        Denji.effect(this, var3.getId(), this.position().add(this.aim.scale(0.65)).add(0.0, 1.2, 0.0), this.aim, 5);
                        if (this.age(0.0F) <= 6.0F && this.distanceToSqr(var3) < 25.0) {
                            this.charge(18);
                            this.begin("parry", 8, 0);
                            return false;
                        }

                        this.playSound(Denji.sound(this.blade() ? "ichi_guard" : "parry"), 0.74F, 1.0F);
                        var2 *= 0.32F;
                    }

                    boolean var6 = super.hurt(var1, var2);
                    if (var6 && this.isAlive()) {
                        this.charge(5);
                        if (this.move().equals("execution") && var2 >= 5.0F && this.age(0.0F) < (float)Finale.end(this.form())) {
                            this.stagger(7);
                        }

                        if (this.tickCount > this.hitWindow) {
                            this.hits = 0;
                        }

                        this.hitWindow = this.tickCount + 24;
                        this.hits++;
                    }

                    return var6;
                }

                return false;
            }
        }

        return super.hurt(var1, var2);
    }

    float reads(int kind) {
        if (!this.changing() && this.energy >= 8) {
            return kind == 0 ? (this.form() != 3 && this.form() < 17 ? 0.08F : 0.12F) : 0.3F + (this.form() != 3 && this.form() < 17 ? 0.0F : 0.08F);
        } else {
            return 0.0F;
        }
    }

    boolean slipping() {
        return this.tickCount < this.safe || this.move().startsWith("dodge_") && this.age(0.0F) < 6.0F;
    }

    void countered(int ticks) {
        this.stagger(12);
        this.stunUntil = this.tickCount + ticks;
        this.rest = this.stunUntil;
        this.chaseAt = -1;
    }

    void answered(LivingEntity foe, int hand) {
        this.charge(8);
        this.stunUntil = 0;
        this.safe = this.tickCount + 12;
        if (this.eligible(foe)) {
            this.setTarget(foe);
        }

        if (hand == 0) {
            this.begin("parry", 6, 0);
        } else {
            this.dodgeWindow = this.tickCount + 11;
            this.begin(hand < 0 ? "dodge_left" : "dodge_right", 10, 0);
        }
    }

    void landed(LivingEntity by) {
        if (!this.level().isClientSide && this.isAlive() && !this.changing() && !Saga.busy(this)) {
            if (this.energy >= 8 && this.random.nextFloat() < 0.5F) {
                this.charge(-8);
                this.stunUntil = 0;
                if (this.eligible(by)) {
                    this.setTarget(by);
                }

                this.aim = by == null ? this.aim : this.toward(by);
                this.dodgeWindow = this.tickCount + 11;
                this.safe = this.tickCount + 8;
                this.evade();
                Saga.Gap.send(this, by, 6, 10, this.position());
            } else {
                this.stagger(12);
                Saga.Gap.send(this, by, 5, 12, this.position());
            }
        }
    }

    void parried(int streak) {
        this.clinchReady = Math.max(this.clinchReady, this.tickCount + 50);
        boolean on = streak < 3 && this.random.nextFloat() < 0.62F;
        if (streak >= 3) {
            this.countered(20);
        } else {
            this.stagger(on ? 3 : 9);
            if (on) {
                this.comboUntil = this.tickCount + 20;
                this.rest = this.tickCount + 3;
            }
        }
    }

    int due() {
        return this.swingingBlade() ? this.contact - (int)this.age(0.0F) : -1;
    }

    private boolean blade(int slack) {
        return this.swingingBlade() && Math.abs(this.age(0.0F) - (float)this.contact) <= (float)slack;
    }

    boolean meets(ServerPlayer p) {
        return this.blade(2) && this.tickCount >= this.clashUntil && this.distanceToSqr(p) < 25.0 && this.aim.dot(this.toward(p)) > 0.4;
    }

    boolean cleaves(LivingEntity by) {
        if (this.blade(3) && !(this.aim.dot(this.toward(by)) < 0.4)) {
            Vec3 way = this.toward(by);
            Denji.effect(this, by.getId(), this.position().add(way.scale(1.3)).add(0.0, 1.2, 0.0), way.add(0.0, 0.3, 0.0), 5);
            this.playSound(Denji.sound(this.blade() ? "ichi_guard" : "parry"), 0.85F, 1.05F);
            return true;
        } else {
            return false;
        }
    }

    void crossed() {
        this.clashUntil = this.tickCount + 14;
        this.recoil(this.random.nextBoolean());
        this.clashRecovery = this.random.nextFloat() < 0.4F;
    }

    private boolean live(int kind, int variant, LivingEntity v, float total) {
        if (v == null || Saga.busy(this) || Combat.defending(v, this) || Combat.slipping(v)) {
            return false;
        } else {
            if (v instanceof Rival r && (r.changing() || r.slipping())) {
                return false;
            }

            final float scale = total * 0.5F * (this.form() == 3 ? 1.16F : Ichigo.multiplier(this.form())) * (v instanceof ServerPlayer ? 0.53F : 0.82F);
            boolean rolling = Saga.start(kind, this.form(), variant, this, v, new Saga.Host() {
                private float spent;

                @Override
                public void strike(LivingEntity victim, float share, boolean last) {
                    boolean end = last || this.spent + share >= 0.74F;
                    float amount = end ? scale * Math.max(0.2F, 1.0F - this.spent) : scale * share;
                    if (victim.isAlive() && (end || !(amount >= victim.getHealth() - 0.5F))) {
                        this.spent += share;
                        victim.invulnerableTime = 0;
                        victim.hurt(Rival.this.damageSources().mobAttack(Rival.this), amount);
                    }
                }

                @Override
                public void done(boolean complete) {
                    Rival.this.rest = Rival.this.tickCount + (complete ? 14 : 20);
                    Rival.this.entityData.set(Rival.ACTION, "");
                }
            });
            if (rolling) {
                this.entityData.set(ACTION, "");
                this.contact = 0;
                this.getNavigation().stop();
                if (v instanceof Rival r) {
                    r.stagger(3);
                }
            }

            return rolling;
        }
    }

    private boolean clash(Rival var1) {
        if (var1.locked == this
            && this.tickCount >= this.clashUntil
            && var1.tickCount >= var1.clashUntil
            && this.swingingBlade()
            && var1.swingingBlade()
            && !(var1.aim.dot(this.aim) > -0.4)
            && !(Math.abs(var1.age(0.0F) - (float)var1.contact) > 2.0F)
            && !(this.distanceToSqr(var1) > 13.0)) {
            this.clashUntil = this.tickCount + 62;
            var1.clashUntil = var1.tickCount + 62;
            Vec3 var2 = this.position().lerp(var1.position(), 0.5).add(0.0, 1.25, 0.0);
            Denji.effect(this, var1.getId(), var2, this.aim.add(0.0, 0.4, 0.0), 5);
            Drama.start(this, this.form(), "clash");
            boolean var3 = this.random.nextBoolean();
            this.recoil(var3);
            var1.recoil(!var3);
            return true;
        } else {
            return false;
        }
    }

    private boolean swingingBlade() {
        return this.move().startsWith("slash") || this.move().equals("counter") || this.move().equals("smash") || this.move().equals("lunge");
    }

    private void recoil(boolean var1) {
        this.charge(13);
        this.begin("parry", 8, 0, false);
        this.clashRecovery = !var1;
        this.drive(this.aim.reverse(), var1 ? 0.22 : 0.42, 0.135);
        this.mist(9);
    }

    private boolean strike(double var1, float var3, double var4, double var6) {
        if (this.eligible(this.locked)
            && this.locked == this.getTarget()
            && !(this.distanceToSqr(this.locked) > var1 * var1)
            && this.hasLineOfSight(this.locked)
            && !(this.toward(this.locked).dot(this.aim) < var6)) {
            if (this.locked instanceof Rival var8 && this.clash(var8)) {
                return false;
            }

            if (this.locked instanceof ServerPlayer p) {
                if (this.swingingBlade() && this.tickCount >= this.clashUntil && Combat.clash(this, p)) {
                    return false;
                }

                if ((this.move().equals("wave") || this.move().equals("cross")) && Combat.cleaves(this, p)) {
                    return false;
                }
            }

            LivingEntity var15 = this.locked;
            int var16 = var15.invulnerableTime;
            boolean var10 = this.move().equals("execution");
            if ((var15 instanceof Rival || var10 || this.move().equals("burst") || this.move().equals("signature")) && var15.getLastHurtByMob() == this) {
                var15.invulnerableTime = 0;
            }

            float var11 = this.form() == 3 ? 1.16F : Ichigo.multiplier(this.form());
            float var12 = var3 * var11 * (var15 instanceof ServerPlayer ? (var10 ? 0.43F : 0.53F) : 0.82F);
            if (!var15.hurt(this.damageSources().mobAttack(this), var12)) {
                var15.invulnerableTime = var16;
                return false;
            } else {
                if (var15.getHealth() <= var15.getMaxHealth() * 0.38F) {
                    Drama.exchange(this, var15, true);
                }

                if (!this.connected && !var10) {
                    this.charge(this.move().startsWith("slash") ? 9 : 5);
                }

                this.connected = true;
                if (!var10 || !Kata.is(this.form())) Denji.strikeEffect(this, var15, this.move(), var4 >= 0.8 ? 3 : (var4 >= 0.35 ? 2 : 1));
                if (!Combat.defending(var15, this) && (!var10 || !Kata.is(this.form()))) {
                    boolean var13 = var4 >= 0.8 || this.move().equals("slash5") || this.move().equals("smash") || this.move().equals("counter");
                    SoundEvent var14 = Denji.sound((this.blade() ? "ichi_" : "") + (var13 ? "impact_heavy" : "hit"));
                    this.level()
                        .playSound(
                            null,
                            var15.getX(),
                            var15.getY(0.58),
                            var15.getZ(),
                            var14,
                            SoundSource.PLAYERS,
                            var13 ? 0.82F : 0.68F,
                            0.975F + this.random.nextFloat() * 0.05F
                        );
                }

                label128: {
                    boolean heavy = var4 >= 0.8 || this.move().equals("slash5") || this.move().equals("smash") || this.move().equals("counter");
                    if (heavy && !var10 && var15 instanceof ServerPlayer p && p.isAlive() && !Combat.defending(p, this)) {
                        p.setDeltaMovement(this.aim.scale(1.15).add(0.0, 0.46, 0.0));
                        p.hurtMarked = true;
                        Combat.thrown(p, this);
                        this.chaseAt = this.random.nextFloat() < 0.55F && this.energy >= 24 ? this.tickCount + 40 : -1;
                        break label128;
                    }

                    if (var4 > 0.0) {
                        var15.knockback(var4, -this.aim.x, -this.aim.z);
                    }
                }

                if (!this.blade() && this.move().equals("rip")) {
                    this.heal(0.7F);
                }

                return true;
            }
        } else {
            return false;
        }
    }

    private void drive(Vec3 var1, double var2, double var4) {
        if (!this.horizontalCollision || !(var4 <= 0.0)) {
            this.setDeltaMovement(var1.scale(var2).add(0.0, var4, 0.0));
            this.hasImpulse = true;
        }
    }

    private boolean hasFooting(Vec3 var1, double var2) {
        Vec3 var4 = var1.scale(var2);
        BlockPos var5 = BlockPos.containing(this.position().add(var4));
        return this.level().isLoaded(var5)
            && this.level().getWorldBorder().isWithinBounds(var5)
            && this.level().getFluidState(var5).isEmpty()
            && this.level().noCollision(this, this.getBoundingBox().move(var4))
            && !this.level().noCollision(this, this.getBoundingBox().move(var4).move(0.0, -1.25, 0.0));
    }

    private void dash(boolean var1) {
        if (!var1) {
            this.dashLinks = 0;
        } else {
            this.dashLinks++;
        }

        this.mobility = this.tickCount + (this.blade() ? Ichigo.cooldown(this.form(), Denji.Move.DASH) : (this.form() == 3 ? 20 : 30));
        this.begin("dash", 14, 5);
        this.mist(5);
    }

    private void slash() {
        this.chain = this.tickCount > this.comboUntil ? 1 : this.chain % 5 + 1;

        int var1 = switch (this.chain) {
            case 3 -> 14;
            case 4 -> 12;
            case 5 -> 18;
            default -> 10;
        };

        int var2 = switch (this.chain) {
            case 3 -> 7;
            case 4 -> 5;
            case 5 -> 9;
            default -> 4;
        };
        this.comboUntil = this.tickCount + var1 + 14;
        this.begin("slash" + this.chain, var1, var2);
    }

    private boolean finishable(double var1) {
        return var1 <= 3.45
            && this.energy >= 58
            && this.tickCount >= this.finisherReady
            && this.tickCount >= 64
            && (this.form() == 3 || this.blade() && this.form() >= 14 || this.getHealth() < this.getMaxHealth() * 0.7F);
    }

    private void executeCombo() {
        this.charge(-58);
        this.finisherReady = this.tickCount + 175;
        this.begin("execution", Kata.length(this.form()), Finale.start(this.form()));
    }

    private void followup(String var1) {
        this.entityData.set(ACTION, "");
        boolean var2 = this.clashRecovery;
        this.clashRecovery = false;
        this.rest = this.tickCount + (var1.startsWith("slash") && !var1.equals("slash5") ? 1 : 5 + this.random.nextInt(5));
        LivingEntity var3 = this.getTarget();
        if (this.eligible(var3) && var3 == this.locked && this.hasLineOfSight(var3) && !var2) {
            double var4 = (double)this.distanceTo(var3);
            if (var1.equals("parry")) {
                if (var4 > 4.35 && var4 < 8.0 && this.spend(7)) {
                    this.dash(false);
                } else {
                    this.begin("counter", 16, 7);
                }
            } else if (!this.powerUp()) {
                if (var3 instanceof Rival var6 && var6.changing()) {
                    return;
                }

                if ((var1.startsWith("slash") || var1.equals("dash") || var1.equals("counter"))
                    && this.connected
                    && this.finishable(var4)
                    && this.random.nextFloat() < 0.72F) {
                    this.executeCombo();
                } else if ((var1.equals("dash") || var1.equals("counter") || var1.equals("slash5") || var1.equals("lunge") || var1.startsWith("dodge_"))
                    && this.dashLinks < 2
                    && var4 > 3.05
                    && var4 < 9.0
                    && this.onGround()
                    && Math.abs(var3.getY() - this.getY()) < 1.8
                    && !this.horizontalCollision
                    && this.spend(12)) {
                    this.dash(true);
                } else if (var1.startsWith("dodge_") && var4 <= 4.0 && this.dodgeWindow >= this.tickCount - 2) {
                    this.begin("counter", 16, 7);
                } else if (var4 < 3.3
                    && (var1.equals("dash") || var1.equals("lunge") || this.connected && var1.startsWith("slash") && this.chain < 5)
                    && (double)this.random.nextFloat() < 0.77
                    && this.spend(4)) {
                    this.slash();
                }
            }
        }
    }

    private void execution(int var1, double var2) {
        int var4 = this.form();
        if (Kata.is(var4)) {
            if (var1 <= Finale.end(var4)) {
                this.aim = this.toward(this.locked);
                Kata.rival(this, this.locked, var4, var1, (far, raw) -> this.strike(far, raw * 0.46F, 0.0, -0.4));
            }

            return;
        }

        int var5 = Finale.start(var4);
        int var6 = Finale.end(var4);
        if (var1 <= var6) {
            Combat.finishCue(this, var4, var1);
            if (var1 <= var5 || this.caught) {
                Finale.Pattern var7 = Finale.get(var4);
                if (this.hasLineOfSight(this.locked) && !(var2 > var7.reach())) {
                    if (var1 < var6) {
                        int[] beats = Finale.beats(var4);
                        int turn = 0;

                        while (beats[turn] <= var1) {
                            turn++;
                        }

                        this.setDeltaMovement(Flow.run(this, this.locked, var4, turn, beats[turn] - var1));
                        this.hasImpulse = true;
                        this.fallDistance = 0.0F;
                    }

                    int var8 = Finale.index(var4, var1);
                    if (var8 >= 0) {
                        if (!(this.toward(this.locked).dot(this.aim) < -0.2) && (Finale.cast(var4) || var1 == var6 || !(var2 > 4.8))) {
                            this.aim = this.toward(this.locked);
                            LivingEntity var9 = this.locked;
                            if (!this.strike(var7.reach(), Finale.damage(var4, var8) * 0.46F, var1 == var6 ? var7.force() * 0.57 : 0.0, -0.2)) {
                                if (this.move().equals("execution")) {
                                    this.stagger(7);
                                }
                            } else {
                                this.caught = true;
                                if (var9.isAlive() && !Combat.defending(var9, this) && (var1 != var6 || !(var9 instanceof ServerPlayer))) {
                                    Flow.dealt(this, var9, var4, var8, var1 == var6);
                                }

                                if (var1 == var6) {
                                    this.mist(15);
                                }

                                if (var9 instanceof Rival var10 && !var10.changing() && !Combat.defending(var10, this)) {
                                    var10.stagger(var1 == var6 ? 8 : 5);
                                }
                            }
                        } else {
                            this.stagger(7);
                        }
                    }
                } else if (var1 >= var5) {
                    this.stagger(7);
                }
            }
        }
    }

    private void action() {
        int var1 = this.tickCount - this.started;
        String var2 = this.move();
        if (var1 >= this.duration) {
            this.followup(var2);
        } else if (this.changing()) {
            if (var1 == (var2.equals("awaken") ? 17 : Release.reveal(Release.target(var2)))) {
                this.entityData.set(FORM, this.nextForm);
                this.charge(43);
                this.mist(24);
                if (this.eligible(this.locked) && this.locked == this.getTarget() && this.hasLineOfSight(this.locked) && this.distanceToSqr(this.locked) < 12.0) {
                    this.locked.knockback(0.64, -this.aim.x, -this.aim.z);
                }
            }

            if (var1 % 4 == 0) {
                this.mist(3);
            }
        } else if (this.eligible(this.locked) && this.locked == this.getTarget()) {
            double var3 = (double)this.distanceTo(this.locked);
            if (var2.equals("execution")) {
                this.execution(var1, var3);
            } else if (var2.equals("signature") && this.art != null) {
                this.art.step(this, var1);
                Signature.Beat var9 = this.art.beat(var1);
                if (this.art.touches(this, this.locked, var9) && this.strike(var9.reach() + 1.5, var9.damage() * 0.59F, var9.force(), -1.01)) {
                    if (!Combat.defending(this.locked, this)) {
                        this.art.after(this, this.locked, var9);
                    }

                    if (this.form() == 19 && var9.id() == 2) {
                        this.charge(14);
                    }
                }
            } else if (var2.startsWith("dodge_")) {
                if (var1 <= 5) {
                    Vec3 var5 = new Vec3(-this.aim.z, 0.0, this.aim.x);
                    Vec3 var6 = var2.endsWith("left") ? var5.reverse() : (var2.endsWith("back") ? this.aim.reverse() : var5);
                    if (this.hasFooting(var6, 0.85)) {
                        this.drive(var6, (this.blade() ? 0.85 : 0.72) * (1.0 - (double)var1 * 0.12), Math.min(0.0, this.getDeltaMovement().y));
                    }

                    if (var1 % 2 == 1) {
                        this.mist(4);
                    }
                }
            } else if (this.swingingBlade()) {
                if (var2.equals("lunge") && var1 <= 4 && var3 > 1.7 && this.toward(this.locked).dot(this.aim) > 0.27) {
                    this.drive(this.aim, 0.59, Math.min(0.02, this.getDeltaMovement().y));
                } else if (var1 == this.contact - 2 && var3 > 2.05 && this.onGround()) {
                    this.drive(this.aim, Math.min(0.4, (var3 - 1.8) * 0.2), 0.0);
                }

                if (var1 == this.contact) {
                    switch (var2) {
                        case "smash":
                            this.strike(4.15, 10.0F, 1.04, 0.34);
                            break;
                        case "counter":
                            this.strike(4.6, 9.0F, 0.97, 0.04);
                            break;
                        case "slash5":
                            this.strike(3.85, 8.0F, 0.86, -0.3);
                            break;
                        case "lunge":
                            this.strike(4.65, 7.4F, 0.62, 0.4);
                            break;
                        default:
                            this.strike(3.45, 4.3F + (float)this.chain * 0.37F, 0.06, 0.03);
                    }
                }
            } else if (var2.equals("dash")) {
                if (var1 <= 7 && var3 > 1.7 && this.toward(this.locked).dot(this.aim) > 0.18) {
                    this.drive(this.aim, this.blade() ? 1.17 : (this.form() == 3 ? 1.1 : 0.94), Math.min(0.0, this.getDeltaMovement().y));
                }

                if (var1 <= 8) {
                    this.mist(3);
                }

                if (var1 >= 3 && var1 <= 8 && !this.connected) {
                    this.strike(2.45, 6.0F, 0.39, -1.0);
                }

                if (var1 == 9 && (this.connected || var3 > 3.25)) {
                    this.followup(var2);
                }
            } else if (var2.equals("flurry")) {
                if (var1 >= 4 && var1 <= 20 && var1 % 4 == 0) {
                    this.strike(4.0, var1 == 20 ? 6.0F : 2.7F, var1 == 20 ? 0.87 : 0.025, 0.04);
                }
            } else if (var2.equals("dive")) {
                if (var1 == 1) {
                    this.drive(this.aim, Math.min(0.76, var3 * 0.1), 0.64);
                }

                if (var1 == 10) {
                    this.drive(this.aim, 0.14, -1.1);
                }

                if (var1 == 15 && (this.onGround() || this.verticalCollision)) {
                    this.strike(4.7, 9.0F, 0.93, -1.0);
                }

                this.fallDistance = 0.0F;
            } else if (!var2.equals("cyclone") || var1 != 4 && var1 != 12 && var1 != 20) {
                if (var2.equals("rip") && var1 >= 4 && var1 <= 24 && var1 % 4 == 0) {
                    this.strike(3.4, var1 == 24 ? 6.0F : 2.2F, var1 == 24 ? 0.92 : 0.01, 0.18);
                } else if (var2.equals("burst")) {
                    Pressure.Pulse var7 = Pressure.pulse(this.form(), var1);
                    if (var7 != null
                        && var7.contains(var3)
                        && this.strike(var7.outer(), Pressure.damage(this.form(), var7, var3) * 0.6F, var7.force() * 0.84, -1.01)) {
                        if (!Combat.defending(this.locked, this)) {
                            Pressure.apply(this, this.locked, var7);
                        }

                        if (this.form() == 19) {
                            this.charge(6);
                        }

                        if (this.form() == 15) {
                            this.heal(1.5F);
                        }
                    }
                } else if (CASTS.contains(var2)) {
                    if (var1 < this.contact && var1 % 3 == 0) {
                        this.mist(3);
                    }

                    if (var1 == this.contact) {
                        double var8 = var2.equals("ultimate") ? 3.3 : (var2.equals("cross") ? 2.4 : 1.69);
                        if (Math.abs(this.locked.getY() - this.getY()) < 3.0
                            && Math.abs(this.toward(this.locked).cross(this.aim).y) * var3 <= var8) {
                            this.strike(18.0, var2.equals("ultimate") ? 15.0F : (var2.equals("cero") ? 11.0F : 8.0F), 0.8, 0.37);
                        }
                    }
                }
            } else {
                this.strike(3.94, 4.0F, var1 == 20 ? 0.7 : 0.02, -1.0);
            }
        }
    }

    private boolean powerUp() {
        if (this.form() == 2 && this.getHealth() < this.getMaxHealth() * 0.45F) {
            this.nextForm = 3;
            this.begin("awaken", 40, 17);
            return true;
        } else if (this.blade()
            && this.form() != 24
            && this.stage < 2
            && !((double)this.getHealth() > (double)this.getMaxHealth() * (this.stage == 0 ? 0.69 : 0.34))) {
            int var1 = this.form();
            this.nextForm = var1 < 13 ? var1 + 1 : (var1 == 18 ? 21 : var1 + 1);
            this.stage++;
            this.begin("shift", Release.length(this.nextForm), 0);
            return true;
        } else {
            return false;
        }
    }

    private void evade() {
        Vec3 var1 = new Vec3(-this.aim.z, 0.0, this.aim.x);
        boolean var2 = this.random.nextBoolean();
        Vec3 var3 = var2 ? var1.reverse() : var1;
        if (!this.hasFooting(var3, 1.8)) {
            var2 = !var2;
            var3 = var3.reverse();
        }

        this.begin(this.hasFooting(var3, 1.8) ? (var2 ? "dodge_left" : "dodge_right") : "dodge_back", 10, 0);
    }

    private boolean defenseAgainst(LivingEntity var1, double var2) {
        if (this.onGround() && this.tickCount >= this.defense && !(var2 > 7.0) && this.energy >= 8 && this.tickCount >= this.stunUntil) {
            boolean var4 = false;
            boolean var5 = false;
            if (var1 instanceof Rival var6 && var6.locked == this && var6.contact > 0 && !var6.move().isEmpty() && !var6.changing()) {
                float var7 = (float)var6.contact - var6.age(0.0F);
                var4 = var7 > 0.0F && var7 <= 4.0F;
                var5 = CASTS.contains(var6.move());
            }

            if (var1 instanceof ServerPlayer p) {
                int left = Combat.incoming(p, this);
                var5 = left > 0 && Combat.casting(p);
                if (left >= 3 && left <= 5 && !var5 && var2 < 3.9 && this.move().isEmpty() && this.random.nextFloat() < 0.4F) {
                    this.defense = this.tickCount + 20;
                    this.aim = this.toward(var1);
                    this.begin("slash" + (1 + this.random.nextInt(2)), 10, left);
                    return true;
                }

                var4 = left > 0 && left <= 4;
            }

            boolean var8 = this.hits >= 2 && this.tickCount < this.hitWindow;
            if (var4 || var8 || this.move().isEmpty() && !(var2 > 3.9) && !(this.random.nextFloat() > 0.16F)) {
                this.defense = this.tickCount + 32 + this.random.nextInt(21);
                if (var4 && !var8 && this.random.nextFloat() > 0.59F) {
                    return false;
                } else {
                    this.charge(-8);
                    this.hits = 0;
                    this.aim = this.toward(var1);
                    if (!var5 && var2 <= 4.8 && this.random.nextFloat() < 0.53F) {
                        this.begin("guard", 14, 0);
                    } else {
                        this.evade();
                    }

                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void decide(LivingEntity var1) {
        double var2 = (double)this.distanceTo(var1);
        if (!this.powerUp()) {
            if (!this.hasLineOfSight(var1)) {
                if (this.tickCount % 8 == 0) {
                    this.getNavigation().moveTo(var1, 1.05);
                }
            } else {
                if (var1 instanceof Rival var4 && var4.changing() && var4.age(0.0F) < 22.0F) {
                    if (var2 < 3.35 && this.onGround() && this.tickCount >= this.defense && this.spend(6)) {
                        this.defense = this.tickCount + 22;
                        this.begin("dodge_back", 10, 0);
                    } else {
                        this.getNavigation().stop();
                        if (this.tickCount % 3 == 0) {
                            this.charge(2);
                        }
                    }

                    return;
                }

                if (!this.defenseAgainst(var1, var2)) {
                    if (this.tickCount >= this.clinchReady
                        && var2 < 11.0
                        && var2 > 1.6
                        && this.random.nextFloat() < 0.2F
                        && this.energy >= 24
                        && Math.abs(var1.getY() - this.getY()) < 3.0
                        && this.live(2, 0, var1, 18.0F)) {
                        this.charge(-18);
                        this.clinchReady = this.tickCount + 240 + this.random.nextInt(160);
                    } else if (this.blade()
                        && this.tickCount >= this.artReady
                        && var2 <= Signature.range(this.form())
                        && (this.form() != 12 || var2 < 4.25)
                        && this.spend(22)) {
                        this.artReady = this.tickCount + Signature.cooldown(this.form()) + 25;
                        this.begin("signature", 24, Signature.contact(this.form()));
                    } else if (!this.finishable(var2) || this.energy < 80 && !(this.random.nextFloat() < 0.34F)) {
                        if (this.blade()
                            && !this.ultimateUsed
                            && this.getHealth() < 26.0F
                            && var2 < 13.0
                            && Ichigo.allowed(this.form(), Denji.Move.ULTIMATE)
                            && this.spend(41)) {
                            this.ultimateUsed = true;
                            this.begin("ultimate", 40, 23);
                        } else if (this.blade()
                            && var2 < 16.0
                            && this.tickCount >= this.skill
                            && (var2 > 5.0 || this.random.nextFloat() < 0.24F)
                            && (var2 < 4.4 && Ichigo.allowed(this.form(), Denji.Move.BURST) || Ichigo.allowed(this.form(), Denji.Move.WAVE))
                            && this.spend(16)) {
                            this.skill = this.tickCount + 46 + this.random.nextInt(31);
                            if (var2 < 4.4) {
                                this.begin("burst", 24, 12);
                            } else if (Ichigo.allowed(this.form(), Denji.Move.CERO) && this.random.nextBoolean()) {
                                this.begin("cero", 28, 16);
                            } else if (Ichigo.allowed(this.form(), Denji.Move.CROSS) && this.random.nextBoolean()) {
                                this.begin("cross", 22, 11);
                            } else {
                                this.begin("wave", 18, 8);
                            }
                        } else if (var2 > 3.25) {
                            if (this.tickCount >= this.mobility
                                && var2 < 9.0
                                && this.onGround()
                                && Math.abs(this.getY() - var1.getY()) < 1.8
                                && !this.isInWater()
                                && this.spend(8)) {
                                if (!this.blade() && this.random.nextBoolean()) {
                                    this.mobility = this.tickCount + 32;
                                    this.begin("dive", 23, 15);
                                } else if (this.blade() && var2 < 6.0 && this.random.nextBoolean()) {
                                    this.mobility = this.tickCount + 25;
                                    this.begin("lunge", 14, 6);
                                } else {
                                    this.dash(false);
                                }
                            } else if (this.tickCount % 4 == 0 || this.getNavigation().isDone()) {
                                this.setSprinting(true);
                                this.getNavigation().moveTo(var1, 1.16);
                            }
                        } else if (this.tickCount >= this.skill && this.random.nextFloat() < 0.32F && this.spend(16)) {
                            this.skill = this.tickCount + 48;
                            if (this.blade() && Ichigo.allowed(this.form(), Denji.Move.FLURRY) && this.random.nextBoolean()) {
                                this.begin("flurry", 24, 4);
                            } else if (this.blade() || this.random.nextInt(3) == 0) {
                                this.begin("smash", 22, 13);
                            } else if (this.random.nextBoolean()) {
                                this.begin("cyclone", 24, 4);
                            } else {
                                this.begin("rip", 30, 4);
                            }
                        } else {
                            this.slash();
                        }
                    } else {
                        this.executeCombo();
                    }
                }
            }
        }
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.victory == 0 && this.tickCount >= 18) {
            this.choose();
            if (this.tickCount >= this.stunUntil && this.victory <= 0) {
                LivingEntity var1 = this.getTarget();
                if (this.eligible(var1)) {
                    if (this.tickCount % 5 == 0) {
                        this.charge(1);
                    }

                    if (this.chaseAt >= 0) {
                        if (this.tickCount > this.chaseAt) {
                            this.chaseAt = -1;
                        } else if (Combat.helpless(var1) && ++this.watched >= 7) {
                            this.chaseAt = -1;
                            this.watched = 0;
                            if (this.distanceToSqr(var1) < 400.0 && this.hasLineOfSight(var1) && this.spend(12)) {
                                this.stunUntil = 0;
                                this.dash(true);
                                return;
                            }
                        }
                    }

                    if (!CASTS.contains(this.move()) && !this.move().equals("signature")) {
                        this.lookAt(var1, 70.0F, 45.0F);
                        this.getLookControl().setLookAt(var1, 75.0F, 45.0F);
                        this.setYBodyRot(this.getYRot());
                    }

                    if (this.move().startsWith("slash")
                        && this.age(0.0F) >= (float)(this.duration - 3)
                        && this.hasLineOfSight(var1)
                        && this.defenseAgainst(var1, (double)this.distanceTo(var1))) {
                        return;
                    }
                } else {
                    this.getNavigation().stop();
                    this.setSprinting(false);
                }

                if (!this.move().isEmpty()) {
                    this.action();
                } else if (this.tickCount >= this.rest && this.eligible(var1)) {
                    this.decide(var1);
                }
            }
        }
    }

    private static final class Egg extends ForgeSpawnEggItem {
        private final int form;

        Egg(RegistryObject<EntityType<Rival>> var1, int var2, int var3, int var4) {
            super(var1, var3, var4, new Properties());
            this.form = var2;
        }

        public InteractionResult useOn(UseOnContext var1) {
            if (var1.getLevel().isClientSide) {
                return InteractionResult.SUCCESS;
            } else {
                if (var1.getPlayer() instanceof ServerPlayer var2 && !var2.isSpectator()) {
                    BlockPos var5 = var1.getClickedPos().relative(var1.getClickedFace());
                    if (var2.mayUseItemAt(var5, var1.getClickedFace(), var1.getItemInHand()) && var1.getLevel().mayInteract(var2, var5)) {
                        Rival var4 = Rival.place(var2, this.form, var5);
                        if (var4 == null) {
                            return InteractionResult.FAIL;
                        }

                        if (!var2.isCreative()) {
                            var1.getItemInHand().shrink(1);
                        }

                        return InteractionResult.CONSUME;
                    }

                    return InteractionResult.FAIL;
                }

                return InteractionResult.FAIL;
            }
        }
    }
}
