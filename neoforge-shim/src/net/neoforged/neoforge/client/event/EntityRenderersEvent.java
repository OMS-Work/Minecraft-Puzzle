/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.function.Supplier;

/**
 * Client renderer registration events.
 *
 * <p>Signatures mirror NeoForge 1.21.1 exactly so mods compiled against NeoForge link correctly;
 * the registrations are collected in {@link RendererRegistry} and installed into the vanilla
 * statics by {@link EntityRenderersDriver}.</p>
 */
public class EntityRenderersEvent extends Event implements IModBusEvent {

    public static class AddLayers extends EntityRenderersEvent {
        public void addLayer(LayerDefinition definition, ModelLayerLocation... locations) {
            for (ModelLayerLocation location : locations) {
                RendererRegistry.LAYERS.put(location, () -> definition);
            }
        }
    }

    public static class RegisterLayerDefinitions extends EntityRenderersEvent {
        public void registerLayerDefinition(ModelLayerLocation location,
                Supplier<LayerDefinition> supplier) {
            RendererRegistry.LAYERS.put(location, supplier);
            if (Boolean.getBoolean("puzzle.debug.events")) {
                System.out.println("[Puzzle] layer " + location);
            }
        }
    }

    public static class CreateSkullModels extends EntityRenderersEvent {
        private final java.util.Map<net.minecraft.world.level.block.SkullBlock.Type, net.minecraft.client.model.SkullModelBase> skullModels =
                new java.util.LinkedHashMap<>();
        private final net.minecraft.client.model.geom.EntityModelSet entityModelSet;

        public CreateSkullModels(net.minecraft.client.model.geom.EntityModelSet entityModelSet) {
            this.entityModelSet = entityModelSet;
        }

        public net.minecraft.client.model.geom.EntityModelSet getEntityModelSet() {
            return entityModelSet;
        }

        public void registerSkullModel(net.minecraft.world.level.block.SkullBlock.Type type,
                net.minecraft.client.model.SkullModelBase model) {
            if (type != null && model != null) {
                skullModels.put(type, model);
                net.neoforged.neoforge.client.event.RendererRegistry.SKULL_MODELS.put(type, model);
            }
        }
    }

    public static class RegisterRenderers extends EntityRenderersEvent {
        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type,
                EntityRendererProvider<T> provider) {
            RendererRegistry.ENTITY_RENDERERS.put(type, provider);
        }

        public <T extends BlockEntity> void registerBlockEntityRenderer(
                BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider) {
            RendererRegistry.BLOCK_ENTITY_RENDERERS.put(type, provider);
        }
    }
}
