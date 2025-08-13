# Stock Picker (NSE/BSE)

Growth-oriented, low-volatility stock selection for NIFTY 100/200/Midcap150 with liquidity filters and daily 7am IST scheduling.

## Build

```
cd /workspace/stock-picker
mvn -DskipTests package
```

Jar: `target/stock-picker-0.1.0.jar`

## Run

Set API keys (optional). Without keys, the app uses price-based proxies and NSE index CSVs/fallback lists.

```
export ALPHAVANTAGE_API_KEY=...   # optional
export FMP_API_KEY=...            # optional
export UNIVERSE=NIFTY200          # NIFTY100 | NIFTY200 | NIFTYMIDCAP150
export EXCHANGE=NSE               # NSE | BSE
export MIN_ADTV_INR=50000000      # min liquidity (INR)
export VOL_CAP=0.15               # annual vol cap
export HORIZON_MONTHS=12
export TOP_N=25
export OUTPUT_DIR=/workspace/stock-picker/output

java -jar target/stock-picker-0.1.0.jar
```

Output: `stock_picker_YYYY-MM-DD.csv` and `.xlsx` in `OUTPUT_DIR`.

## Schedule daily at 7:00 AM IST

Local crontab runs in system timezone. 7am IST equals 01:30 UTC (standard); adjust for DST if your system is not IST. Example using UTC host:

```
crontab -e
# 7:00 IST ~ 01:30 UTC
30 1 * * * cd /workspace/stock-picker && ./scripts/run_daily.sh >> /workspace/stock-picker/output/cron.log 2>&1
```

If your machine is set to IST timezone, use:

```
0 7 * * * cd /workspace/stock-picker && ./scripts/run_daily.sh >> /workspace/stock-picker/output/cron.log 2>&1
```

## Notes
- Universe: NIFTY 100/200 CSV from NSE; fallback symbol lists included.
- Factors: 6m price momentum, earnings growth (FMP if available, else price proxy), low volatility tilt, liquidity via ADTV.
- Optimizer: mean-variance with per-position cap 15%, projected gradient descent, portfolio volatility constrained to `VOL_CAP`.