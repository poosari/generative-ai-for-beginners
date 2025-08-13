package com.example.stockpicker.data;

import com.example.stockpicker.config.AppConfig;
import com.example.stockpicker.util.HttpClientUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AlphaVantageClient {
    private static final String BASE = "https://www.alphavantage.co/query";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static List<DailyBar> getDailySeries(String symbol, boolean adjusted, int maxDays) throws IOException {
        String function = adjusted ? "TIME_SERIES_DAILY_ADJUSTED" : "TIME_SERIES_DAILY";
        String url = BASE + "?function=" + function + "&symbol=" + symbol + "&outputsize=compact&apikey=" + AppConfig.ALPHA_VANTAGE_API_KEY;
        String json = HttpClientUtil.get(url);
        JsonNode root = MAPPER.readTree(json);
        JsonNode timeSeries = root.get(adjusted ? "Time Series (Daily)" : "Time Series (Daily)");
        List<DailyBar> list = new ArrayList<>();
        if (timeSeries != null) {
            timeSeries.fields().forEachRemaining(e -> {
                LocalDate date = LocalDate.parse(e.getKey());
                JsonNode v = e.getValue();
                double close = v.get("4. close").asDouble();
                double volume = v.get("6. volume") != null ? v.get("6. volume").asDouble() : v.get("5. volume").asDouble();
                list.add(new DailyBar(date, close, volume));
            });
            list.sort((a,b) -> a.date.compareTo(b.date));
        }
        if (list.size() > maxDays) {
            return new ArrayList<>(list.subList(list.size() - maxDays, list.size()));
        }
        return list;
    }

    public record DailyBar(LocalDate date, double close, double volume) {}
}