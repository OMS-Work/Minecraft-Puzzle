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
package net.fabricmc.fabric.api.transfer.v1.transaction;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Minimal single-threaded transaction implementation. */
public interface Transaction extends AutoCloseable, TransactionContext {

    enum Lifecycle {
        NONE, OPEN, CLOSING, OUTER_CLOSING
    }

    ThreadLocal<SimpleTransaction> CURRENT = new ThreadLocal<>();

    static Transaction openOuter() {
        SimpleTransaction tx = new SimpleTransaction(null, 1);
        CURRENT.set(tx);
        return tx;
    }

    static boolean isOpen() {
        return CURRENT.get() != null;
    }

    static Lifecycle getLifecycle() {
        SimpleTransaction tx = CURRENT.get();
        return tx == null ? Lifecycle.NONE : Lifecycle.OPEN;
    }

    static Transaction openNested(TransactionContext context) {
        int depth = context == null ? 1 : context.nestingDepth() + 1;
        return new SimpleTransaction(context, depth);
    }

    static TransactionContext getCurrentUnsafe() {
        return CURRENT.get();
    }

    void abort();

    void commit();

    @Override
    void close();

    final class SimpleTransaction implements Transaction {
        private final TransactionContext parent;
        private final int depth;
        private final List<CloseCallback> closeCallbacks = new CopyOnWriteArrayList<>();
        private final List<OuterCloseCallback> outerCallbacks = new CopyOnWriteArrayList<>();
        private boolean aborted;
        private boolean closed;

        SimpleTransaction(TransactionContext parent, int depth) {
            this.parent = parent;
            this.depth = depth;
        }

        @Override
        public Transaction openNested() {
            return Transaction.openNested(this);
        }

        @Override
        public int nestingDepth() {
            return depth;
        }

        @Override
        public Transaction getOpenTransaction(int depth) {
            if (depth == this.depth) {
                return this;
            }
            return parent == null ? null : parent.getOpenTransaction(depth);
        }

        @Override
        public void addCloseCallback(CloseCallback callback) {
            closeCallbacks.add(callback);
        }

        @Override
        public void addOuterCloseCallback(OuterCloseCallback callback) {
            outerCallbacks.add(callback);
        }

        @Override
        public void abort() {
            aborted = true;
        }

        @Override
        public void commit() {
            aborted = false;
        }

        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            Result result = aborted ? Result.ABORTED : Result.COMMITTED;
            for (CloseCallback callback : closeCallbacks) {
                callback.onClose(this, result);
            }
            if (parent == null && CURRENT.get() == this) {
                CURRENT.remove();
            }
            for (OuterCloseCallback callback : outerCallbacks) {
                callback.afterOuterClose(result);
            }
        }
    }
}
