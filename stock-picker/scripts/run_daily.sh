#!/usr/bin/env bash
set -euo pipefail

# Configure as needed
export ALPHAVANTAGE_API_KEY="${ALPHAVANTAGE_API_KEY:-}"
export FMP_API_KEY="${FMP_API_KEY:-}"
export UNIVERSE="${UNIVERSE:-NIFTY200}"
export EXCHANGE="${EXCHANGE:-NSE}"
export MIN_ADTV_INR="${MIN_ADTV_INR:-50000000}"
export VOL_CAP="${VOL_CAP:-0.15}"
export HORIZON_MONTHS="${HORIZON_MONTHS:-12}"
export TOP_N="${TOP_N:-25}"
export OUTPUT_DIR="${OUTPUT_DIR:-/workspace/stock-picker/output}"

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
PROJECT_ROOT=$(cd "$SCRIPT_DIR/.." && pwd)
JAR=$(ls -1 "$PROJECT_ROOT/target"/stock-picker-*-shaded.jar | head -n 1)

if [[ ! -f "$JAR" ]]; then
  echo "Jar not found. Build first: mvn -q -DskipTests package"
  exit 1
fi

java -Xms256m -Xmx1024m -jar "$JAR"