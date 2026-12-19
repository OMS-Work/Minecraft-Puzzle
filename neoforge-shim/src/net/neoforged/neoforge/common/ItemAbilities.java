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
