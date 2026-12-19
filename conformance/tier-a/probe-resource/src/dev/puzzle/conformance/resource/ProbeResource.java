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
package dev.puzzle.conformance.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: resource pack / data pack loading.
 *
 * <p>References the vanilla pack-type and resource-location shapes a resource/data pack listener
 * uses. In a full environment the probe would register a reload listener and read back its own
 * bundled pack content after the server resources reload.</p>
 */
@Mod("probe-resource")
public final class ProbeResource {

    public ProbeResource() {
        PackType type = PackType.SERVER_DATA;
        ResourceLocation probeLocation =
                ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");
        System.out.println("[probe-resource] packType=" + type + " probe=" + probeLocation);
    }

    /** Probe resource location this pack expects to load from its own bundled data. */
    public static ResourceLocation probeLocation() {
        return ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");
    }
}
