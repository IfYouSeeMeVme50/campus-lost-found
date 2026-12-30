package com.campus.lostfound.service;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageFeatureUtilTest {

    @Test
    void phashShouldBeStableForIdenticalImages() {
        BufferedImage image = pattern(200, 150);
        String a = ImageFeatureUtil.phash(image);
        String b = ImageFeatureUtil.phash(pattern(200, 150));
        assertNotNull(a);
        assertEquals(16, a.length());
        assertEquals(1.0, ImageFeatureUtil.phashSimilarity(a, b), 1e-9);
    }

    @Test
    void phashShouldDifferForDifferentPatterns() {
        String a = ImageFeatureUtil.phash(pattern(200, 150));
        String b = ImageFeatureUtil.phash(horizontalStripes(200, 150));
        Double similarity = ImageFeatureUtil.phashSimilarity(a, b);
        assertNotNull(similarity);
        assertTrue(similarity < 1.0, "different patterns should not hash identically");
    }

    @Test
    void colorFeatureShouldBeTwentySevenBinHistogram() {
        String feature = ImageFeatureUtil.colorFeature(pattern(200, 150));
        assertNotNull(feature);
        String[] parts = feature.split(",");
        assertEquals(27, parts.length);
        int sum = 0;
        for (String part : parts) {
            int value = Integer.parseInt(part);
            assertTrue(value >= 0 && value <= 100);
            sum += value;
        }
        assertTrue(sum >= 98 && sum <= 102, "histogram should sum to about 100, got " + sum);
    }

    @Test
    void colorSimilarityShouldBeOneForSameImageAndLowForDifferentColors() {
        BufferedImage red = solid(64, 64, Color.RED);
        BufferedImage blue = solid(64, 64, Color.BLUE);
        String redFeature = ImageFeatureUtil.colorFeature(red);
        String blueFeature = ImageFeatureUtil.colorFeature(blue);
        assertEquals(1.0, ImageFeatureUtil.colorSimilarity(redFeature, redFeature), 1e-9);
        assertEquals(0.0, ImageFeatureUtil.colorSimilarity(redFeature, blueFeature), 1e-9);
        assertNull(ImageFeatureUtil.colorSimilarity(redFeature, "1,2,3"));
        assertNull(ImageFeatureUtil.colorSimilarity(null, redFeature));
    }

    @Test
    void matchShouldReturnNeutralWhenNoFeaturesAvailable() {
        ImageFeatureUtil.MatchInfo info = ImageFeatureUtil.match(null, null, null, null);
        assertFalse(info.available());
        assertEquals(0.5, info.score(), 1e-9);
    }

    @Test
    void matchShouldFusePhashAndColorWithWeights() {
        BufferedImage image = pattern(120, 120);
        String phash = ImageFeatureUtil.phash(image);
        String color = ImageFeatureUtil.colorFeature(image);
        ImageFeatureUtil.MatchInfo same = ImageFeatureUtil.match(phash, color, phash, color);
        assertTrue(same.available());
        assertEquals(1.0, same.score(), 1e-9);
        assertEquals(1.0, same.phash(), 1e-9);
        assertEquals(1.0, same.color(), 1e-9);

        ImageFeatureUtil.MatchInfo onlyPhash = ImageFeatureUtil.match(phash, null, phash, null);
        assertTrue(onlyPhash.available());
        assertEquals(1.0, onlyPhash.score(), 1e-9);
        assertNull(onlyPhash.color());
    }

    private static BufferedImage solid(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    private static BufferedImage pattern(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(30, 60, 120));
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(240, 240, 240));
        g.fillRect(0, 0, width / 2, height / 2);
        g.setColor(new Color(220, 40, 40));
        g.fillRect(width / 2, height / 2, width / 2, height / 2);
        g.setColor(new Color(250, 200, 20));
        g.fillOval(width / 4, height / 4, width / 2, height / 2);
        g.dispose();
        return image;
    }

    private static BufferedImage horizontalStripes(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        for (int y = 0; y < height; y += 10) {
            g.setColor((y / 10) % 2 == 0 ? Color.BLACK : Color.WHITE);
            g.fillRect(0, y, width, 10);
        }
        g.dispose();
        return image;
    }
}
