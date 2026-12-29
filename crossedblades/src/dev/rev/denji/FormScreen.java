package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

final class FormScreen extends Screen {
    final Denji.State initial;
    final boolean blade;
    final boolean prism;
    final boolean orbit;
    int selected;
    Rig preview;
    static final int W = 478;
    static final int H = 244;
    float scale;
    float left;
    float top;

    static String tr(String var0, Object... var1) {
        return Component.translatable("ichi." + var0, var1).getString();
    }

    static String title(int var0) {
        if (Sung.rig(var0)) {
            return Sung.name(var0);
        } else if (Jin.is(var0)) {
            return Jin.name(var0);
        } else if (Luffy.is(var0)) {
            return Luffy.name(var0);
        } else {
            return Mirror.is(var0) ? Mirror.title(var0) : (Ichigo.is(var0) ? Ichigo.name(var0) : tr("denji." + var0));
        }
    }

    static String label(int var0, Denji.Move var1) {
        if (Sung.is(var0)) {
            return Sung.label(var0, var1);
        } else if (Jin.is(var0)) {
            return Jin.label(var0, var1);
        } else if (Luffy.is(var0)) {
            return Luffy.label(var0, var1);
        } else if (Nine.is(var0)) {
            String var2 = var1.dodge() ? "dodge" : var1.clip;

            return tr("orbit." + var2 + switch (var1) {
                case WAVE, BURST, SIGNATURE, ULTIMATE, CROSS, GRIP -> "." + var0;
                default -> "";
            });
        } else if (Mirror.is(var0)) {
            return tr(
                "mirror."
                    + (var1.dodge() ? "dodge" : var1.clip)
                    + (var1 != Denji.Move.WAVE && var1 != Denji.Move.BURST && var1 != Denji.Move.ULTIMATE ? "" : "." + var0)
            );
        } else if (!Ichigo.is(var0)) {
            return tr("saw." + (var1.dodge() ? "dodge" : var1.clip));
        } else if (var1 == Denji.Move.WAVE && var0 <= 12) {
            return tr("shortwave");
        } else if (var1 == Denji.Move.WAVE && var0 == 19) {
            return tr("greenwave");
        } else if (var1 == Denji.Move.BURST && var0 == 11) {
            return tr("pulse.11");
        } else if (var1 == Denji.Move.SIGNATURE) {
            return tr("art." + var0);
        } else if (var1 == Denji.Move.BURST && var0 >= 12) {
            return tr("pulse." + var0);
        } else if (var1 == Denji.Move.DASH && var0 >= 12) {
            return "Shunpo";
        } else if (var1 == Denji.Move.WAVE && var0 >= 14 && var0 <= 18) {
            return tr("black");
        } else if (var1 == Denji.Move.CERO && var0 >= 22) {
            return "Gran Rey Cero";
        } else {
            return var1 == Denji.Move.ULTIMATE && var0 >= 23 ? "Getsuga Tensho EX" : tr(var1.dodge() ? "dodge" : var1.clip);
        }
    }

    static void text(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, int var6) {
        float var7 = Math.min(1.0F, (float)var6 / (float)Math.max(1, var1.width(var2)));
        PoseStack var8 = var0.pose();
        var8.pushPose();
        var8.translate((float)var3, (float)var4 + (1.0F - var7) * 4.0F, 0.0F);
        var8.scale(var7, var7, 1.0F);
        var0.drawString(var1, var2, 0, 0, var5, false);
        var8.popPose();
    }

    FormScreen(Denji.State var1) {
        super(Component.translatable("ichi.forms"));
        this.initial = var1;
        this.selected = var1.form();
        this.blade = Ichigo.is(this.selected);
        this.prism = Mirror.is(this.selected);
        this.orbit = Nine.is(this.selected);
    }

