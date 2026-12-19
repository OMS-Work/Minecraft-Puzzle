/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
