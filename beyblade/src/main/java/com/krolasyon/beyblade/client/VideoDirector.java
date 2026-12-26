package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.krolasyon.beyblade.parts.BeyPart;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.registry.ModEntities;
import com.krolasyon.beyblade.registry.ModItems;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.PlayLevelSoundEvent.AtEntity;
import net.minecraftforge.event.PlayLevelSoundEvent.AtPosition;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

public final class VideoDirector {
    private static final Logger LOG = LogUtils.getLogger();
    private static final double CX = 0.5;
    private static final double CY = -59.6;
    private static final double CZ = -14.5;
    private static final String CLEAR = "kill @e[type=!player,type=!librabeyblade:stadium]";
    private static final double FPS = 30.0;
    private static final float BASE_RATE = Float.parseFloat(System.getProperty("libra.video.rate", "5"));
    private final List<VideoDirector.Shot> shots = new ArrayList<>();
    private int tick;
    private boolean worldRequested;
    private int readyTick = -1;
    private int shotIndex = -1;
    private double shotStartGt;
    private double lastGt = -1.0;
    private double videoTime;
    private double lastFrameVt = -1.0;
    private int frameNo;
    private boolean done;
    private final StringBuilder framesCsv = new StringBuilder("vt,gt,x,y,z\n");
    private final StringBuilder humCsv = new StringBuilder("vt,level\n");
    private final StringBuilder capCsv = new StringBuilder();
    private final List<String> sounds = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorService writer = Executors.newFixedThreadPool(3);
    private File dir;
    private boolean fight;
    private static final double OX = 60.0;
    private static final double OY = -60.0;
    private static final double OZ = 0.0;

    public static void init() {
        LOG.info("[VIDEO] enabled, base tick rate {}", BASE_RATE);
        BeybladeEntity.rivalAbilities = false;
        MinecraftForge.EVENT_BUS.register(new VideoDirector());
    }

