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
package net.neoforged.neoforge.client;

import java.lang.reflect.Method;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;

/** NeoForge client command entry points (used by spark and other client command mods). */
public final class ClientCommandHandler {
    private ClientCommandHandler() {
    }

    public static ClientCommandSourceStack getSource() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            throw new IllegalStateException("Cannot build a client command source without a local player");
        }
        int permission = 0;
        try {
            Method method = LocalPlayer.class.getDeclaredMethod("getPermissionLevel");
            method.setAccessible(true);
            permission = (Integer) method.invoke(player);
        } catch (Throwable ignored) {
            permission = 0;
        }
        return new ClientCommandSourceStack(new PlayerCommandSource(player), player.position(),
                player.getRotationVector(), permission, player.getName().getString(), player.getDisplayName(), player);
    }

    private static final class PlayerCommandSource implements CommandSource {
        private final LocalPlayer player;

        private PlayerCommandSource(LocalPlayer player) {
            this.player = player;
        }

        @Override
        public void sendSystemMessage(Component message) {
            if (message != null) {
                this.player.displayClientMessage(message, false);
            }
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
