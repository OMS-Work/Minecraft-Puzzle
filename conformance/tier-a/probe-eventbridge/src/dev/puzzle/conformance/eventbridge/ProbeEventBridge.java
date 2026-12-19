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
