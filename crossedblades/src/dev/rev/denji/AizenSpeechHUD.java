package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

final class AizenSpeechHUD {
    private static final Minecraft mc = Minecraft.getInstance();
    private static long until = -1L;
    private static long started = -200L;
    private static int lastActor = -1;
    private static int tint;
    private static String caption = "";

    AizenSpeechHUD() {
    }

    static void clear() {
        until = -1L;
        started = -200L;
        lastActor = -1;
        caption = "";
    }

    static void receive(Denji.State var0) {
        if (mc.level != null && mc.player != null) {
            if (!Nine.is(var0.form())) {
                if (lastActor == var0.entity()) {
                    clear();
                }
            } else if (var0.age() <= 1) {
                int var1 = var0.move() == Denji.Move.SHIFT ? var0.target() : var0.form();
                if (Nine.is(var1)) {
                    String var2 = switch (var0.move()) {
                        case SHIFT -> {
                            switch (var1) {
                                case 41:
                                case 42:
                                case 44:
                                case 49:
                                    yield "release";
                                case 43:
                                    yield "pressure";
                                case 45:
                                case 46:
                                case 47:
                                case 48:
                                default:
                                    yield "evolve";
                            }
                        }
                        case SIGNATURE -> {
                            switch (var1) {
                                case 41:
                                case 49:
                                    yield "hypnosis";
                                case 42:
                                    yield "counter";
                                case 43:
                                case 45:
                                case 47:
                                case 48:
                                default:
                                    yield "pressure";
                                case 44:
                                    yield "seal";
                                case 46:
                                    yield "thunder";
                            }
                        }
                        case ULTIMATE -> {
                            switch (var1) {
                                case 41:
                                case 42:
                                    yield "hypnosis";
                                case 43:
                                case 47:
                                    yield "coffin";
                                case 44:
                                    yield "rods";
                                case 45:
                                default:
                                    yield "pressure";
                                case 46:
                                    yield "twin";
                                case 48:
                                    yield "fragor";
                                case 49:
                                    yield "dragons";
                            }
                        }
                        case COUNTER -> "counter";
                        default -> "";
                    };
                    Entity var3 = mc.level.getEntity(var0.entity());
                    if (!var2.isEmpty() && var3 != null && !var3.isSilent() && !var3.isInvisibleTo(mc.player) && !(var3.distanceToSqr(mc.player) > 256.0)) {
                        long var4 = mc.level.getGameTime();
                        if (var4 < started) {
                            clear();
                        }

                        if (var4 - started >= 10L
                            && (var4 >= until || var0.move() != Denji.Move.COUNTER && (var3 == mc.player || lastActor != mc.player.getId()))
                            && (var4 >= until || !caption.equals(var2))
                            && (var4 >= until || !caption.equals("hypnosis") || var0.move() == Denji.Move.SHIFT || var0.move() == Denji.Move.ULTIMATE)) {
                            started = var4;
                            lastActor = var0.entity();
                            caption = var2;
                            until = var4 + (long)VoiceMix.hud(var2.equals("hypnosis") ? 62 : (var0.move() == Denji.Move.SHIFT ? 47 : 38), var2);
                            tint = Nine.color(var1);
                            String var6 = "aizen_voice_" + var2;
                            WeighedSoundEvents var7 = mc.getSoundManager().getSoundEvent(Denji.id(var6));
                            if (var7 != null && var7.getWeight() > 0) {
                                for (String var11 : AizenCues.VOICES) {
                                    mc.getSoundManager().stop(Denji.id("aizen_voice_" + var11), SoundSource.VOICE);
                                }

                                mc.level.playLocalSound(var3.getX(), var3.getEyeY(), var3.getZ(), Denji.sound(var6), SoundSource.VOICE, 1.0F, 1.0F, false);
                            }
                        }
                    }
                }
            }
        }
    }

    static void draw(GuiGraphics var0, int var1, int var2) {
        if (mc.level != null && !caption.isEmpty() && until > mc.level.getGameTime()) {
            Font var3 = mc.font;
            String var4 = Component.translatable("denji.aizen." + caption).getString();
            float var5 = Math.min(1.0F, ((float)var1 - 38.0F) / ((float)var3.width(var4) + 24.0F));
            PoseStack var6 = var0.pose();
            var6.pushPose();
            var6.translate((float)var1 * 0.5F, (float)(var2 - 67), 0.0F);
            var6.scale(var5, var5, 1.0F);
            int var7 = var3.width(var4) / 2 + 8;
            var0.fill(-var7, -2, var7, 12, -838268654);
            var0.fill(-var7, -2, -var7 + 2, 12, 0xFF000000 | tint);
            var0.drawCenteredString(var3, var4, 0, 1, -724227);
            var6.popPose();
        }
    }
}
