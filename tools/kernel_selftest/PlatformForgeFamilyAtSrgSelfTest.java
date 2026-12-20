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
 *
 * Self-test for the AT SRG→Mojmap resolution bridge:
 *   1. Mojmap-direct entries pass through unchanged;
 *   2. SRG field names resolve through the external mapping table;
 *   3. SRG method names (+ descriptors) resolve through the external mapping table;
 *   4. SRG descriptor class references resolve through the class table;
 *   5. Inline {@code # mojmap name} comment acts as the per-entry fallback hint;
 *   6. Missing mapping + missing comment retain the SRG token and flag an unmapped diagnostic;
 *   7. Real AT lines from Controlling (Forge 1.21.1 19.0.7) and NoChatReports (FORGE 1.21.1
 *      v2.9.1) parse end to end, with before→after resolution reported.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyAtSrgSelfTest.java
 */
import dev.puzzle.platform.forge.family.bridge.AccessChangeTable;
import dev.puzzle.platform.forge.family.bridge.AccessTransformerBridge;
import dev.puzzle.platform.forge.family.bridge.AccessTransformerBridge.AtEntry;
import dev.puzzle.platform.forge.family.bridge.AtSrgMapper;

import java.util.Arrays;
import java.util.List;

public final class PlatformForgeFamilyAtSrgSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    /** Verbatim META-INF/accesstransformer.cfg from Controlling-forge-1.21.1-19.0.7.jar. */
    private static final String CONTROLLING_AT = """
            protected net.minecraft.client.gui.screens.options.controls.KeyBindsList$Entry m_338442_()V # refreshEntry
            """;

    /** Verbatim META-INF/accesstransformer.cfg from NoChatReports-FORGE-1.21.1-v2.9.1.jar. */
    private static final String NOCHATREPORTS_AT = """
            public net.minecraft.client.gui.screens.options.OptionsSubScreen f_337426_ #list
            public-f net.minecraft.network.chat.MutableComponent f_237194_ #contents
            public-f net.minecraft.network.chat.contents.TranslatableContents f_237498_ #args
            public-f net.minecraft.network.chat.MutableComponent f_237194_ #contents
            public net.minecraft.client.gui.screens.multiplayer.WarningScreen f_210915_ #message
            public net.minecraft.client.multiplayer.ClientPacketListener f_240902_ #signedMessageEncoder
            public net.minecraft.client.multiplayer.ClientPacketListener f_252517_ #chatSession
            public net.minecraft.client.gui.components.Tooltip f_257026_ #MAX_WIDTH
            public net.minecraft.client.gui.components.Tooltip f_256850_ #message
            public net.minecraft.client.gui.components.Tooltip f_257004_ #narration
            public net.minecraft.client.gui.components.Tooltip f_256766_ #cachedTooltip
            public net.minecraft.client.gui.screens.Screen f_96541_ #minecraft
            public net.minecraft.client.gui.screens.Screen f_96542_ #itemRenderer
            public net.minecraft.client.gui.screens.Screen f_96547_ #font
            public-f net.minecraft.client.gui.components.AbstractWidget f_256816_ #tooltip
            #public net.minecraft.client.gui.components.AbstractWidget f_256936_ #tooltipMsDelay
            public net.minecraft.client.gui.screens.options.OptionsScreen f_337656_ #TELEMETRY

            public net.minecraft.client.gui.components.Tooltip <init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;)V #<init>
            #public-f net.minecraft.client.gui.components.AbstractWidget m_257936_()V #updateTooltip
            #public-f net.minecraft.client.gui.components.CycleButton m_257795_()V #updateTooltip

            public-f net.minecraft.client.gui.components.AbstractWidget m_88315_(Lnet/minecraft/client/gui/GuiGraphics;IIF)V #render
            public net.minecraft.client.gui.components.WidgetTooltipHolder m_323619_(Lnet/minecraft/client/gui/navigation/ScreenRectangle;ZZ)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner; #createTooltipPositioner
            """;

    public static void main(String[] args) {
        System.out.println("[platform-forge-family-at-srg] AT SRG→Mojmap resolution self-test");

        // --- 1. Mojmap-direct entries pass through unchanged ---
        AtEntry directField = AccessTransformerBridge.parseLine(
                "public net.minecraft.client.gui.screens.Screen minecraft", AtSrgMapper.empty());
        check("mojmap-direct field owner kept", directField.resolvedOwner()
                .equals("net/minecraft/client/gui/screens/Screen"));
        check("mojmap-direct field name kept", directField.resolvedName().equals("minecraft"));
        check("mojmap-direct field not flagged unmapped", !directField.srgUnmapped());

        AtEntry directMethod = AccessTransformerBridge.parseLine(
                "public net.minecraft.client.gui.components.Tooltip <init>(Lnet/minecraft/network/chat/Component;)V #<init>",
                AtSrgMapper.empty());
        check("mojmap-direct method name kept", directMethod.resolvedName().equals("<init>"));
        check("mojmap-direct method descriptor kept", directMethod.resolvedDesc()
                .equals("(Lnet/minecraft/network/chat/Component;)V"));
        check("mojmap-direct method not flagged unmapped", !directMethod.srgUnmapped());

        // --- 2. SRG field name resolves through the external mapping table ---
        AtSrgMapper seeded = AtSrgMapper.builder()
                .mapField("net/minecraft/network/chat/MutableComponent", "f_237194_", "contents")
                .build();
        AtEntry srgField = AccessTransformerBridge.parseLine(
                "public-f net.minecraft.network.chat.MutableComponent f_237194_ #contents", seeded);
        check("SRG field resolved via table", srgField.resolvedName().equals("contents"));
        check("SRG field raw token retained", srgField.name().equals("f_237194_"));
        check("SRG field not flagged unmapped", !srgField.srgUnmapped());

        // --- 3. SRG method name (+ descriptor) resolves through the external mapping table ---
        AtSrgMapper methodSeeded = AtSrgMapper.builder()
                .mapMethod("net/minecraft/client/gui/screens/options/controls/KeyBindsList$Entry",
                        "m_338442_", "()V", "refreshEntry")
                .build();
        AtEntry srgMethod = AccessTransformerBridge.parseLine(
                "protected net.minecraft.client.gui.screens.options.controls.KeyBindsList$Entry m_338442_()V #refreshEntry",
                methodSeeded);
        check("SRG method resolved via table", srgMethod.resolvedName().equals("refreshEntry"));
        check("SRG method descriptor kept", srgMethod.resolvedDesc().equals("()V"));
        check("SRG method raw token retained", srgMethod.name().equals("m_338442_"));

        // --- 4. SRG descriptor class references resolve through the class table ---
        AtSrgMapper descSeeded = AtSrgMapper.builder()
                .mapClass("srgnamespace/SrgEntity", "net/minecraft/world/entity/Entity")
                .mapMethod("srgnamespace/SrgEntity", "m_123456_", "(Lsrgnamespace/SrgEntity;)V", "onAdd")
                .build();
        AtEntry descMethod = AccessTransformerBridge.parseLine(
                "public srgnamespace.SrgEntity m_123456_(Lsrgnamespace/SrgEntity;)V #onAdd", descSeeded);
        check("SRG class owner resolved", descMethod.resolvedOwner()
                .equals("net/minecraft/world/entity/Entity"));
        check("SRG descriptor reference resolved", descMethod.resolvedDesc()
                .equals("(Lnet/minecraft/world/entity/Entity;)V"));
        check("SRG method resolved via table", descMethod.resolvedName().equals("onAdd"));

        // --- 5. Inline comment hint acts as the per-entry fallback ---
        AtEntry hintField = AccessTransformerBridge.parseLine(
                "public net.minecraft.client.gui.screens.options.OptionsSubScreen f_337426_ #list",
                AtSrgMapper.empty());
        check("comment hint resolves field", hintField.resolvedName().equals("list"));
        check("comment hint field not flagged unmapped", !hintField.srgUnmapped());
        AtEntry hintMethod = AccessTransformerBridge.parseLine(
                "public-f net.minecraft.client.gui.components.AbstractWidget m_88315_(Lnet/minecraft/client/gui/GuiGraphics;IIF)V #render",
                AtSrgMapper.empty());
        check("comment hint resolves method", hintMethod.resolvedName().equals("render"));
        check("comment hint method not flagged unmapped", !hintMethod.srgUnmapped());

        // --- 6. Missing mapping + missing comment: retain SRG token, flag unmapped diagnostic ---
        AccessTransformerBridge.ParseResult fallback = AccessTransformerBridge.parse(List.of(
                "public-f net.minecraft.client.gui.screens.options.OptionsSubScreen f_337426_"),
                AtSrgMapper.empty());
        check("fallback parses the entry", fallback.entries().size() == 1);
        AtEntry fallbackEntry = fallback.entries().get(0);
        check("fallback keeps SRG token", fallbackEntry.resolvedName().equals("f_337426_"));
        check("fallback flagged unmapped", fallbackEntry.srgUnmapped());
        check("fallback diagnostic recorded", fallback.diagnostics().stream()
                .anyMatch(d -> d.startsWith("unmapped SRG member:")));

        // --- 7. Real sample: Controlling 19.0.7 ---
        System.out.println("  -- Controlling (Forge 1.21.1 19.0.7) before → after --");
        AccessTransformerBridge.ParseResult controlling =
                AccessTransformerBridge.parse(splitLines(CONTROLLING_AT), AtSrgMapper.empty());
        reportSample(controlling);
        check("Controlling parses one entry", controlling.entries().size() == 1);
        AtEntry controllingEntry = controlling.entries().get(0);
        check("Controlling hint resolves method", controllingEntry.resolvedName().equals("refreshEntry"));
        check("Controlling raw SRG retained", controllingEntry.name().equals("m_338442_"));
        check("Controlling no unmapped diagnostic", controlling.diagnostics().isEmpty());

        // --- 8. Real sample: NoChatReports v2.9.1 ---
        System.out.println("  -- NoChatReports (FORGE 1.21.1 v2.9.1) before → after --");
        AccessTransformerBridge.ParseResult ncr =
                AccessTransformerBridge.parse(splitLines(NOCHATREPORTS_AT), AtSrgMapper.empty());
        reportSample(ncr);
        long hintResolved = ncr.entries().stream().filter(e -> !e.comment().isBlank()).count();
        long direct = ncr.entries().stream().filter(e -> !AtSrgMapper.isSrgName(e.name())).count();
        long unmapped = ncr.entries().stream().filter(AtEntry::srgUnmapped).count();
        System.out.println("  stats: entries=" + ncr.entries().size() + " hintResolved=" + hintResolved
                + " mojmapDirect=" + direct + " unmapped=" + unmapped);
        check("NoChatReports parses active entries", ncr.entries().size() == 19);
        check("NoChatReports every active member has a hint", hintResolved == 19);
        check("NoChatReports mojmap-direct constructor passes through", direct == 1);
        check("NoChatReports no unmapped SRG retained", unmapped == 0);

        // Table built from the parsed real samples keys the access-change table on Mojmap names.
        AccessChangeTable table = ncr.toChangeTable();
        check("NoChatReports table targets OptionsSubScreen",
                table.hasRulesFor("net/minecraft/client/gui/screens/options/OptionsSubScreen"));
        var listRules = table.rulesFor("net/minecraft/client/gui/screens/options/OptionsSubScreen");
        check("NoChatReports table field keyed by mojmap list",
                listRules.fields().containsKey("list"));

        // --- 9. discover() resolves a mapping source without throwing (may be empty offline) ---
        AtSrgMapper discovered = AtSrgMapper.discover();
        check("discover() returns a mapper", discovered != null);
        System.out.println("  discover() mapper empty=" + discovered.isEmpty());

        System.out.println("[platform-forge-family-at-srg] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static List<String> splitLines(String text) {
        return Arrays.asList(text.split("\\R"));
    }

    private static void reportSample(AccessTransformerBridge.ParseResult result) {
        for (AtEntry entry : result.entries()) {
            String before = entry.owner() + " " + entry.name() + entry.desc();
            String after = entry.resolvedOwner() + " " + entry.resolvedName() + entry.resolvedDesc();
            System.out.println("  before: " + before);
            System.out.println("  after : " + after
                    + (entry.srgUnmapped() ? "  [unmapped]" : entry.comment().isBlank() ? "  [mojmap-direct]" : "  [hint]"));
        }
        for (String diagnostic : result.diagnostics()) {
            System.out.println("  diag  : " + diagnostic);
        }
    }
}
