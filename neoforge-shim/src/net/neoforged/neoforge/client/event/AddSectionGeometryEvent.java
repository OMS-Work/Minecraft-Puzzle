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
