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

import net.darkhax.bookshelf.common.api.util.IPlatformHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/**
 * Bookshelf service locator (minimal fallback shape for EnchdescMod 21.1.11).
 *
 * <p>Exposes {@link #PLATFORM} with a platform-neutral fallback implementation so mods that only
 * probe {@code Services.PLATFORM.isPhysicalClient()} during construction can proceed. Other
 * Bookshelf services (content/gameplay/network) are not shimmed. When the real Bookshelf mod is
 * installed its classes are loaded ahead of this fallback.</p>
 */
public final class Services {

    public static final IPlatformHelper PLATFORM = new FallbackPlatformHelper();

    private Services() {
    }

    public static <T> T load(Class<T> service) {
        for (T candidate : ServiceLoader.load(service, Services.class.getClassLoader())) {
            return candidate;
        }
        throw new NullPointerException("No Bookshelf service implementation found for " + service.getName());
    }

    public static <T> List<T> loadMany(Class<T> service) {
        List<T> result = new ArrayList<>();
        for (T candidate : ServiceLoader.load(service, Services.class.getClassLoader())) {
            result.add(candidate);
        }
        return result;
    }

    private static final class FallbackPlatformHelper implements IPlatformHelper {
        private FallbackPlatformHelper() {
        }
    }
}