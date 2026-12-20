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
