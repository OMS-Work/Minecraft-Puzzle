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
