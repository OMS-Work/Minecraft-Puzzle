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
package net.darkhax.bookshelf.common.api.util;

import java.io.File;
import java.nio.file.Path;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.darkhax.bookshelf.common.api.ModEntry;
import net.darkhax.bookshelf.common.api.PhysicalSide;
import net.darkhax.bookshelf.common.api.registry.register.MenuRegister;

/**
 * Bookshelf platform helper contract. Mirrors the 1.21.1 / 21.1.60 surface;
 * the real implementation ships in the mod jar. The puzzle fallback supplies
 * a minimal dedicated-server view.
 */
public interface IPlatformHelper {

    Path getGamePath();

    default File getGameDirectory() {
        return getGamePath().toFile();
    }

    Path getConfigPath();

    default File getConfigDirectory() {
        return getConfigPath().toFile();
    }

    Path getModsPath();

    default File getModsDirectory() {
        return getModsPath().toFile();
    }

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    PhysicalSide getPhysicalSide();

    default boolean isPhysicalClient() {
        return getPhysicalSide().isClient();
    }

    Set<ModEntry> getLoadedMods();

    boolean isTestingEnvironment();

    String getName();

    <T extends AbstractContainerMenu> void unsafeRegisterMenu(
            ResourceLocation id, MenuRegister.ClientMenuFactory<T> factory);
}
