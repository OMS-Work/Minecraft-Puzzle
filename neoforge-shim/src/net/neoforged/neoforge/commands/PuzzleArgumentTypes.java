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
