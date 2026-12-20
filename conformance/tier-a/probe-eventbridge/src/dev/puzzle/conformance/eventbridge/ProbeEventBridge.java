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
package dev.puzzle.conformance.eventbridge;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: declarative event-bridge coverage (LONGTAIL_PLAN §2.3).
 *
 * <p>At compile time the probe references the five event types wired by the declarative
 * {@code EventBridgeRule} registry — {@link PlayerXpEvent.PickupXp},
 * {@link PlayerInteractEvent.RightClickEmpty}, {@link PlayerInteractEvent.LeftClickBlock},
 * {@link PlayerInteractEvent.EntityInteract}, and {@link PlayerInteractEvent.EntityInteractSpecific} —
 * so their shapes (constructors, getters, cancel semantics) must resolve against the packaged
 * shims. At runtime it subscribes one listener per event on the Forge event bus and prints a
 * registration marker; when the bridge fires, each listener records a hit marker the conformance
 * harness can assert in the run log.</p>
 *
 * <p>This probe does not depend on a hand-written compat class: the bridge injection points are
 * declared purely by {@code EventBridgeRules} and exercised by the kernel-gate self-test.</p>
 */
@Mod("probe-eventbridge")
public final class ProbeEventBridge {

    /** Total bridge callbacks observed during the run (evidence the bridge fired end to end). */
    private static int bridgeHits;

    public ProbeEventBridge() {
        IEventBus bus = MinecraftForge.EVENT_BUS;

        bus.addListener((PlayerXpEvent.PickupXp event) ->
                recordHit("pickup-xp", "orb=" + event.getOrb()));
        bus.addListener((PlayerInteractEvent.RightClickEmpty event) ->
                recordHit("right-click-empty", "hand=" + event.getHand()));
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) ->
                recordHit("left-click-block", "pos=" + event.getPos() + " face=" + event.getFace()
                        + " action=" + event.getAction()));
        bus.addListener((PlayerInteractEvent.EntityInteract event) ->
                recordHit("entity-interact", "target=" + event.getTarget()));
        bus.addListener((PlayerInteractEvent.EntityInteractSpecific event) ->
                recordHit("entity-interact-specific", "target=" + event.getTarget()
                        + " localPos=" + event.getLocalPos()));

        System.out.println("[probe-eventbridge] constructed; listeners registered for "
                + "pickup-xp, right-click-empty, left-click-block, entity-interact, entity-interact-specific");
    }

    private static void recordHit(String bridge, String detail) {
        bridgeHits++;
        System.out.println("[probe-eventbridge] bridge hit: " + bridge + " #" + bridgeHits + " " + detail);
    }

    /** Exposed for diagnostics; the runtime report counts observed bridge callbacks. */
    public static int bridgeHits() {
        return bridgeHits;
    }
}
