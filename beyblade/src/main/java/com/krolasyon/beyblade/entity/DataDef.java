package com.krolasyon.beyblade.entity;

import net.minecraft.network.syncher.EntityDataAccessor;

@FunctionalInterface
public interface DataDef {
    <T> void define(EntityDataAccessor<T> var1, T var2);
}
