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
