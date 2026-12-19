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
package net.minecraftforge.fml;

import java.io.Serializable;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraftforge.api.distmarker.Dist;

/** Runs side-specific code without loading the other side's classes. */
public final class DistExecutor {

    private DistExecutor() {
    }

    public interface SafeReferent {
    }

    public interface SafeSupplier<T> extends SafeReferent, Supplier<T>, Serializable {
    }

    public interface SafeRunnable extends SafeReferent, Runnable, Serializable {
    }

    public interface SafeCallable<T> extends SafeReferent, Callable<T>, Serializable {
    }

    private static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }

    private static boolean matches(Dist dist) {
        return isClient() ? dist == Dist.CLIENT : dist == Dist.DEDICATED_SERVER;
    }

    public static <T> T callWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        if (!matches(dist)) {
            return null;
        }
        try {
            return toRun.get().call();
        } catch (Exception failure) {
            throw new RuntimeException(failure);
        }
    }

    public static <T> T unsafeCallWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        return callWhenOn(dist, toRun);
    }

    public static <T> T safeCallWhenOn(Dist dist, Supplier<SafeCallable<T>> toRun) {
        if (!matches(dist)) {
            return null;
        }
        try {
            return toRun.get().call();
        } catch (Exception failure) {
            throw new RuntimeException(failure);
        }
    }

    public static void runWhenOn(Dist dist, Supplier<Runnable> toRun) {
        if (matches(dist)) {
            toRun.get().run();
        }
    }

    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        runWhenOn(dist, toRun);
    }

    public static void safeRunWhenOn(Dist dist, Supplier<SafeRunnable> toRun) {
        if (matches(dist)) {
            toRun.get().run();
        }
    }

    public static <T> T runForDist(Supplier<Supplier<T>> clientTarget, Supplier<Supplier<T>> serverTarget) {
        return (isClient() ? clientTarget : serverTarget).get().get();
    }

    public static <T> T unsafeRunForDist(Supplier<Supplier<T>> clientTarget, Supplier<Supplier<T>> serverTarget) {
        return runForDist(clientTarget, serverTarget);
    }

    public static <T> T safeRunForDist(Supplier<SafeSupplier<T>> clientTarget, Supplier<SafeSupplier<T>> serverTarget) {
        return (isClient() ? clientTarget : serverTarget).get().get();
    }
}
