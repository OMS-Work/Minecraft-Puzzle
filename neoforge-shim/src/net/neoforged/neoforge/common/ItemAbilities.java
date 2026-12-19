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
package net.neoforged.neoforge.common;

/** Built-in item abilities. */
public final class ItemAbilities {

    public static final ItemAbility AXE_STRIP = new ItemAbility("axe_strip");
    public static final ItemAbility AXE_SCRAPE = new ItemAbility("axe_scrape");
    public static final ItemAbility AXE_WAX_OFF = new ItemAbility("axe_wax_off");
    public static final ItemAbility SHOVEL_FLATTEN = new ItemAbility("shovel_flatten");
    public static final ItemAbility SHEARS_HARVEST = new ItemAbility("shears_harvest");
    public static final ItemAbility SHEARS_CARVE = new ItemAbility("shears_carve");
    public static final ItemAbility SHEARS_DISABLE = new ItemAbility("shears_disable");
    public static final ItemAbility SHEARS_TRIM = new ItemAbility("shears_trim");
    public static final ItemAbility SWORD_DIG = new ItemAbility("sword_dig");
    public static final ItemAbility SWORD_SWEEP = new ItemAbility("sword_sweep");
    public static final ItemAbility AXE_DIG = new ItemAbility("axe_dig");
    public static final ItemAbility HOE_DIG = new ItemAbility("hoe_dig");
    public static final ItemAbility HOE_TILL = new ItemAbility("hoe_till");
    public static final ItemAbility SHOVEL_DIG = new ItemAbility("shovel_dig");
    public static final ItemAbility PICKAXE_DIG = new ItemAbility("pickaxe_dig");
    public static final ItemAbility SHIELD_BLOCK = new ItemAbility("shield_block");
    public static final ItemAbility FISHING_ROD_CAST = new ItemAbility("fishing_rod_cast");
    public static final ItemAbility TRIDENT_THROW = new ItemAbility("trident_throw");
    public static final ItemAbility TRIDENT_SPIN_ATTACK = new ItemAbility("trident_spin_attack");
    public static final ItemAbility BOW_SHOOT = new ItemAbility("bow_shoot");
    public static final ItemAbility CROSSBOW_SHOOT = new ItemAbility("crossbow_shoot");

    public static final java.util.Set<ItemAbility> DEFAULT_SWORD_ACTIONS = java.util.Set.of(SWORD_DIG, SWORD_SWEEP);
    public static final java.util.Set<ItemAbility> DEFAULT_AXE_ACTIONS =
            java.util.Set.of(AXE_DIG, AXE_STRIP, AXE_SCRAPE, AXE_WAX_OFF);
    public static final java.util.Set<ItemAbility> DEFAULT_PICKAXE_ACTIONS = java.util.Set.of(PICKAXE_DIG);
    public static final java.util.Set<ItemAbility> DEFAULT_SHOVEL_ACTIONS = java.util.Set.of(SHOVEL_DIG, SHOVEL_FLATTEN);
    public static final java.util.Set<ItemAbility> DEFAULT_HOE_ACTIONS = java.util.Set.of(HOE_DIG, HOE_TILL);
    public static final java.util.Set<ItemAbility> DEFAULT_SHEARS_ACTIONS =
            java.util.Set.of(SHEARS_HARVEST, SHEARS_CARVE, SHEARS_DISABLE, SHEARS_TRIM);
    public static final java.util.Set<ItemAbility> DEFAULT_SHIELD_ACTIONS = java.util.Set.of(SHIELD_BLOCK);
    public static final java.util.Set<ItemAbility> DEFAULT_FISHING_ACTIONS = java.util.Set.of(FISHING_ROD_CAST);
    public static final java.util.Set<ItemAbility> DEFAULT_BOW_ACTIONS = java.util.Set.of(BOW_SHOOT);
    public static final java.util.Set<ItemAbility> DEFAULT_CROSSBOW_ACTIONS = java.util.Set.of(CROSSBOW_SHOOT);
    public static final java.util.Set<ItemAbility> DEFAULT_TRIDENT_ACTIONS =
            java.util.Set.of(TRIDENT_THROW, TRIDENT_SPIN_ATTACK);

    private ItemAbilities() {
    }
}
