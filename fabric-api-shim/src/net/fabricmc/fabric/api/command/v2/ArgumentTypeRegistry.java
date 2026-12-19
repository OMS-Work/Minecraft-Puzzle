/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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
