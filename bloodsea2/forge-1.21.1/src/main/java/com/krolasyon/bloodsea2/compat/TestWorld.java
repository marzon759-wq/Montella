package com.krolasyon.bloodsea2.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Development only: creates a throwaway flat world for the automated test run. */
public final class TestWorld {
    private TestWorld() {}

    public static void create(String name) {
        Minecraft mc = Minecraft.getInstance();
        LevelSettings ls = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, ls, new WorldOptions(1962L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
    }

    public static void connect(String ip) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(), mc,
                net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(ip), new net.minecraft.client.multiplayer.ServerData("test", ip, net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null);
    }
}
