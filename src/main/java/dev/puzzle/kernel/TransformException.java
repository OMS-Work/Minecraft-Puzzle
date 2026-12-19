/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/**
 * A transformer failed while handling a class. Carries the attribution report so a crash log states
 * exactly which stage/owner produced the bytes that broke.
 */
public final class TransformException extends RuntimeException {

    private final String className;
    private final String pipelineId;
    private final String transformer;
    private final TransformStage stage;
    private final String owner;
    private final String report;

    public TransformException(String className, String pipelineId, String transformer,
                              TransformStage stage, String owner, String report, Throwable cause) {
        super("transform failed for " + className + " in " + pipelineId + " at "
                + stage + "/" + owner + " (" + transformer + "): " + cause, cause);
        this.className = className;
        this.pipelineId = pipelineId;
        this.transformer = transformer;
        this.stage = stage;
        this.owner = owner;
        this.report = report;
    }

    public String className() {
        return className;
    }

    public String pipelineId() {
        return pipelineId;
    }

    public String transformer() {
        return transformer;
    }

    public TransformStage stage() {
        return stage;
    }

    public String owner() {
        return owner;
    }

    /** Human-readable attribution report up to and including the failing step. */
    public String report() {
        return report;
    }
}