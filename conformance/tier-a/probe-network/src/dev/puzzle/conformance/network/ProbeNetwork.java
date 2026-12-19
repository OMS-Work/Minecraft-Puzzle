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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.SimpleChannel;

import java.util.function.Supplier;

/**
 * Tier A probe: Forge SimpleChannel message register / encode / decode / handler round-trip.
 *
 * <p>Registers a {@link ProbePing} message on the channel, sends one ping through the loopback
 * queue, and the registered handler prints the round-trip evidence. The transport is an in-JVM
 * loopback queue (not a real cross-process socket); direction is recorded in the event context.</p>
 */
@Mod("probe-network")
public final class ProbeNetwork {

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath("probe-network", "main"))
            .networkProtocolVersion("1")
            .simpleChannel();

    public ProbeNetwork() {
        CHANNEL.registerMessage(0, ProbePing.class, ProbePing::encode, ProbePing::decode,
                (ping, ctxSupplier) -> {
                    NetworkEvent.Context ctx = ctxSupplier.get();
                    System.out.println("[probe-network] roundtrip ok seq=" + ping.sequence()
                            + " greeting=" + ping.greeting()
                            + " direction=" + ctx.getDirection()
                            + " origin=" + ctx.getOrigin());
                });

        CHANNEL.sendToServer(new ProbePing(1, "puzzle-loopback"));
        System.out.println("[probe-network] constructed, channel=" + CHANNEL);
    }

    /** Probe payload: an integer sequence plus a greeting string. */
    public record ProbePing(int sequence, String greeting) {

        public static void encode(ProbePing message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.sequence());
            buffer.writeUtf(message.greeting());
        }

        public static ProbePing decode(FriendlyByteBuf buffer) {
            return new ProbePing(buffer.readVarInt(), buffer.readUtf());
        }
    }
}
