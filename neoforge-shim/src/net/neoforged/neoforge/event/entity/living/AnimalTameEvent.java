/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

/** Fired when an animal is about to be tamed. */
public class AnimalTameEvent extends LivingEvent {

    private final Player tamer;

    public AnimalTameEvent(Animal animal, Player tamer) {
        super(animal);
        this.tamer = tamer;
    }

    public Animal getAnimal() {
        return (Animal) getEntity();
    }

    public Player getTamer() {
        return tamer;
    }
}
