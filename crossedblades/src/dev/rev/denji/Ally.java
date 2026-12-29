package dev.rev.denji;

import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Ally extends PathfinderMob {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "denji");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "denji");
    static final RegistryObject<EntityType<Ally>> TYPE = ENTITIES.register(
        "denji", () -> Builder.of(Ally::new, MobCategory.CREATURE).sized(0.62F, 1.93F).clientTrackingRange(10).updateInterval(2).build("denji:denji")
    );
    private static final RegistryObject<Item> EGG = ITEMS.register("denji_spawn_egg", Ally.CompanionEgg::new);
    private static final ThreadLocal<UUID> SUMMONER = new ThreadLocal<>();
    private static final EntityDataAccessor<Boolean> HYBRID = SynchedEntityData.defineId(Ally.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> MOVE = SynchedEntityData.defineId(Ally.class, EntityDataSerializers.STRING);
    private UUID owner;
    private BlockPos post;
    private int started;
    private int length;
    private int alert;
    private int recovery;
    private int combo;
    private int specialCooldown;
    private Vec3 heading = Vec3.ZERO;

    public static void register(IEventBus var0) {
        ENTITIES.register(var0);
        ITEMS.register(var0);
        var0.addListener(
            var0x -> var0x.put(
                    (EntityType)TYPE.get(),
                    Mob.createMobAttributes()
                        .add(Attributes.MAX_HEALTH, 48.0)
                        .add(Attributes.MOVEMENT_SPEED, 0.305)
                        .add(Attributes.ATTACK_DAMAGE, 7.0)
                        .add(Attributes.ARMOR, 4.0)
                        .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                        .add(Attributes.FOLLOW_RANGE, 24.0)
                        .build()
                )
        );
        var0.addListener(var0x -> {
            if (var0x.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                var0x.accept(EGG);
            }
        });
    }

    public Ally(EntityType<? extends Ally> var1, Level var2) {
        super(var1, var2);
        this.owner = SUMMONER.get();
        this.setPersistenceRequired();
    }

    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HYBRID, false);
        this.entityData.define(MOVE, "");
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
        super.onSyncedDataUpdated(var1);
        if (MOVE.equals(var1)) {
            this.started = this.tickCount;
        }
    }

    String moveName() {
        return (String)this.entityData.get(MOVE);
    }

    int form() {
        return this.entityData.get(HYBRID) ? 2 : 1;
    }

    float moveAge(float var1) {
        return (float)(this.tickCount - this.started) + var1;
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 5.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public void addAdditionalSaveData(CompoundTag var1) {
        super.addAdditionalSaveData(var1);
        if (this.owner != null) {
            var1.putUUID("Partner", this.owner);
        }

        if (this.post != null) {
            var1.putLong("GuardPost", this.post.asLong());
        }
    }

    public void readAdditionalSaveData(CompoundTag var1) {
        super.readAdditionalSaveData(var1);
        if (var1.hasUUID("Partner")) {
            this.owner = var1.getUUID("Partner");
        }

        this.post = var1.contains("GuardPost") ? BlockPos.of(var1.getLong("GuardPost")) : null;
    }

    public boolean isAlliedTo(Entity var1) {
        return var1 instanceof Ally || var1.getUUID().equals(this.owner) || super.isAlliedTo(var1);
    }

    protected InteractionResult mobInteract(Player var1, InteractionHand var2) {
        if (!this.level().isClientSide) {
            if (this.owner == null) {
                this.owner = var1.getUUID();
            }

            String var3;
            if (!this.owner.equals(var1.getUUID())) {
                var3 = "bound";
            } else {
                this.post = this.post == null ? this.blockPosition() : null;
                this.getNavigation().stop();
                this.setTarget(null);
                var3 = this.post == null ? "follow" : "hold";
            }

            var1.displayClientMessage(Component.translatable("message.denji." + var3), true);
        }

        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private boolean hostile(LivingEntity var1) {
        if (var1 instanceof Enemy && var1.isAlive() && this.canAttack(var1) && !this.isAlliedTo(var1)) {
            if (var1 instanceof NeutralMob
                && var1 instanceof Mob var2
                && var2.getTarget() != this
                && (var2.getTarget() == null || !var2.getTarget().getUUID().equals(this.owner))) {
                return false;
            }

            return true;
        } else {
            return false;
        }
    }

    private void acquire(Player var1, Vec3 var2) {
        double var3 = this.post == null ? 15.0 : 8.0;
        LivingEntity var5 = this.getTarget();
        if (var5 != null && (!this.hostile(var5) || var5.distanceToSqr(var2) > var3 * var3 || this.distanceToSqr(var5) > 361.0 || !this.hasLineOfSight(var5))) {
            this.setTarget(null);
            var5 = null;
        }

        if ((this.tickCount + this.getId()) % 8 == 0) {
            LivingEntity var6 = this.level()
                .getEntitiesOfClass(
                    Mob.class,
                    this.getBoundingBox().inflate(18.0, 7.0, 18.0),
                    var4 -> this.hostile(var4) && var4.distanceToSqr(var2) <= var3 * var3 && this.hasLineOfSight(var4)
                )
                .stream()
                .min(
                    Comparator.comparingDouble(
                        var3x -> this.distanceToSqr(var3x)
                                + var3x.distanceToSqr(var2) * 0.3
                                - (double)(var1 != null && var3x.getTarget() == var1 ? 80 : 0)
                                - (double)(this.getTarget() == var3x ? 9 : 0)
                    )
                )
                .orElse(null);
            if (var5 != var6) {
                this.setTarget(var6);
            }
        }
    }

    private void regroup(Vec3 var1) {
        double var2 = this.distanceToSqr(var1);
        if (var2 < (this.post == null ? 8.0 : 1.25)) {
            this.getNavigation().stop();
            this.setSprinting(false);
        } else if (this.tickCount % 10 == 0) {
            if (var2 > 400.0 && !this.isPassenger() && !this.isLeashed()) {
                for (int var4 = 0; var4 < 12; var4++) {
                    BlockPos var5 = BlockPos.containing(var1)
                        .offset(this.random.nextInt(7) - 3, this.random.nextInt(3) - 1, this.random.nextInt(7) - 3);
                    if (this.level().isLoaded(var5)
                        && this.level().getWorldBorder().isWithinBounds(var5)
                        && this.level().getBlockState(var5.below()).isValidSpawn(this.level(), var5.below(), (EntityType)TYPE.get())
                        && this.level().getBlockState(var5).isAir()
                        && this.level().getBlockState(var5.above()).isAir()) {
                        Vec3 var6 = Vec3.atBottomCenterOf(var5);
                        if (!(var6.distanceToSqr(var1) < 2.0) && this.level().noCollision(this, this.getBoundingBox().move(var6.subtract(this.position())))) {
                            this.teleportTo(var6.x, var6.y, var6.z);
                            this.getNavigation().stop();
                            this.setDeltaMovement(Vec3.ZERO);
                            this.fallDistance = 0.0F;
                            return;
                        }
                    }
                }
            }

            this.setSprinting(var2 > 64.0);
            this.getNavigation().moveTo(var1.x, var1.y, var1.z, var2 > 64.0 ? 1.16 : 0.95);
        }
    }

    private void begin(String var1, int var2) {
        this.getNavigation().stop();
        this.setSprinting(false);
        this.started = this.tickCount;
        this.length = var2;
        this.entityData.set(MOVE, var1);
        Drama.start(this, this.form(), var1);
        this.playSound(Denji.sound(var1), 0.73F, 1.0F);
        LivingEntity var3 = this.getTarget();
        if (var3 != null) {
            this.heading = var3.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
        }
    }

    private void strike(double var1, float var3, double var4, boolean var6) {
        boolean var7 = false;

        for (Mob var9 : this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(var1, 2.5, var1), this::hostile)) {
            Vec3 var10 = var9.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
            if (!(var10.lengthSqr() > var1 * var1) && this.hasLineOfSight(var9) && (var6 || !(var10.normalize().dot(this.heading) < -0.05))) {
                int var11 = var9.invulnerableTime;
                if ((this.moveName().equals("rip") || this.moveName().equals("cyclone")) && var9.getLastHurtByMob() == this) {
                    var9.invulnerableTime = 0;
                }

                if (!var9.hurt(this.damageSources().mobAttack(this), var3)) {
                    var9.invulnerableTime = var11;
                } else {
                    var9.knockback(var4, -var10.x, -var10.z);
                    var7 = true;
                    Denji.strikeEffect(this, var9, this.moveName(), var3 >= 12.0F ? 3 : (var3 >= 9.0F ? 2 : 1));
                }
            }
        }

        if (var7) {
            this.heal(1.75F);
            this.playSound(Denji.sound("hit"), 0.72F, 0.94F + this.random.nextFloat() * 0.12F);
        }
    }

    private void actionTick() {
        String var1 = this.moveName();
        int var2 = this.tickCount - this.started;
        if (var2 >= this.length) {
            if (var1.equals("transform")) {
                this.entityData.set(HYBRID, true);
            }

            if (var1.equals("revert")) {
                this.entityData.set(HYBRID, false);
            }

            this.entityData.set(MOVE, "");
            this.recovery = var1.equals("slash5") ? 6 : 2;
        } else {
            switch (var1) {
                case "transform":
                    Denji.ignition(this, var2);
                    if ((var2 == 17 || var2 == 30 || var2 == 46) && this.level() instanceof ServerLevel var8) {
                        var8.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.78), this.getZ(), var2 == 17 ? 4 : 9, 0.23, 0.2, 0.23, 0.22);
                        if (var2 == 46) {
                            for (Mob var7 : var8.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(2.4), this::hostile)) {
                                if (this.hasLineOfSight(var7)) {
                                    var7.knockback(0.5, this.getX() - var7.getX(), this.getZ() - var7.getZ());
                                }
                            }
                        }
                    }
                    break;
                case "slash1":
                case "slash2":
                    if (var2 == 4) {
                        this.strike(3.2, 7.0F, 0.22, false);
                    }
                    break;
                case "slash3":
                    if (var2 == 7) {
                        this.strike(3.6, 11.0F, 0.21, false);
                    }
                    break;
                case "slash4":
                    if (var2 == 5) {
                        this.strike(3.6, 9.0F, 0.18, false);
                    }
                    break;
                case "slash5":
                    if (var2 == 9) {
                        this.strike(4.0, 16.0F, 1.2, true);
                    }
                    break;
                case "dash":
                    if (var2 >= 2 && var2 <= 7 && !this.horizontalCollision && this.getTarget() != null && this.distanceToSqr(this.getTarget()) > 2.75) {
                        this.setDeltaMovement(this.heading.scale(0.94).add(0.0, this.getDeltaMovement().y, 0.0));
                    }

                    if (var2 == 4 || var2 == 7 || var2 == 9) {
                        this.strike(2.8, 9.0F, 0.26, false);
                    }
                    break;
                case "dive":
                    if (var2 == 1) {
                        double var5 = this.getTarget() == null ? 0.0 : (double)this.distanceTo(this.getTarget());
                        this.setDeltaMovement(this.heading.scale(Mth.clamp(var5 * 0.09, 0.0, 0.78)).add(0.0, 0.64, 0.0));
                    }

                    if (var2 == 10) {
                        this.setDeltaMovement(this.getDeltaMovement().multiply(0.35, 0.0, 0.35).add(0.0, -0.86, 0.0));
                    }

                    if (var2 == 15 && (this.onGround() || !this.level().noCollision(this, this.getBoundingBox().move(0.0, -1.0, 0.0)))) {
                        this.strike(4.3, 12.0F, 0.64, true);
                    }

                    this.fallDistance = 0.0F;
                    break;
                case "cyclone":
                    if (var2 == 4 || var2 == 12 || var2 == 20) {
                        this.strike(4.0, 6.0F, var2 == 20 ? 0.6 : 0.1, true);
                    }
                    break;
                case "rip":
                    if (var2 % 5 == 3) {
                        this.strike(3.55, var2 == 28 ? 12.0F : 6.0F, var2 == 28 ? 0.72 : 0.08, false);
                    }
            }
        }
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.owner == null && (this.tickCount == 1 || this.tickCount % 20 == 0)) {
            Player var1 = this.level().getNearestPlayer(this, 10.0);
            if (var1 != null) {
                this.owner = var1.getUUID();
            }
        }

        Player var6 = this.owner == null ? null : this.level().getPlayerByUUID(this.owner);
        if (var6 != null && (!var6.isAlive() || var6.isSpectator())) {
            var6 = null;
        }

        Vec3 var2 = this.post != null ? Vec3.atBottomCenterOf(this.post) : (var6 == null ? this.position() : var6.position());
        if (this.recovery > 0) {
            this.recovery--;
        }

        if (this.specialCooldown > 0) {
            this.specialCooldown--;
        }

        if (this.alert > 0) {
            this.alert--;
        }

        this.acquire(var6, var2);
        LivingEntity var3 = this.getTarget();
        if (var3 != null) {
            if (!this.moveName().equals("dash") && !this.moveName().equals("dive")) {
                this.heading = var3.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
            }

            this.alert = 120;
            this.getLookControl().setLookAt(var3, 80.0F, 35.0F);
            this.lookAt(var3, 75.0F, 35.0F);
            this.setYBodyRot(this.getYRot());
        }

        if (!this.moveName().isEmpty()) {
            this.actionTick();
        } else if (var3 != null && !(this.distanceToSqr(var2) > 324.0)) {
            if (this.form() == 1) {
                this.begin("transform", 56);
            } else if (this.recovery <= 0) {
                double var4 = (double)this.distanceTo(var3);
                if (var4 > 3.0) {
                    if (this.specialCooldown == 0
                        && var4 > 4.0
                        && var4 < 9.0
                        && this.onGround()
                        && !this.isInWater()
                        && Math.abs(this.getY() - var3.getY()) < 2.1) {
                        if (this.random.nextBoolean()) {
                            this.begin("dive", 23);
                        } else {
                            this.begin("dash", 14);
                        }

                        this.specialCooldown = 42;
                    } else if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) {
                        this.setSprinting(true);
                        this.getNavigation().moveTo(var3, 1.15);
                    }
                } else if (this.specialCooldown == 0 && this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(4.0), this::hostile).size() > 1) {
                    this.begin("cyclone", 24);
                    this.specialCooldown = 55;
                } else if (this.specialCooldown == 0 && this.random.nextInt(4) == 0) {
                    this.begin("rip", 30);
                    this.specialCooldown = 65;
                } else {
                    this.combo = this.combo % 5 + 1;

                    this.begin("slash" + this.combo, switch (this.combo) {
                        case 3 -> 14;
                        case 4 -> 12;
                        case 5 -> 18;
                        default -> 10;
                    });
                }
            }
        } else if (this.form() == 2 && this.alert == 0) {
            this.begin("revert", 24);
        } else {
            this.regroup(var2);
        }
    }

    private static final class CompanionEgg extends ForgeSpawnEggItem {
        CompanionEgg() {
            super(Ally.TYPE, 2697265, 15030041, new Properties());
        }

        public InteractionResult useOn(UseOnContext var1) {
            Player var2 = var1.getPlayer();
            if (var2 != null && !var1.getLevel().isClientSide) {
                Ally.SUMMONER.set(var2.getUUID());

                InteractionResult var3;
                try {
                    var3 = super.useOn(var1);
                } finally {
                    Ally.SUMMONER.remove();
                }

                return var3;
            } else {
                return super.useOn(var1);
            }
        }

        public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
            if (var1.isClientSide) {
                return super.use(var1, var2, var3);
            } else {
                Ally.SUMMONER.set(var2.getUUID());

                InteractionResultHolder var4;
                try {
                    var4 = super.use(var1, var2, var3);
                } finally {
                    Ally.SUMMONER.remove();
                }

                return var4;
            }
        }
    }
}
