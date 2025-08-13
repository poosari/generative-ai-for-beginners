package com.example.stockpicker.optimizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MeanVarianceOptimizer {

    public static class Result {
        public final List<String> symbols;
        public final double[] weights;
        public Result(List<String> symbols, double[] weights) {
            this.symbols = symbols; this.weights = weights;
        }
    }

    public static Result optimize(Map<String, Double> expReturns, double[][] cov, double volCap, int topN) {
        // Choose topN by expReturns
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(expReturns.entrySet());
        sorted.sort((a,b) -> Double.compare(b.getValue(), a.getValue()));
        sorted = sorted.subList(0, Math.min(topN, sorted.size()));
        List<String> symbols = new ArrayList<>();
        double[] mu = new double[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) { symbols.add(sorted.get(i).getKey()); mu[i] = sorted.get(i).getValue(); }

        int n = symbols.size();
        double[] w = new double[n];
        for (int i = 0; i < n; i++) w[i] = 1.0 / n; // init equal

        double lambda = 0.1; // tradeoff for return maximization
        double lr = 0.01;
        for (int iter = 0; iter < 5000; iter++) {
            double[] grad = new double[n];
            // gradient of risk term (w' C w) is 2 C w
            for (int i = 0; i < n; i++) {
                double sum = 0;
                for (int j = 0; j < n; j++) sum += cov[i][j] * w[j];
                grad[i] = 2 * sum;
            }
            // objective: minimize risk - lambda * return => grad -= lambda * mu
            for (int i = 0; i < n; i++) grad[i] -= lambda * mu[i];
            // gradient step
            for (int i = 0; i < n; i++) w[i] -= lr * grad[i];
            // project: w>=0, w<=0.15, sum=1, and risk<=volCap^2 via scaling if needed
            projectBox(w, 0, 0.15);
            projectSimplex(w);
            double risk = quadForm(w, cov);
            if (risk > volCap * volCap) {
                double scale = Math.sqrt((volCap * volCap) / (risk + 1e-12));
                for (int i = 0; i < n; i++) w[i] *= scale;
                projectSimplex(w);
            }
        }
        return new Result(symbols, w);
    }

    private static void projectBox(double[] w, double lo, double hi) {
        for (int i = 0; i < w.length; i++) {
            if (w[i] < lo) w[i] = lo;
            if (w[i] > hi) w[i] = hi;
        }
    }

    // Project onto simplex {w: sum w = 1, w>=0}
    private static void projectSimplex(double[] v) {
        int n = v.length;
        double[] u = v.clone();
        java.util.Arrays.sort(u);
        for (int i = 0; i < n / 2; i++) { double tmp = u[i]; u[i] = u[n - 1 - i]; u[n - 1 - i] = tmp; }
        double cssv = 0;
        int rho = -1;
        for (int i = 0; i < n; i++) {
            cssv += u[i];
            double t = (cssv - 1) / (i + 1);
            if (u[i] - t > 0) rho = i;
        }
        double theta = (java.util.Arrays.stream(u).limit(rho + 1).sum() - 1) / (rho + 1);
        for (int i = 0; i < n; i++) v[i] = Math.max(v[i] - theta, 0);
    }

    private static double quadForm(double[] w, double[][] C) {
        double s = 0.0;
        for (int i = 0; i < w.length; i++) {
            for (int j = 0; j < w.length; j++) s += w[i] * C[i][j] * w[j];
        }
        return s;
    }
}