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
