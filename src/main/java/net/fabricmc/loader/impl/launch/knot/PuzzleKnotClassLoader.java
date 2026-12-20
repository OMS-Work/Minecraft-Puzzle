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
package net.fabricmc.loader.impl.launch.knot;

/** 只借用 Fabric Knot 的"类加载器身份"。 不少模组通过线程上下文类加载器（TCCL）的包名判断自己在哪个加载器里运行， 例如 HuskyUI/Effortless 的 {@code PlatformLoader} 会检查 TCCL 的类是否位于 {@code net.fabricmc.loader.impl.launch.knot}，否则直接抛 {@code… */
public final class PuzzleKnotClassLoader extends ClassLoader {

    public PuzzleKnotClassLoader(ClassLoader delegate) {
        super(delegate);
    }
}
