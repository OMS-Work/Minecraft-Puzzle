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
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Critical hit event. */
public class CriticalHitEvent extends PlayerEvent {

    private final Entity target;
    private final boolean vanillaCritical;
    private boolean critical;
    private final float damageModifier;

    public CriticalHitEvent(Player player, Entity target, boolean vanillaCritical,
                            float damageModifier) {
        super(player);
        this.target = target;
        this.vanillaCritical = vanillaCritical;
        this.critical = vanillaCritical;
        this.damageModifier = damageModifier;
    }

    public Entity getTarget() {
        return target;
    }

    public boolean isVanillaCritical() {
        return vanillaCritical;
    }

    public boolean isCriticalHit() {
        return critical;
    }

    public void setCriticalHit(boolean critical) {
        this.critical = critical;
    }

    public float getDamageModifier() {
        return damageModifier;
    }
}
