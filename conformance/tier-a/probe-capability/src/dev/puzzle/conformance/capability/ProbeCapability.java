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
package dev.puzzle.conformance.capability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: Forge capability attachment.
 *
 * <p>Attaches a marker capability provider to entities through the attach-capabilities event.
 * Note: in this lane the capability registry / {@code Capability} tokens and the backing dispatcher
 * are not bridged (see the {@code ICapabilityProvider} shim note); this probe pins the attachment
 * contract the loader must expose once the capability subsystem lands.</p>
 */
@Mod("probe-capability")
public final class ProbeCapability {

    public ProbeCapability() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, this::attach);
        System.out.println("[probe-capability] constructed");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void attach(AttachCapabilitiesEvent<Entity> event) {
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath("probe-capability", "probe");
        event.addCapability(key, new ProbeProvider());
    }

    /** Marker provider; the real lane would expose a capability instance through getCapability. */
    static final class ProbeProvider implements ICapabilityProvider {
    }
}
