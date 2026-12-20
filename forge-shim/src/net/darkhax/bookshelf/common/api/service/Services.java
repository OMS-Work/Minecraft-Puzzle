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
package net.darkhax.bookshelf.common.api.service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.darkhax.bookshelf.common.api.ModEntry;
import net.darkhax.bookshelf.common.api.PhysicalSide;
import net.darkhax.bookshelf.common.api.function.CachedSupplier;
import net.darkhax.bookshelf.common.api.network.INetworkHandler;
import net.darkhax.bookshelf.common.api.registry.IContentProvider;
import net.darkhax.bookshelf.common.api.registry.register.MenuRegister;
import net.darkhax.bookshelf.common.api.util.IGameplayHelper;
import net.darkhax.bookshelf.common.api.util.IPlatformHelper;

/**
 * Bookshelf service locator fallback.
 *
 * <p>Mirrors the 1.21.1 / 21.1.60 {@code Services} field shape
 * ({@code PLATFORM}, {@code CONTENT_PROVIDERS}, {@code GAMEPLAY},
 * {@code NETWORK}). Service discovery goes through the thread context
 * classloader so providers packaged inside the mod jar are visible; when no
 * provider ships (for a Bookshelf-dependent add-on without the library), the
 * platform helper falls back to a dedicated-server neutral implementation and
 * the remaining services resolve to {@code null} rather than throwing during
 * bootstrap.</p>
 */
public final class Services {

    public static final IPlatformHelper PLATFORM;

    public static final CachedSupplier<List<IContentProvider>> CONTENT_PROVIDERS =
            CachedSupplier.cache(() -> loadMany(IContentProvider.class));

    public static final IGameplayHelper GAMEPLAY = loadOrNull(IGameplayHelper.class);

    public static final INetworkHandler NETWORK = loadOrNull(INetworkHandler.class);

    static {
        IPlatformHelper platform = loadOrNull(IPlatformHelper.class);
        PLATFORM = platform != null ? platform : new FallbackPlatformHelper();
    }

    private Services() {
    }

    public static <T> T load(Class<T> service) {
        T provider = loadOrNull(service);
        if (provider == null) {
            throw new NullPointerException("No Bookshelf service implementation found for " + service.getName());
        }
        return provider;
    }

    public static <T> List<T> loadMany(Class<T> service) {
        List<T> result = new ArrayList<>();
        for (T candidate : ServiceLoader.load(service)) {
            result.add(candidate);
        }
        return result;
    }

    private static <T> T loadOrNull(Class<T> service) {
        for (T candidate : ServiceLoader.load(service)) {
            return candidate;
        }
        return null;
    }

    private static final class FallbackPlatformHelper implements IPlatformHelper {

        private FallbackPlatformHelper() {
        }

        @Override
        public Path getGamePath() {
            return Path.of(".").toAbsolutePath();
        }

        @Override
        public Path getConfigPath() {
            return Path.of("config");
        }

        @Override
        public Path getModsPath() {
            return Path.of("mods");
        }

        @Override
        public boolean isModLoaded(String modId) {
            return false;
        }

        @Override
        public boolean isDevelopmentEnvironment() {
            return false;
        }

        @Override
        public PhysicalSide getPhysicalSide() {
            return PhysicalSide.SERVER;
        }

        @Override
        public Set<ModEntry> getLoadedMods() {
            return Set.of();
        }

        @Override
        public boolean isTestingEnvironment() {
            return false;
        }

        @Override
        public String getName() {
            return "puzzle";
        }

        @Override
        public <T extends AbstractContainerMenu> void unsafeRegisterMenu(
                ResourceLocation id, MenuRegister.ClientMenuFactory<T> factory) {
        }
    }
}
