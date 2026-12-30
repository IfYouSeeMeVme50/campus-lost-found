package com.campus.lostfound.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchScoringTest {

    @Test
    void haversineShouldBeZeroForSamePoint() {
        assertEquals(0.0, MatchScoring.haversine(39.9042, 116.4074, 39.9042, 116.4074), 1e-6);
    }

    @Test
    void haversineShouldApproximateOneDegreeLatitude() {
        double distance = MatchScoring.haversine(0, 0, 1, 0);
        assertEquals(111194.9, distance, 20.0);
    }

    @Test
    void haversineShouldMatchKnownCampusDistance() {
        // 图书馆(39.9042,116.4074) -> 第一教学楼(39.9055,116.4090) 约 199 米
        double distance = MatchScoring.haversine(39.9042, 116.4074, 39.9055, 116.4090);
        assertTrue(distance > 180 && distance < 220, "unexpected distance: " + distance);
    }

    @Test
    void timeScoreShouldDecayExponentially() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 20, 10, 0);
        assertEquals(0.5, MatchScoring.timeScore(null, base), 1e-9);
        assertEquals(1.0, MatchScoring.timeScore(base, base), 1e-9);
        assertEquals(Math.exp(-1), MatchScoring.timeScore(base, base.plusHours(72)), 1e-6);
        assertEquals(Math.exp(-1), MatchScoring.timeScore(base, base.minusHours(72)), 1e-6);
    }

    @Test
    void geoScoreShouldDecayByDistance() {
        assertEquals(1.0, MatchScoring.geoScore(0), 1e-9);
        assertEquals(Math.exp(-1), MatchScoring.geoScore(500), 1e-6);
        assertTrue(MatchScoring.geoScore(600) < MatchScoring.geoScore(500));
    }

    @Test
    void categoryScoreShouldCompareIds() {
        assertEquals(1.0, MatchScoring.categoryScore(1L, 1L), 1e-9);
        assertEquals(0.0, MatchScoring.categoryScore(1L, 2L), 1e-9);
        assertEquals(0.0, MatchScoring.categoryScore(null, 1L), 1e-9);
        assertEquals(0.0, MatchScoring.categoryScore(null, null), 1e-9);
    }

    @Test
    void textScoreShouldUseBigramJaccard() {
        assertEquals(1.0, MatchScoring.textScore("图书馆捡到校园卡", "图书馆捡到校园卡"), 1e-9);
        double unrelated = MatchScoring.textScore("图书馆捡到校园卡", "操场丢失白色耳机");
        assertTrue(unrelated < 0.1, "unrelated text score too high: " + unrelated);
        double partial = MatchScoring.textScore("图书馆捡到校园卡", "图书馆三楼捡到校园卡");
        assertTrue(partial >= 0.5 && partial < 1.0, "partial text score: " + partial);
    }

    @Test
    void weightedTotalShouldRespectWeights() {
        double weightSum = MatchScoring.W_CATEGORY + MatchScoring.W_TEXT + MatchScoring.W_IMAGE
                + MatchScoring.W_TIME + MatchScoring.W_GEO;
        assertEquals(1.0, weightSum, 1e-9);
        assertEquals(1.0, MatchScoring.weightedTotal(1, 1, 1, 1, 1), 1e-9);
        assertEquals(0.5, MatchScoring.weightedTotal(0.5, 0.5, 0.5, 0.5, 0.5), 1e-9);
        double expected = 1.0 * 0.28 + 0.5 * 0.27 + 0.8 * 0.10 + 0.6 * 0.18 + 0.5 * 0.17;
        assertEquals(expected, MatchScoring.weightedTotal(1.0, 0.5, 0.8, 0.6, 0.5), 1e-9);
    }

    @Test
    void round4ShouldKeepFourDecimals() {
        assertEquals(0.1235, MatchScoring.round4(0.12346), 1e-9);
    }
}
