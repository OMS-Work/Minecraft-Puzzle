/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** Compares two PNGs and exits 0 when the mean channel difference is within the threshold. */
public final class ImageDiff {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("usage: ImageDiff <reference.png> <actual.png> [thresholdPercent]");
            System.exit(2);
        }
        BufferedImage reference = ImageIO.read(new File(args[0]));
        BufferedImage actual = ImageIO.read(new File(args[1]));
        if (reference == null || actual == null) {
            System.out.println("IMAGE MISSING " + (reference == null ? args[0] : args[1]));
            System.exit(2);
        }
        double threshold = args.length > 2 ? Double.parseDouble(args[2]) : 3.0;
        int width = Math.min(reference.getWidth(), actual.getWidth());
        int height = Math.min(reference.getHeight(), actual.getHeight());
        double sum = 0;
        long samples = 0;
        for (int x = 0; x < width; x += 2) {
            for (int y = 0; y < height; y += 2) {
                int a = reference.getRGB(x, y);
                int b = actual.getRGB(x, y);
                sum += Math.abs(((a >> 16) & 0xff) - ((b >> 16) & 0xff));
                sum += Math.abs(((a >> 8) & 0xff) - ((b >> 8) & 0xff));
                sum += Math.abs((a & 0xff) - (b & 0xff));
                samples++;
            }
        }
        double percent = sum / (samples * 3.0 * 255.0) * 100.0;
        System.out.printf("image %dx%d vs %dx%d, mean diff %.2f%% (threshold %.2f%%)%n",
                reference.getWidth(), reference.getHeight(), actual.getWidth(), actual.getHeight(),
                percent, threshold);
        System.exit(percent <= threshold ? 0 : 1);
    }
}
