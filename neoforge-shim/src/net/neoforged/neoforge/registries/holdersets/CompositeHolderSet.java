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
