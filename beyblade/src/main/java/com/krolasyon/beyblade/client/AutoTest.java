package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.krolasyon.beyblade.item.GauntletItem;
import com.krolasyon.beyblade.network.ModNetwork;
import com.krolasyon.beyblade.parts.BeyPart;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.registry.ModEntities;
import com.krolasyon.beyblade.registry.ModItems;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

public final class AutoTest {
    private static final Logger LOG = LogUtils.getLogger();
    private int tick;
    private boolean worldRequested;
    private int inWorld = -1;
    private final List<AutoTest.Step> steps = new ArrayList<>();
    private int stepIndex;
    private int stepStart;
    private boolean showGui;
    private boolean allowScreen;
    private static final String A = "summon librabeyblade:leone 0 -60 -6 {Spin:3000f,MaxSpin:3000f,Tags:[\"a\"]}";
    private static final String B = "summon librabeyblade:eagle 3.5 -60 -9 {Spin:3000f,MaxSpin:3000f,Frozen:1b,Tags:[\"b\"]}";
    private static final String ST = "summon librabeyblade:stadium 0.5 -60 -14.5";
    private static final String CLEAR = "kill @e[type=!player,type=!librabeyblade:stadium]";
    private boolean recording;
    private int frameNo;
    private long lastFrameNanos;
    private final StringBuilder frameList = new StringBuilder();
    private final ExecutorService writer = Executors.newFixedThreadPool(3);

    public static void init() {
        LOG.info("[AUTOTEST] enabled");
        BeybladeEntity.rivalAbilities = false;
        MinecraftForge.EVENT_BUS.register(new AutoTest());
    }

    private void showcase(String kind, int ability, String cam, int ticks, String... shots) {
        this.cmd(
            4,
            null,
            "kill @e[type=!player,type=!librabeyblade:stadium]",
            "weather clear",
            cam,
            "summon librabeyblade:" + kind + " 0.5 -58 -12 {Tags:[\"a\"]}",
            "summon librabeyblade:common -2.5 -58 -17 {Variant:5}",
            "summon librabeyblade:common 3.5 -58 -17.5 {Variant:0}"
        );
        this.wait(18, null);
        this.force(ability);
        int step = ticks / (shots.length + 1);

        for (String sh : shots) {
            this.wait(step, sh);
        }

        this.wait(step, null);
    }

    private AutoTest() {
        if ("play".equals(System.getProperty("libra.autotest"))) {
            this.playScenario();
        } else if ("fx".equals(System.getProperty("libra.autotest"))) {
            this.fxScenario();
        } else if ("preview".equals(System.getProperty("libra.autotest"))) {
            this.previewScenario();
        } else if ("dmark".equals(System.getProperty("libra.autotest"))) {
            this.markScenario();
        } else if ("vspirit".equals(System.getProperty("libra.autotest"))) {
            this.spiritScenario();
        } else if ("eagle".equals(System.getProperty("libra.autotest"))) {
            this.eagleScenario();
        } else if ("gauntlet".equals(System.getProperty("libra.autotest"))) {
            this.gauntletScenario();
        } else if ("lightning".equals(System.getProperty("libra.autotest"))) {
            this.lightningScenario();
        } else if ("spirits".equals(System.getProperty("libra.autotest"))) {
            this.spiritsScenario();
        } else if ("dragon".equals(System.getProperty("libra.autotest"))) {
            this.dragonScenario();
        } else if ("update".equals(System.getProperty("libra.autotest"))) {
            this.updateScenario();
        } else if ("arena".equals(System.getProperty("libra.autotest"))) {
            this.arenaScenario();
        } else if ("parts".equals(System.getProperty("libra.autotest"))) {
            this.partsScenario();
        } else if ("floor".equals(System.getProperty("libra.autotest"))) {
            this.floorScenario();
        } else if ("soar".equals(System.getProperty("libra.autotest"))) {
            this.soarScenario();
        } else if ("clash".equals(System.getProperty("libra.autotest"))) {
            this.clashScenario();
        } else if ("world".equals(System.getProperty("libra.autotest"))) {
            this.worldScenario();
        } else {
            this.cmd(
                0,
                null,
                "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false",
                "gamerule doMobSpawning false",
                "time set 5000",
                "weather clear",
                "difficulty peaceful",
                "gamemode spectator @a",
                "kill @e[type=!player]",
                "summon librabeyblade:stadium 0.5 -60 -14.5"
            );
            this.cmd(
                10,
                null,
                "tp @a 0.5 -57.0 -10.6 180 28",
                "summon librabeyblade:leone -2.9 -58 -14.5 {Frozen:1b}",
                "summon librabeyblade:eagle -1.6 -58 -14.5 {Frozen:1b}",
                "summon librabeyblade:ldrago -0.3 -58 -14.5 {Frozen:1b}",
                "summon librabeyblade:pegasus 1.0 -58 -14.5 {Frozen:1b}",
                "summon librabeyblade:libra 2.3 -58 -14.5 {Frozen:1b}",
                "summon librabeyblade:tempo 3.6 -58 -14.5 {Frozen:1b}"
            );
            this.wait(40, "lineup");
            this.cmd(2, null, "kill @e[type=!player,type=!librabeyblade:stadium]", "tp @a 0.5 -60.9 -12.4 180 6");
            this.server(
                4,
                null,
                s -> {
                    launchCustom(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                        -1.0,
                        custom((Item)ModItems.PEGASUS.get(), "track_df145:1", "tip_rs:1"),
                        true
                    );
                    launchCustom(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.LIBRA.get(),
                        0.5,
                        custom((Item)ModItems.LIBRA.get(), "track_ad145:1", "tip_bd:1"),
                        true
                    );
                    launchCustom(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(),
                        2.0,
                        custom((Item)ModItems.LEONE.get(), "track_lw160:1", "tip_q:1"),
                        true
                    );
                }
            );
            this.server(30, "tips", s -> {
            });
            this.cmd(
                2,
                null,
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                "tp @a 0.5 -57.6 -10.9 180 34",
                "summon librabeyblade:pegasus -2.0 -58 -14.5 {Motion:[0.32,0.0,0.0],Tags:[\"a\"]}",
                "summon librabeyblade:leone 3.0 -58 -14.5 {Motion:[-0.32,0.0,0.0]}"
            );

            for (int k = 0; k < 6; k++) {
                this.wait(3, "clash_" + k);
            }

            this.wait(30, null);
            String[] kinds = new String[]{"ldrago", "pegasus", "libra", "tempo"};
            int[] abil = new int[]{3, 3, 3, 1};

            for (int i = 0; i < kinds.length; i++) {
                int ab = abil[i];
                this.cmd(
                    2,
                    null,
                    "kill @e[type=!player,type=!librabeyblade:stadium]",
                    "tp @a 0.5 -57.9 -11.4 180 32",
                    "summon librabeyblade:" + kinds[i] + " 0.5 -58 -14.5 {Tags:[\"a\"]}",
                    "summon librabeyblade:common 3.5 -58 -16 {Variant:3}"
                );
                this.wait(16, null);
                this.force(ab);
                this.wait(8, "special_" + kinds[i] + "_a");
                this.wait(8, "special_" + kinds[i] + "_b");
                this.wait(10, "special_" + kinds[i] + "_c");
                this.wait(30, null);
            }

            this.cmd(
                2,
                null,
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                "tp @a 0.5 -58.4 -12.7 180 40",
                "summon librabeyblade:eagle 0.5 -58 -14.5 {Tags:[\"a\"]}"
            );
            this.wait(20, null);
            this.server(1, null, s -> each(s, "a", BeybladeEntity::debugBurst));
            this.wait(4, "burst_a");
            this.wait(6, "burst_b");
            this.wait(10, "burst_c");
            this.wait(30, "burst_d");
            this.cmd(2, null, "kill @e[type=!player,type=!librabeyblade:stadium]", "summon librabeyblade:libra 0.5 -58 -14.5 {Tags:[\"a\"]}");
            this.wait(20, null);
            this.server(1, null, s -> each(s, "a", BeybladeEntity::debugSleepOut));
            this.wait(10, "sleep_a");
            this.wait(30, "sleep_b");
            this.wait(20, "END");
        }
    }

