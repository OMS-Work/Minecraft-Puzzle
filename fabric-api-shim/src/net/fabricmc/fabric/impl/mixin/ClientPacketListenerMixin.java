/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraftforge.impl.ForgeInputEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dispatches custom payloads that vanilla would otherwise discard. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    /** Inherited accessor declared on the target class itself (not on its field shadow). */
    @Shadow
    public abstract Connection getConnection();

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void puzzle$dispatchPayload(CustomPacketPayload payload, CallbackInfo ci) {
        if (PayloadChannel.handle(payload)) {
            ci.cancel();
            return;
        }
        if (net.neoforged.neoforge.network.registration.NeoForgePayloads.handle(payload)) {
            ci.cancel();
        }
    }

    /**
     * Posts Forge's {@code ClientPlayerNetworkEvent.LoggingIn} once the login payload is applied.
     *
     * <p>1.21.1 Mojmap note: {@code minecraft} and {@code connection} are declared on the
     * superclass {@code ClientCommonPacketListenerImpl}, not on {@code ClientPacketListener}; a
     * {@code @Shadow} on the subclass mixin fails to locate them on the enter-world path. The
     * public {@link #getConnection()} accessor and {@link Minecraft#getInstance()} are used
     * instead, so no inherited shadow lookup is required.</p>
     */
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void puzzle$forgeLoggingIn(ClientboundLoginPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        ForgeInputEvents.playerLoggedIn(minecraft.gameMode, minecraft.player, this.getConnection());
    }

    /** Posts Forge's {@code ClientPlayerNetworkEvent.LoggingOut} when the listener closes. */
    @Inject(method = "close", at = @At("HEAD"))
    private void puzzle$forgeLoggingOut(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        ForgeInputEvents.playerLoggedOut(minecraft.gameMode, minecraft.player, this.getConnection());
    }
}
