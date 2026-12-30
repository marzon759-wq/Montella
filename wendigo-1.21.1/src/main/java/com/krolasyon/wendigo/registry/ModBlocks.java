package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.block.BloodBlock;
import com.krolasyon.wendigo.block.ClawBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "wendigo");
   public static final RegistryObject<Block> BLOOD = BLOCKS.register("blood", () -> new BloodBlock(stain(MapColor.COLOR_RED, SoundType.SLIME_BLOCK), false));
   public static final RegistryObject<Block> BLOODY_SNOW = BLOCKS.register(
      "bloody_snow", () -> new BloodBlock(stain(MapColor.COLOR_RED, SoundType.SNOW), true)
   );

   public static final RegistryObject<Block> CLAW_MARKS = BLOCKS.register("claw_marks", () -> new ClawBlock(stain(MapColor.WOOD, SoundType.WOOD)));

   private static Properties stain(MapColor c, SoundType s) {
      return Properties.of()
         .mapColor(c)
         .noCollission()
         .instabreak()
         .noOcclusion()
         .randomTicks()
         .replaceable()
         .sound(s)
         .pushReaction(PushReaction.DESTROY)
         .noLootTable();
   }

   private ModBlocks() {
   }
}
