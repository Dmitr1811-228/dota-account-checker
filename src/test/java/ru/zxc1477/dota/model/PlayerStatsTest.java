package ru.zxc1477.dota.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerStatsTest {

    @Test
    void recordStoresAndReturnsAllFields() {
        PlayerStats stats = new PlayerStats(
                150,
                54.5,
                65.0,
                "Anti-Mage, Invoker",
                "Invoker (12), Storm Spirit (8), Ember Spirit (5)",
                14,
                "01.12.2026"
        );

        assertEquals(150, stats.totalGames());
        assertEquals(54.5, stats.totalWinrate(), 0.001);
        assertEquals(65.0, stats.recentWinrate(), 0.001);
        assertEquals("Anti-Mage, Invoker", stats.topHeroes());
        assertEquals("Invoker (12), Storm Spirit (8), Ember Spirit (5)", stats.recentTopHeroes());
        assertEquals(14, stats.maxBreakDays());
        assertEquals("01.12.2026", stats.maxBreakDate());
    }
}
