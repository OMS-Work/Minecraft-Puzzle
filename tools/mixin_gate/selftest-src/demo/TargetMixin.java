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
