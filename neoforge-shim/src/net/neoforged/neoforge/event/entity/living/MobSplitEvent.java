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
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired when a mob splits (e.g. slime); cancelling keeps it whole. */
public class MobSplitEvent extends LivingEvent implements ICancellableEvent {

    private final Mob parent;

    public MobSplitEvent(Mob parent) {
        super(parent);
        this.parent = parent;
    }

    public Mob getParent() {
        return parent;
    }
}
