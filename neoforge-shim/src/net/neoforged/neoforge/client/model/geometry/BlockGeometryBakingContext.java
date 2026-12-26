/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package net.neoforged.neoforge.client.model.geometry;

import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;

/** Minimal BlockGeometryBakingContext for NeoForge block-model extensions. */
public class BlockGeometryBakingContext implements IGeometryBakingContext {
    public final BlockModel owner;
    private IUnbakedGeometry<?> customGeometry;
    private Transformation rootTransform = Transformation.identity();
    private ResourceLocation renderTypeHint;
    private boolean gui3d;

    public BlockGeometryBakingContext(BlockModel owner) {
        this.owner = owner;
    }

    public String getModelName() {
        return owner.name;
    }

    public boolean hasCustomGeometry() {
        return customGeometry != null;
    }

    public IUnbakedGeometry<?> getCustomGeometry() {
        return customGeometry;
    }

    public void setCustomGeometry(IUnbakedGeometry<?> geometry) {
        this.customGeometry = geometry;
    }

    public ResourceLocation getOwnerId() {
        ResourceLocation id = ResourceLocation.tryParse(owner.name);
        return id == null ? ResourceLocation.withDefaultNamespace("block") : id;
    }

    public boolean hasMaterial(String name) {
        return owner.hasTexture(name);
    }

    public Material getMaterial(String name) {
        return owner.getMaterial(name);
    }

    public boolean isGui3d() {
        return gui3d;
    }

    public boolean useBlockLight() {
        return owner.getGuiLight().lightLikeBlock();
    }

    public boolean useAmbientOcclusion() {
        return owner.hasAmbientOcclusion();
    }

    public ItemTransforms getTransforms() {
        return owner.getTransforms();
    }

    public Transformation getRootTransform() {
        return rootTransform;
    }

    public void setRootTransform(Transformation rootTransform) {
        this.rootTransform = rootTransform;
    }

    public ResourceLocation getRenderTypeHint() {
        return renderTypeHint;
    }

    public void setRenderTypeHint(ResourceLocation renderTypeHint) {
        this.renderTypeHint = renderTypeHint;
    }

    public boolean isComponentVisible(String component, boolean fallback) {
        return fallback;
    }

    public void setGui3d(boolean gui3d) {
        this.gui3d = gui3d;
    }

    public void copyFrom(BlockGeometryBakingContext other) {
        this.customGeometry = other.customGeometry;
        this.rootTransform = other.rootTransform;
        this.renderTypeHint = other.renderTypeHint;
        this.gui3d = other.gui3d;
    }
}