    boolean validFor(Player var1) {
        return var1.isAlive() && !var1.isSpectator() && Client.inFamily(this.initial.form());
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void init() {
        this.scale = Math.min(1.32F, Math.min(((float)this.width - 14.0F) / 478.0F, ((float)this.height - 14.0F) / 281.0F));
        this.left = ((float)this.width - 478.0F * this.scale) * 0.5F;
        this.top = ((float)this.height - 281.0F * this.scale) * 0.5F;
    }

    int hit(double var1, double var3) {
        if (Sung.is(this.selected)) {
            return SungView.hit(this, var1, var3);
        } else if (Jin.is(this.selected)) {
            return JinView.hit(this, var1, var3);
        } else if (Luffy.is(this.selected)) {
            return LuffyView.hit(this, var1, var3);
        } else {
            double var5 = (var1 - (double)this.left) / (double)this.scale - 9.0;
            double var7 = (var3 - (double)this.top) / (double)this.scale - 37.0;
            if (this.orbit) {
                return !(var5 < 0.0) && !(var5 >= 135.0) && !(var7 < 0.0) && !(var7 >= 171.0) && !(var7 % 19.0 > 17.0) ? 41 + (int)(var7 / 19.0) : -1;
            } else if (var5 < 0.0 || var7 < 0.0 || var5 >= 278.0 || var7 >= 175.0 || var5 % 139.0 > 135.0 || var7 % 25.0 > 22.0) {
                return -1;
            } else if (this.blade) {
                return 11 + (int)(var5 / 139.0) * 7 + (int)(var7 / 25.0);
            } else {
                return !(var5 >= 139.0) && !(var7 >= 75.0) ? (this.prism ? 31 : 1) + (int)(var7 / 25.0) : -1;
            }
        }
    }

    boolean locked(int f) {
        return this.initial.mastery() < Trials.required(f);
    }

    boolean ready(int var1) {
        return !this.locked(var1)
            && (this.blade || this.prism || this.orbit || var1 < 3 || this.initial.form() == 3 || this.initial.form() == 2 && this.initial.drive() >= 50);
    }

    static void lock(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 6, y + 1, -4610966);
        g.fill(x + 1, y, x + 2, y + 3, -4610966);
        g.fill(x + 5, y, x + 6, y + 3, -4610966);
        g.fill(x, y + 3, x + 7, y + 8, -2572166);
        g.fill(x + 3, y + 4, x + 4, y + 6, -12963294);
    }

    private void trial(GuiGraphics g) {
        Trials.Note n = Trials.Note.mine;
        PoseStack s = g.pose();
        s.pushPose();
        s.translate(this.left, this.top, 200.0F);
        s.scale(this.scale, this.scale, 1.0F);
        g.fill(0, 247, 478, 281, -200273127);
        g.fill(0, 247, 2, 281, -2572166);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isCreative()) {
            text(g, this.font, tr2("trial.creative"), 10, 260, -4669236, 460);
        } else if (n.form() != 0 && Trials.family(n.form()) == Trials.family(this.initial.form())) {
            text(g, this.font, Component.translatable("trial.next", new Object[]{Trials.heading(n.form())}).getString(), 10, 251, -2572166, 150);
            text(g, this.font, tr2("trial.story." + n.form()), 166, 251, -6642508, 304);
            List<Component> l = n.lines();
            int[] need = Trials.needs(n.form());
            int w = 462 / Math.max(1, l.size());

            for (int i = 0; i < l.size(); i++) {
                int x = 10 + i * w;
                int have = i < n.steps().length ? n.steps()[i] : 0;
                text(g, this.font, l.get(i).getString(), x, 264, have >= need[i] ? -7937910 : -1117448, w - 8);
                g.fill(x, 275, x + w - 8, 277, -13880512);
                g.fill(x, 275, x + (w - 8) * have / Math.max(1, need[i]), 277, have >= need[i] ? -7937910 : -2572166);
            }
        } else {
            text(g, this.font, tr2("trial.none"), 10, 260, -4669236, 460);
        }

