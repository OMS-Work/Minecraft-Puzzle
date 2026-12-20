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
package dev.puzzle.boot;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Lightweight early loading window shown during client bootstrap. */
public final class EarlyLoadingScreen {

    private static volatile JWindow window;
    private static volatile JLabel statusLabel;
    private static volatile JProgressBar progressBar;

    private EarlyLoadingScreen() {
    }

    public static void open(String version) {
        if (Boolean.getBoolean("puzzle.offscreen") || java.awt.GraphicsEnvironment.isHeadless()
                || "false".equalsIgnoreCase(System.getProperty("puzzle.earlyScreen", "true"))) {
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    JWindow frame = new JWindow();
                    JPanel root = new JPanel(new BorderLayout(0, 14));
                    root.setBackground(new Color(0x11151c));
                    root.setBorder(BorderFactory.createEmptyBorder(26, 34, 26, 34));

                    JLabel title = new JLabel("Minecraft Puzzle " + version);
                    title.setForeground(new Color(0xf2f5f9));
                    title.setFont(title.getFont().deriveFont(Font.BOLD, 21f));
                    JLabel subtitle = new JLabel("OMS Work! early loading screen");
                    subtitle.setForeground(new Color(0x8e9aac));
                    subtitle.setFont(subtitle.getFont().deriveFont(12f));
                    JPanel header = new JPanel(new BorderLayout(0, 4));
                    header.setOpaque(false);
                    header.add(title, BorderLayout.NORTH);
                    header.add(subtitle, BorderLayout.SOUTH);

                    JProgressBar progress = new JProgressBar(0, 100);
                    progress.setBorderPainted(false);
                    progress.setForeground(new Color(0x5aa9ff));
                    progress.setBackground(new Color(0x222b38));
                    progress.setPreferredSize(new java.awt.Dimension(360, 8));

                    JLabel status = new JLabel("Starting Puzzle...");
                    status.setForeground(new Color(0xcbd5e1));
                    status.setFont(status.getFont().deriveFont(12f));
                    status.setHorizontalAlignment(SwingConstants.LEFT);

                    root.add(header, BorderLayout.NORTH);
                    root.add(progress, BorderLayout.CENTER);
                    root.add(status, BorderLayout.SOUTH);
                    frame.setContentPane(root);
                    frame.setSize(430, 145);
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    window = frame;
                    progressBar = progress;
                    statusLabel = status;
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static void status(String text, int percent) {
        JLabel label = statusLabel;
        JProgressBar bar = progressBar;
        if (label == null || bar == null) {
            return;
        }
        try {
            SwingUtilities.invokeLater(() -> {
                try {
                    label.setText(text == null ? "" : text);
                    bar.setValue(Math.max(0, Math.min(100, percent)));
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static void close() {
        JWindow frame = window;
        window = null;
        statusLabel = null;
        progressBar = null;
        if (frame == null) {
            return;
        }
        try {
            SwingUtilities.invokeLater(() -> {
                try {
                    frame.dispose();
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }
}