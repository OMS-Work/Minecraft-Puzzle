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
