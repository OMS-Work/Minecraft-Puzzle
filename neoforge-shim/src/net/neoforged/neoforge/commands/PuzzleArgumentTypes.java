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
package net.neoforged.neoforge.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.core.registries.BuiltInRegistries;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

/** Bridge called from the patched ArgumentTypeInfos.byClass (shim side, game classes visible). */
public final class PuzzleArgumentTypes {

    private static final Map<Class<?>, ArgumentTypeInfo<?, ?>> CACHE = new HashMap<>();

    private PuzzleArgumentTypes() {
    }

    public static ArgumentTypeInfo<?, ?> lookup(ArgumentType<?> type) {
        Class<?> argumentClass = type.getClass();
        ArgumentTypeInfo<?, ?> cached = CACHE.get(argumentClass);
        if (cached != null) {
            return cached;
        }
        for (ArgumentTypeInfo<?, ?> info : BuiltInRegistries.COMMAND_ARGUMENT_TYPE) {
            Class<?> declared = declaredArgumentType(info.getClass());
            if (declared != null && declared.isAssignableFrom(argumentClass)) {
                CACHE.put(argumentClass, info);
                return info;
            }
        }
        return null;
    }

    private static Class<?> declaredArgumentType(Class<?> type) {
        for (Type candidate : type.getGenericInterfaces()) {
            Class<?> resolved = resolve(candidate);
            if (resolved != null) {
                return resolved;
            }
        }
        Class<?> current = type;
        while (current != null) {
            Type superclass = current.getGenericSuperclass();
            Class<?> resolved = resolve(superclass);
            if (resolved != null) {
                return resolved;
            }
            current = superclass == null ? null : rawClass(superclass);
            if (current == type) {
                break;
            }
        }
        return null;
    }

    private static Class<?> resolve(Type candidate) {
        if (!(candidate instanceof ParameterizedType parameterized)) {
            return null;
        }
        if (rawClass(parameterized) != ArgumentTypeInfo.class) {
            return null;
        }
        Type[] arguments = parameterized.getActualTypeArguments();
        return arguments.length > 0 ? rawClass(arguments[0]) : null;
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        if (type instanceof ParameterizedType parameterized) {
            return rawClass(parameterized.getRawType());
        }
        if (type instanceof java.lang.reflect.TypeVariable<?> variable) {
            for (Type bound : variable.getBounds()) {
                Class<?> resolved = rawClass(bound);
                if (resolved != null && resolved != Object.class) {
                    return resolved;
                }
            }
        }
        if (type instanceof java.lang.reflect.WildcardType wildcard) {
            for (Type bound : wildcard.getUpperBounds()) {
                Class<?> resolved = rawClass(bound);
                if (resolved != null) {
                    return resolved;
                }
            }
        }
        return null;
    }
}
