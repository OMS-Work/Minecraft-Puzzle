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
package dev.puzzle.platform.forge.family.lifecycle;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a single-parameter method as an event handler for {@link EventBus#registerAnnotated(Object)}.
 * Shape mirrors Forge's {@code @SubscribeEvent} (priority + receive-cancelled flag);
 * {@link EventBus} also recognises the platform annotations by name
 * ({@code net.minecraftforge.eventbus.api.SubscribeEvent} / {@code net.neoforged.bus.api.SubscribeEvent})
 * without taking a compile-time dependency on them.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Subscribe {

    /** Dispatch priority; higher weights run first (HIGHEST first, MONITOR last). */
    EventPriority priority() default EventPriority.NORMAL;

    /** Whether the handler still receives events after another handler canceled them. */
    boolean receiveCancelled() default false;
}