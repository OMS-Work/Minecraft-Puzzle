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
package cpw.mods.modlauncher.api;

import java.util.function.Consumer;
import java.util.function.Function;

/** modlauncher LambdaExceptionUtils (used by Connectorextras' bridge). */
public final class LambdaExceptionUtils {

    public interface Runnable_WithExceptions<E extends Exception> {
        void run() throws E;
    }

    public interface Supplier_WithExceptions<T, E extends Exception> {
        T get() throws E;
    }

    public interface Consumer_WithExceptions<T, E extends Exception> {
        void accept(T value) throws E;
    }

    public interface Function_WithExceptions<T, R, E extends Exception> {
        R apply(T value) throws E;
    }

    private LambdaExceptionUtils() {
    }

    public static void uncheck(Runnable_WithExceptions<?> runnable) {
        try {
            runnable.run();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T uncheck(Supplier_WithExceptions<T, ?> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> Consumer<T> rethrowConsumer(Consumer_WithExceptions<T, ?> consumer) {
        return value -> {
            try {
                consumer.accept(value);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
    }

    public static <T, R> Function<T, R> rethrowFunction(Function_WithExceptions<T, R, ?> function) {
        return value -> {
            try {
                return function.apply(value);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
    }
}
