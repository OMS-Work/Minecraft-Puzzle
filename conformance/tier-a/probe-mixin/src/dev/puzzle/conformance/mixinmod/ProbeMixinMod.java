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
package dev.puzzle.conformance.mixinmod;

import dev.puzzle.api.ModInitializer;

/**
 * Tier A probe entrypoint.
 *
 * <p>Kept in a sibling package of {@code dev.puzzle.conformance.mixin} because Mixin reserves the
 * mixin-config package (and its sub-packages) for mixin classes; an entrypoint referenced directly
 * from that package triggers an {@code IllegalClassLoadError}.</p>
 */
public final class ProbeMixinMod implements ModInitializer {

    @Override
    public void onInitialize() {
        System.out.println("[probe-mixin] initialised");
    }
}
