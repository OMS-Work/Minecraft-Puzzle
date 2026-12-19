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
package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Minimal NeoForge registry keys used by mods for datapack registries. */
public final class NeoForgeRegistries {

    /** Attachment registry placeholder (linking only). */
    public static final Registry<Object> ATTACHMENT_TYPES = empty("attachment_types");
    public static final Registry<Object> BIOME_MODIFIER_SERIALIZERS = empty("biome_modifier_serializers");
    public static final Registry<Object> STRUCTURE_MODIFIER_SERIALIZERS = empty("structure_modifier_serializers");
    public static final Registry<Object> PLACEMENT_MODIFIER_TYPES = empty("placement_modifier_types");
    public static final Registry<Object> GLOBAL_LOOT_MODIFIER_SERIALIZERS = empty("global_loot_modifier_serializers");
    public static final Registry<Object> CONDITION_SERIALIZERS = empty("condition_serializers");
    public static final Registry<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> FLUID_INGREDIENT_TYPES =
            emptyTyped("fluid_ingredient_types");
    public static final Registry<Object> LOOT_MODIFIER_SERIALIZERS = empty("loot_modifier_serializers");
    public static final Registry<net.neoforged.neoforge.common.crafting.IngredientType<?>> INGREDIENT_TYPES =
            emptyTyped("ingredient_types");
    public static final Registry<Object> FLUID_TYPES = empty("fluid_types");
    public static final Registry<Object> HOLDER_SET_TYPES = empty("holder_set_types");
    public static final Registry<Object> ENTITY_DATA_SERIALIZERS = empty("entity_data_serializers");

    /** Finds a NeoForge-owned registry by id; those are not part of the vanilla root registry. */
    public static Registry<?> byId(ResourceLocation id) {
        for (java.lang.reflect.Field field : NeoForgeRegistries.class.getDeclaredFields()) {
            if (!Registry.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                Registry<?> registry = (Registry<?>) field.get(null);
                if (registry != null && id.equals(registry.key().location())) {
                    return registry;
                }
            } catch (IllegalAccessException ignored) {
                // not accessible; skip
            }
        }
        return null;
    }

    /** Built-in placeholder registries that must live in the root registry for packet codecs. */
    public static java.util.List<Registry<?>> builtinRegistries() {
        java.util.List<Registry<?>> result = new java.util.ArrayList<>();
        for (java.lang.reflect.Field field : NeoForgeRegistries.class.getDeclaredFields()) {
            if (!Registry.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                Registry<?> registry = (Registry<?>) field.get(null);
                if (registry != null) {
                    result.add(registry);
                }
            } catch (IllegalAccessException ignored) {
                // not accessible; skip
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Registry<Object> empty(String path) {
        ResourceKey<Registry<Object>> key = (ResourceKey<Registry<Object>>) (ResourceKey<?>)
                ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("neoforge", path));
        return new net.minecraft.core.MappedRegistry<>(key, com.mojang.serialization.Lifecycle.stable(), false);
    }

    @SuppressWarnings("unchecked")
    private static <T> Registry<T> emptyTyped(String path) {
        ResourceKey<Registry<T>> key = (ResourceKey<Registry<T>>) (ResourceKey<?>)
                ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("neoforge", path));
        return new net.minecraft.core.MappedRegistry<>(key, com.mojang.serialization.Lifecycle.stable(), false);
    }

    public static final class Keys {

        public static final ResourceKey<Registry<?>> GLOBAL_LOOT_MODIFIER_SERIALIZERS =
                key("global_loot_modifier_serializers");
        public static final ResourceKey<Registry<?>> LOOT_MODIFIER_SERIALIZERS =
                key("loot_modifier_serializers");
        public static final ResourceKey<Registry<?>> CONDITION_SERIALIZERS =
                key("condition_serializers");
        public static final ResourceKey<Registry<net.neoforged.neoforge.common.crafting.IngredientType<?>>> INGREDIENT_TYPES =
                keyTyped("ingredient_types");
        public static final ResourceKey<Registry<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>>> FLUID_INGREDIENT_TYPES =
                keyTyped("fluid_ingredient_types");
        public static final ResourceKey<Registry<?>> ENTITY_DATA_SERIALIZERS =
                key("entity_data_serializers");
        public static final ResourceKey<Registry<?>> CONDITION_CODECS =
                key("condition_codecs");
        public static final ResourceKey<Registry<?>> FLUID_TYPES =
                key("fluid_types");
        public static final ResourceKey<Registry<?>> BIOME_MODIFIER_SERIALIZERS =
                key("biome_modifier_serializers");
        public static final ResourceKey<Registry<?>> BIOME_MODIFIERS =
                key("biome_modifiers");
        public static final ResourceKey<Registry<?>> STRUCTURE_MODIFIERS =
                key("structure_modifiers");
        public static final ResourceKey<Registry<?>> STRUCTURE_MODIFIER_SERIALIZERS =
                key("structure_modifier_serializers");
        public static final ResourceKey<Registry<?>> ATTACHMENT_TYPES =
                key("attachment_types");
        public static final ResourceKey<Registry<?>> HOLDER_SET_TYPES =
                key("holder_set_types");

        @SuppressWarnings("unchecked")
        private static <T> ResourceKey<Registry<T>> keyTyped(String path) {
            return (ResourceKey<Registry<T>>) (ResourceKey<?>) ResourceKey.createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath("neoforge", path));
        }

        @SuppressWarnings("unchecked")
        private static ResourceKey<Registry<?>> key(String path) {
            return (ResourceKey<Registry<?>>) (ResourceKey<?>) ResourceKey.createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath("neoforge", path));
        }

        private Keys() {
        }
    }

    private NeoForgeRegistries() {
    }
}
