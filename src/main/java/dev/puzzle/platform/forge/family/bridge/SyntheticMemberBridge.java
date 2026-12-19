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
package dev.puzzle.platform.forge.family.bridge;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.patch.PatchRule;
import dev.puzzle.kernel.patch.PatchRuleSet;
import dev.puzzle.kernel.patch.PatchRules;
import dev.puzzle.kernel.patch.ProvidedMember;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 合成成员注入桥接契约（重构方案 §3.3 / §4.1）：把内核 {@code kernel.patch.PatchRules}
 * 声明式规则暴露给 Forge 系平台运行时。
 *
 * <p>本桥接只做查询与归因转发：<b>不重复实现规则</b>，不在此处改写字节码；规则的解析、
 * 归因（{@code patch:<id>@<version>}）与幂等性仍由 kernel-patch 负责。后续波次替换
 * {@code dev.puzzle.compat.*} 合成成员注入时，平台侧只消费本契约。</p>
 *
 * <p>当前规则集绑定 MC 1.21.1；版本线切换时由 kernel-patch 的 {@link PatchRules#current()}
 * 统一提供，本桥接不缓存规则快照。</p>
 */
public final class SyntheticMemberBridge {

    private SyntheticMemberBridge() {
    }

    /** Rule set bound to the current MC line (delegates to kernel-patch). */
    public static PatchRuleSet ruleSet() {
        return PatchRules.current();
    }

    /** All declared rules, in kernel declaration order. */
    public static List<PatchRule> rules() {
        return ruleSet().rules();
    }

    /** Pipeline transformers for every rule; attribution owner stays kernel-side. */
    public static List<ClassTransformer> transformers() {
        return PatchRules.transformers();
    }

    /** The rule providing the given symbol, if any. */
    public static Optional<PatchRule> ruleProviding(String kind, String owner, String name, String desc) {
        return PatchRules.ruleProviding(kind, owner, name, desc);
    }

    /** Whether any declared rule provides the given symbol. */
    public static boolean covers(String kind, String owner, String name, String desc) {
        return PatchRules.covers(kind, owner, name, desc);
    }

    /** Every provided member declared by the rules, flattened for the link auditor. */
    public static List<ProvidedMember> providedMembers() {
        List<ProvidedMember> out = new ArrayList<>();
        for (PatchRule rule : rules()) {
            out.addAll(rule.provides());
        }
        return out;
    }

    /** Rules that target the given owner (internal or dotted form accepted). */
    public static List<PatchRule> rulesForOwner(String owner) {
        String slashed = owner == null ? "" : owner.replace('.', '/');
        List<PatchRule> out = new ArrayList<>();
        for (PatchRule rule : rules()) {
            for (ProvidedMember member : rule.provides()) {
                if (member.owner().equals(slashed)) {
                    out.add(rule);
                    break;
                }
            }
        }
        return out;
    }

    /** Machine-readable manifest snapshot for reports (delegates to kernel-patch). */
    public static Map<String, Object> manifest() {
        return ruleSet().manifest();
    }
}
