package ru.zxc1477.dota.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import ru.zxc1477.dota.model.PlayerStats;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OpenDotaServiceTest {

    private OpenDotaService stubService(Map<String, String> responses) {
        return new OpenDotaService() {
            @Override
            protected JsonElement fetchRawJson(String url) {
                if (url.endsWith("/api/heroes")) {
                    return JsonParser.parseString("""
                            [
                              {"id": 1, "localized_name": "Anti-Mage"},
                              {"id": 17, "localized_name": "Storm Spirit"},
                              {"id": 22, "localized_name": "Zeus"},
                              {"id": 74, "localized_name": "Invoker"},
                              {"id": 106, "localized_name": "Ember Spirit"}
                            ]
                            """);
                }
                for (Map.Entry<String, String> entry : responses.entrySet()) {
                    if (url.endsWith(entry.getKey())) {
                        return JsonParser.parseString(entry.getValue());
                    }
                }
                throw new IllegalStateException("Unexpected URL: " + url);
            }
        };
    }

    @Test
    void extractAccountIdFromDotabuffUrl() {
        OpenDotaService service = new OpenDotaService();
        assertEquals("123456789", service.extractAccountId("https://www.dotabuff.com/players/123456789"));
    }

    @Test
    void extractAccountIdFromOpenDotaUrl() {
        OpenDotaService service = new OpenDotaService();
        assertEquals("87654321", service.extractAccountId("https://www.opendota.com/players/87654321/overview"));
    }

    @Test
    void extractAccountIdFromDirectId() {
        OpenDotaService service = new OpenDotaService();
        assertEquals("1234567890", service.extractAccountId("1234567890"));
    }

    @Test
    void extractAccountIdThrowsOnInvalidOrEmptyInput() {
        OpenDotaService service = new OpenDotaService();
        assertThrows(IllegalArgumentException.class, () -> service.extractAccountId("https://dotabuff.com/players/abc"));
        assertThrows(IllegalArgumentException.class, () -> service.extractAccountId("12345"));
        assertThrows(IllegalArgumentException.class, () -> service.extractAccountId("   "));
        assertThrows(IllegalArgumentException.class, () -> service.extractAccountId(null));
    }

    @Test
    void getStatsCalculatesWinratesHeroNamesRecentTopHeroesAndMaxBreak() throws Exception {
        long t3 = 1700000000L + 10L * 86400L; // +10 days
        long t2 = 1700000000L;
        long t1 = 1700000000L - 2L * 86400L;  // 2 days before t2

        OpenDotaService service = stubService(Map.of(
                "123456789/wl", """
                        {"win": 60, "lose": 40}
                        """,
                "123456789/recentMatches", """
                        [
                          {"radiant_win": true, "player_slot": 0},
                          {"radiant_win": false, "player_slot": 128},
                          {"radiant_win": true, "player_slot": 130},
                          {"radiant_win": false, "player_slot": 4}
                        ]
                        """,
                "123456789/heroes", """
                        [
                          {"hero_id": 74},
                          {"hero_id": 17},
                          {"hero_id": 106},
                          {"hero_id": 1}
                        ]
                        """,
                "123456789/matches", String.format("""
                        [
                          {"start_time": %d, "hero_id": 74},
                          {"start_time": %d, "hero_id": 74},
                          {"start_time": %d, "hero_id": 17},
                          {"start_time": %d, "hero_id": 106},
                          {"start_time": %d, "hero_id": 17},
                          {"start_time": %d, "hero_id": 74},
                          {"start_time": %d, "hero_id": 22}
                        ]
                        """, t3, t2, t1, t1, t1, t1, t1)
        ));

        PlayerStats stats = service.getStats("123456789");

        assertEquals(100, stats.totalGames());
        assertEquals(60.0, stats.totalWinrate(), 0.001);
        assertEquals(50.0, stats.recentWinrate(), 0.001);
        assertEquals("Invoker, Storm Spirit, Ember Spirit", stats.topHeroes());
        assertEquals("Invoker (3), Storm Spirit (2), Zeus (1)", stats.recentTopHeroes());
        assertEquals(10, stats.maxBreakDays());

        String expectedDate = Instant.ofEpochSecond(t3)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        assertEquals(expectedDate, stats.maxBreakDate());
    }

    @Test
    void getStatsHandlesEmptyDataWithoutDivisionByZero() throws Exception {
        OpenDotaService service = stubService(Map.of(
                "123456789/wl", """
                        {"win": 0, "lose": 0}
                        """,
                "123456789/recentMatches", "[]",
                "123456789/heroes", "[]",
                "123456789/matches", "[]"
        ));

        PlayerStats stats = service.getStats("123456789");

        assertEquals(0, stats.totalGames());
        assertEquals(0.0, stats.totalWinrate(), 0.001);
        assertEquals(0.0, stats.recentWinrate(), 0.001);
        assertEquals("", stats.topHeroes());
        assertEquals("", stats.recentTopHeroes());
        assertEquals(0, stats.maxBreakDays());
        assertEquals("Н/Д", stats.maxBreakDate());
    }
}
