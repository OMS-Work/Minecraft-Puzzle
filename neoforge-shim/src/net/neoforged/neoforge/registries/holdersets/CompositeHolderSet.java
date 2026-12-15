/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.holdersets;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Base for holder sets built from several component holder sets.
 * Subclasses supply the concrete set via {@link #createSet()}.
 */
public abstract class CompositeHolderSet<T> extends HolderSet.ListBacked<T> implements ICustomHolderSet<T> {

    public abstract List<HolderSet<T>> getIncludeComponents();

    public abstract List<HolderSet<T>> getExcludeComponents();

    public abstract void clear();

    protected abstract Set<Holder<T>> createSet();

    private volatile List<Holder<T>> cachedContents;

    @Override
    protected List<Holder<T>> contents() {
        List<Holder<T>> contents = this.cachedContents;
        if (contents == null) {
            contents = List.copyOf(createSet());
            this.cachedContents = contents;
        }
        return contents;
    }

    @Override
    public boolean contains(Holder<T> holder) {
        return createSet().contains(holder);
    }

    @Override
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
        return Either.right(contents());
    }

    @Override
    public Optional<TagKey<T>> unwrapKey() {
        return Optional.empty();
    }
}
