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