/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.List;

/** Lets mods add extra geometry to a chunk section during rendering. */
public class AddSectionGeometryEvent extends Event implements IModBusEvent {

    private final Level level;
    private final BlockPos sectionOrigin;
    private final List<AdditionalSectionRenderer> renderers = new ArrayList<>();

    public AddSectionGeometryEvent(Level level, BlockPos sectionOrigin) {
        this.level = level;
        this.sectionOrigin = sectionOrigin;
    }

    public Level getLevel() {
        return level;
    }

    public BlockPos getSectionOrigin() {
        return sectionOrigin;
    }

    public void addRenderer(AdditionalSectionRenderer renderer) {
        if (renderer != null) {
            renderers.add(renderer);
        }
    }

    public List<AdditionalSectionRenderer> getRenderers() {
        return renderers;
    }

    @FunctionalInterface
    public interface AdditionalSectionRenderer {
        void render(SectionRenderingContext context);
    }

    /** Rendering context handed to {@link AdditionalSectionRenderer}. */
    public static final class SectionRenderingContext {

        private final BlockAndTintGetter region;

        public SectionRenderingContext(BlockAndTintGetter region) {
            this.region = region;
        }

        public BlockAndTintGetter getRegion() {
            return region;
        }
    }
}
