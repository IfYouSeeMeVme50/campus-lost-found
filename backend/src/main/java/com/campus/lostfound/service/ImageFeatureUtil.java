package com.campus.lostfound.service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * 图像特征：感知哈希（pHash）+ 27 维 RGB 色彩直方图。
 * 纯静态工具，便于单元测试，不依赖 Spring。
 */
public final class ImageFeatureUtil {

    private static final int PHASH_SIZE = 32;
    private static final int COLOR_SIZE = 128;
    private static final int COLOR_BINS = 27;
    private static final double PHASH_WEIGHT = 0.6;
    private static final double COLOR_WEIGHT = 0.4;

    private ImageFeatureUtil() {
    }

    public record Feature(String phash, String colorFeature) {
    }

    public record MatchInfo(boolean available, Double phash, Double color, double score) {
    }

    public static Feature extract(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) {
                return null;
            }
            return new Feature(phash(image), colorFeature(image));
        } catch (IOException e) {
            return null;
        }
    }

    public static Feature extract(File file) {
        return file == null ? null : extract(file.toPath());
    }

    /**
     * 32x32 灰度化 -> 二维 DCT -> 取左上角 8x8 共 64 个低频系数 -> 与中位数比较得到 64 位哈希。
     */
    public static String phash(BufferedImage source) {
        BufferedImage small = resize(source, PHASH_SIZE, PHASH_SIZE);
        double[] gray = new double[PHASH_SIZE * PHASH_SIZE];
        for (int y = 0; y < PHASH_SIZE; y++) {
            for (int x = 0; x < PHASH_SIZE; x++) {
                int rgb = small.getRGB(x, y);
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                gray[y * PHASH_SIZE + x] = 0.299 * r + 0.587 * g + 0.114 * b;
            }
        }
        double[] coeffs = new double[64];
        for (int u = 0; u < 8; u++) {
            for (int v = 0; v < 8; v++) {
                double sum = 0;
                for (int y = 0; y < PHASH_SIZE; y++) {
                    double cy = Math.cos((2 * y + 1) * v * Math.PI / (2.0 * PHASH_SIZE));
                    for (int x = 0; x < PHASH_SIZE; x++) {
                        double cx = Math.cos((2 * x + 1) * u * Math.PI / (2.0 * PHASH_SIZE));
                        sum += gray[y * PHASH_SIZE + x] * cx * cy;
                    }
                }
                coeffs[u * 8 + v] = sum;
            }
        }
        double[] sorted = coeffs.clone();
        Arrays.sort(sorted);
        double median = (sorted[31] + sorted[32]) / 2.0;
        long bits = 0L;
        for (double coeff : coeffs) {
            bits = (bits << 1) | (coeff > median ? 1L : 0L);
        }
        return String.format("%016x", bits);
    }

    /**
     * 缩放后统计 3x3x3 RGB 量化直方图，按百分比取整后以逗号分隔存储（共 27 个 0-100 的整数）。
     */
    public static String colorFeature(BufferedImage source) {
        BufferedImage small = resize(source, COLOR_SIZE, COLOR_SIZE);
        int[] counts = new int[COLOR_BINS];
        for (int y = 0; y < COLOR_SIZE; y++) {
            for (int x = 0; x < COLOR_SIZE; x++) {
                int rgb = small.getRGB(x, y);
                int r = ((rgb >> 16) & 0xff) * 3 / 256;
                int g = ((rgb >> 8) & 0xff) * 3 / 256;
                int b = (rgb & 0xff) * 3 / 256;
                counts[r * 9 + g * 3 + b]++;
            }
        }
        int total = COLOR_SIZE * COLOR_SIZE;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < COLOR_BINS; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append((int) Math.round(counts[i] * 100.0 / total));
        }
        return sb.toString();
    }

    /**
     * pHash 汉明距离相似度：1 - 不同位数 / 64；缺失或格式错误返回 null。
     */
    public static Double phashSimilarity(String a, String b) {
        if (a == null || b == null || a.length() != 16 || b.length() != 16) {
            return null;
        }
        try {
            long x = Long.parseUnsignedLong(a, 16) ^ Long.parseUnsignedLong(b, 16);
            return 1.0 - Long.bitCount(x) / 64.0;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 色彩直方图交集相似度：Σmin(a_i,b_i) / min(Σa, Σb)，缺失或格式错误返回 null。
     */
    public static Double colorSimilarity(String a, String b) {
        int[] ha = parseHistogram(a);
        int[] hb = parseHistogram(b);
        if (ha == null || hb == null) {
            return null;
        }
        int sumA = 0;
        int sumB = 0;
        double intersection = 0;
        for (int i = 0; i < COLOR_BINS; i++) {
            sumA += ha[i];
            sumB += hb[i];
            intersection += Math.min(ha[i], hb[i]);
        }
        int denom = Math.min(sumA, sumB);
        if (denom <= 0) {
            return null;
        }
        return Math.min(1.0, intersection / denom);
    }

    /**
     * 综合图像相似度：pHash 0.6 + 颜色 0.4；仅一侧有特征时取可用部分；两侧都缺失时中性 0.5。
     */
    public static MatchInfo match(String phashA, String colorA, String phashB, String colorB) {
        Double p = phashSimilarity(phashA, phashB);
        Double c = colorSimilarity(colorA, colorB);
        if (p == null && c == null) {
            return new MatchInfo(false, p, c, 0.5);
        }
        double score;
        if (p != null && c != null) {
            score = p * PHASH_WEIGHT + c * COLOR_WEIGHT;
        } else {
            score = p != null ? p : c;
        }
        return new MatchInfo(true, p, c, score);
    }

    private static int[] parseHistogram(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.split(",");
        if (parts.length != COLOR_BINS) {
            return null;
        }
        int[] result = new int[COLOR_BINS];
        try {
            for (int i = 0; i < COLOR_BINS; i++) {
                result[i] = Integer.parseInt(parts[i].trim());
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return result;
    }

    /**
     * 区域平均缩放到目标尺寸，保证不同分辨率图片的特征可比较。
     */
    private static BufferedImage resize(BufferedImage source, int dw, int dh) {
        int sw = Math.max(1, source.getWidth());
        int sh = Math.max(1, source.getHeight());
        BufferedImage out = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_RGB);
        for (int dy = 0; dy < dh; dy++) {
            int y0 = dy * sh / dh;
            int y1 = Math.max(y0 + 1, (dy + 1) * sh / dh);
            for (int dx = 0; dx < dw; dx++) {
                int x0 = dx * sw / dw;
                int x1 = Math.max(x0 + 1, (dx + 1) * sw / dw);
                long r = 0;
                long g = 0;
                long b = 0;
                int count = 0;
                for (int y = y0; y < y1 && y < sh; y++) {
                    for (int x = x0; x < x1 && x < sw; x++) {
                        int rgb = source.getRGB(x, y);
                        r += (rgb >> 16) & 0xff;
                        g += (rgb >> 8) & 0xff;
                        b += rgb & 0xff;
                        count++;
                    }
                }
                if (count == 0) {
                    count = 1;
                }
                int pr = (int) (r / count);
                int pg = (int) (g / count);
                int pb = (int) (b / count);
                out.setRGB(dx, dy, (pr << 16) | (pg << 8) | pb);
            }
        }
        return out;
    }
}
