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
package dev.puzzle.conformance.lifecycle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Tier A probe: mod-bus lifecycle event order.
 *
 * <p>Records the lifecycle stages the mod bus posts, in post order, so the conformance report can
 * assert the loader fires common-setup → load-complete → server-started in the right sequence.</p>
 */
@Mod("probe-lifecycle")
public final class ProbeLifecycle {

    private static final List<String> EVENT_ORDER = Collections.synchronizedList(new ArrayList<>());

    public ProbeLifecycle() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::loadComplete);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                ServerStartedEvent.class, this::serverStarted);
        EVENT_ORDER.add("construct");
        System.out.println("[probe-lifecycle] constructed");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        EVENT_ORDER.add("FMLCommonSetupEvent");
        System.out.println("[probe-lifecycle] common setup");
    }

    private void loadComplete(FMLLoadCompleteEvent event) {
        EVENT_ORDER.add("FMLLoadCompleteEvent");
        System.out.println("[probe-lifecycle] load complete");
    }

    private void serverStarted(ServerStartedEvent event) {
        EVENT_ORDER.add("ServerStartedEvent");
        System.out.println("[probe-lifecycle] server started");
    }

    /** Lifecycle stages observed so far, in post order. */
    public static List<String> eventOrder() {
        return Collections.unmodifiableList(EVENT_ORDER);
    }
}
