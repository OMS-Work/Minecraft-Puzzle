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

import com.mojang.serialization.Codec;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Factory for typed attachment keys. */
public final class AttachmentRegistry {

    public interface Builder<A> {
        Builder<A> persistent(Codec<A> codec);

        Builder<A> copyOnDeath();

        Builder<A> initializer(Supplier<A> initializer);

        Builder<A> syncWith(StreamCodec<? super RegistryFriendlyByteBuf, A> codec, AttachmentSyncPredicate predicate);

        AttachmentType<A> buildAndRegister(ResourceLocation id);
    }

    private AttachmentRegistry() {
    }

    public static <A> Builder<A> builder() {
        return new SimpleBuilder<>();
    }

    public static <A> AttachmentType<A> create(ResourceLocation id) {
        return AttachmentRegistry.<A>builder().buildAndRegister(id);
    }

    public static <A> AttachmentType<A> create(ResourceLocation id, Consumer<Builder<A>> consumer) {
        Builder<A> builder = builder();
        if (consumer != null) {
            consumer.accept(builder);
        }
        return builder.buildAndRegister(id);
    }

    public static <A> AttachmentType<A> createDefaulted(ResourceLocation id, Supplier<A> initializer) {
        return AttachmentRegistry.<A>builder().initializer(initializer).buildAndRegister(id);
    }

    public static <A> AttachmentType<A> createPersistent(ResourceLocation id, Codec<A> codec) {
        return AttachmentRegistry.<A>builder().persistent(codec).buildAndRegister(id);
    }

    private static final class SimpleBuilder<A> implements Builder<A> {
        private Codec<A> codec;
        private boolean copyOnDeath;
        private Supplier<A> initializer;
        private boolean synced;
        private StreamCodec<?, A> syncCodec;
        private AttachmentSyncPredicate syncPredicate;

        @Override
        public Builder<A> persistent(Codec<A> codec) {
            this.codec = codec;
            return this;
        }

        @Override
        public Builder<A> copyOnDeath() {
            this.copyOnDeath = true;
            return this;
        }

        @Override
        public Builder<A> initializer(Supplier<A> initializer) {
            this.initializer = initializer;
            return this;
        }

        @Override
        public Builder<A> syncWith(StreamCodec<? super RegistryFriendlyByteBuf, A> codec, AttachmentSyncPredicate predicate) {
            this.syncCodec = codec;
            this.syncPredicate = predicate;
            this.synced = true;
            return this;
        }

        @Override
        public AttachmentType<A> buildAndRegister(ResourceLocation id) {
            return new SimpleAttachmentType<>(id, codec, copyOnDeath, initializer, synced);
        }
    }

    private record SimpleAttachmentType<A>(ResourceLocation identifier, Codec<A> persistenceCodec,
                                           boolean copyOnDeath, Supplier<A> initializer, boolean isSynced)
            implements AttachmentType<A> {
    }
}
