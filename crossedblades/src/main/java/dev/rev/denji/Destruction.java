package dev.rev.denji;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;

public final class Destruction {
   private static Key<BooleanValue> terrain;
   private static final Set<Block> BREAKABLE = Set.of(
      Blocks.GRASS_BLOCK,
      Blocks.DIRT,
      Blocks.COARSE_DIRT,
      Blocks.ROOTED_DIRT,
      Blocks.DIRT_PATH,
      Blocks.PODZOL,
      Blocks.MUD,
      Blocks.CLAY,
      Blocks.GRAVEL,
      Blocks.SAND,
      Blocks.RED_SAND,
      Blocks.SANDSTONE,
      Blocks.RED_SANDSTONE,
      Blocks.SNOW_BLOCK,
      Blocks.STONE,
      Blocks.COBBLESTONE,
      Blocks.ANDESITE,
      Blocks.DIORITE,
      Blocks.GRANITE,
      Blocks.CALCITE,
      Blocks.TUFF,
      Blocks.NETHERRACK,
      Blocks.SOUL_SOIL,
      Blocks.GLASS,
      Blocks.GLASS_PANE
   );

   private Destruction() {
   }

   public static void register() {
      if (terrain == null) {
         terrain = GameRules.register("denjiTerrainDamage", Category.PLAYER, BooleanValue.create(true));
      }
   }

   private static boolean allowed(ServerPlayer var0, ServerLevel var1) {
      GameType var2 = var0.gameMode.getGameModeForPlayer();
      GameRules var3 = var1.getGameRules();
      return terrain != null
         && var3.getBoolean(terrain)
         && var3.getBoolean(GameRules.RULE_MOBGRIEFING)
         && (var2 == GameType.SURVIVAL || var2 == GameType.CREATIVE)
         && var0.mayBuild()
         && var0.isAlive()
         && !var0.isRemoved()
         && !var0.isSpectator()
         && ForgeEventFactory.getMobGriefingEvent(var1, var0);
   }

   private static boolean inside(ServerLevel var0, BlockPos var1) {
      return var0.isInWorldBounds(var1) && var0.isLoaded(var1) && var0.getWorldBorder().isWithinBounds(var1);
   }

