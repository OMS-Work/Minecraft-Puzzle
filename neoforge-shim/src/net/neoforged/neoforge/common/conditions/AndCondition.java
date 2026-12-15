/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

import java.util.List;

public final class AndCondition implements ICondition {
    private final List<ICondition> conditions;

    public AndCondition(List<ICondition> conditions) {
        this.conditions = conditions == null ? List.of() : conditions;
    }

    @Override
    public boolean test(IContext context) {
        for (ICondition condition : conditions) {
            if (condition != null && !condition.test(context)) {
                return false;
            }
        }
        return true;
    }
}
