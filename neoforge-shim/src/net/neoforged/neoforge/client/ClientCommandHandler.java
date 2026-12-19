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