    private void previewScenario() {
        GeoSpirit.preview = true;
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 13500",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.wait(80, null);
        String[][] views = new String[][]{
            {"tp @a 0.5 -59.2 -9.0 180 2", "pv_front"},
            {"tp @a 5.5 -59.2 -12.0 112 2", "pv_side"},
            {"tp @a -4.5 -58.4 -10.5 -130 14", "pv_left"},
            {"tp @a 0.5 -58.6 -20.5 0 8", "pv_back"},
            {"tp @a -1.0 -58.9 -11.6 180 6", "pv_face_peg"},
            {"tp @a 2.0 -59.6 -11.9 180 4", "pv_face_lion"}
        };

        for (String[] v : views) {
            this.cmd(30, null, v[0]);
            this.wait(6, v[1] + "_a");
            this.wait(5, v[1] + "_b");
        }

        this.wait(5, "END");
    }

    private void eagleScenario() {
        String CLR = "kill @e[type=!player,type=!librabeyblade:stadium]";
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 6000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]"
        );
        this.wait(80, null);
        this.cmd(2, null, "summon librabeyblade:stadium 0.5 -60 -14.5");
        this.wait(40, null);
        this.client(1, null, mc -> GeoSpirit.preview = true);
        this.cmd(2, null, "tp @a 0.5 -53.0 -6.0 180 8");
        this.wait(20, "eagle_model");
        this.cmd(2, null, "tp @a 6.5 -55.0 -9.5 135 -10");
        this.wait(20, "eagle_model_b");
        this.client(1, null, mc -> GeoSpirit.preview = false);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -52.5 -1.5 180 35",
            "summon librabeyblade:eagle -1.5 -59 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 1.5 -59 -14.5 {Variant:2}"
        );
        this.wait(30, null);
        this.force(3);

        for (int i = 0; i < 12; i++) {
            this.wait(5, "up_" + i);
        }

        this.wait(40, "up_end");
        this.cmd(2, null, CLR, "tp @a 0.5 -53.5 -6.5 180 40", "summon librabeyblade:eagle 0.5 -59 -14.5 {Tags:[\"a\"]}");
        this.wait(30, null);
        this.cmd(1, null, "summon librabeyblade:ldrago -3.5 -59 -14.5 {Motion:[0.9,0.0,0.0]}");

        for (int i = 0; i < 8; i++) {
            this.wait(2, "esc_" + i);
        }

        this.wait(30, null);
        this.cmd(1, null, "summon librabeyblade:lightning 4.5 -59 -14.5 {Motion:[-0.9,0.0,0.0]}");

        for (int i = 0; i < 6; i++) {
            this.wait(2, "esc2_" + i);
        }

        this.wait(30, null);
        this.cmd(2, null, CLR, "summon librabeyblade:common 4.5 -48 -14.5 {Variant:1,Motion:[0.0,-2.5,0.0],Tags:[\"drop\"]}");
        this.wait(12, null);
        this.server(
            1,
            null,
            s -> each(
                    s,
                    "drop",
                    b -> LOG.info("[AUTOTEST] drop y={} floor={}", b.getY() + 60.0, StadiumEntity.surface(Math.hypot(b.getX() - 0.5, b.getZ() + 14.5)))
                )
        );
        this.wait(10, "drop");
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -45.0 -6.0 180 55",
            "summon librabeyblade:lightning -4.5 -59 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:pegasus 5.5 -59 -14.5",
            "summon librabeyblade:leone 0.5 -59 -9.5"
        );

        for (int i = 0; i < 6; i++) {
            this.wait(30, "battle_" + i);
        }

        this.server(1, null, s -> each(s, null, b -> LOG.info("[AUTOTEST] spin {} = {}", b.kindId(), b.getSpin())));
        this.force(5);
        this.wait(30, "storm_a");
        this.wait(30, "storm_b");
        this.wait(40, null);
    }

    private static int broken(MinecraftServer s, int x0, int z0) {
        ServerLevel l = s.overworld();
        int n = 0;

        for (int x = x0 - 12; x <= x0 + 12; x++) {
            for (int z = z0 - 12; z <= z0 + 12; z++) {
                if (!l.getBlockState(new BlockPos(x, -61, z)).is(Blocks.GRASS_BLOCK)) {
                    n++;
                }
            }
        }

        return n;
    }

    private void markScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 6000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]"
        );
        this.wait(80, null);
        this.server(1, null, s -> LOG.info("[AUTOTEST] dmark broken before={}", broken(s, 40, 0)));

        for (int round = 0; round < 3; round++) {
            String a = round % 2 == 0 ? "ldrago" : "lightning";
            String b = round % 2 == 0 ? "lightning" : "ldrago";
            int rd = round;
            this.cmd(
                2,
                null,
                "kill @e[type=!player]",
                "tp @a 40.5 -54 9.5 180 35",
                "summon librabeyblade:" + a + " 38.5 -60 0.5 {Motion:[0.6,0.0,0.0]}",
                "summon librabeyblade:" + b + " 42.5 -60 0.5 {Motion:[-0.6,0.0,0.0]}"
            );

            for (int i = 0; i < 40; i++) {
                this.wait(20, rd != 0 || i != 2 && i != 6 ? null : "duel_" + i);
                int sec = i;
                this.server(
                    0,
                    null,
                    s -> {
                        if (sec % 5 == 4) {
                            each(
                                s,
                                null,
                                x -> LOG.info(
                                        "[AUTOTEST] dmark round={} t={} {} spin={} state={}", new Object[]{rd, sec + 1, x.kindId(), x.getSpin(), x.getState()}
                                    )
                            );
                        }
                    }
                );
            }

            this.server(
                1,
                null,
                s -> each(s, null, x -> LOG.info("[AUTOTEST] dmark round={} end {} spin={} state={}", new Object[]{rd, x.kindId(), x.getSpin(), x.getState()}))
            );
        }

        this.wait(5, "marks_after_duel");
        this.cmd(
            2,
            null,
            "kill @e[type=librabeyblade:ldrago]",
            "kill @e[type=librabeyblade:lightning]",
            "tp @a 60.5 -52 10.5 180 40",
            "summon librabeyblade:ldrago 60.5 -60 0.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 62.5 -60 0.5"
        );
        this.wait(20, null);
        this.force(3);

        for (int i = 0; i < 6; i++) {
            this.wait(25, "dmove_" + i);
        }

        this.wait(40, "dmove_end");
        this.server(
            1,
            null,
            s -> LOG.info(
                    "[AUTOTEST] dmark broken after duel={} after move={} marks={}",
                    new Object[]{
                        broken(s, 40, 0), broken(s, 60, 0), s.overworld().getEntities((EntityTypeTest)ModEntities.GROUND_MARK.get(), e -> true).size()
                    }
                )
        );
        this.cmd(20, null, "stop");
    }

    private void spiritScenario() {
        this.cmd(
            0, null, "gamerule doDaylightCycle false", "time set 6000", "weather clear", "difficulty peaceful", "gamemode creative @a", "kill @e[type=!player]"
        );
        this.wait(80, null);
        this.cmd(2, null, "summon librabeyblade:stadium 0.5 -60 -14.5");
        this.steps.add(new AutoTest.Step(40, null, null, true, null));
        Map<String, RegistryObject<Item>> kinds = new LinkedHashMap<>();
        kinds.put("lightning", ModItems.LIGHTNING);
        kinds.put("ldrago", ModItems.LDRAGO);
        kinds.put("pegasus", ModItems.PEGASUS);

        for (String kind : kinds.keySet()) {
            this.cmd(
                10,
                null,
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                "tp @a 0.5 -57.0 -3.0 180 20",
                "summon librabeyblade:common 3.5 -58 -15 {Variant:2}"
            );
            this.server(4, null, s -> {
                ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
                ItemStack g = new ItemStack((ItemLike)ModItems.DRAGON_GAUNTLET.get());
                ItemStack bey = new ItemStack((ItemLike)kinds.get(kind).get());
                LOG.info("[AUTOTEST] vspirit item {} -> {}", kind, bey);
                GauntletItem.dock(p.level(), g, bey);
                p.setItemInHand(InteractionHand.OFF_HAND, g);
                g.getItem().releaseUsing(g, p.level(), p, 71960);
            });
            this.wait(60, null);
            this.server(1, null, s -> {
                ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
                BeybladeEntity b = BeybladeEntity.findActive(p);
                LOG.info("[AUTOTEST] vspirit {} active={} spirit={}", new Object[]{kind, b == null ? "none" : b.kindId(), b == null ? -1 : b.getSpirit()});
                if (b != null) {
                    b.addSpirit(100);
                    LOG.info("[AUTOTEST] vspirit {} after add spirit={}", kind, b.getSpirit());
                }
            });
            this.wait(5, "vs_" + kind + "_ready");
            this.client(1, null, mc -> ModNetwork.sendCommand(50));
            this.wait(4, "vs_" + kind + "_burst");
            this.server(1, null, s -> {
                ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
                BeybladeEntity b = BeybladeEntity.findActive(p);
                LOG.info("[AUTOTEST] vspirit {} spiritActive={}", kind, b != null && b.isSpiritActive());
            });
            this.wait(20, "vs_" + kind + "_on");
        }

        this.cmd(20, null, "stop");
    }

    private void gauntletScenario() {
        String CLR = "kill @e[type=!player,type=!librabeyblade:stadium]";
        this.cmd(
            0, null, "gamerule doDaylightCycle false", "time set 6000", "weather clear", "difficulty peaceful", "gamemode creative @a", "kill @e[type=!player]"
        );
        this.wait(80, null);
        this.cmd(10, null, "tp @a 30.5 -60 -2.0 0 0");
        this.client(1, null, mc -> mc.options.fov().set(30));
        this.server(2, null, s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            ItemStack g = new ItemStack((ItemLike)ModItems.DRAGON_GAUNTLET.get());
            GauntletItem.dock(p.level(), g, new ItemStack((ItemLike)ModItems.LIGHTNING.get()));
            p.setItemInHand(InteractionHand.OFF_HAND, g);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.LIGHTNING_LAUNCHER.get()));
        });
        this.client(2, null, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        this.wait(20, "gl_front");
        this.cmd(2, null, "tp @a 30.5 -60 -2.0 -60 0");
        this.wait(10, "gl_side");
        this.cmd(2, null, "tp @a 30.5 -60 -2.0 60 0");
        this.wait(10, "gl_side_b");
        this.client(2, null, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        this.cmd(2, null, "tp @a 30.5 -60 -2.0 0 30");
        this.wait(10, "gl_first");
        this.client(1, null, mc -> mc.options.fov().set(70));
        this.cmd(2, null, "time set 13500", "summon librabeyblade:stadium 0.5 -60 -14.5");
        this.wait(40, null);
        this.cmd(10, null, "tp @a 0.5 -57.0 -3.0 180 20", "summon librabeyblade:common 3.5 -58 -15 {Variant:2}");
        this.server(4, null, s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            ItemStack g = p.getOffhandItem();
            g.getItem().releaseUsing(g, p.level(), p, 71960);
        });
        this.wait(3, "gl_launch");
        this.wait(40, "gl_landed");
        this.cmd(2, null, "tag @e[type=librabeyblade:lightning] add a", "gamemode spectator @a", "tp @a 0.5 -52.0 -1.0 180 24");
        this.force(1);
        this.wait(25, "heads_a");
        this.wait(25, "heads_b");
        this.cmd(2, null, "tp @a -4.0 -56.5 -12.0 -110 20");
        this.wait(10, "heads_c");
        this.cmd(2, null, "tp @a 0.5 -47.0 -6.0 180 55");
        this.wait(8, "heads_d");
        this.wait(12, "heads_e");
        this.wait(60, null);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -57.0 -8.0 180 15",
            "summon librabeyblade:common 0.5 -58 -14.5 {Variant:2,Frozen:1b}",
            "summon librabeyblade:lightning 0.5 -55.5 -14.5 {Tags:[\"a\"],Motion:[0.0,-0.6,0.0]}"
        );
        this.wait(4, "aerial_a");
        this.wait(4, "aerial_b");
        this.wait(40, null);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -55.5 -6.0 180 25",
            "summon librabeyblade:pegasus -2.5 -58 -14.5 {Motion:[0.7,0.0,0.0]}",
            "summon librabeyblade:ldrago 3.5 -58 -14.5 {Motion:[-0.7,0.0,0.0]}"
        );

        for (int i = 0; i < 8; i++) {
            this.wait(6, "head_" + i);
        }

        this.wait(5, "END");
    }

    private void lightningScenario() {
        String CLR = "kill @e[type=!player,type=!librabeyblade:stadium]";
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 6000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]"
        );
        this.wait(80, null);
        this.cmd(
            10,
            null,
            "tp @a 30.5 -61.45 -2.0 180 6",
            "summon librabeyblade:lightning 29.3 -60 -5.5 {Frozen:1b}",
            "summon librabeyblade:ldrago 31.7 -60 -5.5 {Frozen:1b}"
        );
        this.client(1, null, mc -> mc.options.fov().set(30));
        this.wait(30, "lt_side");
        this.cmd(2, null, "tp @a 30.5 -60.6 -1.4 180 18");
        this.wait(10, "lt_top");
        this.cmd(2, null, "kill @e[type=!player]", "tp @a 30.5 -60.4 -0.6 180 -2", "summon librabeyblade:lightning 30.5 -60 -5.5 {Frozen:1b}");
        this.client(1, null, mc -> BeyBones.explode = 1.0F);
        this.wait(20, "lt_apart");
        this.client(1, null, mc -> BeyBones.explode = 0.0F);
        this.client(1, null, mc -> mc.options.fov().set(70));
        this.cmd(2, null, "time set 13500", "kill @e[type=!player]", "summon librabeyblade:stadium 0.5 -60 -14.5");
        this.wait(40, null);
        this.cmd(
            10,
            null,
            "tp @a 0.5 -55.0 -4.0 180 26",
            "summon librabeyblade:lightning -2.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 3.5 -58 -15 {Variant:2}",
            "summon librabeyblade:common 3.5 -58 -11 {Variant:4}"
        );
        this.wait(20, null);
        this.force(6);
        this.wait(10, "dark_reach");
        this.wait(30, "dark_hold");
        this.wait(40, "dark_thrown");
        this.wait(50, "dark_burst");
        this.wait(10, "dark_burst_b");
        this.wait(60, null);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -51.0 2.0 180 25",
            "summon librabeyblade:lightning 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 4.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(5);
        this.wait(30, "ld_breath");
        this.wait(14, "ld_pillar");
        this.wait(14, "ld_pillar_b");
        this.wait(80, null);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a 0.5 -55.0 -4.0 180 26",
            "summon librabeyblade:lightning 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 4.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(2);
        this.wait(40, "lt_vortex");
        this.wait(80, null);
        this.cmd(2, null, CLR, "summon librabeyblade:lightning 0.5 -58 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 4.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(1);
        this.wait(30, "lt_awaken");
        this.wait(5, "END");
    }

    private void spiritsScenario() {
        String CLR = "kill @e[type=!player,type=!librabeyblade:stadium]";
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 13500",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(
            10,
            null,
            "tp @a 0.5 -56.6 -9.0 180 16",
            "summon librabeyblade:pegasus 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 4.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(4);
        this.wait(10, "peg_spirit_a");
        this.wait(12, "peg_spirit_b");
        this.wait(60, null);
        this.cmd(2, null, CLR, "summon librabeyblade:pegasus 0.5 -58 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 4.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(3);
        this.wait(14, "peg_star_a");
        this.wait(16, "peg_star_b");
        this.wait(80, null);
        this.cmd(2, null, CLR, "summon librabeyblade:pegasus 0.5 -58 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 4.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(5);
        this.wait(20, "peg_gallop_a");
        this.wait(40, "peg_gallop_b");
        this.wait(80, null);
        this.cmd(2, null, CLR, "summon librabeyblade:leone 0.5 -58 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 4.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(3);
        this.wait(8, "lion_a");
        this.wait(10, "lion_b");
        this.wait(8, "lion_c");
        this.wait(60, null);
        this.cmd(
            2,
            null,
            CLR,
            "tp @a -6.5 -53.5 -6.0 -140 35",
            "summon librabeyblade:libra -1.5 -58 -13.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 3.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(3);
        this.wait(60, "sand_a");
        this.wait(80, "sand_b");
        this.wait(180, "sand_gone");
        this.wait(5, "END");
    }

    private void dragonScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 13500",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(
            10,
            null,
            "tp @a 0.5 -55.5 -4.0 180 22",
            "summon librabeyblade:ldrago 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 4.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(1);
        this.wait(3, "buff_cutin");
        this.wait(17, "dragon_awaken_a");
        this.wait(15, "dragon_awaken_b");
        this.cmd(1, null, "tp @a 7.5 -56.5 -9.0 135 15");
        this.wait(10, "dragon_side");
        this.cmd(1, null, "tp @a 0.5 -57.5 -10.5 180 -5");
        this.wait(8, "dragon_low");
        this.cmd(160, null, "tp @a 0.5 -55.0 -3.0 180 22");
        this.force(5);
        this.wait(4, "cutin_a");
        this.wait(6, "cutin_b");
        this.wait(40, "dragon_roar_a");
        this.wait(14, "dragon_roar_b");
        this.wait(14, "dragon_roar_c");
        this.wait(20, "END");
    }

    private void updateScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 13000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(
            10,
            null,
            "tp @a -5.5 -56.0 -8.5 -135 20",
            "summon librabeyblade:ldrago -0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 3.5 -58 -15 {Variant:2}"
        );
        this.wait(20, null);
        this.force(2);

        for (int k = 0; k < 6; k++) {
            this.wait(7, "vortex_" + k);
        }

        this.force(4);

        for (int k = 0; k < 4; k++) {
            this.wait(6, "claw_" + k);
        }

        this.cmd(1, null, "tp @a -3.0 -57.0 -10.0 -145 15");
        this.force(5);

        for (int k = 0; k < 4; k++) {
            this.wait(9, "roar_" + k);
        }

        this.wait(60, null);
        this.cmd(
            2,
            null,
            "kill @e[type=!player,type=!librabeyblade:stadium]",
            "tp @a -16.0 -54.0 6.0 -145 8",
            "summon librabeyblade:leone 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 3.5 -58 -15 {Variant:2}"
        );
        this.wait(20, null);
        this.force(5);
        this.wait(20, "cage_a");
        this.wait(20, "cage_b");
        this.wait(240, null);
        this.cmd(1, null, "tp @a -48.0 -50.0 32.0 -138 -16");
        this.force(6);
        this.wait(20, "giant_a");
        this.wait(20, "giant_b");
        this.wait(20, "giant_c");
        this.wait(5, "END");
    }

    private void arenaScenario() {
        String CLR = "kill @e[type=!player,type=!librabeyblade:stadium]";
        String CAM = "tp @a -6.5 -53.5 -6.0 -140 35";
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 6000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(10, null, CAM, "summon librabeyblade:libra -1.5 -58 -13.5 {Tags:[\"a\"]}", "summon librabeyblade:common 3.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(3);
        this.wait(20, "sand_a");
        this.wait(40, "sand_b");
        this.wait(60, "sand_c");
        this.cmd(2, null, CLR, "summon librabeyblade:leone -2.5 -58 -12.5 {Tags:[\"a\"]}", "summon librabeyblade:common 3.5 -58 -16 {Variant:2,Frozen:1b}");
        this.wait(20, null);
        this.force(2);
        this.wait(8, "fang_a");
        this.wait(8, "fang_b");
        this.wait(10, "fang_c");
        this.wait(30, "fang_d");
        this.cmd(2, null, CLR, "summon librabeyblade:leone 2.5 -58 -17.5 {Tags:[\"a\"]}", "summon librabeyblade:common -2.5 -58 -12 {Variant:2}");
        this.wait(20, null);
        this.force(4);
        this.wait(10, "crush_a");
        this.wait(20, "crush_b");
        this.cmd(2, null, CLR, "summon librabeyblade:ldrago -2.5 -58 -12.5 {Tags:[\"a\"]}", "summon librabeyblade:common 3.5 -58 -16 {Variant:2}");
        this.wait(20, null);
        this.force(4);
        this.wait(20, "burn_a");
        this.wait(40, "burn_b");
        this.cmd(2, null, CLR, "summon librabeyblade:pegasus 6.5 -58 -14.5 {Tags:[\"r\"]}", "summon librabeyblade:leone 0.5 -58 -14.5 {Tags:[\"c\"]}");
        this.server(1, null, s -> {
            each(s, "r", b -> b.setOrder(3));
            each(s, "c", b -> b.setOrder(4));
        });
        this.wait(60, "orders_a");
        this.wait(40, "orders_b");
        this.wait(40, "orders_c");
        this.wait(5, "END");
    }

    private void partsScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 6000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]"
        );
        this.cmd(
            10,
            null,
            "tp @a 30.5 -61.45 -2.0 180 6",
            "summon librabeyblade:ldrago 29.3 -60 -5.5 {Frozen:1b}",
            "summon librabeyblade:pegasus 31.7 -60 -5.5 {Frozen:1b}"
        );
        this.client(1, null, mc -> mc.options.fov().set(30));
        this.wait(30, "parts_a");
        this.cmd(
            2, null, "kill @e[type=!player]", "summon librabeyblade:leone 29.3 -60 -5.5 {Frozen:1b}", "summon librabeyblade:libra 31.7 -60 -5.5 {Frozen:1b}"
        );
        this.wait(20, "parts_b");
        this.cmd(
            2, null, "kill @e[type=!player]", "summon librabeyblade:eagle 29.3 -60 -5.5 {Frozen:1b}", "summon librabeyblade:tempo 31.7 -60 -5.5 {Frozen:1b}"
        );
        this.wait(20, "parts_c");
        this.cmd(2, null, "tp @a 30.5 -60.6 -1.4 180 18");
        this.wait(10, "parts_top");
        this.cmd(
            2,
            null,
            "kill @e[type=!player]",
            "tp @a 30.5 -60.4 -0.6 180 -2",
            "summon librabeyblade:pegasus 29.6 -60 -5.5 {Frozen:1b}",
            "summon librabeyblade:ldrago 31.4 -60 -5.5 {Frozen:1b}"
        );
        this.client(1, null, mc -> BeyBones.explode = 1.0F);
        this.wait(20, "parts_apart");
        this.cmd(2, null, "tp @a 30.5 -59.6 -3.5 180 22");
        this.wait(10, "parts_apart_top");
        this.client(1, null, mc -> BeyBones.explode = 0.0F);
        this.client(1, null, mc -> mc.options.fov().set(70));
        this.wait(5, "END");
    }

    private void floorScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 5000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(
            10,
            null,
            "tp @a 0.5 -59.0 -6.0 180 6",
            "summon librabeyblade:ldrago 0.5 -58 -14.5 {Frozen:1b}",
            "summon librabeyblade:pegasus 3.5 -58 -14.5 {Frozen:1b}",
            "summon librabeyblade:leone 6.5 -57 -14.5 {Frozen:1b}",
            "summon librabeyblade:libra 9.0 -57 -14.5 {Frozen:1b}",
            "summon librabeyblade:eagle -2.5 -58 -14.5 {Frozen:1b}",
            "summon librabeyblade:tempo -5.5 -57 -14.5 {Frozen:1b}"
        );
        this.wait(30, "floor_frozen");
        this.cmd(1, null, "tp @a 0.5 -59.2 -10.5 180 4");
        this.wait(3, "floor_close");
        this.cmd(
            2,
            null,
            "kill @e[type=!player,type=!librabeyblade:stadium]",
            "tp @a 0.5 -59.0 -6.0 180 6",
            "summon librabeyblade:ldrago 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:pegasus 4.5 -58 -14.5",
            "summon librabeyblade:leone -4.5 -58 -14.5",
            "summon librabeyblade:libra 0.5 -58 -19.5"
        );
        this.wait(20, "floor_spin_a");
        this.wait(20, "floor_spin_b");
        this.wait(30, "floor_spin_c");
        this.wait(40, "floor_spin_d");
        this.wait(10, "END");
    }

    private void soarScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 13500",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );
        this.cmd(
            10,
            null,
            "tp @a 0.5 -53.0 -1.0 180 28",
            "summon librabeyblade:ldrago 0.5 -58 -14.5 {Tags:[\"a\"]}",
            "summon librabeyblade:common 4.5 -58 -16 {Variant:2}"
        );
        this.wait(20, null);
        this.force(3);
        this.wait(18, "soar_ring");
        this.wait(14, "soar_erupt");
        this.cmd(1, null, "tp @a 0.5 -50.0 16.0 180 -26");
        this.wait(12, "soar_rise");
        this.wait(30, "soar_sky_a");
        this.wait(20, "soar_sky_b");
        this.wait(14, "soar_roar");
        this.wait(9, "soar_dive_a");
        this.wait(7, "soar_dive_b");
        this.cmd(1, null, "tp @a 0.5 -52.0 4.0 180 10");
        this.wait(8, "soar_impact");
        this.wait(14, "soar_mushroom_a");
        this.wait(20, "soar_mushroom_b");
        this.wait(10, "END");
    }

    /** Idle auras, a hard clash frame by frame, then the tornadoes. */
    /** What a real player does: normal terrain, survival, HUD on, every item held once, a launch, the menus. */
    private void playScenario() {
        this.steps.add(new AutoTest.Step(20, "joined", null, true));
        this.server(1, null, s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            LOG.info("[AUTOTEST] hotbar {} / {}", p.getInventory().getItem(0), p.getInventory().getItem(1));
        });
        int n = 0;
        for (RegistryObject<Item> it : ModItems.ITEMS.getEntries()) {
            this.server(2, n++ % 12 == 0 ? "hold_" + it.getId().getPath() : null, s -> s.getPlayerList().getPlayers().get(0)
                .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)it.get())));
        }
        this.client(4, "third", mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        this.client(1, null, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        this.client(8, "inventory", mc -> {
            this.allowScreen = true;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        this.client(2, null, mc -> {
            this.allowScreen = false;
            mc.setScreen(null);
        });
        this.server(3, null, s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            p.getInventory().setItem(1, new ItemStack((ItemLike)ModItems.LDRAGO.get()));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.STANDARD_LAUNCHER.get()));
        });
        this.client(24, "charge", mc -> mc.options.keyUse.setDown(true));
        this.client(12, "launched", mc -> mc.options.keyUse.setDown(false));
        this.wait(40, "spinning");
        this.client(5, "commands", mc -> mc.setScreen(new CommandScreen()));
        this.client(2, null, mc -> mc.setScreen(null));
        this.cmd(30, "rival", "execute at @p run summon librabeyblade:leone ~2 ~1 ~2", "execute at @p run summon librabeyblade:pegasus ~-2 ~1 ~2");
        this.wait(60, "battle");
        this.wait(5, "END");
    }

    private void fxScenario() {
        this.cmd(0, null, "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "time set 5000", "weather clear",
            "gamemode spectator @a", "kill @e[type=!player]", "summon librabeyblade:stadium 0.5 -60 -14.5");
        String[] kinds = {"ldrago", "leone", "pegasus", "lightning", "eagle", "libra", "tempo", "variares", "beffal"};
        for (int i = 0; i < kinds.length; i += 3) {
            this.cmd(26, "aura_" + i / 3, CLEAR, "tp @a 0.5 -58.55 -11.6 180 20",
                "summon librabeyblade:" + kinds[i] + " -1.3 -59.5 -14.5 {Frozen:1b}",
                "summon librabeyblade:" + kinds[i + 1] + " 0.5 -59.5 -14.5 {Frozen:1b}",
                "summon librabeyblade:" + kinds[i + 2] + " 2.3 -59.5 -14.5 {Frozen:1b}");
        }
        this.cmd(1, null, CLEAR, "tp @a 0.5 -58.0 -10.4 180 24",
            "summon librabeyblade:leone -4.5 -59 -14.5 {Motion:[0.95,0.0,0.0]}", "summon librabeyblade:ldrago 5.5 -59 -14.5 {Motion:[-0.95,0.0,0.0]}");
        this.wait(2, null);
        for (int k = 0; k < 12; k++) {
            this.wait(1, "hit_" + (char)('a' + k));
        }
        this.steps.add(new AutoTest.Step(1, null, null, true));
        this.server(12, "hud", s -> BeybladeEntity.launch(
            (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(), s.overworld(), s.getPlayerList().getPlayers().get(0),
            new ItemStack((ItemLike)ModItems.LDRAGO.get()), new Vec3(0.5, -58.5, -14.5), Vec3.ZERO, 1.0F));
        this.client(2, "hud_open", mc -> mc.options.keyPlayerList.setDown(true));
        this.client(1, null, mc -> mc.options.keyPlayerList.setDown(false));
        this.steps.add(new AutoTest.Step(1, null, null, false));
        this.cmd(10, null, CLEAR, "tp @a 0.5 -53.0 6.0 180 -8", "summon librabeyblade:leone 0.5 -59 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 3.5 -59 -16.5 {Variant:5}");
        this.force(5);
        this.wait(35, "cage_a");
        this.wait(25, "cage_b");
        this.cmd(10, null, CLEAR, "tp @a 0.5 -50.0 34.0 180 -20", "summon librabeyblade:leone 0.5 -59 -14.5 {Tags:[\"a\"]}", "summon librabeyblade:common 3.5 -59 -16.5 {Variant:5}");
        this.force(6);
        this.wait(60, "giant_a");
        this.wait(50, "giant_b");
        this.wait(5, "END");
    }

    private void clashScenario() {
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "time set 5000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]",
            "summon librabeyblade:stadium 0.5 -60 -14.5"
        );

        for (int r = 0; r < 3; r++) {
            this.cmd(
                2,
                null,
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                "tp @a 0.5 -57.4 -10.0 180 30",
                "summon librabeyblade:pegasus -2.5 -58 -14.5 {Motion:[0.55,0.0,0.0]}",
                "summon librabeyblade:ldrago 3.5 -58 -14.5 {Motion:[-0.55,0.0,0.0]}"
            );

            for (int k = 0; k < 5; k++) {
                this.wait(2, "clash_" + r + "_" + k);
            }

            this.wait(30, null);
        }

        this.wait(10, "END");
    }

    private void worldScenario() {
        String[] decor = new String[]{
            "fill 20 -61 -20 60 -61 20 minecraft:grass_block",
            "fill 20 -60 -20 60 -55 20 minecraft:air",
            "fill 24 -60 -14 56 -60 14 minecraft:short_grass",
            "fill 30 -60 -6 34 -60 -2 minecraft:poppy",
            "fill 44 -60 2 48 -60 6 minecraft:dandelion",
            "fill 27 -60 6 29 -57 8 minecraft:oak_leaves",
            "fill 46 -60 -9 48 -58 -7 minecraft:oak_leaves",
            "fill 36 -60 -12 42 -58 -12 minecraft:glass",
            "summon minecraft:cow 33 -60 3",
            "summon minecraft:sheep 47 -60 -3",
            "summon minecraft:pig 41 -60 9"
        };
        String grass = "fill 24 -60 -14 56 -60 14 minecraft:grass replace minecraft:air";
        this.cmd(
            0,
            null,
            "gamerule doDaylightCycle false",
            "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false",
            "time set 5000",
            "weather clear",
            "difficulty peaceful",
            "gamemode spectator @a",
            "kill @e[type=!player]"
        );
        this.cmd(4, null, decor);
        this.cmd(10, "ground_before", "tp @a 40 -50 16 180 35");
        this.cmd(
            2,
            null,
            "kill @e[type=librabeyblade:pegasus]",
            "summon librabeyblade:pegasus 36 -60 0 {Tags:[\"a\"]}",
            "summon librabeyblade:common 41 -60 -1 {Variant:2}"
        );
        this.wait(20, null);
        this.force(3);
        this.wait(10, "star_rise");
        this.cmd(1, null, "tp @a 44 -45 12 160 -10");
        this.wait(14, "star_sky");
        this.cmd(1, null, "tp @a 40 -54 12 180 25");
        this.wait(12, "star_dive");
        this.wait(8, "star_impact");
        this.wait(30, "star_crater");
        this.cmd(
            2,
            null,
            "kill @e[type=!player]",
            "summon librabeyblade:pegasus 30 -60 -4 {Tags:[\"a\"]}",
            "summon librabeyblade:common 34 -60 -4 {Variant:4}",
            "summon minecraft:cow 35 -60 -2",
            "tp @a 32 -54 8 180 25"
        );
        this.wait(20, null);
        this.force(2);
        this.wait(25, "storm_a");
        this.wait(25, "storm_b");
        this.wait(32, "storm_drop");
        this.cmd(
            2,
            null,
            "kill @e[type=!player]",
            "summon librabeyblade:libra 48 -60 4 {Tags:[\"a\"]}",
            "summon librabeyblade:common 51 -60 2 {Variant:5}",
            "tp @a 48 -54 16 180 20"
        );
        this.wait(20, null);
        this.force(3);
        this.wait(16, "inferno_dig");
        this.wait(20, "inferno_sand_tornado");
        this.wait(30, "inferno_crater");
        this.cmd(
            2,
            null,
            "kill @e[type=!player]",
            "summon librabeyblade:ldrago 30 -60 8 {Tags:[\"a\"]}",
            "summon librabeyblade:common 33 -60 9 {Variant:1}",
            "tp @a 31 -54 20 180 25"
        );
        this.wait(20, null);
        this.force(3);
        this.wait(40, "drago_a");
        this.wait(40, "drago_b");
        this.cmd(
            2,
            null,
            "kill @e[type=!player]",
            "summon librabeyblade:leone 40 -60 0 {Tags:[\"a\"]}",
            "summon librabeyblade:common 44 -60 3 {Variant:6}",
            "summon minecraft:sheep 42 -60 -3",
            "tp @a 40 -50 18 180 25"
        );
        this.wait(20, null);
        this.force(6);
        this.wait(40, "leone_tornado_a");
        this.wait(60, "leone_tornado_b");
        this.cmd(2, "wide_after", "kill @e[type=!player]", "tp @a 40 -46 22 180 40");
        this.wait(700, "restored");
        this.wait(10, "END");
    }

    private static ItemStack custom(Item bey, String... parts) {
        ItemStack st = new ItemStack(bey);

        for (String p : parts) {
            String[] a = p.split(":");
            BeyPart part = BeyPart.get(a[0]);
            Loadout.write(st, part.type(), part, Integer.parseInt(a[1]));
        }

        return st;
    }

    private static void launchCustom(MinecraftServer s, EntityType<? extends BeybladeEntity> type, double x, ItemStack st, boolean frozen) {
        BeybladeEntity b = BeybladeEntity.launch(
            type, s.overworld(), null, st, new Vec3(x, -57.5, frozen ? -14.5 : -14.5 + (double)(x > 0.0 ? -2 : 2)), Vec3.ZERO, 1.0F
        );
        b.setFrozen(frozen);
    }

    private void record(boolean on) {
        this.client(0, null, mc -> this.recording = on);
    }

    @SubscribeEvent
    public void onRender(RenderTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            long now = System.nanoTime();
            if (this.recording && mc.level != null) {
                if (this.lastFrameNanos != 0L) {
                    this.frameList.append(String.format(Locale.ROOT, "duration %.4f%n", Math.min(0.25, (double)(now - this.lastFrameNanos) / 1.0E9)));
                }

                this.lastFrameNanos = now;
                String name = String.format("f_%06d.jpg", this.frameNo++);
                this.frameList.append("file '").append(name).append("'\n");
                NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
                File dir = new File(mc.gameDirectory, "frames");
                dir.mkdirs();
                this.writer.submit(() -> {
                    try {
                        BufferedImage bi = new BufferedImage(img.getWidth(), img.getHeight(), 1);

                        for (int y = 0; y < img.getHeight(); y++) {
                            for (int x = 0; x < img.getWidth(); x++) {
                                int abgr = img.getPixelRGBA(x, y);
                                bi.setRGB(x, y, (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF);
                            }
                        }

                        ImageIO.write(bi, "jpg", new File(dir, name));
                    } catch (Exception var101) {
                        LOG.error("[AUTOTEST] frame write failed", var101);
                    } finally {
                        img.close();
                    }
                });
            } else {
                this.lastFrameNanos = 0L;
            }
        }
    }

    private void cmd(int wait, String shot, String... commands) {
        this.steps.add(new AutoTest.Step(wait, shot, s -> {
            for (String c : commands) {
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
            }
        }, null));
    }

    private void wait(int ticks, String shot) {
        this.steps.add(new AutoTest.Step(ticks, shot, null, null));
    }

    private void server(int wait, String shot, Consumer<MinecraftServer> action) {
        this.steps.add(new AutoTest.Step(wait, shot, action, null));
    }

    private void client(int wait, String shot, Consumer<Minecraft> action) {
        this.steps.add(new AutoTest.Step(wait, shot, null, null, action));
    }

    private void force(int ability) {
        this.server(1, null, s -> each(s, "a", b -> {
                LOG.info("[AUTOTEST] force ability {} spin={}", ability, b.getSpin());
                b.debugForceAbility(ability);
            }));
    }

    private static void each(MinecraftServer s, String tag, Consumer<BeybladeEntity> c) {
        ServerLevel l = s.overworld();

        for (BeybladeEntity e : l.getEntitiesOfClass(BeybladeEntity.class, new AABB(-80.0, -80.0, -80.0, 80.0, 40.0, 80.0))) {
            if (tag == null || e.getTags().contains(tag)) {
                c.accept(e);
            }
        }
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            this.tick++;
            mc.options.pauseOnLostFocus = false;
            if (mc.getOverlay() == null) {
                if (!this.worldRequested && this.tick > 40 && mc.level == null) {
                    this.worldRequested = true;
                    LOG.info("[AUTOTEST] creating world");
                    boolean play = "play".equals(System.getProperty("libra.autotest"));
                    LevelSettings settings = new LevelSettings(
                        "ltest", play ? GameType.SURVIVAL : GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT
                    );
                    VClient.createTestWorld(mc, "ltest", settings, new WorldOptions(42L, play, false), !play);
                } else if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null) {
                    if (mc.screen != null && !this.allowScreen && !(mc.screen instanceof CommandScreen) && !(mc.screen instanceof WorkbenchScreen)) {
                        mc.setScreen(null);
                    }

                    mc.options.hideGui = !this.showGui;
                    if (this.inWorld < 0) {
                        this.inWorld = this.tick;
                        this.stepStart = this.tick + 100;
                        LOG.info("[AUTOTEST] in world");
                    }

                    if (this.tick >= this.stepStart && this.stepIndex < this.steps.size()) {
                        AutoTest.Step st = this.steps.get(this.stepIndex);
                        if (this.tick == this.stepStart) {
                            if (st.gui() != null) {
                                this.showGui = st.gui();
                            }

                            if (st.clientAction() != null) {
                                st.clientAction().accept(mc);
                            }

                            if (st.action() != null) {
                                MinecraftServer s = mc.getSingleplayerServer();
                                s.execute(() -> {
                                    try {
                                        st.action().accept(s);
                                    } catch (Throwable var3x) {
                                        LOG.error("[AUTOTEST] step failed", var3x);
                                    }
                                });
                            }
                        }

                        if (this.tick - this.stepStart >= st.delay()) {
                            if (st.shot() != null) {
                                MinecraftServer srv = mc.getSingleplayerServer();
                                srv.execute(
                                    () -> each(
                                            srv,
                                            null,
                                            b -> LOG.info(
                                                    "[AUTOTEST] state pos={} spin={} state={} ability={} rival={} sclash={} shot={}",
                                                    new Object[]{
                                                        b.position(),
                                                        b.getSpin(),
                                                        b.getState(),
                                                        b.getAbility(),
                                                        b.isRival(),
                                                        b.getSpecialClashPartner(),
                                                        st.shot()
                                                    }
                                                )
                                        )
                                );
                                if (st.shot().equals("END")) {
                                    this.writer.shutdown();

                                    try {
                                        this.writer.awaitTermination(60L, TimeUnit.SECONDS);
                                    } catch (InterruptedException var7) {
                                    }

                                    LOG.info("[AUTOTEST] finished, {} video frames", this.frameNo);

                                    try {
                                        File dir = new File(mc.gameDirectory, "frames");
                                        dir.mkdirs();
                                        Files.writeString(new File(dir, "list.txt").toPath(), this.frameList.toString());
                                    } catch (IOException var61) {
                                        LOG.error("[AUTOTEST] list write failed", var61);
                                    }

                                    mc.stop();
                                    return;
                                }

                                Screenshot.grab(
                                    mc.gameDirectory,
                                    "ktest_" + String.format("%02d_", this.stepIndex) + st.shot() + ".png",
                                    mc.getMainRenderTarget(),
                                    msg -> LOG.info("[AUTOTEST] screenshot {}", st.shot())
                                );
                            }

                            this.stepIndex++;
                            this.stepStart = this.tick + 1;
                        }
                    }
                }
            }
        }
    }

    static record Step(int delay, String shot, Consumer<MinecraftServer> action, Boolean gui, Consumer<Minecraft> clientAction) {
        Step(int delay, String shot, Consumer<MinecraftServer> action, Boolean gui) {
            this(delay, shot, action, gui, null);
        }
    }
}
