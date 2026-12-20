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
