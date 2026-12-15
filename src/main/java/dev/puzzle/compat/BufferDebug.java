/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
