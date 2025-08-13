package com.example.stockpicker.features;

import com.example.stockpicker.config.AppConfig;
import com.example.stockpicker.data.AlphaVantageClient;
import com.example.stockpicker.data.FmpClient;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class FactorCalculator {

    public static class StockMetrics {
        public final String symbol;
        public final double momentum6m;
        public final double volatilityAnn;
        public final double adtv;
        public final double earningsGrowth;
        public StockMetrics(String symbol, double momentum6m, double volatilityAnn, double adtv, double earningsGrowth) {
            this.symbol = symbol;
            this.momentum6m = momentum6m;
            this.volatilityAnn = volatilityAnn;
            this.adtv = adtv;
            this.earningsGrowth = earningsGrowth;
        }
    }

    public static Map<String, StockMetrics> computeMetrics(List<String> symbols) {
        Map<String, StockMetrics> out = new HashMap<>();
        for (String symbol : symbols) {
            try {
                List<AlphaVantageClient.DailyBar> bars = AppConfig.isDemoMode()
                        ? demoBars()
                        : AlphaVantageClient.getDailySeries(symbol, true, 300);
                if (bars.size() < 120) continue; // need enough history
                double adtv = computeAdtv(bars, 60);
                if (adtv < AppConfig.MIN_ADTV_INR) continue;
                double momentum6m = computeMomentum(bars, 126); // ~6m trading days
                double volAnn = computeAnnVol(bars, 252);
                double eg = FmpClient.fetchTtmEpsGrowth(symbol)
                        .orElseGet(() -> priceGrowthProxy(bars, 252));
                out.put(symbol, new StockMetrics(symbol, momentum6m, volAnn, adtv, eg));
            } catch (Exception ignored) {}
        }
        return out;
    }

    private static double computeAdtv(List<AlphaVantageClient.DailyBar> bars, int days) {
        int n = Math.min(days, bars.size());
        double sum = 0.0;
        for (int i = bars.size() - n; i < bars.size(); i++) {
            AlphaVantageClient.DailyBar b = bars.get(i);
            sum += b.close() * b.volume();
        }
        return sum / n;
    }

    private static double computeMomentum(List<AlphaVantageClient.DailyBar> bars, int lookback) {
        if (bars.size() <= lookback) return Double.NaN;
        double start = bars.get(bars.size() - lookback).close();
        double end = bars.get(bars.size() - 1).close();
        return (end - start) / start;
    }

    private static double computeAnnVol(List<AlphaVantageClient.DailyBar> bars, int lookback) {
        int n = Math.min(lookback, bars.size() - 1);
        if (n <= 1) return Double.NaN;
        double sum = 0, sumSq = 0;
        for (int i = bars.size() - n; i < bars.size(); i++) {
            double r = Math.log(bars.get(i).close() / bars.get(i - 1).close());
            sum += r; sumSq += r * r;
        }
        double mean = sum / n;
        double var = (sumSq / n) - mean * mean;
        double dailyVol = Math.sqrt(Math.max(var, 0));
        return dailyVol * Math.sqrt(252);
    }

    private static double priceGrowthProxy(List<AlphaVantageClient.DailyBar> bars, int lb) {
        if (bars.size() <= lb) return 0.0;
        double start = bars.get(bars.size() - lb).close();
        double end = bars.get(bars.size() - 1).close();
        return (end - start) / start;
    }

    private static List<AlphaVantageClient.DailyBar> demoBars() {
        List<AlphaVantageClient.DailyBar> l = new ArrayList<>();
        LocalDate d = LocalDate.now().minusDays(300);
        double price = 100.0;
        Random rnd = new Random(42);
        for (int i = 0; i < 300; i++) {
            d = d.plusDays(1);
            price *= (1 + rnd.nextGaussian() * 0.01);
            double vol = 1000000 + rnd.nextDouble() * 2000000;
            l.add(new AlphaVantageClient.DailyBar(d, price, vol));
        }
        return l;
    }

    public static Map<String, Double> buildCompositeScore(Map<String, StockMetrics> metrics) {
        // Z-score each factor: momentum (+), earnings growth (+), volatility (-)
        List<Double> mom = metrics.values().stream().map(m -> m.momentum6m).collect(Collectors.toList());
        List<Double> eg = metrics.values().stream().map(m -> m.earningsGrowth).collect(Collectors.toList());
        List<Double> vol = metrics.values().stream().map(m -> m.volatilityAnn).collect(Collectors.toList());
        double momMean = mean(mom), momStd = std(mom, momMean);
        double egMean = mean(eg), egStd = std(eg, egMean);
        double volMean = mean(vol), volStd = std(vol, volMean);
        Map<String, Double> score = new HashMap<>();
        for (StockMetrics m : metrics.values()) {
            double zMom = momStd > 0 ? (m.momentum6m - momMean) / momStd : 0.0;
            double zEg = egStd > 0 ? (m.earningsGrowth - egMean) / egStd : 0.0;
            double zVol = volStd > 0 ? (m.volatilityAnn - volMean) / volStd : 0.0;
            // Growth-oriented weights: momentum 0.4, earnings growth 0.5, low-vol tilt 0.1
            double s = 0.4 * zMom + 0.5 * zEg - 0.1 * zVol;
            score.put(m.symbol, s);
        }
        return score;
    }

    private static double mean(List<Double> x) {
        return x.stream().filter(v -> !Double.isNaN(v)).mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private static double std(List<Double> x, double mean) {
        double sum = 0; int n = 0;
        for (double v : x) { if (!Double.isNaN(v)) { sum += (v - mean) * (v - mean); n++; } }
        return n > 1 ? Math.sqrt(sum / (n - 1)) : 0.0;
    }
}