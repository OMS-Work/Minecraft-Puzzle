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
package dev.puzzle.compat;

import java.util.ServiceLoader;

/** Service lookup with a direct NeoForge-provider fallback. */
public final class CatnipBridge {

    private CatnipBridge() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T load(Class<T> service) {
        try {
            return ServiceLoader.load(service, service.getClassLoader()).findFirst().orElseThrow();
        } catch (Throwable failure) {
            String[] candidates = switch (service.getSimpleName()) {
                case "PlatformHelper" -> new String[]{"net.createmod.catnip.platform.NeoForgePlatformHelper"};
                case "ModHooksHelper" -> new String[]{"net.createmod.catnip.platform.NeoForgeHooksHelper"};
                case "NetworkHelper" -> new String[]{"net.createmod.catnip.platform.NeoForgeNetworkHelper"};
                case "ModFluidHelper" -> new String[]{"net.createmod.catnip.platform.NeoForgeModFluidHelper"};
                case "FluidRenderHelper" -> new String[]{
                        "net.createmod.catnip.platform.NeoForgeFluidRenderHelper"};
                default -> new String[0];
            };
            for (String candidate : candidates) {
                try {
                    return (T) Class.forName(candidate, true, service.getClassLoader())
                            .getDeclaredConstructor().newInstance();
                } catch (Throwable providerFailure) {
                    System.out.println("[Puzzle] catnip provider " + candidate + " failed: "
                            + providerFailure);
                }
            }
            throw new IllegalStateException("no provider for " + service.getName(), failure);
        }
    }
}
