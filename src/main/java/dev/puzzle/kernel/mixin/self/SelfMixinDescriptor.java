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
package dev.puzzle.kernel.mixin.self;

import java.util.List;

/**
 * A parsed mixin descriptor: everything the native injector applies to one target class.
 *
 * @param targetBinaryName  dotted binary name of the target class (e.g. {@code "demo.Target"})
 * @param injects           {@code @Inject} hooks
 * @param shadows           {@code @Shadow} fields
 * @param accessors         {@code @Accessor} generated members
 * @param invokers          {@code @Invoker} generated members
 */
public record SelfMixinDescriptor(
        String targetBinaryName,
        List<SelfInjectEntry> injects,
        List<SelfShadowField> shadows,
        List<SelfAccessorEntry> accessors,
        List<SelfInvokerEntry> invokers) {

    /** Internal (slash-separated) target class name used by bytecode references. */
    public String targetInternalName() {
        return targetBinaryName.replace('.', '/');
    }
}
