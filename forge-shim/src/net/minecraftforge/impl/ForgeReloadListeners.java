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
package net.minecraftforge.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Collects the server-side reload listeners Forge mods register through
 * {@link net.minecraftforge.event.AddReloadListenerEvent} and installs them against the live server
 * resource manager.
 *
 * <p>Vanilla dedicated server boots with a {@code MultiPackResourceManager} (it does not create the
 * {@code ReloadableResourceManager} wrapper that holds the listener list), so the listener is also
 * run explicitly by the dedicated-server bridge once the resource pipeline has completed
 * (ServerStartedEvent). On any {@code ReloadableResourceManager} that does exist (e.g. the client),
 * the listener is registered through the normal {@code registerReloadListener} path instead.</p>
 *
 * <p><b>Reload lifecycle</b>: a datapack reload can replace the resource manager. Every previously
 * registered listener is re-installed onto the replacement manager (deduplicated per manager); the
 * collector keeps no "installed once" cursor that would drop listeners on the second manager.
 * Network channels and configs are mod-construction-time registrations that persist across a vanilla
 * reload (mods are not reconstructed); the config registry re-reads persisted values through
 * {@code reloadRegistered} rather than being re-registered.</p>
 */
public final class ForgeReloadListeners {

    private record Entry(ResourceLocation id, PreparableReloadListener listener) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    /** Listeners already installed per manager identity, so a replacement manager does not duplicate them. */
    private static final Map<ResourceManager, Set<PreparableReloadListener>> INSTALLED_BY_MANAGER =
            new IdentityHashMap<>();
    private static ResourceManager manager;

    private ForgeReloadListeners() {
    }

    /** Registers a listener; installs it right away when a manager is already attached. */
    public static synchronized void add(ResourceLocation id, PreparableReloadListener listener) {
        if (listener == null) {
            return;
        }
        ENTRIES.add(new Entry(id, listener));
        if (manager != null) {
            installAll(manager);
        }
    }

    /** Attaches the live manager and (re)installs all registered listeners, without triggering a reload. */
    public static synchronized void attach(ResourceManager value) {
        if (value == null) {
            return;
        }
        manager = value;
        installAll(value);
    }

    /**
     * Installs all registered listeners onto the given manager and runs each
     * {@link ResourceManagerReloadListener} callback once against it. This is the dedicated-server
     * bridge entry: vanilla does not wrap the server manager in a reloadable manager here, so the
     * bridge triggers the reload after the resource pipeline completes.
     */
    public static synchronized void installAndInvokePending(ResourceManager value) {
        if (value == null) {
            return;
        }
        manager = value;
        installAll(value);
        for (Entry entry : ENTRIES) {
            if (entry.listener() instanceof ResourceManagerReloadListener reloadListener) {
                try {
                    reloadListener.onResourceManagerReload(value);
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] forge reload listener " + entry.id() + " invoke failed: "
                            + failure);
                }
            }
        }
    }

    /** (Re)installs every registered listener onto the given manager, deduplicated per manager. */
    private static void installAll(ResourceManager value) {
        Set<PreparableReloadListener> installed = INSTALLED_BY_MANAGER.computeIfAbsent(value,
                key -> Collections.newSetFromMap(new IdentityHashMap<>()));
        if (value instanceof ReloadableResourceManager reloadable) {
            for (Entry entry : ENTRIES) {
                if (installed.add(entry.listener())) {
                    register(reloadable, entry.listener());
                }
            }
        } else {
            // MultiPackResourceManager has no listener list; the bridge invokes the callback
            // directly. Record the manager identity so a later replacement manager is tracked.
            installed.addAll(ENTRIES.stream().map(Entry::listener).toList());
        }
    }

    private static void register(ReloadableResourceManager target, PreparableReloadListener listener) {
        try {
            target.registerReloadListener(listener);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] forge reload listener registration failed: " + failure);
        }
    }

    /** Total listeners registered through this collector (for diagnostics / self-tests). */
    public static synchronized int registeredCount() {
        return ENTRIES.size();
    }

    /** Listeners installed on the currently attached manager (for diagnostics / self-tests). */
    public static synchronized int installedCount() {
        if (manager == null) {
            return 0;
        }
        Set<PreparableReloadListener> installed = INSTALLED_BY_MANAGER.get(manager);
        return installed == null ? 0 : installed.size();
    }

    /** Listeners installed on the given manager (for diagnostics / self-tests). */
    public static synchronized int installedOn(ResourceManager value) {
        Set<PreparableReloadListener> installed = INSTALLED_BY_MANAGER.get(value);
        return installed == null ? 0 : installed.size();
    }
}
