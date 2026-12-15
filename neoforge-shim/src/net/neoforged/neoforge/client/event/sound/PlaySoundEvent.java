/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
