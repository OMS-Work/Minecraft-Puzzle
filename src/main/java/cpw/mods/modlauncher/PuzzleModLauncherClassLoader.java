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
