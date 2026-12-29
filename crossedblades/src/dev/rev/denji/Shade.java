package dev.rev.denji;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Shade extends PathfinderMob {
    static final DeferredRegister<EntityType<?>> REG = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "denji");
    static final RegistryObject<EntityType<Shade>> TYPE = REG.register(
        "shadow_knight",
        () -> Builder.of(Shade::new, MobCategory.CREATURE).sized(0.58F, 1.83F).clientTrackingRange(10).updateInterval(2).noSave().build("denji:shadow_knight")
    );
    static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Shade.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<String> MOVE = SynchedEntityData.defineId(Shade.class, EntityDataSerializers.STRING);
    static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Shade.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> AIM = SynchedEntityData.defineId(Shade.class, EntityDataSerializers.INT);
    static final double[][] SLOTS = new double[][]{{-2.1, 1.7}, {2.1, 1.7}, {-3.6, 0.7}, {3.6, 0.7}, {-4.6, 2.4}, {4.6, 2.4}};
    ServerPlayer owner;
    long expires;
    int started;
    int sunk;
    int slot;
    int cool;
    int combo;
    int empowered;
    int special;
    int guarding;
    LivingEntity enemy;
    boolean defined;

    static void register(IEventBus var0) {
        REG.register(var0);
        var0.addListener(
            var0x -> var0x.put(
                    (EntityType)TYPE.get(),
                    Mob.createMobAttributes()
                        .add(Attributes.MAX_HEALTH, 24.0)
                        .add(Attributes.MOVEMENT_SPEED, 0.335)
                        .add(Attributes.ATTACK_DAMAGE, 4.0)
                        .add(Attributes.FOLLOW_RANGE, 22.0)
                        .build()
                )
        );
        MinecraftForge.EVENT_BUS.addListener(e -> death(e));
        MinecraftForge.EVENT_BUS.addListener(e -> hurt(e));
        MinecraftForge.EVENT_BUS.addListener(e -> absorb(e));
    }

    static void hurt(LivingAttackEvent var0) {
        Entity var1 = var0.getSource().getEntity();
        LivingEntity var2 = var0.getEntity();
        if (var1 instanceof Player var3 && friendly(var3, var2)) {
            var0.setCanceled(true);
        }

        if (var1 instanceof Shade var5
            && var5.owner != null
            && (var5.owner == var2 || friendly(var5.owner, var2) || var2 instanceof Player var4 && !var5.owner.canHarmPlayer(var4))) {
            var0.setCanceled(true);
        }
    }

    static void absorb(LivingHurtEvent var0) {
        LivingEntity var1 = var0.getEntity();
        if (var0.getSource().getEntity() != null && !var1.level().isClientSide) {
            if (var1 instanceof Shade var2 && var2.kind() == 87 && var2.guarding > var2.tickCount) {
                var0.setAmount(var0.getAmount() * 0.29F);
            }

            if (var1 instanceof ServerPlayer var6 && var6.isAlive()) {
                Combat var3 = Combat.players.get(var6);
                if (var3 == null || !Sung.army(var3.form)) {
                    return;
                }

                for (Shade var5 : owned(var6, 5.0)) {
                    if (var5.kind() == 87 && var5.guarding > var5.tickCount && var5.hasLineOfSight(var6)) {
                        var0.setAmount(var0.getAmount() * 0.68F);
                        Luffy.at(var5, "sung_guard", 0.45F, 0.85F);
                        break;
                    }
                }
            }
        }
    }

    static int bank(ServerPlayer var0) {
        return Math.max(0, Math.min(4, Ichigo.progress(var0).getInt("SungShadows")));
    }

    static void death(LivingDeathEvent var0) {
        if (var0.getEntity() instanceof Enemy && var0.getSource().getEntity() instanceof ServerPlayer var1) {
            Combat var3 = Combat.players.get(var1);
            if (var3 == null || !Sung.army(var3.form) || bank(var1) >= 4) {
                return;
            }

            Ichigo.progress(var1).putInt("SungShadows", bank(var1) + 1);
            var1.displayClientMessage(Component.translatable("sung.extract", new Object[]{bank(var1)}), true);
            Luffy.at(var1, "sung_system", 0.58F, 1.26F);
        }
    }

    static boolean friendly(Player var0, LivingEntity var1) {
        if (var1 instanceof Shade var2 && var0 != null) {
            int var3 = (Integer)var2.entityData.get(OWNER);
            if (var3 == var0.getId()) {
                return true;
            }

            if (var2.level().getEntity(var3) instanceof Player var5 && (var0.isAlliedTo(var5) || !var0.canHarmPlayer(var5))) {
                return true;
            }

            return false;
        }

        return false;
    }

    static List<Shade> owned(ServerPlayer var0, double var1) {
        return var0.level().getEntitiesOfClass(Shade.class, var0.getBoundingBox().inflate(var1), var1x -> var1x.isAlive() && var1x.owner == var0);
    }

    static void dismiss(ServerPlayer var0) {
        for (Shade var2 : owned(var0, 48.0)) {
            var2.discard();
        }
    }

    static boolean room(Entity var0, Vec3 var1) {
        Level var2 = var0.level();
        BlockPos var3 = BlockPos.containing(var1);
        return var2.isLoaded(var3)
            && var2.getWorldBorder().isWithinBounds(var3)
            && var2.getBlockState(var3.below()).isValidSpawn(var2, var3.below(), (EntityType)TYPE.get())
            && var2.noCollision(var0, var0.getBoundingBox().move(var1.subtract(var0.position())))
            && var2.getFluidState(var3).isEmpty();
    }

    private boolean surface(Vec3 there) {
        double turn = (Math.PI * 2) * (double)this.slot / 6.0 + 0.5;

        for (int i = 0; i < 6; i++) {
            Vec3 at = there.add(Math.cos(turn + (double)i * 1.05) * 2.3, 0.0, Math.sin(turn + (double)i * 1.05) * 2.3);

            for (int up : new int[]{0, 1, -1, 2, -2, -3}) {
                Vec3 spot = new Vec3(at.x, Math.floor(at.y) + (double)up, at.z);
                if (room(this, spot)) {
                    this.getNavigation().stop();
                    this.setDeltaMovement(Vec3.ZERO);
                    this.teleportTo(spot.x, spot.y, spot.z);
                    return true;
                }
            }
        }

        return false;
    }

    static boolean swap(ServerPlayer var0) {
        List<Shade> var1 = owned(var0, 18.0);
        var1.sort(Comparator.comparingDouble(var1x -> -var1x.distanceToSqr(var0)));
        Vec3 var2 = var0.position();

        for (Shade var4 : var1) {
            Vec3 var5 = var4.position();
            if (!(var4.distanceToSqr(var0) < 1.44) && !(var4.distanceToSqr(var0) > 324.0) && room(var0, var5) && room(var4, var2) && !var4.action().equals("fade")) {
                var4.getNavigation().stop();
                var4.teleportTo(var2.x, var2.y, var2.z);
                var4.setDeltaMovement(Vec3.ZERO);
                var4.play("rise");
                var0.teleportTo(var0.serverLevel(), var5.x, var5.y, var5.z, var0.getYRot(), var0.getXRot());
                var0.setDeltaMovement(Vec3.ZERO);
                Audio30.exchange(var0);
                Luffy.at(var0, "sung_gate", 0.85F, 1.27F);
                Luffy.at(var4, "sung_swift", 0.74F, 0.92F);
                return true;
            }
        }

        return false;
    }

    Vec3 station() {
        double var1 = Math.toRadians((double)this.owner.getYRot());
        double var3 = Math.cos(var1);
        double var5 = Math.sin(var1);
        double[] var7 = SLOTS[this.slot];
        return this.owner.position().add(var7[0] * var3 - var7[1] * var5, 0.0, var7[0] * var5 + var7[1] * var3);
    }

    static void call(Combat var0, ServerPlayer var1) {
        List<Shade> var2 = owned(var1, 48.0);
        int var3 = Ranks.count(var0, var1);
        int var4 = Ranks.selected(var1);
        int var5 = 0;
        ArrayList<Vec3> var6 = new ArrayList<>();
        int[] var7 = new int[]{83, 87, 86, 88, 84, 85};

        for (int var8 = 0; var8 < var3; var8++) {
            int var9 = var4 != 0 ? var4 : (var0.form >= 79 ? 83 + var8 : var7[var8]);
            Shade var10 = new Shade((EntityType<? extends Shade>)TYPE.get(), var1.level());
            var10.owner = var1;
            var10.slot = var8;
            var10.entityData.set(ROLE, var9);
            var10.entityData.set(OWNER, var1.getId());
            var10.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Ranks.HP[var9 - 83]);
            var10.setHealth(var10.getMaxHealth());
            var10.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Ranks.SPEED[var9 - 83]);
            var10.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(var9 == 87 ? 0.76 : (var9 == 86 ? 0.52 : 0.11));
            var10.setCustomName(Component.translatable("sung.form." + var9));
            Vec3 var11 = null;

            label85:
            for (int var12 = 0; var12 < 21; var12++) {
                double var13 = 2.4 * (double)var12 + (double)var8;
                double var15 = 2.45 + (double)var12 * 0.094;
                Vec3 var17 = var12 == 0 ? var10.station() : var1.position().add(var15 * Math.cos(var13), 0.0, var15 * Math.sin(var13));

                for (Vec3 var19 : var6) {
                    if (var17.distanceToSqr(var19) < 1.97) {
                        continue label85;
                    }
                }

                for (int var21 : new int[]{0, 1, -1, 2, -2}) {
                    if (room(var10, var17.add(0.0, (double)var21, 0.0))) {
                        var11 = var17.add(0.0, (double)var21, 0.0);
                        break label85;
                    }
                }
            }

            if (var11 != null) {
                var10.play("rise");
                var10.expires = var1.level().getGameTime() + 480L + (long)(20 * (var0.form - 74));
                var10.moveTo(var11.x, var11.y, var11.z, var1.getYRot(), 0.0F);
                var10.yBodyRot = var10.yBodyRotO = var1.getYRot();
                var10.special = 12 + var8 * 3;
                if (var1.level().addFreshEntity(var10)) {
                    var6.add(var11);
                    var5++;
                }
            }
        }

        if (var5 > 0) {
            for (Shade var23 : var2) {
                var23.discard();
            }

            Audio30.summon(var0, var1, var4);
            var1.displayClientMessage(
                Component.translatable("sung.placed", new Object[]{Component.translatable(var4 == 0 ? "sung.squad" : "sung.form." + var4), var5, var3}), true
            );
        } else {
            var1.displayClientMessage(Component.translatable("sung.room"), true);
            var0.energy = Math.min(100, var0.energy + 22);
            var0.readyAt[10] = var1.tickCount + 12;
            var0.sync(var1);
        }
    }

    static void command(Combat var0, ServerPlayer var1) {
        if (owned(var1, 48.0).isEmpty()) {
            call(var0, var1);
        }

        for (Shade var3 : owned(var1, 48.0)) {
            var3.empowered = var3.tickCount + 100;
            var3.cool = 0;
            var3.special = var3.tickCount + var3.slot * 2;
            var3.heal(6.0F);
            Audio30.order(var0, var1);
        }
    }

    public Shade(EntityType<? extends Shade> var1, Level var2) {
        super(var1, var2);
        this.setPersistenceRequired();
    }

    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, -1);
        this.entityData.define(MOVE, "");
        this.entityData.define(ROLE, 83);
        this.entityData.define(AIM, -1);
        this.defined = true;
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
        super.onSyncedDataUpdated(var1);
        if (MOVE.equals(var1)) {
            this.started = this.tickCount;
        } else if (ROLE.equals(var1)) {
            this.refreshDimensions();
        }
    }

    public int kind() {
        int var1 = (Integer)this.entityData.get(ROLE);
        return Ranks.is(var1) ? var1 : 83;
    }

    public int targetId() {
        return (Integer)this.entityData.get(AIM);
    }

    int ownerId() {
        return (Integer)this.entityData.get(OWNER);
    }

    public EntityDimensions getDimensions(Pose var1) {
        if (!this.defined) {
            return super.getDimensions(var1);
        } else {
            int var2 = this.kind() - 83;
            return EntityDimensions.scalable(Ranks.WIDTH[var2], Ranks.HEIGHT[var2]);
        }
    }

    void play(String var1) {
        this.entityData.set(MOVE, var1);
    }

    String action() {
        return (String)this.entityData.get(MOVE);
    }

    boolean ok(Combat var1, LivingEntity var2) {
        return var2 != null
            && var2 != this
            && var2.level() == this.level()
            && var2.distanceToSqr(this.owner) < 324.0
            && var1.valid(this.owner, var2)
            && !Saga.busy(var2);
    }

    LivingEntity aim(Combat var1) {
        if (this.level().getEntity(var1.lockId) instanceof LivingEntity var2 && this.ok(var1, var2)) {
            return var2;
        }

        if (this.owner.tickCount - this.owner.getLastHurtMobTimestamp() < 120 && this.ok(var1, this.owner.getLastHurtMob())) {
            return this.owner.getLastHurtMob();
        } else if (this.owner.tickCount - this.owner.getLastHurtByMobTimestamp() < 120 && this.ok(var1, this.owner.getLastHurtByMob())) {
            return this.owner.getLastHurtByMob();
        } else {
            LivingEntity var8 = null;
            double var9 = 196.0;

            for (LivingEntity var6 : var1.nearby(this.owner, 13.0)) {
                if (var6 instanceof Enemy) {
                    if (var6 instanceof NeutralMob) {
                        if (!(var6 instanceof Mob)) {
                            continue;
                        }

                        Mob var7 = (Mob)var6;
                        if (var7.getTarget() != this.owner && var7.getTarget() != this) {
                            continue;
                        }
                    }

                    if (this.distanceToSqr(var6) < var9 && !Saga.busy(var6)) {
                        var8 = var6;
                        var9 = this.distanceToSqr(var6);
                    }
                }
            }

            return var8;
        }
    }

    void look(LivingEntity var1) {
        this.getLookControl().setLookAt(var1, 80.0F, 35.0F);
        this.lookAt(var1, 75.0F, 35.0F);
        this.setYBodyRot(this.getYRot());
        this.yBodyRot = this.getYRot();
    }

    boolean visible(Combat var1, LivingEntity var2, double var3) {
        return this.ok(var1, var2) && this.distanceToSqr(var2) <= var3 * var3 && this.hasLineOfSight(var2);
    }

    void drive(LivingEntity var1, double var2, double var4, double var6) {
        Vec3 var8 = var1.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        double var9 = var8.length();
        if (!(var9 < 0.02)) {
            var8 = var8.scale(1.0 / var9);
            var2 = Math.max(-0.45, Math.min(var2, var9 - 0.98));
            Vec3 var11 = new Vec3(var8.x * var2 - var8.z * var4, var6, var8.z * var2 + var8.x * var4);
            if (this.level().noCollision(this, this.getBoundingBox().move(var11))
                && (!(var6 <= 0.01) || !this.onGround() || !this.level().noCollision(this, this.getBoundingBox().move(var11.add(0.0, -1.22, 0.0))))) {
                this.setDeltaMovement(var11);
                this.hurtMarked = true;
            }
        }
    }

    boolean deal(Combat var1, LivingEntity var2, double var3, float var5, double var6, double var8) {
        if (!this.visible(var1, var2, var3)) {
            return false;
        } else {
            float var10 = var5
                * (var2 instanceof Player ? 1.0F : 1.0F / Math.max(1.0F, (float)(Ranks.count(var1, this.owner) - 1) * 0.14F + 1.0F))
                * (var2 instanceof Player ? 0.32F : 1.0F)
                * (this.empowered > this.tickCount ? 1.24F : 1.0F);
            int var11 = var2.invulnerableTime;
            if (var2.getLastHurtByMob() == this || !(var2 instanceof Player) && var2.getLastHurtByMob() instanceof Shade var12 && var12.owner == this.owner) {
                var2.invulnerableTime = 0;
            }

            boolean var17 = var2.hurt(this.damageSources().mobAttack(this), var10);
            if (!var17) {
                var2.invulnerableTime = var11;
                return false;
            } else {
                if ((var8 != 0.0 || var6 != 0.0) && !var2.isPassenger() && var2.isAlive()) {
                    Vec3 var18 = var2.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
                    double var14 = Math.max(0.0, 1.0 - var2.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * (var2 instanceof Player ? 0.57 : 1.0);
                    Vec3 var16 = var18.scale(var6 * var14).add(0.0, var14 * var8, 0.0);
                    var2.setDeltaMovement(var16);
                    var2.hurtMarked = true;
                    var2.hasImpulse = true;
                }

                return true;
            }
        }
    }

    boolean hostile(Combat var1, LivingEntity var2) {
        if (!this.ok(var1, var2) || !this.hasLineOfSight(var2)) {
            return false;
        } else if (var2 == this.enemy) {
            return true;
        } else if (!(var2 instanceof NeutralMob)) {
            return var2 instanceof Enemy;
        } else {
            if (var2 instanceof Mob var3 && (var3.getTarget() == this.owner || var3.getTarget() == this)) {
                return true;
            }

            return false;
        }
    }

    void sweep(Combat var1, LivingEntity var2, double var3, float var5, double var6, double var8, int var10) {
        if (var2 != null) {
            int var11 = 5;

            for (LivingEntity var13 : this.level()
                .getEntitiesOfClass(LivingEntity.class, var2.getBoundingBox().inflate(var3), var3xx -> var3xx.distanceToSqr(var2) <= var3 * var3)) {
                if (this.hostile(var1, var13)) {
                    if (this.deal(var1, var13, var2 == this ? var3 : 13.4, var5, var6, var8)) {
                        if (var10 > 0) {
                            Combat.slow(this.owner, var13, var10, 1);
                        }

                        if (this.kind() == 88 && !(var13 instanceof Player) && var13.isAlive()) {
                            var13.setSecondsOnFire(var5 > 5.0F ? 3 : 1);
                        }
                    }

                    if (--var11 == 0) {
                        break;
                    }
                }
            }
        }
    }

    void cue(String var1, float var2, float var3) {
        Audio30.shadow(this, "sung_" + var1, var2, var3, this.kind());
    }

    void strike(Combat var1, int var2, int var3) {
        int var4 = this.kind() - 83;
        boolean var5 = this.ok(var1, this.enemy);
        if (var5) {
            this.look(this.enemy);
        }

        if (var3 < 2) {
            if (var5) {
                if (var2 == 2 && this.kind() == 83 && this.hasLineOfSight(this.enemy)) {
                    this.drive(this.enemy, 0.39, 0.13, 0.0);
                }

                if (var2 == 2 && this.kind() == 84 && this.hasLineOfSight(this.enemy)) {
                    this.drive(this.enemy, 0.43, var3 == 0 ? 0.36 : -0.36, 0.13);
                }

                if (var2 == Ranks.BEAT[var4][var3]
                    && this.deal(
                        var1, this.enemy, Ranks.BASIC[var4] + 0.83, Ranks.HIT[var4] + (float)var3 * 0.71F, var3 == 1 ? 0.29 : 0.035, var3 == 1 ? 0.18 : 0.03
                    )) {
                    this.cue(var4 == 5 ? "pierce" : (var4 != 3 && var4 != 4 ? "hit" : "impact_heavy"), 0.37F, 1.17F - 0.065F * (float)var4);
                    if (var4 == 5 && var3 == 1) {
                        Combat.slow(this.owner, this.enemy, 20, 0);
                    }

                    if (var4 == 0 && var3 == 1) {
                        Combat.slow(this.owner, this.enemy, 10, 0);
                    }

                    if (var4 == 3 && var3 == 1) {
                        Combat.slow(this.owner, this.enemy, 16, 1);
                    }

                    if (var4 == 1 && var3 == 1 && (double)this.getHealth() < (double)this.getMaxHealth() * 0.6) {
                        this.heal(0.75F);
                    }
                }
            }
        } else {
            switch (this.kind()) {
                case 83:
                    if (var5 && this.visible(var1, this.enemy, 7.0)) {
                        if (var2 >= 2 && var2 <= 5) {
                            this.drive(this.enemy, 0.78, 0.04, 0.0);
                        }

                        if (var2 == 9 || var2 == 13) {
                            this.drive(this.enemy, 0.57, var2 == 9 ? 0.42 : -0.46, 0.0);
                        }

                        if (var2 == 6 || var2 == 11 || var2 == 16) {
                            this.deal(var1, this.enemy, 3.6, var2 == 16 ? 5.25F : 3.2F, var2 == 16 ? 0.65 : 0.0, var2 == 16 ? 0.31 : 0.0);
                            this.cue(var2 == 16 ? "pierce" : "cut", 0.51F, 1.12F + (float)var2 * 0.02F);
                        }
                    }
                    break;
                case 84:
                    if (var5 && this.visible(var1, this.enemy, 8.4)) {
                        if (var2 == 2) {
                            this.drive(this.enemy, 0.51, 0.22, 0.48);
                        }

                        if (var2 >= 4 && var2 <= 8) {
                            this.drive(this.enemy, 0.88, 0.035, var2 < 6 ? 0.09 : -0.49);
                        }

                        if (var2 == 11 || var2 == 15) {
                            this.drive(this.enemy, 0.62, -0.26, 0.0);
                        }

                        if (var2 == 8 || var2 == 12 || var2 == 16) {
                            boolean var10 = this.deal(var1, this.enemy, 3.55, var2 == 16 ? 4.9F : 2.55F, var2 == 16 ? 0.37 : 0.04, 0.09);
                            if (var10 && var2 == 16 && this.owner.distanceToSqr(this) < 144.0) {
                                this.owner.heal(1.5F);
                                this.heal(2.2F);
                            }

                            this.cue(var2 == 16 ? "system" : "swift", 0.49F, 1.38F);
                        }
                    }
                    break;
                case 85:
                    if (var2 == 10 && var5) {
                        double var9 = Math.min(1.31, Math.max(0.0, Math.sqrt(this.distanceToSqr(this.enemy)) - 1.61) * 0.33);
                        if (this.deal(var1, this.enemy, 8.85, 3.5F, -var9, 0.18)) {
                            Combat.slow(this.owner, this.enemy, 18, 1);
                        }

                        this.cue("guard", 0.61F, 0.91F);
                    }

                    if (var2 >= 12 && var2 < 17 && var5 && this.visible(var1, this.enemy, 7.5)) {
                        this.drive(this.enemy, 0.44, 0.0, 0.0);
                    }

                    if (var2 == 19) {
                        this.sweep(var1, this, 3.77, 7.8F, 0.44, 0.42, 0);
                        this.cue("crash", 0.61F, 1.2F);
                    }
                    break;
                case 86:
                    if (var2 == 5) {
                        this.cue("crash", 0.55F, 0.57F);

                        for (Mob var11 : this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(4.3), var0 -> var0 instanceof Enemy)) {
                            if (this.hostile(var1, var11) && this.distanceToSqr(var11) < 18.5) {
                                Combat.slow(this.owner, var11, 21, 1);
                            }
                        }
                    }

                    if (var2 >= 7 && var2 <= 14 && var5 && this.visible(var1, this.enemy, 8.54)) {
                        this.drive(this.enemy, 0.83, 0.0, 0.0);
                    }

                    if (var2 == 16) {
                        this.sweep(var1, this, 3.8, 8.7F, 0.84, 0.43, 34);
                        this.cue("impact_heavy", 0.75F, 0.69F);
                    }
                    break;
                case 87:
                    if (var2 == 7) {
                        this.guarding = this.tickCount + 46;
                        this.cue("guard", 0.69F, 0.74F);

                        for (Mob var7 : this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(6.0), var0 -> var0 instanceof Enemy)) {
                            if (this.hostile(var1, var7) && var7.distanceToSqr(this) < 36.0) {
                                var7.setTarget(this);
                            }
                        }
                    }

                    if (var2 >= 12 && var2 <= 15 && var5 && this.visible(var1, this.enemy, 6.2)) {
                        this.drive(this.enemy, 0.48, 0.0, 0.02);
                    }

                    if (var2 == 17) {
                        this.sweep(var1, this, 3.45, 7.1F, 0.57, 0.36, 12);
                        this.cue("crash", 0.68F, 0.76F);
                    }
                    break;
                case 88:
                    if (var5 && (var2 == 12 || var2 == 18 || var2 == 24) && this.visible(var1, this.enemy, 12.8)) {
                        this.sweep(var1, this.enemy, var2 == 24 ? 3.08 : 1.95, var2 == 24 ? 6.45F : 2.65F, var2 == 24 ? 0.21 : 0.0, var2 == 24 ? 0.32 : 0.0, 0);
                        this.cue(var2 == 24 ? "storm" : "pierce", 0.51F, 1.57F - 0.03F * (float)var2);
                    }
            }
        }
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        Combat var1 = this.owner == null ? null : Combat.players.get(this.owner);
        long var2 = this.expires - this.level().getGameTime();
        if (var1 != null
            && Sung.army(var1.form)
            && this.owner.isAlive()
            && !this.owner.isRemoved()
            && this.owner.level() == this.level()
            && !(this.distanceToSqr(this.owner) > 1600.0)
            && var2 > 0L) {
            int var4 = this.tickCount - this.started;
            int var5 = this.kind() - 83;
            if (var2 <= 10L) {
                this.play("fade");
                this.getNavigation().stop();
            } else {
                boolean var6 = this.empowered > this.tickCount;
                String var7 = this.action();
                if (!var7.equals("rise") || var4 >= 12) {
                    if (var7.startsWith("slash")) {
                        int var8 = var7.charAt(5) - '1';
                        if (var8 >= 0 && var8 <= 2 && var4 < Ranks.TIME[var5][var8]) {
                            this.strike(var1, var4, var8);
                            return;
                        }
                    }

                    if (!var7.isEmpty()) {
                        this.play("");
                        this.entityData.set(AIM, -1);
                    }

                    if ((this.tickCount + this.slot) % 5 == 0) {
                        this.enemy = this.aim(var1);
                    }

                    boolean var15 = (this.tickCount + this.slot) % 6 == 0;
                    if (var15 && this.tickCount >= this.sunk) {
                        boolean foe = this.ok(var1, this.enemy);
                        Vec3 there = foe ? this.enemy.position() : this.owner.position();
                        if (this.position().distanceToSqr(there) > (foe ? (var5 == 5 ? 196.0 : 49.0) : 81.0) && this.surface(there)) {
                            this.sunk = this.tickCount + 40 + this.slot * 4;
                            this.play("rise");
                            this.cue("swift", 0.34F, 1.05F - 0.04F * (float)var5);
                            return;
                        }
                    }

                    if (this.ok(var1, this.enemy)) {
                        this.look(this.enemy);
                        double var9 = this.distanceToSqr(this.enemy);
                        boolean var11 = this.tickCount >= this.special;
                        double var12 = var11 ? Ranks.RANGE[var5] : Ranks.BASIC[var5];
                        if (var9 <= var12 * var12 && this.hasLineOfSight(this.enemy)) {
                            this.getNavigation().stop();
                            if (this.tickCount >= this.cool) {
                                int var14 = var11 ? 2 : this.combo++ % 2;
                                this.play("slash" + (var14 + 1));
                                this.entityData.set(AIM, this.enemy.getId());
                                this.cool = this.tickCount + Ranks.TIME[var5][var14] + (var6 ? 2 : 6) + this.slot % 3;
                                if (var11) {
                                    this.special = this.tickCount + Ranks.SPECIAL[var5] - (var6 ? 18 : 0);
                                }

                                this.cue(
                                    var11 ? (var5 == 5 ? "gate" : (var5 == 4 ? "guard" : "swift")) : (var5 == 5 ? "system" : "cut"),
                                    var11 ? 0.54F : 0.29F,
                                    1.22F - 0.077F * (float)var5
                                );
                            } else if (var5 == 5 && var9 < 5.2 && var15) {
                                this.drive(this.enemy, -0.39, 0.11, 0.0);
                            }

                            return;
                        }
                    } else {
                        this.enemy = null;
                    }

                    if (var15) {
                        Vec3 var16 = this.enemy == null ? this.station() : this.enemy.position();
                        if (this.position().distanceToSqr(var16) > (this.enemy == null ? 0.66 : 1.1)) {
                            this.getNavigation().moveTo(var16.x, var16.y, var16.z, var6 ? 1.34 : 1.09);
                        } else {
                            this.getNavigation().stop();
                        }
                    }
                }
            }
        } else {
            this.discard();
        }
    }
}
