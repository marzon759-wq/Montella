package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.story.Cut;
import net.minecraft.client.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

public final class ClientNet {
    public static void on(String what, CompoundTag d) {
        Minecraft mc = Minecraft.getInstance();
        switch (what) {
            case "load" -> { CutPlayer.stop(); StoryHud.reset(); StoryHud.loading = true; ClientEvents.wait = 0; }
            case "quit" -> { CutPlayer.stop(); StoryHud.reset(); Music.play(""); Music.wind(false); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case "cut" -> { if (StoryHud.loading) StoryHud.fade(false, 20); StoryHud.loading = false; CutPlayer.start(d.getString("id")); }
            case "cutend" -> CutPlayer.stop();
            case "anim" -> { if (mc.level != null && mc.level.getEntity(d.getInt("e")) instanceof LivingEntity e) { Mover m = Mover.of(e); String a = d.getString("a"); if (a.equals("roll") && e != mc.player && e.getDeltaMovement().horizontalDistanceSqr() > .001) m.yaw = (float) Math.toDegrees(Math.atan2(-e.getDeltaMovement().x, e.getDeltaMovement().z)); m.play(e, a, e.tickCount); if (e == mc.player) ClientEvents.acted(a); } }
            case "vitals" -> { StoryHud.st = d.getFloat("st"); StoryHud.hp = d.getFloat("hp"); StoryHud.gun = d.getFloat("gun"); StoryHud.balm = d.getInt("balm"); StoryHud.armed = d.getBoolean("armed"); }
            case "hud" -> { if (StoryHud.loading) { StoryHud.loading = false; StoryHud.fade(false, 20); } StoryHud.goal(d.getString("goal")); StoryHud.go = d.getBoolean("go"); StoryHud.fight = d.getBoolean("fight"); StoryHud.gx = d.getDouble("x"); StoryHud.gy = d.getDouble("y"); StoryHud.gz = d.getDouble("z"); StoryHud.boss = -1; StoryHud.waves = 0; }
            case "foes" -> { StoryHud.foes = d.getInt("n"); StoryHud.wave = Math.min(d.getInt("w"), d.getInt("of")); StoryHud.waves = d.getInt("of"); }
            case "boss" -> StoryHud.boss = d.getFloat("hp");
            case "say" -> { var o = Cut.line(d.getString("id")); StoryHud.say(d.getString("id"), o.get("who").getAsString(), o.get("ticks").getAsInt()); }
            case "shake" -> StoryHud.shake(d.getFloat("k")); case "hurt" -> StoryHud.hurt(); case "parried" -> StoryHud.flash();
            case "fade" -> StoryHud.fade(d.getBoolean("out"), d.getInt("len")); case "music" -> Music.play(d.getString("m"));
            case "choice" -> { if (StoryHud.loading) { StoryHud.loading = false; StoryHud.fade(false, 10); } mc.setScreen(new Screens.Choice()); }
            case "credits" -> { CutPlayer.stop(); mc.setScreen(new Screens.End(d.getBoolean("still"))); }
        }
    }
}
