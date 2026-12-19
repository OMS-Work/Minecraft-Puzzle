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
package net.neoforged.neoforge.event.enchanting;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.Event;

/** Fired when the level of an enchantment is queried on an item stack. */
public class GetEnchantmentLevelEvent extends Event {

    protected final ItemStack stack;
    protected final ItemEnchantments.Mutable enchantments;
    protected final Holder<Enchantment> targetEnchant;
    protected final HolderLookup.RegistryLookup<Enchantment> lookup;

    public GetEnchantmentLevelEvent(ItemStack stack, ItemEnchantments.Mutable enchantments,
                                    Holder<Enchantment> targetEnchant,
                                    HolderLookup.RegistryLookup<Enchantment> lookup) {
        this.stack = stack;
        this.enchantments = enchantments;
        this.targetEnchant = targetEnchant;
        this.lookup = lookup;
    }

    public ItemStack getStack() {
        return stack;
    }

    public ItemEnchantments.Mutable getEnchantments() {
        return enchantments;
    }

    public Holder<Enchantment> getTargetEnchant() {
        return targetEnchant;
    }

    public boolean isTargetting(Holder<Enchantment> enchantment) {
        return targetEnchant == enchantment;
    }

    public boolean isTargetting(ResourceKey<Enchantment> enchantment) {
        return targetEnchant.unwrapKey().map(enchantment::equals).orElse(false);
    }

    public Optional<Holder.Reference<Enchantment>> getHolder(ResourceKey<Enchantment> enchantment) {
        return lookup.get(enchantment);
    }

    public HolderLookup.RegistryLookup<Enchantment> getLookup() {
        return lookup;
    }
}
