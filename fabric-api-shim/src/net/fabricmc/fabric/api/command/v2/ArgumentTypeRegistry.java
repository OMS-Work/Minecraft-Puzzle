/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
