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
package net.neoforged.neoforge.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Puzzle's own mod list. Deliberately plain: a searchable list of the mods the loader actually started, without depending on any one mod loader's screen implementation. */
public class PuzzleModsScreen extends Screen {
    private static final int ROW_HEIGHT = 20;
    private static final int LIST_TOP = 50;

    private final Screen parent;
    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = List.of();
    private String filter = "";
    private int offset;

    public PuzzleModsScreen(Screen parent) {
        super(Component.literal("Puzzle \u6a21\u7ec4"));
        this.parent = parent;
        for (ModContainer container : ModList.get().getMods()) {
            String id = container.getModId();
            String name = container.getDisplayName();
            if (name == null || name.isBlank()) {
                name = id;
            }
            String version = container.getVersion() == null ? "" : container.getVersion().toString();
            all.add(new Entry(id, name, version, ModList.loaderOf(id)));
        }
        all.sort((a, b) -> a.id.compareToIgnoreCase(b.id));
        refresh();
        System.out.println("[Puzzle] mod list opened: " + all.size() + " mod(s)");
    }

    private void refresh() {
        String needle = filter.toLowerCase(Locale.ROOT).trim();
        List<Entry> result = new ArrayList<>();
        for (Entry entry : all) {
            if (needle.isEmpty()
                    || entry.id.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.name.toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(entry);
            }
        }
        shown = result;
        offset = Math.min(offset, Math.max(0, shown.size() - visibleRows()));
    }

    private int visibleRows() {
        return Math.max(1, (height - LIST_TOP - 40) / ROW_HEIGHT);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("\u8fd4\u56de"), b -> onClose())
                .bounds(width / 2 - 60, height - 30, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.literal(shown.size() + " / " + all.size()
                        + (filter.isEmpty() ? "" : "  \u7b5b\u9009: " + filter)),
                width / 2, 28, 0xA0A0A0);

        int left = width / 2 - 150;
        int right = width / 2 + 150;
        int bottom = LIST_TOP + visibleRows() * ROW_HEIGHT;
        graphics.enableScissor(left, LIST_TOP, right, bottom);
        for (int i = 0; i < visibleRows(); i++) {
            int index = offset + i;
            if (index >= shown.size()) {
                break;
            }
            Entry entry = shown.get(index);
            int y = LIST_TOP + i * ROW_HEIGHT;
            graphics.drawString(font, entry.name, left + 4, y + 5, 0xFFFFFF);
            if (!entry.id.equalsIgnoreCase(entry.name)) {
                graphics.drawString(font, entry.id,
                        left + 8 + font.width(entry.name), y + 5, 0x808080);
            }
            String version = entry.version;
            int versionX = right - 6 - font.width(version);
            graphics.drawString(font, version, versionX, y + 2, 0xFFFF80);
            String loader = entry.loader;
            int loaderWidth = font.width(loader);
            graphics.drawString(font, loader, versionX - 10 - loaderWidth, y + 2, colorOf(loader));
        }
        graphics.disableScissor();

        if (shown.size() > visibleRows()) {
            graphics.drawString(font, "\u6eda\u8f6e\u7ffb\u9875 " + (offset / visibleRows() + 1)
                    + "/" + ((shown.size() - 1) / visibleRows() + 1), left, bottom + 4, 0x808080);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, shown.size() - visibleRows());
        offset = Math.max(0, Math.min(max, offset - (int) Math.signum(scrollY) * 2));
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!Character.isISOControl(codePoint)) {
            filter += codePoint;
            refresh();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && !filter.isEmpty()) { // backspace
            filter = filter.substring(0, filter.length() - 1);
            refresh();
            return true;
        }
        if (keyCode == 256) { // escape
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /** Loader tag colour: each ecosystem gets its own accent so the list scans quickly. */
    private static int colorOf(String loader) {
        return switch (loader == null ? "" : loader) {
            case "Fabric" -> 0xD9C08A;
            case "NeoForge" -> 0xF0A040;
            case "Forge" -> 0x8FA6C8;
            case "Puzzle" -> 0x7BE0A0;
            default -> 0x808080;
        };
    }

    private record Entry(String id, String name, String version, String loader) {
    }
}
