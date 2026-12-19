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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** NeoForge's client-side {@link CommandSourceStack}: overrides the server-bound methods so client command feedback and suggestions work without a server. */
public class ClientCommandSourceStack extends CommandSourceStack {
    private final CommandSource puzzleSource;

    public ClientCommandSourceStack(CommandSource source, Vec3 position, Vec2 rotation, int permission,
            String plainTextName, Component displayName, Entity executing) {
        super(source, position, rotation, null, permission, plainTextName, displayName, null, executing);
        this.puzzleSource = source;
    }

    @Override
    public void sendSuccess(Supplier<Component> message, boolean sendToAdmins) {
        if (this.isSilent()) {
            return;
        }
        Component text = message.get();
        if (text != null) {
            this.puzzleSource.sendSystemMessage(text);
        }
    }

    @Override
    public void sendFailure(Component message) {
        if (this.isSilent() || message == null) {
            return;
        }
        this.puzzleSource.sendSystemMessage(message);
    }

    @Override
    public Collection<String> getAllTeams() {
        Scoreboard scoreboard = this.getScoreboard();
        return scoreboard == null ? List.of() : scoreboard.getTeamNames();
    }

    @Override
    public Collection<String> getOnlinePlayerNames() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (PlayerInfo info : connection.getOnlinePlayers()) {
            names.add(info.getProfile().getName());
        }
        return names;
    }

    @Override
    public Stream<ResourceLocation> getRecipeNames() {
        RecipeManager recipes = this.getRecipeManager();
        return recipes == null ? Stream.empty() : recipes.getRecipeIds();
    }

    @Override
    public Set<ResourceKey<Level>> levels() {
        Level level = Minecraft.getInstance().level;
        return level == null ? Set.of() : Set.of(level.dimension());
    }

    @Override
    public RegistryAccess registryAccess() {
        Level level = Minecraft.getInstance().level;
        if (level != null) {
            return level.registryAccess();
        }
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    public Scoreboard getScoreboard() {
        Level level = Minecraft.getInstance().level;
        return level == null ? null : level.getScoreboard();
    }

    public AdvancementHolder getAdvancement(ResourceLocation id) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getAdvancements().get(id);
    }

    public RecipeManager getRecipeManager() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getRecipeManager();
    }

    public Level getUnsidedLevel() {
        return Minecraft.getInstance().level;
    }

    @Override
    public MinecraftServer getServer() {
        throw new UnsupportedOperationException("The server is not available on the client");
    }

    @Override
    public ServerLevel getLevel() {
        throw new UnsupportedOperationException("The server level is not available on the client");
    }
}
