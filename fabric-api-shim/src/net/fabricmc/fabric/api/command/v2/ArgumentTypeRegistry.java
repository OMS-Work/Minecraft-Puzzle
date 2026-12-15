/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.command.v2;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.util.Map;

/** Registers command argument types without relying on the module's untransformed accessor stub. */
public final class ArgumentTypeRegistry {

    private ArgumentTypeRegistry() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <A extends ArgumentType<?>, T extends ArgumentTypeInfo.Template<A>> void registerArgumentType(
            ResourceLocation id, Class<? extends A> clazz, ArgumentTypeInfo<A, T> info) {
        ResourceKey key = ResourceKey.create(Registries.COMMAND_ARGUMENT_TYPE, id);
        try {
            Registry.register((Registry) BuiltInRegistries.COMMAND_ARGUMENT_TYPE, key, info);
        } catch (IllegalStateException frozen) {
            dev.puzzle.compat.LateRegistryBridge.late(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, key, info);
        }
        try {
            Field field = ArgumentTypeInfos.class.getDeclaredField("BY_CLASS");
            field.setAccessible(true);
            Object value = field.get(null);
            if (value instanceof Map map) {
                map.put(clazz, info);
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
