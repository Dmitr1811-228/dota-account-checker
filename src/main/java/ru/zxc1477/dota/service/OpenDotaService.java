package ru.zxc1477.dota.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.zxc1477.dota.model.PlayerStats;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OpenDotaService {
    private static final Logger log = LoggerFactory.getLogger(OpenDotaService.class);
    private static final String API_URL = "https://api.opendota.com/api/players/";
    private static final Pattern ACCOUNT_ID_PATTERN = Pattern.compile("(\\d{8,10})");
    private final HttpClient client = HttpClient.newHttpClient();

    public String extractAccountId(String input) {
        if (input == null || input.isBlank()) {
            log.warn("Передана пустая строка для извлечения ID игрока");
            throw new IllegalArgumentException("Не найден ID игрока в ссылке!");
        }
        Matcher matcher = ACCOUNT_ID_PATTERN.matcher(input);
        if (matcher.find()) {
            String accountId = matcher.group(1);
            log.debug("Извлечен accountId={} из ввода '{}'", accountId, input);
            return accountId;
        }
        log.warn("Не удалось извлечь ID игрока из ввода: '{}'", input);
        throw new IllegalArgumentException("Не найден ID игрока в ссылке!");
    }

    public PlayerStats getStats(String accountId) throws Exception {
        log.info("Запрос статистики для accountId={}", accountId);

        JsonObject wlData = fetchJson(accountId + "/wl").getAsJsonObject();
        int wins = wlData.get("win").getAsInt();
        int losses = wlData.get("lose").getAsInt();
        int totalGames = wins + losses;
        double totalWinrate = totalGames == 0 ? 0 : (double) wins / totalGames * 100;
        log.debug("accountId={}: всего игр={}, побед={}, поражений={}, общий винрейт={}",
                accountId, totalGames, wins, losses, String.format("%.2f%%", totalWinrate));

        JsonArray recentMatches = fetchJson(accountId + "/recentMatches").getAsJsonArray();
        int recentWins = 0;
        for (JsonElement match : recentMatches) {
            JsonObject m = match.getAsJsonObject();
            boolean radiantWin = m.get("radiant_win").getAsBoolean();
            int playerSlot = m.get("player_slot").getAsInt();
            boolean isRadiant = playerSlot < 128;
            if (radiantWin == isRadiant) recentWins++;
        }
        double recentWinrate = recentMatches.isEmpty() ? 0 : (double) recentWins / recentMatches.size() * 100;
        log.debug("accountId={}: недавних матчей={}, побед={}, недавний винрейт={}",
                accountId, recentMatches.size(), recentWins, String.format("%.2f%%", recentWinrate));

        JsonArray heroes = fetchJson(accountId + "/heroes").getAsJsonArray();
        StringBuilder topHeroes = new StringBuilder();
        for (int i = 0; i < Math.min(3, heroes.size()); i++) {
            topHeroes.append("HeroID: ").append(heroes.get(i).getAsJsonObject().get("hero_id").getAsString()).append(" ");
        }

        JsonArray allMatches = fetchJson(accountId + "/matches").getAsJsonArray();
        long maxBreakSec = 0;
        long breakEndTimeSec = 0;

        for (int i = 0; i < allMatches.size() - 1; i++) {
            long timeCurrent = allMatches.get(i).getAsJsonObject().get("start_time").getAsLong();
            long timePrevious = allMatches.get(i + 1).getAsJsonObject().get("start_time").getAsLong();
            long diff = timeCurrent - timePrevious;

            if (diff > maxBreakSec) {
                maxBreakSec = diff;
                breakEndTimeSec = timeCurrent;
            }
        }

        int maxBreakDays = (int) (maxBreakSec / (60 * 60 * 24));
        String breakDate = breakEndTimeSec == 0
                ? "Н/Д"
                : Instant.ofEpochSecond(breakEndTimeSec)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));

        log.info("Статистика для accountId={} успешно собрана: игр={}, макс. перерыв={} дн. ({})",
                accountId, totalGames, maxBreakDays, breakDate);

        return new PlayerStats(totalGames, totalWinrate, recentWinrate, topHeroes.toString().trim(), maxBreakDays, breakDate);
    }

    protected JsonElement fetchJson(String endpoint) throws Exception {
        String url = API_URL + endpoint;
        log.debug("HTTP GET {}", url);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("Ошибка OpenDota API: HTTP {} для {}", response.statusCode(), url);
            throw new IOException("OpenDota API вернул статус " + response.statusCode());
        }
        return JsonParser.parseString(response.body());
    }
}
