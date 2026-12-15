/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
