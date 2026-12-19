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
 */
public final class ForgeReloadListeners {

    private record Entry(ResourceLocation id, PreparableReloadListener listener) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Set<PreparableReloadListener> INSTALLED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static ResourceManager manager;
    private static int installed;

    private ForgeReloadListeners() {
    }

    /** Registers a listener; installs it right away when a manager is already attached. */
    public static synchronized void add(ResourceLocation id, PreparableReloadListener listener) {
        if (listener == null) {
            return;
        }
        ENTRIES.add(new Entry(id, listener));
        if (manager != null) {
            installPending(manager);
        }
    }

    /** Attaches the live manager and installs pending listeners, without triggering a reload. */
    public static synchronized void attach(ResourceManager value) {
        if (value == null) {
            return;
        }
        manager = value;
        installPending(value);
    }

    /**
     * Installs pending listeners onto the given manager and runs each
     * {@link ResourceManagerReloadListener} callback once against it. This is the dedicated-server
     * bridge entry: vanilla does not wrap the server manager in a reloadable manager here, so the
     * bridge triggers the reload after the resource pipeline completes.
     */
    public static synchronized void installAndInvokePending(ResourceManager value) {
        if (value == null) {
            return;
        }
        manager = value;
        installPending(value);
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

    private static void installPending(ResourceManager value) {
        while (installed < ENTRIES.size()) {
            Entry entry = ENTRIES.get(installed++);
            if (!INSTALLED.add(entry.listener())) {
                continue;
            }
            if (value instanceof ReloadableResourceManager reloadable) {
                register(reloadable, entry.listener());
            }
            // MultiPackResourceManager has no listener list; the bridge invokes the callback directly.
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

    /** Listeners already installed (for diagnostics / self-tests). */
    public static synchronized int installedCount() {
        return installed;
    }
}
