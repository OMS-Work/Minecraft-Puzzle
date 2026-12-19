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
package dev.puzzle.compat;

/** Diagnostic only: enabled with -Dpuzzle.debug.commands=true. */
public final class BufferDebug {

    private BufferDebug() {
    }

    private static int index(Object buffer, String method) {
        try {
            return (int) buffer.getClass().getMethod(method).invoke(buffer);
        } catch (ReflectiveOperationException failure) {
            return -1;
        }
    }

    public static void check(int value, Object buffer) {
        if (value != -1) {
            return;
        }
        System.out.println("[Puzzle] varint -1 at index " + index(buffer, "readerIndex")
                + " size=" + index(buffer, "writerIndex"));
        StringBuilder hex = new StringBuilder();
        int start = Math.max(0, index(buffer, "readerIndex") - 24);
        for (int i = start; i < index(buffer, "readerIndex") + 16; i++) {
            try {
                Object raw = buffer.getClass().getMethod("getByte", int.class).invoke(buffer, i);
                hex.append(String.format("%02x ", ((Number) raw).intValue() & 0xff));
            } catch (ReflectiveOperationException failure) {
                break;
            }
        }
        System.out.println("[Puzzle] bytes " + start + ": " + hex);
        for (StackTraceElement element : new Throwable().getStackTrace()) {
            System.out.println("[Puzzle]   at " + element);
        }
    }

    public static void trace(int value, Object buffer) {
        if (Boolean.getBoolean("puzzle.debug.commands")) {
            System.out.println("[Puzzle] trace value=" + value + " index=" + index(buffer, "readerIndex"));
        }
    }

    public static void node(Object buffer) {
        if (Boolean.getBoolean("puzzle.debug.commands")) {
            System.out.println("[Puzzle] command node at index " + index(buffer, "readerIndex"));
        }
    }
}
