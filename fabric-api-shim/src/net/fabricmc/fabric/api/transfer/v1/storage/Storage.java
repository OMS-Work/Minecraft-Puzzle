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
package net.fabricmc.fabric.api.transfer.v1.storage;

import java.util.Collections;
import java.util.Iterator;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/** A container of transferable resources. */
public interface Storage<T> extends Iterable<StorageView<T>> {

    @SuppressWarnings("unchecked")
    static <T> Storage<T> empty() {
        return (Storage<T>) EmptyStorage.INSTANCE;
    }

    default boolean supportsInsertion() {
        return true;
    }

    long insert(T resource, long maxAmount, TransactionContext transaction);

    default boolean supportsExtraction() {
        return true;
    }

    long extract(T resource, long maxAmount, TransactionContext transaction);

    @Override
    Iterator<StorageView<T>> iterator();

    default Iterator<StorageView<T>> nonEmptyIterator() {
        return iterator();
    }

    default Iterable<StorageView<T>> nonEmptyViews() {
        return this;
    }

    default long getVersion() {
        return 0L;
    }

    @SuppressWarnings("unchecked")
    static <T> Class<Storage<T>> asClass() {
        return (Class<Storage<T>>) (Class<?>) Storage.class;
    }

    final class EmptyStorage implements Storage<Object> {
        static final EmptyStorage INSTANCE = new EmptyStorage();

        @Override
        public long insert(Object resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long extract(Object resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public Iterator<StorageView<Object>> iterator() {
            return Collections.emptyIterator();
        }
    }
}
