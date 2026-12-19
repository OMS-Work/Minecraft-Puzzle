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
package cpw.mods.modlauncher;

/** 只借用 ModLauncher 的"类加载器身份"。 真实 NeoForge 下 TCCL 是 {@code cpw.mods.modlauncher.TransformingClassLoader}； 部分模组（例如 Effortless 的 {@code PlatformLoader}）用它区分 Forge / NeoForge， 并进一步用 {@code… */
public final class PuzzleModLauncherClassLoader extends ClassLoader {

    public PuzzleModLauncherClassLoader(ClassLoader delegate) {
        super(delegate);
        try {
            definePackage("net.neoforged.neoforge.server", null, null, null, null, null, null, null);
        } catch (IllegalArgumentException ignored) {
            // 包已经定义过（重复创建加载器时）
        }
    }
}
