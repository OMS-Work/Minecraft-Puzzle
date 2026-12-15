/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
