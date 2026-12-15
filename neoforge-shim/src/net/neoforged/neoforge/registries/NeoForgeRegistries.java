/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
    public static final Registry<Object> FLUID_INGREDIENT_TYPES = empty("fluid_ingredient_types");
    public static final Registry<Object> LOOT_MODIFIER_SERIALIZERS = empty("loot_modifier_serializers");
    public static final Registry<Object> INGREDIENT_TYPES = empty("ingredient_types");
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

    @SuppressWarnings("unchecked")
    private static Registry<Object> empty(String path) {
        ResourceKey<Registry<Object>> key = (ResourceKey<Registry<Object>>) (ResourceKey<?>)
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
        public static final ResourceKey<Registry<?>> INGREDIENT_TYPES =
                key("ingredient_types");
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
