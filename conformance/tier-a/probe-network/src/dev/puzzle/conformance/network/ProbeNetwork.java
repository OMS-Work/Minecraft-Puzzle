/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.SimpleChannel;

/**
 * Tier A probe: Forge SimpleChannel send/receive.
 *
 * <p><strong>Skeleton (runtime unverified):</strong> the probe compiles against the
 * {@code net.minecraftforge.network} shim stub ({@code NetworkRegistry} / {@code SimpleChannel}).
 * The stub only records the channel name/protocol version; message codec, send/receive handlers and
 * payload round-trip are not bridged yet. Runtime behavior is not verified.</p>
 */
@Mod("probe-network")
public final class ProbeNetwork {

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath("probe-network", "main"))
            .networkProtocolVersion("1")
            .simpleChannel();

    public ProbeNetwork() {
        System.out.println("[probe-network] constructed, channel=" + CHANNEL);
    }
}
