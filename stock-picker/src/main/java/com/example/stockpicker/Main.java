package com.example.stockpicker;

import com.example.stockpicker.config.AppConfig;
import com.example.stockpicker.data.AlphaVantageClient;
import com.example.stockpicker.data.NiftyUniverseProvider;
import com.example.stockpicker.features.FactorCalculator;
import com.example.stockpicker.model.PortfolioUtils;
import com.example.stockpicker.optimizer.MeanVarianceOptimizer;
import com.example.stockpicker.util.OutputWriter;

import java.time.LocalDate;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("Stock Picker starting...");
        NiftyUniverseProvider.Universe uni = AppConfig.UNIVERSE.equalsIgnoreCase("NIFTY100") ? NiftyUniverseProvider.Universe.NIFTY100 : NiftyUniverseProvider.Universe.NIFTY200;
        List<String> universe = NiftyUniverseProvider.fetchUniverse(uni);
        System.out.println("Universe size: " + universe.size());

        Map<String, FactorCalculator.StockMetrics> metrics = FactorCalculator.computeMetrics(universe);
        System.out.println("After liquidity/history filters: " + metrics.size());

        Map<String, Double> scores = FactorCalculator.buildCompositeScore(metrics);

        // Build history for covariance for selected candidates
        List<String> candidates = scores.entrySet().stream()
                .sorted((a,b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(Math.min(AppConfig.TOP_N * 2, scores.size()))
                .map(Map.Entry::getKey)
                .toList();

        Map<String, List<AlphaVantageClient.DailyBar>> history = new LinkedHashMap<>();
        for (String s : candidates) {
            try {
                List<AlphaVantageClient.DailyBar> bars = AppConfig.isDemoMode()
                        ? demoBars()
                        : AlphaVantageClient.getDailySeries(s, true, 300);
                if (bars.size() > 100) history.put(s, bars);
            } catch (Exception ignored) {}
        }

        Map<String, Double> expRets = PortfolioUtils.expectedReturnsFromScores(scores);
        List<String> symbols = new ArrayList<>(history.keySet());
        Map<String, double[]> returnsMap = PortfolioUtils.computeReturns(history);
        double[][] cov = PortfolioUtils.covarianceMatrix(symbols, returnsMap);

        MeanVarianceOptimizer.Result res = MeanVarianceOptimizer.optimize(filterMap(expRets, symbols), cov, AppConfig.VOL_CAP, Math.min(AppConfig.TOP_N, symbols.size()));

        Map<String, Map<String, Object>> rows = new LinkedHashMap<>();
        for (String s : res.symbols) {
            FactorCalculator.StockMetrics m = metrics.get(s);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("momentum6m", m != null ? m.momentum6m : 0.0);
            row.put("volAnn", m != null ? m.volatilityAnn : 0.0);
            row.put("adtv", m != null ? m.adtv : 0.0);
            row.put("earningsGrowth", m != null ? m.earningsGrowth : 0.0);
            rows.put(s, row);
        }

        LocalDate today = LocalDate.now(AppConfig.ZONE_IST);
        OutputWriter.writeCsv(AppConfig.OUTPUT_DIR, today, res.symbols, res.weights, rows);
        OutputWriter.writeExcel(AppConfig.OUTPUT_DIR, today, res.symbols, res.weights, rows);
        System.out.println("Output written to " + AppConfig.OUTPUT_DIR);
    }

    private static Map<String, Double> filterMap(Map<String, Double> src, List<String> keys) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String k : keys) out.put(k, src.getOrDefault(k, 0.1));
        return out;
    }

    private static List<AlphaVantageClient.DailyBar> demoBars() {
        List<AlphaVantageClient.DailyBar> l = new ArrayList<>();
        java.time.LocalDate d = java.time.LocalDate.now().minusDays(300);
        double price = 100.0;
        java.util.Random rnd = new java.util.Random(123);
        for (int i = 0; i < 300; i++) {
            d = d.plusDays(1);
            price *= (1 + rnd.nextGaussian() * 0.01);
            double vol = 1000000 + rnd.nextDouble() * 2000000;
            l.add(new AlphaVantageClient.DailyBar(d, price, vol));
        }
        return l;
    }
}