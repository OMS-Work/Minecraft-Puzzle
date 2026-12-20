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

/**
 * Synthetic target class for the self-owned native injector self-test. Compiled alongside
 * {@code TargetMixin} and transformed by {@code SelfNativeInjector} in the test JVM.
 */
public class Target {

    private int value = 7;

    private boolean secret() {
        return this.value > 3;
    }

    public int compute(String tag) {
        int r = this.value;
        if (tag == null) {
            return -1;
        }
        return r + (this.secret() ? 1 : 0);
    }

    public int readValue() {
        return this.value;
    }
}
