/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.networking.WrappedPayloadCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces vanilla's gameplay payload codec with one that understands mod payload types. */
@Mixin(ClientboundCustomPayloadPacket.class)
public abstract class PayloadCodecMixin {

    @Shadow
    @Final
    @Mutable
    private static StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> GAMEPLAY_STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void puzzle$wrapCodec(CallbackInfo ci) {
        GAMEPLAY_STREAM_CODEC = new WrappedPayloadCodec(GAMEPLAY_STREAM_CODEC);
    }
}
