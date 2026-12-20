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
