/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.entity;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** Fired when an experience orb picks the player it follows; mods may redirect the target. */
public class XpOrbTargetingEvent extends EntityEvent {

    private final ExperienceOrb xpOrb;
    private Player followingPlayer;

    public XpOrbTargetingEvent(ExperienceOrb xpOrb, Player followingPlayer) {
        super(xpOrb);
        this.xpOrb = xpOrb;
        this.followingPlayer = followingPlayer;
    }

    public ExperienceOrb getXpOrb() {
        return xpOrb;
    }

    public Player getFollowingPlayer() {
        return followingPlayer;
    }

    public void setFollowingPlayer(Player followingPlayer) {
        this.followingPlayer = followingPlayer;
    }
}
