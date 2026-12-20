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
