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
package net.minecraftforge.client.event;

import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Supplier;

/**
 * Entity renderer registration events (1.21.1 shape).
 *
 * <p>Registration bookkeeping is delegated to the Puzzle NeoForge shim
 * {@code net.neoforged.neoforge.client.event.EntityRenderersEvent}, whose renderer / layer /
 * skull-model registries are installed into the vanilla statics by the loader's existing drivers.
 * The events are posted to each Forge mod bus from the client setup window in
 * {@code ForgeLifecycleDriver.postClientSetup()}.</p>
 */
public abstract class EntityRenderersEvent extends Event implements IModBusEvent {

    protected EntityRenderersEvent() {
    }

    /** Fired for registering layer definitions at the appropriate time. */
    public static class RegisterLayerDefinitions extends EntityRenderersEvent {

        private final net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions delegate =
                new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions();

        /** Registers a layer definition supplier with the given {@link ModelLayerLocation}. */
        public void registerLayerDefinition(ModelLayerLocation layerLocation, Supplier<LayerDefinition> supplier) {
            delegate.registerLayerDefinition(layerLocation, supplier);
        }
    }

    /** Fired for registering entity and block entity renderers at the appropriate time. */
    public static class RegisterRenderers extends EntityRenderersEvent {

        private final net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers delegate =
                new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers();

        /** Registers an entity renderer for the given entity type. */
        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> entityType,
                EntityRendererProvider<T> entityRendererProvider) {
            delegate.registerEntityRenderer(entityType, entityRendererProvider);
        }

        /** Registers a block entity renderer for the given block entity type. */
        public <T extends BlockEntity> void registerBlockEntityRenderer(
                BlockEntityType<? extends T> blockEntityType,
                BlockEntityRendererProvider<T> blockEntityRendererProvider) {
            delegate.registerBlockEntityRenderer(blockEntityType, blockEntityRendererProvider);
        }
    }

    /** Fired for adding entity renderer layers after the renderer maps have been created. */
    public static class AddLayers extends EntityRenderersEvent {

        private final net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers delegate =
                new net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers();

        /** Adds a layer definition to one or more model layer locations. */
        public void addLayer(LayerDefinition definition, ModelLayerLocation... locations) {
            delegate.addLayer(definition, locations);
        }
    }

    /** Fired for registering additional skull models at the appropriate time. */
    public static class CreateSkullModels extends EntityRenderersEvent {

        private final net.neoforged.neoforge.client.event.EntityRenderersEvent.CreateSkullModels delegate;

        public CreateSkullModels(EntityModelSet entityModelSet) {
            this.delegate =
                    new net.neoforged.neoforge.client.event.EntityRenderersEvent.CreateSkullModels(entityModelSet);
        }

        /** @return the entity model set used to bake skull models */
        public EntityModelSet getEntityModelSet() {
            return delegate.getEntityModelSet();
        }

        /** Registers a skull model constructor for the given skull block type. */
        public void registerSkullModel(SkullBlock.Type type, SkullModelBase model) {
            delegate.registerSkullModel(type, model);
        }
    }
}
