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
package demo;

import dev.puzzle.kernel.mixin.self.SelfHookHits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/**
 * Mixin exercised by the native injector self-test: {@code @Inject} HEAD hook, {@code @Shadow}
 * field, {@code @Accessor} getter, {@code @Invoker} wrapper.
 */
@Mixin(Target.class)
public abstract class TargetMixin {

    @Shadow
    private int value;

    @Inject(method = "compute", at = @At("HEAD"))
    static void hook(Target self, String tag) {
        SelfHookHits.increment("inject-head");
    }

    @Accessor("value")
    public abstract int getValue();

    @Invoker("secret")
    public abstract boolean callSecret();
}