        s.popPose();
    }

    private static String tr2(String k) {
        return Component.translatable(k).getString();
    }

    void select(int var1) {
        if (Sung.is(this.selected)) {
            SungView.select(this, var1);
        } else if (Jin.is(this.selected)) {
            JinView.select(this, var1);
        } else if (Luffy.is(this.selected)) {
            LuffyView.select(this, var1);
        } else {
            if (this.ready(var1) || this.locked(var1)) {
                if (var1 != this.initial.form()) {
                    Denji.Key var2 = this.orbit
                        ? Denji.Key.valueOf("ORBIT_" + var1)
                        : (
                            this.prism
                                ? Denji.Key.valueOf("PRISM_" + var1)
                                : (
                                    this.blade
                                        ? Denji.Key.valueOf("FORM_" + var1)
                                        : (var1 == 1 ? Denji.Key.HUMAN : (var1 == 2 ? Denji.Key.HYBRID : Denji.Key.AWAKEN))
                                )
                        );
                    Denji.NET.sendToServer(new Denji.Input(var2));
                }

                this.onClose();
            }
        }
    }

    public boolean mouseClicked(double var1, double var3, int var5) {
        if (var5 == 0 && GarouView.turned(this, var1, var3)) {
            return true;
        } else {
            int var6 = this.hit(var1, var3);
            if (var5 == 0 && var6 > 0) {
                this.selected = var6;
                this.select(var6);
                return true;
            } else {
                return super.mouseClicked(var1, var3, var5);
            }
        }
    }

    public boolean keyPressed(int var1, int var2, int var3) {
        if (SungView.arrow(this, var1)) {
            return true;
        } else if (JinView.arrow(this, var1)) {
            return true;
        } else if (LuffyView.arrow(this, var1)) {
            return true;
        } else if (var1 == 257 || var1 == 335) {
            this.select(this.selected);
            return true;
        } else if (var1 != 264 && var1 != 265 && var1 != 262 && var1 != 263) {
            return super.keyPressed(var1, var2, var3);
        } else {
            int var4 = var1 == 265 ? -1 : (var1 == 264 ? 1 : 7);
            this.selected = this.orbit
                ? 41 + Math.floorMod(this.selected - 41 + (var1 != 265 && var1 != 263 ? 1 : -1), 9)
                : (
                    this.blade
                        ? 11 + Math.floorMod(this.selected - 11 + var4, 14)
                        : (this.prism ? 31 : 1) + Math.floorMod(this.selected - (this.prism ? 31 : 1) + (var1 != 265 && var1 != 263 ? 1 : -1), 3)
                );
            return true;
        }
    }

    public void mouseMoved(double var1, double var3) {
        int var5 = this.hit(var1, var3);
        if (var5 != -1) {
            this.selected = var5;
        }
    }

    public void render(GuiGraphics var1, int var2, int var3, float var4) {
        this.panel(var1, var2, var3, var4);
        this.trial(var1);
    }

    private void panel(GuiGraphics var1, int var2, int var3, float var4) {
        if (Sung.is(this.selected)) {
            SungView.menu(this, var1, var4);
        } else if (Jin.is(this.selected)) {
            JinView.menu(this, var1, var4);
        } else if (Luffy.is(this.selected)) {
            LuffyView.menu(this, var1, var4);
        } else {
            if (this.minecraft != null && this.minecraft.player != null) {
                int var5 = this.selected == 3 ? 16725581 : Ichigo.color(this.selected);
                int var6 = 0xFF000000 | var5;
                var1.fillGradient(0, 0, this.width, this.height, -1828584181, -670626789);
                PoseStack var7 = var1.pose();
                var7.pushPose();
                var7.translate(this.left, this.top, 0.0F);
                var7.scale(this.scale, this.scale, 1.0F);
                var1.fill(-2, -2, 480, 246, -587070457);
                var1.fill(0, 0, 478, 244, -133361640);
                var1.fill(0, 0, 2, 244, var6);
                var1.fillGradient(291, 0, 478, 244, 1207959552 | var5, 1074203150);
                text(
                    var1,
                    this.font,
                    (this.orbit ? tr("orbit.header") : (this.prism ? tr("mirror.header") : (this.blade ? "ICHIGO" : "DENJI"))) + "  /  " + tr("forms"),
                    12,
                    12,
                    -788737,
                    168
                );
                int all = Trials.top(Trials.family(this.initial.form())) + 1;
                int had = Math.min(all, this.initial.mastery() + 1);
                String var8 = Component.translatable("trial.count", new Object[]{had, all}).getString();
                var1.drawString(this.font, var8, 281 - this.font.width(var8), 12, var6, false);
                var1.fill(11, 27, 282, 29, -13617335);
                var1.fill(11, 27, 11 + 271 * had / all, 29, var6);

                for (int var9 = 0; var9 < (this.orbit ? 9 : (this.blade ? 14 : 3)); var9++) {
                    int var10 = this.orbit ? 9 : 9 + 139 * (var9 / 7);
                    int var11 = 37 + (this.orbit ? var9 * 19 : var9 % 7 * 25);
                    int var12 = (this.orbit ? 41 : (this.prism ? 31 : (this.blade ? 11 : 1))) + var9;
                    int var13 = var12 == 3 ? 16725581 : Ichigo.color(var12);
                    boolean var14 = this.selected == var12;
                    boolean var15 = this.ready(var12);
                    int var16 = this.orbit ? 17 : 22;
                    int var17 = var11 + (this.orbit ? 4 : 7);
                    var1.fill(var10, var11, var10 + 135, var11 + var16, var14 ? 1375731712 | var13 : (var15 ? -14867150 : -15394525));
                    var1.fill(var10, var11, var10 + (var14 ? 3 : 2), var11 + var16, !var15 && !var14 ? -12367789 : 0xFF000000 | var13);
                    if (var14) {
                        var1.fill(var10, var11 + var16 - 1, var10 + 135, var11 + var16, var6);
                    }

                    var1.drawString(
                        this.font, String.valueOf(this.orbit ? var12 - 40 : var12), var10 + 7, var17, var15 ? 0xFF000000 | var13 : -10129792, false
                    );
                    text(var1, this.font, title(var12), var10 + 23, var17, !var15 && !var14 ? -5853246 : -591617, 83);
                    if (!var15) {
                        if (this.locked(var12)) {
                            lock(var1, var10 + 122, var17);
                        } else {
                            var1.drawString(this.font, "50", var10 + 111, var17, -4602668, false);
                        }
                    } else if (var12 == this.initial.form()) {
                        var1.fill(var10 + 121, var17 + 2, var10 + 127, var17 + 8, var6);
                    }
                }

                if (!this.blade) {
                    for (int var19 = 0; var19 < CombatBar.SIZE; var19++) {
                        int var21 = 151;
                        int var23 = 37 + var19 * 15;
                        Denji.Move var25 = CombatBar.skill(this.selected == 1 ? 2 : this.selected, var19);
                        var1.fill(var21, var23, 284, var23 + 13, -1928851689);
                        text(var1, this.font, Client.name(CombatBar.key(var19)), var21 + 4, var23 + 3, var6, 21);
                        text(var1, this.font, label(this.selected, var25), var21 + 29, var23 + 3, -2367256, 100);
                    }

                    if (!this.orbit) {
                        text(var1, this.font, this.prism ? tr("mirror.header") : tr("denji.how"), 12, 123, var6, 128);
                        text(var1, this.font, Client.name(Denji.Key.START) + "   " + tr("shift"), 12, 141, -2301457, 128);
                        text(var1, this.font, "Shift + " + Client.name(Denji.Key.START) + "   " + tr("prev"), 12, 158, -2301457, 128);
                        text(var1, this.font, this.prism ? "" : tr("denji.apex"), 12, 181, -17799, 128);
                    }
                }

                String var20 = this.ready(this.selected)
                    ? tr("choose")
                    : (
                        this.locked(this.selected)
                            ? tr2("trial.shut")
                            : (this.initial.form() == 1 ? Component.translatable("relic.hybrid_first").getString() : tr("denji.charge"))
                    );
                text(var1, this.font, var20, 12, 216, this.ready(this.selected) ? -3944739 : -17799, 270);
                text(var1, this.font, (this.blade ? Client.name(Denji.Key.SIGNATURE) + "  " : "") + tr("tip." + this.selected), 12, 230, var6, 270);
                var1.drawCenteredString(this.font, title(this.selected), 384, 12, -854017);
                var1.fill(337, 179, 431, 180, 1996488704 | var5);
                var1.fill(356, 180, 412, 181, 1157627904 | var5);
                var1.flush();
                var1.enableScissor(
                    Mth.floor(this.left + 292.0F * this.scale),
                    Mth.floor(this.top + 26.0F * this.scale),
                    Mth.ceil(this.left + 477.0F * this.scale),
                    Mth.ceil(this.top + 185.0F * this.scale)
                );
                if (this.preview == null || this.preview.style != Rig.styleFor(this.selected)) {
                    this.preview = new Rig(this.selected);
                    this.preview.preview = true;
                }

                var7.pushPose();
                var7.translate(382.0F, 175.0F, 110.0F);
                float var22 = !this.orbit
                    ? (this.selected == 3 ? 43.0F : (this.selected != 16 && this.selected != 24 ? 60.0F : 55.0F))
                    : (float)(this.selected != 47 && this.selected != 48 ? 54 : 40);
                var7.scale(var22, -var22, var22);
                var7.mulPose(Axis.XP.rotationDegrees(6.0F));
                var7.mulPose(Axis.YP.rotationDegrees(154.0F + Mth.sin(((float)this.minecraft.player.tickCount + var4) * 0.026F) * 11.0F));
                Lighting.setupForFlatItems();
                this.preview.render(this.minecraft.player, this.selected, "", 0.0F, var4, var7, var1.bufferSource(), 15728880);
                var1.flush();
                Lighting.setupFor3DItems();
                var7.popPose();
                var1.disableScissor();
                int var24 = 0;

                for (int var29 : new int[]{10, 3, 9}) {
                    if (this.selected == 1) {
                        text(var1, this.font, Client.name(Denji.Key.START) + "  " + tr("shift"), 311, 198, var6, 145);
                        break;
                    }

                    Denji.Move var30 = CombatBar.skill(this.selected, var29);
                    int var31 = 190 + 15 * var24++;
                    int var18 = CombatBar.cost(this.selected, var30);
                    var1.fill(305, var31, 465, var31 + 13, -1895166439);
                    text(var1, this.font, Client.name(CombatBar.key(var29)) + "  " + label(this.selected, var30), 311, var31 + 3, -723201, 123);
                    if (var18 > 0) {
                        var1.drawString(this.font, var18 + "", 444, var31 + 3, var6, false);
                    }
                }

                if (Finale.has(this.selected)) {
                    text(
                        var1,
                        this.font,
                        Client.name(Denji.Key.EXECUTION) + "  " + Component.translatable("finale.denji." + this.selected).getString(),
                        311,
                        234,
                        0xFF000000 | Finale.color(this.selected),
                        147
                    );
                }

                var7.popPose();
            }
        }
    }

    static void hud(GuiGraphics var0, Denji.State var1, int var2, int var3, int var4) {
        Font var5 = Minecraft.getInstance().font;
        int var6 = var1.form();
        int var7 = 0xFF000000 | (var6 == 3 ? 16725581 : Ichigo.color(var6));
        boolean var8 = Ichigo.is(var6) || Luffy.exclude(var6);
        int var9 = var8 ? var1.energy() : var1.blood();
        PoseStack var10 = var0.pose();
        var10.pushPose();
        float var11 = Math.min(var3 < 396 ? 0.75F : 0.88F, ((float)var4 - 48.0F) / 208.0F);
        var10.scale(var11, var11, 1.0F);
        var10.translate(9.0F, 9.0F, 0.0F);
        var0.fill(0, 0, 158, 32, -552857575);
        var0.fill(0, 0, 3, 32, var7);
        text(var0, var5, title(var6), 8, 4, -525569, 96);
        String var12 = (var8 ? "" : Component.translatable("gui.denji.blood").getString() + " ") + var9;
        text(var0, var5, var12, 152 - Math.min(47, var5.width(var12)), 4, var7, 47);
        var0.fill(8, 15, 152, 18, -13026483);
        var0.fill(8, 15, 8 + 144 * var9 / 100, 18, var7);
        boolean var13 = var1.move() == Denji.Move.TRANSFORM
            || var1.move() == Denji.Move.SHIFT
            || var1.move() == Denji.Move.AWAKEN
            || var1.move() == Denji.Move.REVERT;
        if (var13) {
            int var14 = var1.move() == Denji.Move.SHIFT ? Release.length(var1.target()) : var1.move().length;
            float var15 = Mth.clamp((float)(var1.age() + var2) / (float)var14, 0.0F, 1.0F);
            var0.fill(8, 15, 152, 18, -13026483);
            var0.fill(8, 15, 8 + (int)(144.0F * var15), 18, var7);
            text(var0, var5, tr("changing") + "   " + (int)(var15 * 100.0F) + "%", 8, 22, -657411, 145);
        } else {
            text(
                var0, var5, Client.name(Denji.Key.FORMS) + "  " + tr("forms") + "    " + Client.name(Denji.Key.START) + " " + tr("shift"), 8, 22, -3748385, 145
            );
        }

        int var21 = 34;
        if (Ichigo.armed(var6)) {
            for (int var22 = 0; var22 < CombatBar.SIZE; var22++) {
                Denji.Move var16 = CombatBar.skill(var6, var22);
                int var17 = Math.max(0, var1.delays()[var22] - var2);
                int var18 = CombatBar.cost(var6, var16);
                boolean var19 = var17 == 0 && (var8 ? var1.energy() : var1.drive()) >= var18;
                var0.fill(0, var21, 158, var21 + 12, var22 == 10 ? -433513159 : -1140060135);
                var0.fill(0, var21, 26, var21 + 12, var19 ? var7 : -13485238);
                text(var0, var5, Client.name(CombatBar.key(var22)), 3, var21 + 2, var19 ? -15658213 : -5523519, 21);
                text(var0, var5, label(var6, var16), 30, var21 + 2, var19 ? -723201 : -6050112, 104);
                if (var17 > 0) {
                    var0.fill(26, var21 + 11, 26 + Math.min(132, 132 * var17 / Math.max(1, CombatBar.cooldown(var6, var16))), var21 + 12, var7);
                    String var20 = (var17 + 19) / 20 + "s";
                    var0.drawString(var5, var20, 153 - var5.width(var20), var21 + 2, -409200, false);
                } else if (var18 > 0) {
                    String var29 = var18 + "";
                    var0.drawString(var5, var29, 153 - var5.width(var29), var21 + 2, var19 ? var7 : -1737880, false);
                }

                var21 += 13;
            }
        }

        int var23 = var1.counterTicks() - var2;
        var0.fill(0, var21, 158, var21 + 13, var23 > 0 ? -8435943 : (var1.move() == Denji.Move.GUARD ? -281849757 : -586412007));
        String var24 = var6 == 1
            ? Client.name(Denji.Key.START) + "  " + tr("shift")
            : (
                var23 > 0
                    ? Client.name(Denji.Key.SLASH) + "  " + Component.translatable("gui.denji.counter").getString()
                    : Client.name(Denji.Key.GUARD) + "  " + tr("guard") + "    " + Client.name(Denji.Key.START) + "  " + tr("shift")
            );
        text(var0, var5, var24, 6, var21 + 3, -5439, 145);
        if (var23 > 0) {
            var0.fill(0, var21 + 12, 158 * var23 / 20, var21 + 13, -8829);
        }

        if (var1.move().clip.startsWith("slash")) {
            for (int var25 = 0; var25 < 5; var25++) {
                var0.fill(2 + var25 * 31, var21 + 14, 31 + var25 * 31, var21 + 16, var25 < var1.move().clip.charAt(5) - '0' ? var7 : -12499374);
            }
        }

        if (TargetLock.key != null) {
            int var26 = var21 + 17;
            var0.fill(0, var26, 158, var26 + 12, -720693984);
            String var27 = TargetLock.key.getTranslatedKeyMessage().getString();
            String var28 = TargetLock.targetId() >= 0 ? "Shift+" + var27 + "  " + tr("cycleTarget") : var27 + "  " + tr("focusTarget");
            text(var0, var5, var28, 6, var26 + 2, -6949411, 92);
            text(var0, var5, Client.name(Denji.Key.OFF) + "  " + tr("off"), 103, var26 + 2, -2828062, 52);
        }

        var10.popPose();
    }
}
