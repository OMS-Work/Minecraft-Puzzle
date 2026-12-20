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
package net.neoforged.neoforge.common.util;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

/** Sound type backed by sound events. */
public class DeferredSoundType extends SoundType {

    public DeferredSoundType(float volume, float pitch, SoundEvent breakSound, SoundEvent stepSound,
                             SoundEvent placeSound, SoundEvent hitSound, SoundEvent fallSound) {
        super(volume, pitch, breakSound, stepSound, placeSound, hitSound, fallSound);
    }

    public DeferredSoundType(float volume, float pitch,
                             java.util.function.Supplier<SoundEvent> breakSound,
                             java.util.function.Supplier<SoundEvent> stepSound,
                             java.util.function.Supplier<SoundEvent> placeSound,
                             java.util.function.Supplier<SoundEvent> hitSound,
                             java.util.function.Supplier<SoundEvent> fallSound) {
        super(volume, pitch, breakSound.get(), stepSound.get(), placeSound.get(), hitSound.get(),
                fallSound.get());
    }
}
