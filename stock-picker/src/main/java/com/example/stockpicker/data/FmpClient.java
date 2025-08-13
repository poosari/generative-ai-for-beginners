package com.example.stockpicker.data;

import com.example.stockpicker.config.AppConfig;
import com.example.stockpicker.util.HttpClientUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Optional;

public class FmpClient {
    private static final String BASE = "https://financialmodelingprep.com/api/v3";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static Optional<Double> fetchTtmEpsGrowth(String symbol) {
        if (AppConfig.FMP_API_KEY.isBlank()) return Optional.empty();
        try {
            // Try income statement growth endpoint if available
            String url = BASE + "/income-statement/" + sanitize(symbol) + "?period=annual&limit=5&apikey=" + AppConfig.FMP_API_KEY;
            String json = HttpClientUtil.get(url);
            JsonNode arr = MAPPER.readTree(json);
            if (arr.isArray() && arr.size() >= 2) {
                double epsCurr = safeGet(arr.get(0), "eps");
                double epsPrev = safeGet(arr.get(1), "eps");
                if (epsCurr > 0 && epsPrev > 0) {
                    return Optional.of((epsCurr - epsPrev) / epsPrev);
                }
            }
        } catch (Exception ignored) {}
        return Optional.empty();
    }

    private static double safeGet(JsonNode node, String field) {
        if (node == null || node.get(field) == null || node.get(field).isNull()) return Double.NaN;
        try { return node.get(field).asDouble(); } catch (Exception e) { return Double.NaN; }
    }

    private static String sanitize(String symbol) {
        // FMP may not accept .NS suffix; try removing
        return symbol.replace(".NS", "").replace(".BSE", "").replace(".BO", "");
    }
}