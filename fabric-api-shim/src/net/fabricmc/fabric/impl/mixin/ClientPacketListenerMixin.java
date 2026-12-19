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
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraftforge.impl.ForgeInputEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dispatches custom payloads that vanilla would otherwise discard. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Shadow
    @Final
    protected Minecraft minecraft;

    @Shadow
    @Final
    protected Connection connection;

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

    /** Posts Forge's {@code ClientPlayerNetworkEvent.LoggingIn} once the login payload is applied. */
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void puzzle$forgeLoggingIn(ClientboundLoginPacket packet, CallbackInfo ci) {
        ForgeInputEvents.playerLoggedIn(minecraft.gameMode, minecraft.player, connection);
    }

    /** Posts Forge's {@code ClientPlayerNetworkEvent.LoggingOut} when the listener closes. */
    @Inject(method = "close", at = @At("HEAD"))
    private void puzzle$forgeLoggingOut(CallbackInfo ci) {
        ForgeInputEvents.playerLoggedOut(minecraft.gameMode, minecraft.player, connection);
    }
}
