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
package net.neoforged.neoforge.client.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;

/** Collects the reload listeners mods register during client setup and installs them on the manager. */
public final class ClientReloadListeners {
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static ReloadableResourceManager manager;
    private static int installed;
    private static final Set<PreparableReloadListener> INSTALLED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private ClientReloadListeners() {
    }

    private record Entry(ResourceLocation id, PreparableReloadListener listener) {
    }

    public static void add(ResourceLocation id, PreparableReloadListener listener) {
        if (listener != null) {
            ENTRIES.add(new Entry(id, listener));
        }
    }

    private static boolean shaderListenerInstalled;

    public static void attach(ReloadableResourceManager value) {
        if (value == null) {
            return;
        }
        PackType type = managerType(value);
        if (type != null && type != PackType.CLIENT_RESOURCES) {
            installServerFabricListeners(value);
            return;
        }
        manager = value;
        if (Boolean.getBoolean("puzzle.debug.events")) {
            System.out.println("[Puzzle] reload manager attached: " + value);
        }
        flush();
    }

    private static PackType managerType(ReloadableResourceManager value) {
        try {
            var field = value.getClass().getDeclaredField("type");
            field.setAccessible(true);
            Object type = field.get(value);
            if (type instanceof PackType packType) {
                return packType;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean serverListenersInstalled;

    @SuppressWarnings("unchecked")
    private static List<PreparableReloadListener> fabricPending(PackType type) {
        try {
            Class<?> helper = Class.forName("net.fabricmc.fabric.api.resource.ResourceManagerHelper");
            Object result = helper.getMethod("pendingFor", PackType.class).invoke(null, type);
            if (result instanceof List<?> list) {
                return (List<PreparableReloadListener>) list;
            }
        } catch (Throwable ignored) {
        }
        return List.of();
    }

    private static void installServerFabricListeners(ReloadableResourceManager server) {
        if (serverListenersInstalled) {
            return;
        }
        serverListenersInstalled = true;
        for (PreparableReloadListener listener : fabricPending(PackType.SERVER_DATA)) {
            try {
                register(server, listener);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] server reload listener failed: " + failure);
            }
        }
    }

    /** Installs listeners registered after the manager was created (client setup runs later). */
    public static void flush() {
        if (Boolean.getBoolean("puzzle.debug.events")) {
            System.out.println("[Puzzle] reload flush: manager=" + (manager != null)
                    + " entries=" + ENTRIES.size() + " installed=" + installed);
        }
        if (manager == null) {
            return;
        }
        int before = installed;
        while (installed < ENTRIES.size()) {
            Entry entry = ENTRIES.get(installed++);
            try {
                manager.registerReloadListener(entry.listener());
            } catch (Throwable failure) {
                System.out.println("[Puzzle] reload listener " + entry.id() + " failed: " + failure);
            }
        }
        if (Boolean.getBoolean("puzzle.debug.events")) {
            try {
                Class<?> shim = Class.forName("net.fabricmc.fabric.api.resource.ResourceManagerHelper");
                var pending = shim.getDeclaredField("PENDING");
                pending.setAccessible(true);
                System.out.println("[Puzzle] fabric shim class=" + shim + " loader=" + shim.getClassLoader()
                        + " pending=" + ((java.util.Collection<?>) pending.get(null)).size());
            } catch (Throwable failure) {
                System.out.println("[Puzzle] fabric shim probe failed: " + failure);
            }
        }
        installFabricShimListeners();
        installFabricListeners();
        if (manager != null && !shaderListenerInstalled) {
            shaderListenerInstalled = true;
            try {
                register(manager, (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm ->
                        ClientRegistrationDriver.fireShaders());
            } catch (Throwable failure) {
                System.out.println("[Puzzle] shader reload listener failed: " + failure);
            }
        }
        if (installed != before) {
            System.out.println("[Puzzle] client reload listeners installed: " + installed
                    + " gecko=" + geckoListeners());
        }
    }

    /** The manager allocates its listener list inside its constructor; when we install during construction the field can still be null, so seed it before calling through. */
    private static void register(ReloadableResourceManager manager, PreparableReloadListener listener) {
        try {
            manager.registerReloadListener(listener);
            return;
        } catch (NullPointerException missingList) {
            for (var field : manager.getClass().getDeclaredFields()) {
                if (List.class.isAssignableFrom(field.getType())) {
                    try {
                        field.setAccessible(true);
                        if (field.get(manager) == null) {
                            field.set(manager, new ArrayList<>());
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            manager.registerReloadListener(listener);
        }
    }

    /** Fabric API shim's pending set; the real implementation relies on mixins we do not apply. */
    private static java.util.List<String> INSTALLED_NAMES = new java.util.ArrayList<>();

    /** Whether GeckoLib (or another mod shipping it) registered model reload listeners. */
    public static boolean hasGeckoListener() {
        for (String name : INSTALLED_NAMES) {
            if (name.contains("gecko")) {
                return true;
            }
        }
        return false;
    }

    private static String geckoListeners() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (String name : INSTALLED_NAMES) {
            if (name.contains("gecko")) {
                names.add(name);
            }
        }
        return names.toString();
    }

    private static void installFabricShimListeners() {
        for (PreparableReloadListener reload : fabricPending(PackType.CLIENT_RESOURCES)) {
            if (INSTALLED.add(reload)) {
                try {
                    register(manager, reload);
                    INSTALLED_NAMES.add(reload.getClass().getName());
                    installed++;
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] fabric shim listener failed: " + failure);
                }
            }
        }
    }

    /** Fabric API's resource loader keeps its own listener set; GeckoLib (Fabric build) uses it. */
    private static void installFabricListeners() {
        try {
            Class<?> impl = Class.forName(
                    "net.fabricmc.fabric.impl.resource.loader.ResourceManagerHelperImpl");
            var field = impl.getDeclaredField("addedListeners");
            field.setAccessible(true);
            Object helper = impl.getMethod("get", net.minecraft.server.packs.PackType.class)
                    .invoke(null, net.minecraft.server.packs.PackType.CLIENT_RESOURCES);
            if (helper == null) {
                return;
            }
            if (Boolean.getBoolean("puzzle.debug.events")) {
                System.out.println("[Puzzle] fabric reload helper " + helper.getClass()
                        + " loader=" + helper.getClass().getClassLoader()
                        + " size=" + ((java.util.Collection<?>) field.get(helper)).size());
            }
            for (Object listener : (Iterable<?>) field.get(helper)) {
                if (listener instanceof PreparableReloadListener reload
                        && INSTALLED.add(reload)) {
                    try {
                        register(manager, reload);
                        INSTALLED_NAMES.add(reload.getClass().getName());
                        installed++;
                    } catch (Throwable failure) {
                        System.out.println("[Puzzle] fabric reload listener failed: " + failure);
                    }
                }
            }
        } catch (ClassNotFoundException ignored) {
            // Fabric API is optional; nothing to install.
        } catch (Throwable failure) {
            System.out.println("[Puzzle] could not install fabric reload listeners: " + failure);
        }
    }
}