   private static boolean safeNeighbors(ServerLevel var0, BlockPos var1) {
      for (Direction var5 : Direction.values()) {
         BlockPos var6 = var1.relative(var5);
         if (!inside(var0, var6)) {
            return false;
         }

         BlockState var7 = var0.getBlockState(var6);
         if (!var7.isAir()) {
            if (var7.hasBlockEntity() || !var7.getFluidState().isEmpty()) {
               return false;
            }

            if (!var7.isCollisionShapeFullBlock(var0, var6)
               && !BREAKABLE.contains(var7.getBlock())
               && !var7.is(Blocks.GRASS)
               && !var7.is(Blocks.TALL_GRASS)
               && !var7.is(Blocks.FERN)
               && !var7.is(Blocks.SNOW)) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean fracture(ServerPlayer var0, ServerLevel var1, BlockPos var2, Direction var3, double var4) {
      if (inside(var1, var2) && var1.mayInteract(var0, var2)) {
         BlockState var6 = var1.getBlockState(var2);
         if (BREAKABLE.contains(var6.getBlock())
            && !var6.hasBlockEntity()
            && var1.getBlockEntity(var2) == null
            && var6.getFluidState().isEmpty()
            && var6.canEntityDestroy(var1, var2, var0)) {
            float var7 = var6.getDestroySpeed(var1, var2);
            if (var7 >= 0.0F && (double)var7 <= 0.55 + 1.55 * var4 && safeNeighbors(var1, var2)) {
               BlockPos var8 = var2.relative(var3);
               if (!var1.getBlockState(var8).getCollisionShape(var1, var8).isEmpty()) {
                  return false;
               } else if (ForgeHooks.onBlockBreakEvent(var1, var0.gameMode.getGameModeForPlayer(), var0, var2) < 0
                  || var1.getBlockState(var2) != var6
                  || var1.getBlockEntity(var2) != null) {
                  return false;
               } else if (!var1.setBlock(var2, Blocks.AIR.defaultBlockState(), 35)) {
                  return false;
               } else {
                  Vec3 var9 = Vec3.atCenterOf(var2).relative(var3, 0.51);
                  var1.sendParticles(
                     new BlockParticleOption(ParticleTypes.BLOCK, var6),
                     var9.x,
                     var9.y,
                     var9.z,
                     7,
                     0.28,
                     0.16,
                     0.28,
                     0.16 + var4 * 0.18
                  );
                  return true;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void crater(ServerPlayer var0, ServerLevel var1, BlockHitResult var2, double var3) {
      int var5 = 1 + (int)Math.floor(9.0 * var3 * var3 + 0.001);
      BlockPos var6 = var2.getBlockPos();
      Direction var7 = var2.getDirection();
      if (fracture(var0, var1, var6, var7, var3) && var5 != 1) {
         Direction var8 = var7.getAxis() == Axis.X ? Direction.SOUTH : Direction.EAST;
         Direction var9 = var7.getAxis() == Axis.Y ? Direction.SOUTH : Direction.UP;
         ArrayList<Destruction.Candidate> var10 = new ArrayList();

         for (int var11 = -2; var11 <= 2; var11++) {
            for (int var12 = -2; var12 <= 2; var12++) {
               int var13 = var11 * var11 + var12 * var12;
               if (var13 != 0 && var13 <= 4) {
                  BlockPos var14 = var6.relative(var8, var11).relative(var9, var12);
                  double var15 = Vec3.atCenterOf(var14).relative(var7, 0.5).distanceToSqr(var2.getLocation());
                  var10.add(new Destruction.Candidate(var14, var15 + var1.random.nextDouble() * 0.69));
               }
            }
         }

         if (var3 >= 0.87) {
            var10.add(new Destruction.Candidate(var6.relative(var7.getOpposite()), 1.35));
         }

         var10.sort(Comparator.comparingDouble(Destruction.Candidate::cost));
         HashSet<BlockPos> var19 = new HashSet<>();
         var19.add(var6);

         for (Destruction.Candidate var21 : var10) {
            if (var19.size() >= var5) {
               break;
            }

            boolean var22 = false;
            Direction[] var23 = Direction.values();
            int var16 = var23.length;
            int var17 = 0;

            while (true) {
               if (var17 < var16) {
                  Direction var18 = var23[var17];
                  if (!var19.contains(var21.at.relative(var18))) {
                     var17++;
                     continue;
                  }

                  var22 = true;
               }

               if (var22 && fracture(var0, var1, var21.at, var7, var3)) {
                  var19.add(var21.at);
               }
               break;
            }
         }
      }
   }

   public static void impact(ServerPlayer var0, Vec3 var1, Vec3 var2, double var3) {
      if (Double.isFinite(var1.lengthSqr() + var2.lengthSqr() + var3) && !(var0.distanceToSqr(var1) > 2304.0)) {
         ServerLevel var5 = var0.serverLevel();
         double var6 = Mth.clamp(var3, 0.0, 1.0);
         Vec3 var8 = var2.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : var2.normalize();
         Vec3 var9 = var1.subtract(var8.scale(0.54));
         Vec3 var10 = var1.add(var8.scale(1.22));
         if (inside(var5, BlockPos.containing(var9)) && inside(var5, BlockPos.containing(var10))) {
            BlockHitResult var11 = var5.clip(new ClipContext(var9, var10, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, var0));
            boolean var12 = var11.getType() == Type.BLOCK && !var11.isInside();
            Direction var13 = var12 ? var11.getDirection() : Direction.getNearest(-var8.x, -var8.y, -var8.z);
            Vec3 var14 = var12 ? var11.getLocation().relative(var13, 0.11) : var1;
            BlockState var15 = var12 ? var5.getBlockState(var11.getBlockPos()) : null;
            if (var12 && var6 >= 0.27 && allowed(var0, var5)) {
               crater(var0, var5, var11, var6);
            }

            float var16 = 0.98F - (float)var6 * 0.26F + var5.random.nextFloat() * 0.08F;
            var5.playSound(null, var14.x, var14.y, var14.z, Denji.sound("v5_break"), SoundSource.PLAYERS, (float)(0.52 + 0.29 * var6), var16);
            if (var15 != null && !var15.isAir()) {
               SoundType var17 = var15.getSoundType(var5, var11.getBlockPos(), var0);
               var5.playSound(null, var14.x, var14.y, var14.z, var17.getBreakSound(), SoundSource.BLOCKS, 0.74F, var16);
               var5.sendParticles(
                  new BlockParticleOption(ParticleTypes.BLOCK, var15),
                  var14.x,
                  var14.y,
                  var14.z,
                  12 + (int)(13.0 * var6),
                  0.26,
                  0.2,
                  0.26,
                  0.23 + var6 * 0.19
               );
            }

            var5.sendParticles(ParticleTypes.POOF, var14.x, var14.y, var14.z, 8 + (int)(var6 * 10.0), 0.2, 0.14, 0.2, 0.12);
            var5.sendParticles(ParticleTypes.CRIT, var14.x, var14.y, var14.z, 12, 0.23, 0.16, 0.23, 0.36);
            Vec3 var29 = Vec3.atLowerCornerOf(var13.getNormal());
            Vec3 var18 = var13.getAxis() == Axis.X ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 var19 = var29.cross(var18);
            int var20 = 9 + (int)(var6 * 8.0);
            double var21 = var5.random.nextDouble() * Math.PI;

            for (int var23 = 0; var23 < var20; var23++) {
               double var24 = var21 + (double)var23 * ((Math.PI * 2) / (double)var20);
               Vec3 var26 = var18.scale(Math.cos(var24)).add(var19.scale(Math.sin(var24)));
               Vec3 var27 = var14.add(var26.scale(0.23 + 0.41 * var6));
               Vec3 var28 = var26.scale(0.17 + 0.26 * var6).add(var29.scale(0.04 + var5.random.nextDouble() * 0.13));
               var5.sendParticles(
                  var23 % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD,
                  var27.x,
                  var27.y,
                  var27.z,
                  0,
                  var28.x,
                  var28.y,
                  var28.z,
                  1.0
               );
            }
         }
      }
   }

   private static record Candidate(BlockPos at, double cost) {
   }
}
