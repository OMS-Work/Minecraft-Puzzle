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
package net.neoforged.neoforge.client.event.sound;

import net.minecraft.client.sounds.SoundManager;
import net.neoforged.bus.api.Event;

/** Posted before a sound is played on the client; cancelable to suppress it. */
public class PlaySoundEvent extends Event {

    private final SoundManager manager;
    private final String name;

    public PlaySoundEvent(SoundManager manager, String name) {
        this.manager = manager;
        this.name = name;
    }

    public SoundManager getEngine() {
        return manager;
    }

    public String getName() {
        return name;
    }
}
