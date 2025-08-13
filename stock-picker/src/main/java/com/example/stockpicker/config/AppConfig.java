package com.example.stockpicker.config;

import java.time.ZoneId;
import java.util.Optional;

public class AppConfig {
    public static final String ALPHA_VANTAGE_API_KEY = System.getenv().getOrDefault("ALPHAVANTAGE_API_KEY", "");
    public static final String FMP_API_KEY = System.getenv().getOrDefault("FMP_API_KEY", "");

    public static final String UNIVERSE = System.getenv().getOrDefault("UNIVERSE", "NIFTY200");
    public static final String EXCHANGE = System.getenv().getOrDefault("EXCHANGE", "NSE");

    // Liquidity filter: minimum 3-month average daily traded value in INR
    public static final double MIN_ADTV_INR = Double.parseDouble(System.getenv().getOrDefault("MIN_ADTV_INR", "50000000")); // 5 Cr

    // Risk tolerance: annualized volatility cap (e.g., 0.15 = 15%)
    public static final double VOL_CAP = Double.parseDouble(System.getenv().getOrDefault("VOL_CAP", "0.15"));

    // Time horizon in months
    public static final int HORIZON_MONTHS = Integer.parseInt(System.getenv().getOrDefault("HORIZON_MONTHS", "12"));

    public static final String OUTPUT_DIR = System.getenv().getOrDefault("OUTPUT_DIR", "/workspace/stock-picker/output");

    public static final ZoneId ZONE_IST = ZoneId.of("Asia/Kolkata");

    // Number of top stocks to select
    public static final int TOP_N = Integer.parseInt(System.getenv().getOrDefault("TOP_N", "25"));

    // Use demo fallback if APIs unavailable
    public static boolean isDemoMode() {
        return (ALPHA_VANTAGE_API_KEY.isBlank() && FMP_API_KEY.isBlank());
    }
}