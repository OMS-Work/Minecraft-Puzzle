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
package net.neoforged.neoforge.registries.holdersets;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Base for holder sets built from several component holder sets. Subclasses supply the concrete set via {@link #createSet()}. */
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
