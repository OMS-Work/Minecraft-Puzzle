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
package net.fabricmc.loader.impl.launch.knot;

/** 只借用 Fabric Knot 的"类加载器身份"。 不少模组通过线程上下文类加载器（TCCL）的包名判断自己在哪个加载器里运行， 例如 HuskyUI/Effortless 的 {@code PlatformLoader} 会检查 TCCL 的类是否位于 {@code net.fabricmc.loader.impl.launch.knot}，否则直接抛 {@code… */
public final class PuzzleKnotClassLoader extends ClassLoader {

    public PuzzleKnotClassLoader(ClassLoader delegate) {
        super(delegate);
    }
}
