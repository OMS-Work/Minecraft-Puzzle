/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.holdersets;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

/**
 * A type of holder set that can be (de)serialized from a datapack.
 * Mods register concrete types into the {@code neoforge:holder_set_types} registry.
 */
public interface HolderSetType {

    <T> MapCodec<? extends ICustomHolderSet<T>> makeCodec(
            ResourceKey<? extends Registry<T>> registryKey,
            Codec<Holder<T>> holderCodec,
            boolean forceList);

    <T> StreamCodec<RegistryFriendlyByteBuf, ? extends ICustomHolderSet<T>> makeStreamCodec(
            ResourceKey<? extends Registry<T>> registryKey);
}
