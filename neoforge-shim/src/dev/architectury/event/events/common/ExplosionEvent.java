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
package dev.architectury.event.events.common;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Architectury API 13.0.8 {@code dev.architectury.event.events.common.ExplosionEvent} (fields and
 * nested listener interfaces verified against {@code architectury-13.0.8-neoforge.jar} with
 * {@code javap}).
 *
 * <p>{@link #PRE} ← Forge {@code ExplosionEvent.Start} (interrupting-false cancels);
 * {@link #DETONATE} ← Forge {@code ExplosionEvent.Detonate}. The self-test exercises the forward
 * with a synthetic Forge event. Residual: the real MC runtime source that posts explosion events
 * on a live server is not yet wired.</p>
 */
public interface ExplosionEvent {

    Event<Pre> PRE = EventFactory.createEventResult(Pre.class);

    Event<Detonate> DETONATE = EventFactory.createLoop(Detonate.class);

    interface Pre {
        EventResult explode(Level level, Explosion explosion);
    }

    interface Detonate {
        void explode(Level level, Explosion explosion, List<Entity> affectedEntities);
    }
}