    private static double[] look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double h = Math.sqrt(dx * dx + dz * dz);
        return new double[]{x, y, z, Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, h))};
    }

    private static VideoDirector.CamPath orbit(double cx, double cy, double cz, double r, double h, double a0, double degPerTick) {
        return (v, t) -> {
            double a = Math.toRadians(a0 + degPerTick * t);
            return look(cx + Math.sin(a) * r, cy + h, cz - Math.cos(a) * r, cx, cy, cz);
        };
    }

    private VideoDirector.CamPath follow(double r, double h, double a0, double degPerTick) {
        double[] c = new double[]{0.5, -59.6, -14.5};
        return (v, t) -> {
            double sx = 0.0;
            double sz = 0.0;
            double sy = 0.0;
            int n = 0;

            for (BeybladeEntity b : v.beys) {
                if (b.getState() != 2 && b.distanceToSqr(0.5, -59.6, -14.5) < 196.0) {
                    sx += b.getX();
                    sy += b.getY();
                    sz += b.getZ();
                    n++;
                }
            }

            if (n > 0) {
                c[0] += (sx / (double)n - c[0]) * 0.04;
                c[1] += (Math.min(sy / (double)n, -56.6) - c[1]) * 0.04;
                c[2] += (sz / (double)n - c[2]) * 0.04;
            }

            double a = Math.toRadians(a0 + degPerTick * t);
            return look(c[0] + Math.sin(a) * r, c[1] + h, c[2] - Math.cos(a) * r, c[0], c[1] + 0.25, c[2]);
        };
    }

    private static VideoDirector.CamPath track(Supplier<?> type, double r, double h, double a0, double degPerTick) {
        double[] c = new double[]{0.5, -59.6, -14.5};
        boolean[] init = new boolean[]{false};
        return (v, t) -> {
            for (BeybladeEntity b : v.beys) {
                if (b.getType() == type.get()) {
                    double bx = b.getX();
                    double by = Math.min(b.getY(), -53.6);
                    double bz = b.getZ();
                    if (!init[0]) {
                        c[0] = bx;
                        c[1] = by;
                        c[2] = bz;
                        init[0] = true;
                    }

                    c[0] += (bx - c[0]) * 0.08;
                    c[1] += (by - c[1]) * 0.08;
                    c[2] += (bz - c[2]) * 0.08;
                    break;
                }
            }

            double a = Math.toRadians(a0 + degPerTick * t);
            return look(c[0] + Math.sin(a) * r, c[1] + h, c[2] - Math.cos(a) * r, c[0], c[1] + 0.3, c[2]);
        };
    }

    private static ItemStack custom(Item bey, String... parts) {
        ItemStack st = new ItemStack(bey);

        for (String p : parts) {
            BeyPart part = BeyPart.get(p);
            Loadout.write(st, part.type(), part, 3);
        }

        return st;
    }

    private static void place(MinecraftServer s, EntityType<? extends BeybladeEntity> type, ItemStack st, double x, double z, Vec3 vel, boolean frozen) {
        BeybladeEntity b = BeybladeEntity.launch(type, s.overworld(), null, st, new Vec3(x, -59.300000000000004, z), vel, 1.0F);
        b.setFrozen(frozen);
    }

    private static Consumer<MinecraftServer> cmds(String... c) {
        return s -> {
            for (String x : c) {
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), x);
            }
        };
    }

    private static Consumer<MinecraftServer> then(Consumer<MinecraftServer> a, Consumer<MinecraftServer> b) {
        return s -> {
            a.accept(s);
            b.accept(s);
        };
    }

    private void shot(int ticks, float slow, Consumer<MinecraftServer> start0, VideoDirector.CamPath cam, String caption, Object[]... subs) {
        boolean f = this.fight;
        this.fight = false;
        Consumer<MinecraftServer> start = s -> {
            BeybladeEntity.rivalAbilities = f;

            for (StadiumEntity st : s.overworld().getEntitiesOfClass(StadiumEntity.class, new AABB(-60.0, -80.0, -60.0, 60.0, 40.0, 60.0))) {
                st.clearZones();
            }

            start0.accept(s);
        };
        List<Object[]> l = new ArrayList<>();
        Collections.addAll(l, subs);
        this.shots.add(new VideoDirector.Shot(ticks, slow, start, cam, caption, l));
    }

    private static Object[] sub(int atTick, Consumer<MinecraftServer> action) {
        return new Object[]{atTick, action};
    }

    private void shortScript() {
        this.fight = true;
        this.shot(
            140,
            1.0F,
            cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
            orbit(0.5, -59.6, -14.5, 14.0, 7.0, 200.0, 0.15),
            "BEYBLADE METAL FIGHT 2.2|Çarpışma rüzgarı · 3D L-Drago ejderhası · özel hamle cut-in"
        );

        for (int r = 0; r < 3; r++) {
            double side = r % 2 == 0 ? 1.0 : -1.0;
            this.shot(
                7,
                1.0F,
                cmds(
                    "kill @e[type=!player,type=!librabeyblade:stadium]",
                    String.format(Locale.ROOT, "summon librabeyblade:pegasus %.2f %.2f %.2f {Motion:[0.55,0.0,0.0]}", -2.0, -59.300000000000004, -14.5),
                    String.format(Locale.ROOT, "summon librabeyblade:ldrago %.2f %.2f %.2f {Motion:[-0.55,0.0,0.0]}", 4.0, -59.300000000000004, -14.5)
                ),
                fixed(1.0 + side * 0.8, -58.7, -11.1, 1.0, -59.4, -14.5),
                r == 0 ? "Çarpışma: rüzgar iki yana savrulur" : (r == 1 ? "Enerjiler çarpışır" : "Toz halkası, kamera sarsıntısı")
            );
            this.shot(26, 0.28F, s -> {
            }, fixed(1.0 + side * 0.8, -58.7, -11.1, 1.0, -59.4, -14.5), null);
            this.shot(40, 1.0F, s -> {
            }, this.follow(4.5, 1.6, side > 0.0 ? 160.0 : 200.0, 0.5), null);
        }

        this.fight = false;
        this.shot(
            170,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                String.format(Locale.ROOT, "summon librabeyblade:ldrago %.2f %.2f %.2f {Tags:[\"a\"]}", 0.5, -59.300000000000004, -14.5),
                String.format(Locale.ROOT, "summon librabeyblade:common %.2f %.2f %.2f {Variant:2}", 4.5, -59.300000000000004, -16.5)
            ),
            track(ModEntities.LDRAGO, 7.0, 3.0, 160.0, 0.35),
            "L-Drago: İmparator Ejderha Uyanışı",
            (Object[])sub(12, s -> each(s, b -> b.debugForceAbility(1)))
        );
        this.shot(
            220,
            1.0F,
            s -> each(s, b -> b.debugForceAbility(5)),
            track(ModEntities.LDRAGO, 10.0, 4.5, 220.0, 0.3),
            "Ejderha İmparatoru Yaşam Yok Edici: ejderha hedefe atılır, ateş kusar"
        );
        this.fight = true;
        this.outdoorShort();
        this.fight = true;
        this.shot(
            700,
            1.0F,
            then(
                cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                s -> {
                    place(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                        new ItemStack((ItemLike)ModItems.PEGASUS.get()),
                        -5.5,
                        -14.5,
                        new Vec3(0.35, 0.2, 0.2),
                        false
                    );
                    place(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(),
                        new ItemStack((ItemLike)ModItems.LDRAGO.get()),
                        6.5,
                        -14.5,
                        new Vec3(-0.35, 0.2, -0.2),
                        false
                    );
                    place(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(),
                        new ItemStack((ItemLike)ModItems.LEONE.get()),
                        0.5,
                        -20.5,
                        new Vec3(0.2, 0.2, 0.35),
                        false
                    );
                    place(
                        s,
                        (EntityType<? extends BeybladeEntity>)ModEntities.EAGLE.get(),
                        new ItemStack((ItemLike)ModItems.EAGLE.get()),
                        0.5,
                        -8.5,
                        new Vec3(-0.2, 0.2, -0.35),
                        false
                    );
                }
            ),
            this.follow(6.0, 3.0, 0.0, 0.15),
            "Battle Royale: Pegasus · L-Drago · Leone · Eagle"
        );
        this.capAt(-1, 160, "");
        this.shot(
            120,
            1.0F,
            cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
            orbit(0.5, -59.6, -14.5, 15.0, 8.0, 100.0, 0.15),
            "Beyblade Metal Fight 2.2|Let it rip!"
        );
    }

    private static BeybladeEntity put(
        MinecraftServer s, EntityType<? extends BeybladeEntity> type, Item item, double x, double z, double vx, double vz, int order, boolean main
    ) {
        BeybladeEntity b = BeybladeEntity.launch(
            type, s.overworld(), null, new ItemStack(item), new Vec3(x, -59.300000000000004, z), new Vec3(vx, 0.2, vz), 1.0F
        );
        if (order != 0) {
            b.setOrder(order);
        }

        if (main) {
            b.addTag("a");
        }

        return b;
    }

    private static void tagged(MinecraftServer s, Consumer<BeybladeEntity> c) {
        for (BeybladeEntity e : s.overworld().getEntitiesOfClass(BeybladeEntity.class, new AABB(-60.0, -80.0, -60.0, 120.0, 40.0, 60.0))) {
            if (e.getTags().contains("a")) {
                c.accept(e);
            }
        }
    }

    private static Object[] force(int at, int ab) {
        return sub(at, s -> tagged(s, b -> b.debugForceAbility(ab)));
    }

    private void updatesScript() {
        this.fight = true;
        this.shot(200, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(), (Item)ModItems.PEGASUS.get(), -3.5, -14.5, 0.0, 0.35, 0, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(), (Item)ModItems.LDRAGO.get(), 4.5, -14.5, 0.0, -0.35, 0, false);
        }), orbit(0.5, -59.6, -14.5, 15.0, 7.5, 200.0, 0.12), "BEYBLADE METAL FIGHT 2.9|Yeni parçalar · GeckoLib ejderha · değişen saha · strateji");
        String[] kinds = new String[]{"leone", "eagle", "ldrago", "pegasus", "beffal", "variares", "libra", "tempo"};
        String[] names = new String[]{
            "Rock Leone 145WB",
            "Earth Eagle 145WD",
            "L-Drago",
            "Storm Pegasus 105RF",
            "Evil Befall UW145EWD",
            "Variares",
            "Flame Libra T125ES",
            "Twisted Tempo 145WD"
        };
        List<String> lc = new ArrayList<>();
        lc.add("kill @e[type=!player,type=!librabeyblade:stadium]");

        for (int i = 0; i < kinds.length; i++) {
            lc.add(
                String.format(Locale.ROOT, "summon librabeyblade:%s %.2f %.2f %.2f {Frozen:1b}", kinds[i], -6.2 + 1.8 * (double)i, -59.300000000000004, -14.5)
            );
        }

        this.shot(480, 1.0F, cmds(lc.toArray(new String[0])), (v, t) -> {
            double x = -6.4 + 13.0 * Math.min(1.0, t / 480.0);
            double fy = StadiumEntity.surface(Math.abs(x - 0.5));
            return look(x, -60.0 + fy + 1.3, -11.5, x + 0.2, -60.0 + fy + 0.3, -14.5);
        }, "Yeni alt parçalar: her beyin kendi track ve bottom'u");

        for (int i = 0; i < kinds.length; i++) {
            this.capAt(-1, 20 + i * 56, names[i]);
        }

        this.shot(
            260,
            1.0F,
            then(
                cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                s -> {
                    put(s, (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(), (Item)ModItems.PEGASUS.get(), -1.1, -14.5, 0.0, 0.0, 0, false)
                        .setFrozen(true);
                    put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(), (Item)ModItems.LDRAGO.get(), 2.1, -14.5, 0.0, 0.0, 0, false)
                        .setFrozen(true);
                }
            ),
            (v, t) -> {
                double a = Math.toRadians(-25.0 + 50.0 * t / 260.0);
                return look(0.5 + Math.sin(a) * 4.2, -58.2, -14.5 + Math.cos(a) * 4.2, 0.5, -58.4, -14.5);
            },
            "Parça parça: Face · Clear Wheel · Metal Wheel · Track · Bottom",
            sub(20, s -> BeyBones.explode = 1.0F),
            sub(240, s -> BeyBones.explode = 0.0F)
        );
        this.fight = true;
        this.shot(1100, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(), (Item)ModItems.PEGASUS.get(), -5.5, -16.5, 0.45, 0.1, 0, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(), (Item)ModItems.LDRAGO.get(), 6.5, -12.5, -0.45, -0.1, 0, true);
        }), this.follow(6.0, 3.0, 160.0, 0.15), "Savaş 1: Storm Pegasus vs L-Drago", force(240, 1), force(700, 5));
        this.capAt(-1, 250, "GeckoLib ejderha beyin üzerinde serbestçe dolaşır");
        this.capAt(-1, 710, "Yaşam Yok Edici: ejderha dalga dalga saldırır, saha yanar");
        this.capAt(-1, 1000, "");
        this.fight = true;
        this.shot(900, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(), (Item)ModItems.LEONE.get(), -4.5, -11.5, 0.35, -0.2, 0, true);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.EAGLE.get(), (Item)ModItems.EAGLE.get(), 5.5, -17.5, -0.35, 0.2, 0, false);
        }), this.follow(7.0, 3.6, 40.0, 0.14), "Savaş 2: Rock Leone vs Earth Eagle", force(160, 2), force(420, 4), force(640, 6));
        this.capAt(-1, 170, "Aslanın Yüz Diş Öfkesi: saha kırılır, taşlar rakibe fırlar");
        this.capAt(-1, 430, "Aslan Kaya Kıran: krater ve çatlaklar");
        this.capAt(-1, 650, "Kral Aslan Dev Kasırga");
        this.fight = true;
        this.shot(800, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LIBRA.get(), (Item)ModItems.LIBRA.get(), -3.5, -17.5, 0.3, 0.2, 0, true);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.TEMPO.get(), (Item)ModItems.TEMPO.get(), 5.5, -12.5, -0.35, -0.1, 0, false);
        }), this.follow(6.5, 3.4, 250.0, 0.14), "Savaş 3: Flame Libra vs Twisted Tempo", force(160, 3), force(520, 1));
        this.capAt(-1, 170, "Cehennem Patlaması: saha kuma döner, rakip yavaşlar ve dönüş kaybeder");
        this.capAt(-1, 530, "Libra kendi kumunda zarar görmez");
        this.fight = false;
        this.shot(1000, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(), (Item)ModItems.PEGASUS.get(), -6.5, -14.5, 0.0, 0.45, 3, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(), (Item)ModItems.LEONE.get(), 1.1, -14.1, 0.0, 0.0, 4, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.VARIARES.get(), (Item)ModItems.VARIARES.get(), 6.5, -11.5, -0.3, -0.2, 0, false);
        }), orbit(0.5, -59.6, -14.5, 11.0, 7.0, 90.0, 0.08), "Savaş 4: komutlar artık strateji");
        this.capAt(-1, 60, "Pegasus: Sahanın etrafında dön · hız biriktirir, sonraki vuruşu %70'e kadar sert");
        this.capAt(-1, 380, "Leone: Ortaya geç · daha az dönüş kaybeder, rakipleri dışarı iter");
        this.capAt(-1, 700, "Biriken hızla gelen vuruş merkezdeki savunmayı kırar");
        this.fight = true;
        this.shot(700, 1.0F, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.VARIARES.get(), (Item)ModItems.VARIARES.get(), -4.5, -16.5, 0.4, 0.15, 0, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.BEFFAL.get(), (Item)ModItems.BEFFAL.get(), 5.5, -12.5, -0.4, -0.15, 0, false);
        }), this.follow(6.0, 3.0, 300.0, 0.16), "Savaş 5: Variares vs Evil Befall");
        this.shot(
            50,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                String.format(Locale.ROOT, "summon librabeyblade:pegasus %.2f %.2f %.2f {Tags:[\"a\"]}", 0.5, -59.300000000000004, -14.5)
            ),
            orbit(0.5, -59.6, -14.5, 2.4, 1.0, 20.0, 0.4),
            "BURST FINISH!"
        );
        this.shot(70, 0.3F, s -> tagged(s, BeybladeEntity::debugBurst), orbit(0.5, -59.6, -14.5, 2.4, 1.0, 40.0, 0.4), null);
        this.fight = true;
        Consumer<MinecraftServer> royale = s -> {
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(), (Item)ModItems.PEGASUS.get(), -5.5, -14.5, 0.35, 0.2, 3, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(), (Item)ModItems.LDRAGO.get(), 6.5, -14.5, -0.35, -0.2, 0, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(), (Item)ModItems.LEONE.get(), 0.5, -20.5, 0.2, 0.35, 4, false);
            put(s, (EntityType<? extends BeybladeEntity>)ModEntities.LIBRA.get(), (Item)ModItems.LIBRA.get(), 0.5, -8.5, -0.2, -0.35, 0, false);
        };
        this.shot(
            1700,
            1.0F,
            then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), royale),
            this.follow(7.5, 4.2, 0.0, 0.1),
            "Battle Royale: Pegasus · L-Drago · Leone · Libra",
            (Object[])sub(850, then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), royale))
        );
        this.capAt(-1, 300, "");
        this.capAt(-1, 860, "İkinci tur!");
        this.capAt(-1, 1000, "");
        this.shot(
            200,
            1.0F,
            cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
            orbit(0.5, -59.6, -14.5, 16.0, 9.0, 120.0, 0.12),
            "Beyblade Metal Fight 2.9|Hayran yapımı, resmi değildir · Let it rip!"
        );
    }

    private void outdoorShort() {
        String meadow = String.format(Locale.ROOT, "fill %d -61 %d %d -61 %d minecraft:grass_block", 34, -22, 86, 22);
        String air = String.format(Locale.ROOT, "fill %d -60 %d %d -52 %d minecraft:air", 34, -22, 86, 22);
        String grass = String.format(Locale.ROOT, "fill %d -60 %d %d -60 %d minecraft:short_grass", 38, -18, 82, 18);
        this.fight = false;
        this.shot(
            60,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                meadow,
                air,
                grass,
                f("fill %d -60 %d %d -60 %d minecraft:poppy", -9, -6, -5, -3),
                f("fill %d -60 %d %d -60 %d minecraft:dandelion", 4, 3, 8, 7),
                f("summon minecraft:sheep %d -60 %d", 7, -3)
            ),
            orbit(60.0, -60.0, 0.0, 16.0, 6.0, 150.0, 0.25),
            "Stadyumun dışında…"
        );
        this.shot(
            24,
            1.0F,
            cmds(f("summon librabeyblade:pegasus %d -59.7 %d {Tags:[\"a\"]}", -3, 1), f("summon librabeyblade:common %d -59.7 %d {Variant:2}", 2, 0)),
            fixed(66.0, -57.0, 12.0, 60.0, -60.0, 0.0),
            "Storm Pegasus — Yıldız Patlama Saldırısı!",
            (Object[])sub(8, s -> each(s, b -> b.debugForceAbility(3)))
        );
        this.shot(12, 1.0F, s -> {
        }, watch(ModEntities.PEGASUS, 64.0, -56.0, 14.0), null);
        this.shot(18, 1.0F, s -> {
        }, watch(ModEntities.PEGASUS, 54.0, -30.0, 8.0), null);
        this.shot(16, 0.4F, s -> {
        }, fixed(65.0, -56.5, 11.0, 61.0, -57.0, 0.0), null);
        this.shot(60, 1.0F, s -> {
        }, orbit(61.0, -60.0, 0.0, 11.0, 6.0, 20.0, 0.25), null);
        this.shot(
            120,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                f("summon librabeyblade:pegasus %d -59.7 %d {Tags:[\"a\"]}", -10, -2),
                f("summon librabeyblade:common %d -59.7 %d {Variant:4}", -6, -3)
            ),
            fixed(52.0, -55.0, 15.0, 54.0, -55.0, -3.0),
            "Storm Pegasus — Fırtına Getirici",
            (Object[])sub(14, s -> each(s, b -> b.debugForceAbility(2)))
        );
    }

    private static VideoDirector.CamPath watch(Supplier<?> type, double x, double y, double z) {
        double[] c = new double[]{60.0, -60.0, 0.0};
        return (v, t) -> {
            for (BeybladeEntity b : v.beys) {
                if (b.getType() == type.get()) {
                    c[0] += (b.getX() - c[0]) * 0.25;
                    c[1] += (b.getY() - c[1]) * 0.25;
                    c[2] += (b.getZ() - c[2]) * 0.25;
                    break;
                }
            }

            return look(x, y, z, c[0], c[1] + 0.3, c[2]);
        };
    }

    private static VideoDirector.CamPath fixed(double x, double y, double z, double tx, double ty, double tz) {
        return (v, t) -> look(x, y, z, tx, ty, tz);
    }

    private void outdoor() {
        String meadow = String.format(Locale.ROOT, "fill %d -61 %d %d -61 %d minecraft:grass_block", 34, -22, 86, 22);
        String air = String.format(Locale.ROOT, "fill %d -60 %d %d -52 %d minecraft:air", 34, -22, 86, 22);
        String grass = String.format(Locale.ROOT, "fill %d -60 %d %d -60 %d minecraft:short_grass", 38, -18, 82, 18);
        Consumer<MinecraftServer> decor = cmds(
            meadow,
            air,
            grass,
            f("fill %d -60 %d %d -60 %d minecraft:poppy", -9, -6, -5, -3),
            f("fill %d -60 %d %d -60 %d minecraft:dandelion", 4, 3, 8, 7),
            f("fill %d -60 %d %d -60 %d minecraft:cornflower", -3, 7, 1, 9),
            f("fill %d -60 %d %d -60 %d minecraft:oxeye_daisy", 9, -8, 12, -5),
            f("fill %d -60 %d %d -57 %d minecraft:oak_leaves", -14, 6, -12, 8),
            f("fill %d -60 %d %d -58 %d minecraft:oak_leaves", 13, -10, 15, -8),
            f("fill %d -60 %d %d -58 %d minecraft:glass", -4, -13, 3, -13),
            f("summon minecraft:cow %d -60 %d", -6, 4),
            f("summon minecraft:sheep %d -60 %d", 7, -3),
            f("summon minecraft:pig %d -60 %d", 2, 10),
            f("summon minecraft:chicken %d -60 %d", -8, -8)
        );
        this.shot(
            160,
            1.0F,
            then(cmds("kill @e[type=!player,type=!librabeyblade:stadium]"), decor),
            orbit(60.0, -60.0, 0.0, 18.0, 7.0, 150.0, 0.18),
            "Stadyumun dışında: özel hamleler dünyayı etkiliyor|Krater · kasırga · şok dalgası — bloklar sonra kendini onarır"
        );
        this.shot(
            24,
            1.0F,
            cmds(f("summon librabeyblade:pegasus %d -59.7 %d {Tags:[\"a\"]}", -3, 1), f("summon librabeyblade:common %d -59.7 %d {Variant:2}", 2, 0)),
            fixed(66.0, -57.0, 12.0, 60.0, -60.0, 0.0),
            "Storm Pegasus — Pegasus Yıldız Patlama Saldırısı!",
            (Object[])sub(8, s -> each(s, b -> b.debugForceAbility(3)))
        );
        this.shot(12, 1.0F, s -> {
        }, watch(ModEntities.PEGASUS, 64.0, -56.0, 14.0), "Gökyüzüne fırlar…");
        this.shot(18, 1.0F, s -> {
        }, watch(ModEntities.PEGASUS, 54.0, -30.0, 8.0), "…Pegasus kanatlarını açar…");
        this.shot(16, 0.4F, s -> {
        }, fixed(65.0, -56.5, 11.0, 61.0, -57.0, 0.0), "…ve kuyruklu yıldız gibi dalar!");
        this.shot(70, 1.0F, s -> {
        }, orbit(61.0, -60.0, 0.0, 11.0, 6.0, 20.0, 0.25), "Krater + şok dalgası: çiçekler yatar, cam kırılır");
        this.shot(
            130,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                f("summon librabeyblade:pegasus %d -59.7 %d {Tags:[\"a\"]}", -10, -2),
                f("summon librabeyblade:common %d -59.7 %d {Variant:4}", -6, -3)
            ),
            fixed(52.0, -55.0, 15.0, 54.0, -55.0, -3.0),
            "Storm Pegasus — Fırtına Getirici",
            (Object[])sub(14, s -> each(s, b -> b.debugForceAbility(2)))
        );
        this.shot(
            110,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                f("summon librabeyblade:libra %d -59.7 %d {Tags:[\"a\"]}", 10, 6),
                f("summon librabeyblade:common %d -59.7 %d {Variant:5}", 13, 4)
            ),
            fixed(70.0, -55.0, 19.0, 70.0, -57.0, 6.0),
            "Flame Libra — Cehennem Patlaması: zemin kuma döner",
            (Object[])sub(14, s -> each(s, b -> b.debugForceAbility(3)))
        );
        this.shot(
            130,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                f("summon librabeyblade:ldrago %d -59.7 %d {Tags:[\"a\"]}", -12, 12),
                f("summon librabeyblade:common %d -59.7 %d {Variant:1}", -9, 13)
            ),
            watch(ModEntities.LDRAGO, 56.0, -53.0, 24.0),
            "L-Drago — Ejderha İmparatoru Yüksekten Dalış: yanan krater",
            (Object[])sub(14, s -> each(s, b -> b.debugForceAbility(3)))
        );
        this.shot(
            240,
            1.0F,
            cmds(
                "kill @e[type=!player,type=!librabeyblade:stadium]",
                f("summon librabeyblade:leone %d -59.7 %d {Tags:[\"a\"]}", 0, -6),
                f("summon librabeyblade:common %d -59.7 %d {Variant:6}", 4, -3),
                f("summon minecraft:sheep %d -60 %d", 2, -8)
            ),
            fixed(61.0, -54.0, 18.0, 60.0, -54.0, -6.0),
            "Rock Leone — Kral Aslan Dev Kasırga",
            (Object[])sub(14, s -> each(s, b -> b.debugForceAbility(6)))
        );
        this.shot(
            80,
            1.0F,
            cmds("kill @e[type=!player,type=!librabeyblade:stadium]", "weather clear"),
            orbit(60.0, -60.0, 0.0, 22.0, 12.0, 330.0, 0.15),
            "Savaş bitti…"
        );
        this.shot(760, 12.0F, s -> {
        }, orbit(60.0, -60.0, 0.0, 22.0, 12.0, 342.0, 0.06), "…ve zemin kendini onarıyor (hızlandırılmış)");
    }

    private static String f(String fmt, int dx, int dz) {
        return String.format(Locale.ROOT, fmt, 60 + dx, 0 + dz);
    }

    private static String f(String fmt, int x0, int z0, int x1, int z1) {
        return String.format(Locale.ROOT, fmt, 60 + x0, 0 + z0, 60 + x1, 0 + z1);
    }

    private void capAt(int shot, int atTick, String text) {
        VideoDirector.Shot s = this.shots.get(shot < 0 ? this.shots.size() - 1 : shot);
        s.subs().add(new Object[]{atTick, text});
    }

    private static void each(MinecraftServer s, Consumer<BeybladeEntity> c) {
        for (BeybladeEntity e : s.overworld().getEntitiesOfClass(BeybladeEntity.class, new AABB(-60.0, -80.0, -60.0, 120.0, 40.0, 60.0))) {
            if (e.getTags().contains("a") || e.getType() == ModEntities.EAGLE.get() || e.getType() == ModEntities.LIBRA.get()) {
                c.accept(e);
            }
        }
    }

    @SubscribeEvent
    public void onSound(PlayLevelSoundEvent e) {
        if (!e.getLevel().isClientSide() && this.shotIndex >= 0 && !this.done) {
            Vec3 p = null;
            if (e instanceof AtPosition ap) {
                p = ap.getPosition();
            } else if (e instanceof AtEntity ae) {
                p = ae.getEntity().position();
            }

            if (p != null && e.getSound() != null) {
                String id = ((SoundEvent)e.getSound().value()).getLocation().toString();
                this.sounds
                    .add(
                        String.format(
                            Locale.ROOT, "%d,%s,%.2f,%.2f,%.2f,%.3f,%.3f", e.getLevel().getGameTime(), id, p.x, p.y, p.z, e.getNewVolume(), e.getNewPitch()
                        )
                    );
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            this.tick++;
            mc.options.pauseOnLostFocus = false;
            if (mc.getOverlay() == null) {
                if (!this.worldRequested && this.tick > 40 && mc.level == null) {
                    this.worldRequested = true;
                    LevelSettings settings = new LevelSettings(
                        "lvideo", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT
                    );
                    VClient.createTestWorld(mc, "lvideo", settings, new WorldOptions(7L, false, false), true);
                } else if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null) {
                    if (mc.screen != null) {
                        mc.setScreen(null);
                    }

                    mc.options.hideGui = true;
                    if (this.readyTick < 0) {
                        this.readyTick = this.tick;
                        cmds(
                                "gamerule doDaylightCycle false",
                                "gamerule doWeatherCycle false",
                                "gamerule doMobSpawning false",
                                "time set 6000",
                                "weather clear",
                                "difficulty peaceful",
                                "gamemode spectator @a",
                                "kill @e[type=!player]",
                                "summon librabeyblade:stadium 0.5 -60 -14.5",
                                "tp @a 0.5 -50 0"
                            )
                            .accept(mc.getSingleplayerServer());
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onRender(RenderTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && this.readyTick >= 0 && this.tick - this.readyTick >= 120 && !this.done) {
            float partial = VClient.partialTick();
            double gt = (double)mc.level.getGameTime() + (double)partial;
            if (event.phase == Phase.START) {
                if (this.shotIndex < 0 || gt - this.shotStartGt >= (double)this.shots.get(this.shotIndex).ticks()) {
                    this.nextShot(mc, gt);
                    if (this.done) {
                        return;
                    }
                }

                VideoDirector.Shot s = this.shots.get(this.shotIndex);
                double st = gt - this.shotStartGt;

                for (Object[] sub : s.subs()) {
                    int at = (Integer)sub[0];
                    if (sub.length == 2 && st >= (double)at && !(sub[1] instanceof Boolean)) {
                        if (sub[1] instanceof String text) {
                            this.caption(text);
                        } else {
                            Consumer<MinecraftServer> a = (Consumer<MinecraftServer>)sub[1];
                            MinecraftServer srv = mc.getSingleplayerServer();
                            srv.execute(() -> a.accept(srv));
                        }

                        sub[1] = Boolean.TRUE;
                    }
                }

                VideoDirector.BeyRigView v = new VideoDirector.BeyRigView();
                v.partial = partial;

                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e instanceof BeybladeEntity b) {
                        v.beys.add(b);
                    }
                }

                double[] c = s.cam().at(v, st);
                Player p = mc.player;
                double eye = (double)p.getEyeHeight();
                p.setPos(c[0], c[1] - eye, c[2]);
                p.xo = p.xOld = c[0];
                p.yo = p.yOld = c[1] - eye;
                p.zo = p.zOld = c[2];
                p.setYRot((float)c[3]);
                p.setXRot((float)c[4]);
                p.yRotO = (float)c[3];
                p.xRotO = (float)c[4];
                p.setYHeadRot((float)c[3]);
                p.yHeadRotO = (float)c[3];
                p.setDeltaMovement(Vec3.ZERO);
                if (this.lastGt >= 0.0 && gt > this.lastGt) {
                    this.videoTime = this.videoTime + (gt - this.lastGt) / 20.0 / (double)s.slow();
                }

                this.lastGt = gt;
                double hum = 0.0;

                for (BeybladeEntity b : v.beys) {
                    if (b.getState() == 0) {
                        double d = Math.sqrt(b.distanceToSqr(c[0], c[1], c[2]));
                        hum += (double)b.spinRatio() * Math.max(0.0, 1.0 - d / 18.0);
                    }
                }

                if (this.videoTime - this.lastFrameVt >= 0.03323333333333333) {
                    this.humCsv.append(String.format(Locale.ROOT, "%.4f,%.3f%n", this.videoTime, hum));
                }
            } else if (event.phase == Phase.END && this.shotIndex >= 0 && (this.lastFrameVt < 0.0 || this.videoTime - this.lastFrameVt >= 0.03323333333333333)) {
                this.lastFrameVt = this.videoTime;
                this.capture(mc, gt);
            }
        }
    }

    private void nextShot(Minecraft mc, double gt) {
        this.shotIndex++;
        if (this.shotIndex >= this.shots.size()) {
            this.finish(mc);
        } else {
            VideoDirector.Shot s = this.shots.get(this.shotIndex);
            this.shotStartGt = gt;
            MinecraftServer srv = mc.getSingleplayerServer();
            float rate = BASE_RATE * s.slow();
            srv.execute(() -> {
                cmds(String.format(Locale.ROOT, "tick rate %.2f", rate)).accept(srv);
                s.start().accept(srv);
            });
            if (s.caption() != null) {
                this.caption(s.caption());
            }

            LOG.info(
                "[VIDEO] shot {} / {} at video {}s, {} frames",
                new Object[]{this.shotIndex + 1, this.shots.size(), String.format(Locale.ROOT, "%.1f", this.videoTime), this.frameNo}
            );
        }
    }

    private void caption(String text) {
        if (text.startsWith("@")) {
            text = I18n.get(text.substring(1), new Object[0]);
        }

        this.capCsv.append(String.format(Locale.ROOT, "%.3f\t%s%n", this.videoTime, text));
    }

    private File dir(Minecraft mc) {
        if (this.dir == null) {
            this.dir = new File(mc.gameDirectory, "video");
            new File(this.dir, "frames").mkdirs();
        }

        return this.dir;
    }

    private void capture(Minecraft mc, double gt) {
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        String name = String.format("f_%06d.jpg", this.frameNo++);
        Player p = mc.player;
        this.framesCsv.append(String.format(Locale.ROOT, "%.4f,%.3f,%.2f,%.2f,%.2f%n", this.videoTime, gt, p.getX(), p.getEyeY(), p.getZ()));
        File out = new File(new File(this.dir(mc), "frames"), name);
        this.writer.submit(() -> {
            try {
                BufferedImage bi = new BufferedImage(img.getWidth(), img.getHeight(), 1);

                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        int abgr = img.getPixelRGBA(x, y);
                        bi.setRGB(x, y, (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF);
                    }
                }

                ImageWriter w = ImageIO.getImageWritersByFormatName("jpg").next();
                ImageWriteParam prm = w.getDefaultWriteParam();
                prm.setCompressionMode(2);
                prm.setCompressionQuality(0.93F);

                try (ImageOutputStream os = ImageIO.createImageOutputStream(out)) {
                    w.setOutput(os);
                    w.write(null, new IIOImage(bi, null, null), prm);
                }

                w.dispose();
            } catch (Exception var15) {
                LOG.error("[VIDEO] frame write failed", var15);
            } finally {
                img.close();
            }
        });
    }

    private void finish(Minecraft mc) {
        this.done = true;

        try {
            File d = this.dir(mc);
            this.writer.shutdown();
            this.writer.awaitTermination(5L, TimeUnit.MINUTES);
            Files.writeString(new File(d, "frames.csv").toPath(), this.framesCsv.toString());
            Files.writeString(new File(d, "hum.csv").toPath(), this.humCsv.toString());
            Files.writeString(new File(d, "captions.tsv").toPath(), this.capCsv.toString() + String.format(Locale.ROOT, "%.3f\t%n", this.videoTime));
            synchronized (this.sounds) {
                Files.writeString(new File(d, "sounds.csv").toPath(), "gt,id,x,y,z,vol,pitch\n" + String.join("\n", this.sounds) + "\n");
            }

            LOG.info("[VIDEO] done: {} frames, {}s", this.frameNo, String.format(Locale.ROOT, "%.1f", this.videoTime));
        } catch (Exception var6) {
            LOG.error("[VIDEO] finish failed", var6);
        }

        mc.stop();
    }

    private VideoDirector() {
        if ("short".equals(System.getProperty("libra.video.script"))) {
            this.shortScript();
        } else if ("updates".equals(System.getProperty("libra.video.script"))) {
            this.updatesScript();
        } else {
            this.fight = true;
            this.shot(
                300,
                1.0F,
                then(
                    cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                    s -> {
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                            new ItemStack((ItemLike)ModItems.PEGASUS.get()),
                            -2.5,
                            -14.5,
                            new Vec3(0.0, 0.0, 0.35),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(),
                            new ItemStack((ItemLike)ModItems.LDRAGO.get()),
                            3.5,
                            -14.5,
                            new Vec3(0.0, 0.0, -0.35),
                            false
                        );
                    }
                ),
                orbit(0.5, -59.6, -14.5, 15.0, 7.5, 200.0, 0.12),
                "BEYBLADE METAL FIGHT 2.1|Özel hamleler dünyayı etkiliyor · Forge 1.20.1 & 1.21.1"
            );
            String[] kinds = new String[]{"leone", "eagle", "ldrago", "pegasus", "beffal", "variares", "libra", "tempo"};
            String[] names = new String[]{
                "Rock Leone 145WB",
                "Earth Eagle 145WD",
                "Meteo L-Drago",
                "Storm Pegasus 105RF",
                "Evil Befall UW145EWD",
                "Variares D:D",
                "Flame Libra T125ES",
                "Twisted Tempo 145WD"
            };
            List<String> lineup = new ArrayList<>();

            for (int i = 0; i < kinds.length; i++) {
                lineup.add(
                    String.format(
                        Locale.ROOT, "summon librabeyblade:%s %.2f %.2f %.2f {Frozen:1b}", kinds[i], -6.2 + 1.8 * (double)i, -59.300000000000004, -14.5
                    )
                );
            }

            List<String> lc = new ArrayList<>();
            lc.add("kill @e[type=!player,type=!librabeyblade:stadium]");
            lc.addAll(lineup);
            this.shot(440, 1.0F, cmds(lc.toArray(new String[0])), (v, t) -> {
                double x = -7.4 + 14.8 * Math.min(1.0, t / 440.0);
                return look(x, -58.6, -12.2, x + 0.2, -59.4, -14.5);
            }, "Kadro: 8 Metal Fight beyi");

            for (int i = 0; i < kinds.length; i++) {
                this.capAt(-1, 20 + i * 52, names[i]);
            }

            this.shot(
                420,
                1.0F,
                then(
                    cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                    s -> {
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                            custom((Item)ModItems.PEGASUS.get(), "track_df145", "tip_rs"),
                            -0.8,
                            -14.5,
                            Vec3.ZERO,
                            true
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LIBRA.get(),
                            custom((Item)ModItems.LIBRA.get(), "track_ad145", "tip_bd"),
                            0.5,
                            -14.5,
                            Vec3.ZERO,
                            true
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(),
                            custom((Item)ModItems.LEONE.get(), "track_lw160", "tip_rb"),
                            1.8,
                            -14.5,
                            Vec3.ZERO,
                            true
                        );
                    }
                ),
                (v, t) -> {
                    double a = Math.toRadians(-35.0 + 70.0 * t / 420.0);
                    return look(0.5 + Math.sin(a) * 3.0, -59.25, -14.5 + Math.cos(a) * 3.0, 0.5, -59.35, -14.5);
                },
                "Yeni parçalar: 14 Performance Tip · 9 Spin Track"
            );
            this.capAt(-1, 30, "DF145 + RS (Lastik Sivri)");
            this.capAt(-1, 160, "AD145 + B:D (Rulman Sürüş) — uç gövdeden yavaş döner");
            this.capAt(-1, 290, "LW160 + RB (Lastik Top)");
            this.fight = true;
            this.shot(
                800,
                1.0F,
                then(
                    cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                    s -> {
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                            new ItemStack((ItemLike)ModItems.PEGASUS.get()),
                            -5.5,
                            -16.5,
                            new Vec3(0.45, 0.25, 0.1),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(),
                            new ItemStack((ItemLike)ModItems.LDRAGO.get()),
                            6.5,
                            -12.5,
                            new Vec3(-0.45, 0.25, -0.1),
                            false
                        );
                    }
                ),
                this.follow(5.0, 2.6, 160.0, 0.18),
                "Storm Pegasus (RF lastik uç) vs Meteo L-Drago (sola dönüş)"
            );
            this.capAt(-1, 260, "Lastik uç zemini kavrar: çiçek deseninde hızlı saldırı");
            this.capAt(-1, 520, "Her vuruş: GeckoLib geri tepme + parça titremesi");
            Object[][] sp = new Object[][]{
                {"eagle", ModEntities.EAGLE, 3}, {"variares", ModEntities.VARIARES, 5}, {"beffal", ModEntities.BEFFAL, 3}, {"tempo", ModEntities.TEMPO, 1}
            };

            for (int i = 0; i < sp.length; i++) {
                String kind = (String)sp[i][0];
                Supplier<?> type = (Supplier<?>)sp[i][1];
                int ab = (Integer)sp[i][2];
                String abilityKey = "ability.librabeyblade." + (kind.equals("libra") ? ab + "" : kind + "." + ab);
                this.shot(
                    250,
                    1.0F,
                    cmds(
                        "kill @e[type=!player,type=!librabeyblade:stadium]",
                        String.format(Locale.ROOT, "summon librabeyblade:%s %.2f %.2f %.2f {Tags:[\"a\"]}", kind, -1.0, -59.300000000000004, -13.5),
                        String.format(Locale.ROOT, "summon librabeyblade:common %.2f %.2f %.2f {Variant:%d}", 3.0, -59.300000000000004, -16.0, i),
                        String.format(Locale.ROOT, "summon librabeyblade:common %.2f %.2f %.2f {Variant:%d}", -3.0, -59.300000000000004, -17.0, i + 3)
                    ),
                    track(type, 4.2, 2.2, 140.0 + 45.0 * (double)i, 0.22),
                    "@" + abilityKey,
                    (Object[])sub(30, s -> each(s, b -> b.debugForceAbility(ab)))
                );
            }

            this.outdoor();
            this.shot(
                560,
                1.0F,
                then(
                    cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                    s -> {
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                            custom((Item)ModItems.PEGASUS.get(), "track_105", "tip_rf"),
                            -4.5,
                            -14.5,
                            new Vec3(0.3, 0.2, 0.25),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LIBRA.get(),
                            custom((Item)ModItems.LIBRA.get(), "track_145", "tip_es"),
                            1.0,
                            -14.2,
                            new Vec3(0.0, 0.2, 0.0),
                            false
                        );
                    }
                ),
                orbit(0.5, -59.6, -14.5, 8.5, 5.0, 30.0, 0.1),
                "Lastik düz (RF) saldırır · Sonsuz sivri (ES) merkezde dayanır"
            );
            this.capAt(-1, 300, "Lastik yavaşladıkça aşınır, sivri uç dönüşünü korur");
            this.shot(
                50,
                1.0F,
                cmds(
                    "kill @e[type=!player,type=!librabeyblade:stadium]",
                    String.format(Locale.ROOT, "summon librabeyblade:eagle %.2f %.2f %.2f", 0.5, -59.300000000000004, -14.5)
                ),
                orbit(0.5, -59.6, -14.5, 2.0, 0.9, 20.0, 0.4),
                "BURST FINISH!"
            );
            this.shot(
                70,
                0.3F,
                s -> each(s, BeybladeEntity::debugBurst),
                orbit(0.5, -59.6, -14.5, 2.0, 0.9, 40.0, 0.4),
                "BURST FINISH!|Face Bolt · Energy Ring · Fusion Wheel · Spin Track · Performance Tip"
            );
            this.shot(
                50,
                1.0F,
                cmds(
                    "kill @e[type=!player,type=!librabeyblade:stadium]",
                    String.format(Locale.ROOT, "summon librabeyblade:libra %.2f %.2f %.2f", 0.5, -59.300000000000004, -14.5)
                ),
                orbit(0.5, -59.6, -14.5, 2.2, 0.7, 100.0, 0.3),
                "Sleep-out"
            );
            this.shot(
                80,
                0.5F,
                s -> each(s, BeybladeEntity::debugSleepOut),
                orbit(0.5, -59.6, -14.5, 2.2, 0.7, 115.0, 0.3),
                "Sleep-out: dengesini kaybeder, yan yatar"
            );
            this.fight = true;
            this.shot(
                1250,
                1.0F,
                then(
                    cmds("kill @e[type=!player,type=!librabeyblade:stadium]"),
                    s -> {
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.PEGASUS.get(),
                            new ItemStack((ItemLike)ModItems.PEGASUS.get()),
                            -5.5,
                            -14.5,
                            new Vec3(0.35, 0.2, 0.2),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LDRAGO.get(),
                            new ItemStack((ItemLike)ModItems.LDRAGO.get()),
                            6.5,
                            -14.5,
                            new Vec3(-0.35, 0.2, -0.2),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.LEONE.get(),
                            custom((Item)ModItems.LEONE.get(), "track_ad145", "tip_rdf"),
                            0.5,
                            -20.5,
                            new Vec3(0.2, 0.2, 0.35),
                            false
                        );
                        place(
                            s,
                            (EntityType<? extends BeybladeEntity>)ModEntities.VARIARES.get(),
                            custom((Item)ModItems.VARIARES.get(), "track_c145", "tip_lrf"),
                            0.5,
                            -8.5,
                            new Vec3(-0.2, 0.2, -0.35),
                            false
                        );
                    }
                ),
                this.follow(7.0, 4.0, 0.0, 0.12),
                "Battle Royale: Pegasus · L-Drago · Leone (RDF) · Variares (LRF)"
            );
            this.capAt(-1, 400, "");
            this.shot(240, 1.0F, s -> {
            }, orbit(0.5, -59.6, -14.5, 16.0, 9.0, 120.0, 0.12), "Beyblade Metal Fight 2.1|Krater · kasırga · şok dalgası · kendini onaran dünya");
        }
    }

    private static final class BeyRigView {
        List<BeybladeEntity> beys = new ArrayList<>();
        float partial;
    }

    private interface CamPath {
        double[] at(VideoDirector.BeyRigView var1, double var2);
    }

    private static record Shot(int ticks, float slow, Consumer<MinecraftServer> start, VideoDirector.CamPath cam, String caption, List<Object[]> subs) {
    }
}
