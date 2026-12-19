/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
