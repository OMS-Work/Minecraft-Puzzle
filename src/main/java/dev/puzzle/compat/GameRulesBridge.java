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
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Runtime half of {@code FabricGameRulesAccessorCompat}: the Fabric accessor interface ships with placeholder bodies ({@code AssertionError}) that only the mixin replaces, so the game rule module… */
public final class GameRulesBridge {

    private static Method register;
    private static Field ruleTypes;

    private GameRulesBridge() {
    }

    private static Class<?> load(String name) throws ClassNotFoundException {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return loader != null ? Class.forName(name, true, loader) : Class.forName(name);
    }

    public static Object callRegister(String name, Object category, Object type) {
        try {
            Class<?> rules = load("net.minecraft.world.level.GameRules");
            if (register == null) {
                Class<?> categoryType = load("net.minecraft.world.level.GameRules$Category");
                Class<?> ruleType = load("net.minecraft.world.level.GameRules$Type");
                Method found = rules.getDeclaredMethod("register", String.class, categoryType, ruleType);
                found.setAccessible(true);
                register = found;
            }
            Method method = register;
            Object key = method.invoke(null, name, category, type);
            if (key != null) {
                CustomCategoryCompat.apply(key, category);
            }
            return key;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] game rule register failed: " + failure);
            return null;
        }
    }

    public static Object booleanCreate(boolean defaultValue, Object callback) {
        try {
            Class<?> value = load("net.minecraft.world.level.GameRules$BooleanValue");
            Method found = value.getDeclaredMethod("create", boolean.class, java.util.function.BiConsumer.class);
            found.setAccessible(true);
            return found.invoke(null, defaultValue, callback);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] game rule boolean create failed: " + failure);
            return null;
        }
    }

    public static Map<?, ?> ruleTypes() {
        try {
            Class<?> rules = load("net.minecraft.world.level.GameRules");
            if (ruleTypes == null) {
                Field found = rules.getDeclaredField("RULE_TYPES");
                found.setAccessible(true);
                ruleTypes = found;
            }
            return (Map<?, ?>) ruleTypes.get(null);
        } catch (Throwable failure) {
            return Map.of();
        }
    }
}
