/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Fired to decide whether a player may sleep; mutate the problem to refuse. */
public class CanPlayerSleepEvent extends PlayerEvent {

    private Player.BedSleepingProblem problem;

    public CanPlayerSleepEvent(ServerPlayer player, Player.BedSleepingProblem problem) {
        super(player);
        this.problem = problem;
    }

    @Override
    public ServerPlayer getEntity() {
        return (ServerPlayer) super.getEntity();
    }

    public Player.BedSleepingProblem getProblem() {
        return problem;
    }

    public void setProblem(Player.BedSleepingProblem problem) {
        this.problem = problem;
    }
}
