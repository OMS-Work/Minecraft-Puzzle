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
