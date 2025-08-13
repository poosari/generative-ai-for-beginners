package com.example.stockpicker.data;

import com.example.stockpicker.config.AppConfig;
import com.example.stockpicker.util.HttpClientUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class NiftyUniverseProvider {

    public enum Universe { NIFTY100, NIFTY200, NIFTYMIDCAP150 }

    public static List<String> fetchUniverse(Universe universe) {
        try {
            String url;
            switch (universe) {
                case NIFTY100 -> url = "https://archives.nseindia.com/content/indices/ind_nifty100list.csv";
                case NIFTYMIDCAP150 -> url = "https://archives.nseindia.com/content/indices/ind_niftymidcap150list.csv";
                case NIFTY200 -> url = "https://archives.nseindia.com/content/indices/ind_nifty200list.csv";
                default -> url = "https://archives.nseindia.com/content/indices/ind_nifty200list.csv";
            }
            String csv = HttpClientUtil.get(url);
            return applyExchangeSuffix(parseNseIndexCsv(csv));
        } catch (Exception ex) {
            return applyExchangeSuffix(loadFromResource(universe));
        }
    }

    private static List<String> parseNseIndexCsv(String csv) {
        List<String> symbols = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new java.io.ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = br.readLine()) != null) {
                if (header) { header = false; continue; }
                String[] parts = line.split(",");
                if (parts.length >= 3) {
                    String symbol = parts[2].trim(); // Symbol column
                    if (!symbol.isBlank()) {
                        symbols.add(symbol);
                    }
                }
            }
        } catch (IOException e) {
            // ignore
        }
        return symbols.stream().distinct().collect(Collectors.toList());
    }

    private static List<String> loadFromResource(Universe universe) {
        String res;
        switch (universe) {
            case NIFTY100 -> res = "/nifty100_fallback.txt";
            case NIFTYMIDCAP150 -> res = "/nifty200_fallback.txt"; // reuse broader fallback
            case NIFTY200 -> res = "/nifty200_fallback.txt";
            default -> res = "/nifty200_fallback.txt";
        }
        try (InputStream is = NiftyUniverseProvider.class.getResourceAsStream(res)) {
            if (is == null) return defaultFallback();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return br.lines().map(String::trim).filter(s -> !s.isBlank()).distinct().collect(Collectors.toList());
            }
        } catch (IOException e) {
            return defaultFallback();
        }
    }

    private static List<String> defaultFallback() {
        // Small conservative set known to exist on most APIs
        List<String> list = new ArrayList<>();
        list.add("RELIANCE");
        list.add("TCS");
        list.add("INFY");
        list.add("HDFCBANK");
        list.add("ICICIBANK");
        list.add("LT");
        list.add("ITC");
        list.add("SBIN");
        list.add("BHARTIARTL");
        list.add("KOTAKBANK");
        return list;
    }

    private static List<String> applyExchangeSuffix(List<String> bareSymbols) {
        String exch = AppConfig.EXCHANGE.toUpperCase(Locale.ROOT);
        String suffix = ".NS";
        if ("BSE".equals(exch) || "BO".equals(exch)) suffix = ".BO";
        // Default NSE
        List<String> out = new ArrayList<>();
        for (String s : bareSymbols) {
            if (s.endsWith(".NS") || s.endsWith(".BO")) {
                out.add(s);
            } else {
                out.add(s + suffix);
            }
        }
        return out;
    }
}