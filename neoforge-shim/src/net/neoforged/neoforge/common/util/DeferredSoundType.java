/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
