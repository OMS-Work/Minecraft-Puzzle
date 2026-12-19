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
