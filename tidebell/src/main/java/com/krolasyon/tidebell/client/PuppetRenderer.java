package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.entity.Puppet;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;

public class PuppetRenderer<T extends Puppet> extends EntityRenderer<T> {
    public PuppetRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = .5f; }
    @Override public ResourceLocation getTextureLocation(T e) { return Rig.get(e.rig()).texture; }
    @Override public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int light) { Mover.render(e, e.rig(), true, false, ps, b, light, pt); }
}
