package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.compat.BaseScreen;
import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.entity.Mode;
import com.krolasyon.shadowpet.entity.Personality;
import com.krolasyon.shadowpet.game.Abilities;
import com.krolasyon.shadowpet.net.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The small menu that opens when you right-click your shadow (or press its key). Orders go to the server. */
public class ShadowMenuScreen extends BaseScreen {
    private static final int W = 270, H = 214;
    private Button follow, stay, protect, scout, mark, vanish;
    private int left, top;

    public ShadowMenuScreen() { super(Component.translatable("shadowpet.menu.title")); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int bw = 82, bh = 20, gx = 6, y1 = top + H - 74, y2 = y1 + bh + 4;
        int x0 = left + (W - (bw * 3 + gx * 2)) / 2;
        follow = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.follow"), b -> send("follow")).bounds(x0, y1, bw, bh).build());
        stay = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.stay"), b -> send("stay")).bounds(x0 + bw + gx, y1, bw, bh).build());
        protect = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.protect"), b -> send("protect")).bounds(x0 + 2 * (bw + gx), y1, bw, bh).build());
        scout = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.scout"), b -> { send("scout"); onClose(); }).bounds(x0, y2, bw, bh).build());
        mark = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.mark"), b -> { send("mark"); onClose(); }).bounds(x0 + bw + gx, y2, bw, bh).build());
        vanish = addRenderableWidget(Button.builder(Component.translatable("shadowpet.menu.vanish"), b -> send(ClientState.hidden ? "appear" : "vanish")).bounds(x0 + 2 * (bw + gx), y2, bw, bh).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left + W / 2 - 50, top + H - 24, 100, 18).build());
        scout.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.scout.tip")));
        mark.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.mark.tip")));
        protect.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.protect.tip")));
        stay.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.stay.tip")));
        follow.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.follow.tip")));
        vanish.setTooltip(Tooltip.create(Component.translatable("shadowpet.menu.vanish.tip")));
        refresh();
    }

    private void send(String a) { Compat.sendToServer(Msg.of("cmd").s("a", a)); }

    @Override
    public void tick() {
        super.tick();
        refresh();
    }

    private void refresh() {
        if (follow == null) return;
        boolean ok = ClientState.has && ClientState.on;
        Mode m = Mode.byId(ClientState.mode);
        follow.active = ok && m != Mode.FOLLOW;
        stay.active = ok && m != Mode.STAY;
        protect.active = ok && m != Mode.PROTECT;
        boolean awake = ClientState.stage >= 2;
        scout.active = ok && awake && ClientState.present && !ClientState.hidden && ClientState.left(ClientState.cdScout) == 0;
        mark.active = ok && awake && ClientState.left(ClientState.cdMark) == 0;
        vanish.active = ok && ClientState.present;
        vanish.setMessage(Component.translatable(ClientState.hidden ? "shadowpet.menu.appear" : "shadowpet.menu.vanish"));
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mx, int my, float pt) {
        int x = left, y = top;
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF4B3168);
        g.fill(x, y, x + W, y + H, 0xE00B0812);
        g.fill(x, y, x + W, y + 22, 0xF0181020);
        Component title = ClientState.name.isEmpty() ? this.title : Component.literal(ClientState.name);
        g.drawCenteredString(font, title, x + W / 2, y + 7, 0xFFD8C8FF);
        if (!ClientState.has) {
            g.drawCenteredString(font, Component.literal("..."), x + W / 2, y + 60, 0xFF9080A0);
            return;
        }
        if (!ClientState.on) {
            g.drawCenteredString(font, Component.translatable("shadowpet.menu.off"), x + W / 2, y + 60, 0xFF9080A0);
            return;
        }
        int st = ClientState.stage;
        int ty = y + 30;
        int stageColor = st >= 3 ? 0xFFFFC857 : st == 2 ? 0xFFC9A0FF : 0xFFB8B0C8;
        g.drawString(font, Component.translatable("shadowpet.stage." + st), x + 10, ty, stageColor);
        Personality p = Personality.byId(ClientState.pers);
        int pc = 0xFF000000 | (int) (p.r * 255) << 16 | (int) (p.g * 255) << 8 | (int) (p.b * 255);
        Component pers = Component.translatable(p.key());
        g.drawString(font, pers, x + W - 10 - font.width(pers), ty, pc);
        // experience
        int bx = x + 10, by = ty + 13, bw = W - 20;
        g.fill(bx, by, bx + bw, by + 6, 0xFF221830);
        float f = ClientState.next > 0 ? Math.min(1f, (ClientState.xp - ClientState.from) / (float) Math.max(1, ClientState.next - ClientState.from)) : 1f;
        g.fill(bx, by, bx + (int) (bw * Math.max(0f, f)), by + 6, st >= 3 ? 0xFFE0A030 : 0xFF8F5BD8);
        String xpText = ClientState.next > 0 ? ClientState.xp + " / " + ClientState.next : String.valueOf(ClientState.xp);
        g.drawString(font, Component.translatable("shadowpet.menu.xp", xpText), bx, by + 9, 0xFF8A80A0);
        g.drawString(font, Component.translatable(p.key() + ".desc").withStyle(ChatFormatting.ITALIC), bx, by + 21, 0xFF9A90B0);
        // state
        MutableComponent state = Component.translatable("shadowpet.menu.mode", Component.translatable(Mode.byId(ClientState.mode).key()));
        if (ClientState.hidden) state.append(Component.literal("  ")).append(Component.translatable("shadowpet.menu.hidden"));
        else if (ClientState.dark) state.append(Component.literal("  ")).append(Component.translatable("shadowpet.menu.dark"));
        else if (ClientState.bright) state.append(Component.literal("  ")).append(Component.translatable("shadowpet.menu.bright"));
        g.drawString(font, state, bx, by + 35, 0xFFC0B8D0);
        // abilities
        int ay = by + 49;
        g.drawString(font, ability("scout", st >= 2, ClientState.cdScout), bx, ay, 0xFFB0A8C0);
        g.drawString(font, ability("mark", st >= 2, ClientState.cdMark), bx + bw / 2, ay, 0xFFB0A8C0);
        g.drawString(font, ability("grip", st >= 2 && ClientState.gripOn, ClientState.cdGrip), bx, ay + 11, 0xFFB0A8C0);
        g.drawString(font, ability("rescue", st >= 3 && ClientState.rescueOn, ClientState.cdRescue), bx + bw / 2, ay + 11, 0xFFB0A8C0);
        int ms = ClientState.markSecondsLeft();
        if (ms > 0 && minecraft != null) {
            double d = ClientState.markDistance(minecraft);
            g.drawString(font, Component.translatable("shadowpet.menu.mark_active", (int) Math.round(d), ms), bx, ay + 22, 0xFFD0A0FF);
        }
    }

    private Component ability(String key, boolean unlocked, int cd) {
        MutableComponent c = Component.translatable("shadowpet.ability." + key).append(": ");
        if (!unlocked) return c.append(Component.translatable("shadowpet.menu.locked").withStyle(ChatFormatting.DARK_GRAY));
        int left = ClientState.left(cd);
        return left > 0 ? c.append(Component.literal(Abilities.time(left)).withStyle(ChatFormatting.GOLD))
                : c.append(Component.translatable("shadowpet.menu.ready").withStyle(ChatFormatting.GREEN));
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
