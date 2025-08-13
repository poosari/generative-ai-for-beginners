package com.example.stockpicker.model;

import com.example.stockpicker.data.AlphaVantageClient;

import java.util.*;

public class PortfolioUtils {

    public static Map<String, double[]> computeReturns(Map<String, List<AlphaVantageClient.DailyBar>> history) {
        Map<String, double[]> rets = new LinkedHashMap<>();
        for (Map.Entry<String, List<AlphaVantageClient.DailyBar>> e : history.entrySet()) {
            List<AlphaVantageClient.DailyBar> bars = e.getValue();
            int n = bars.size();
            double[] r = new double[n - 1];
            for (int i = 1; i < n; i++) {
                r[i - 1] = Math.log(bars.get(i).close() / bars.get(i - 1).close());
            }
            rets.put(e.getKey(), r);
        }
        return rets;
    }

    public static double[][] covarianceMatrix(List<String> symbols, Map<String, double[]> returnsMap) {
        int n = symbols.size();
        int T = minLength(symbols, returnsMap);
        double[][] cov = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                cov[i][j] = covariance(returnsMap.get(symbols.get(i)), returnsMap.get(symbols.get(j)), T) * 252; // annualize
            }
        }
        return cov;
    }

    private static int minLength(List<String> symbols, Map<String, double[]> returnsMap) {
        int m = Integer.MAX_VALUE;
        for (String s : symbols) m = Math.min(m, returnsMap.get(s).length);
        return m;
    }

    private static double covariance(double[] a, double[] b, int T) {
        double meanA = 0, meanB = 0;
        for (int i = a.length - T; i < a.length; i++) { meanA += a[i]; meanB += b[i]; }
        meanA /= T; meanB /= T;
        double cov = 0;
        for (int i = a.length - T; i < a.length; i++) { cov += (a[i]-meanA)*(b[i]-meanB); }
        return cov / (T - 1);
    }

    public static Map<String, Double> expectedReturnsFromScores(Map<String, Double> scores) {
        // Map z-scores to expected annual returns between 5% and 20%
        double min = scores.values().stream().min(Double::compareTo).orElse(0.0);
        double max = scores.values().stream().max(Double::compareTo).orElse(1.0);
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : scores.entrySet()) {
            double norm = (e.getValue() - min) / (max - min + 1e-9);
            out.put(e.getKey(), 0.05 + norm * 0.15);
        }
        return out;
    }
}