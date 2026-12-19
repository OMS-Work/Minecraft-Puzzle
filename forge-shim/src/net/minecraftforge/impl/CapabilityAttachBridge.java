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

import dev.puzzle.platform.forge.family.attachment.AttachmentService;
import net.minecraft.core.Direction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.EventBus;

/**
 * Object-creation bridge for the Forge capability lane (ADR-0003 阶段 E / round7 阶段 E 创建钩子).
 *
 * <p>Static entry points are called from injected vanilla bytecode at the tail of the {@link Entity},
 * {@link BlockEntity}, {@link ItemStack} and {@link Level} constructors (see
 * {@code dev.puzzle.compat.AttachCreationHookCompat}). Each entry point builds a typed
 * {@link AttachCapabilitiesEvent} and posts it to the shared game bus; mod listeners attach their
 * providers through {@code addCapability}, which mirrors onto the family {@link AttachmentService}
 * under {@code owner = the freshly created object}.</p>
 *
 * <p>Performance / recursion guards:</p>
 * <ul>
 *   <li>cheap early-out: when no listener is registered for {@link AttachCapabilitiesEvent}, the
 *       bridge returns before building the event; this keeps the extremely frequent {@link ItemStack}
 *       construction path light while no capability mod is loaded;</li>
 *   <li>every post is wrapped so a listener failure cannot break the vanilla construction path;</li>
 *   <li>the bridge only stores the object reference and dispatches the event; it never constructs
 *       another vanilla object, so constructor re-entrancy is avoided.</li>
 * </ul>
 *
 * <p>The object-level {@link #resolve(Object, Capability, Direction)} helper reads the providers
 * attached to an owner (both auto-attached through the creation hook and explicitly attached
 * through the event) and resolves the requested token, first present optional winning.</p>
 */
public final class CapabilityAttachBridge {

    private CapabilityAttachBridge() {
    }

    /** Whether the game bus has any {@link AttachCapabilitiesEvent} listener. */
    private static boolean hasAttachListeners() {
        try {
            if (MinecraftForge.EVENT_BUS instanceof EventBus bus) {
                return bus.listenerCount(AttachCapabilitiesEvent.class) > 0;
            }
        } catch (Throwable ignored) {
            // Fall through to the conservative post-anyway path.
        }
        return true;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void fire(Object obj) {
        if (obj == null || !hasAttachListeners()) {
            return;
        }
        try {
            AttachCapabilitiesEvent event = new AttachCapabilitiesEvent(obj.getClass(), obj);
            MinecraftForge.EVENT_BUS.post(event);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] forge AttachCapabilitiesEvent bridge failed: " + failure);
        }
    }

    /** Called at the tail of the Entity constructor. */
    public static void onEntity(Object entity) {
        fire(entity);
    }

    /** Called at the tail of the BlockEntity constructor. */
    public static void onBlockEntity(Object blockEntity) {
        fire(blockEntity);
    }

    /** Called at the tail of the deepest ItemStack constructor. */
    public static void onItemStack(Object stack) {
        fire(stack);
    }

    /** Called at the tail of the Level constructor. */
    public static void onLevel(Object level) {
        fire(level);
    }

    /**
     * Resolve {@code capability} from every provider attached to {@code owner} (auto-attached
     * through the creation hook and explicitly attached through the event). The first present
     * optional wins; empty when no attached provider supplies the token.
     *
     * @param owner      the object the providers are attached to
     * @param capability token to resolve
     * @param side       capability side (block/fluid context); may be {@code null}
     */
    public static <T> LazyOptional<T> resolve(Object owner, Capability<T> capability, Direction side) {
        if (owner == null || capability == null) {
            return LazyOptional.empty();
        }
        for (AttachmentService.Entry entry : AttachmentService.global().entries(owner)) {
            if (entry.value() instanceof ICapabilityProvider provider) {
                LazyOptional<T> resolved = CapabilityManager.resolve(provider, capability, side);
                if (resolved != null && resolved.isPresent()) {
                    return resolved;
                }
            }
        }
        return LazyOptional.empty();
    }
}
