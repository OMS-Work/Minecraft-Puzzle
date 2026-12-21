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
package net.fabricmc.fabric.api.attachment.v1;

import dev.puzzle.compat.FabricAttachmentBridge;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Default attachment accessors injected into the vanilla attachment holder classes. */
public interface AttachmentTarget {

    @SuppressWarnings("unchecked")
    default <A> A getAttached(AttachmentType<A> type) {
        return (A) FabricAttachmentBridge.get(this, type);
    }

    default <A> A getAttachedOrThrow(AttachmentType<A> type) {
        A value = getAttached(type);
        if (value == null) {
            throw new IllegalStateException("No value attached for " + type.identifier());
        }
        return value;
    }

    default <A> A getAttachedOrSet(AttachmentType<A> type, A value) {
        A existing = getAttached(type);
        if (existing != null) {
            return existing;
        }
        setAttached(type, value);
        return value;
    }

    default <A> A getAttachedOrCreate(AttachmentType<A> type, Supplier<A> factory) {
        A existing = getAttached(type);
        if (existing != null) {
            return existing;
        }
        A created = factory.get();
        if (created != null) {
            setAttached(type, created);
        }
        return created;
    }

    default <A> A getAttachedOrCreate(AttachmentType<A> type) {
        return getAttachedOrCreate(type, type.initializer() == null ? () -> null : type.initializer());
    }

    default <A> A getAttachedOrElse(AttachmentType<A> type, A fallback) {
        A existing = getAttached(type);
        return existing == null ? fallback : existing;
    }

    default <A> A getAttachedOrGet(AttachmentType<A> type, Supplier<A> factory) {
        return getAttachedOrCreate(type, factory);
    }

    default <A> A setAttached(AttachmentType<A> type, A value) {
        if (value == null) {
            return removeAttached(type);
        }
        return (A) FabricAttachmentBridge.set(this, type, value);
    }

    default boolean hasAttached(AttachmentType<?> type) {
        return FabricAttachmentBridge.has(this, type);
    }

    default <A> A removeAttached(AttachmentType<A> type) {
        return (A) FabricAttachmentBridge.remove(this, type);
    }

    default <A> A modifyAttached(AttachmentType<A> type, UnaryOperator<A> modifier) {
        A current = getAttachedOrCreate(type);
        A updated = modifier.apply(current);
        setAttached(type, updated);
        return updated;
    }
}
