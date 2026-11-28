# Market Research Dashboard

Read-only NIFTY 50 and BANK NIFTY analytics dashboard. Spring Boot backend + React/Vite frontend. No order placement.

## Architecture

```text
Upstox REST API --(server-side token)--> Spring Boot provider/service --> REST + SSE --> React dashboard
                                              |--> transparent rule-based signal
                                              |--> status/freshness metadata
```

The backend normalizes available data and reports missing/error states rather than filling gaps with invented values. The first release polls Upstox REST endpoints and streams refreshed snapshots to the browser with Server-Sent Events (SSE). This is not a tick-by-tick Upstox WebSocket implementation; configure a reasonable polling interval and respect API limits.

## Data availability matrix

Availability is endpoint/instrument/account/plan dependent; verify against current [official Upstox API documentation](https://upstox.com/developer/api-documentation/). The app only labels data as available when a response contains it.

| Requested input | Upstox source / treatment in this app | Availability |
|---|---|---|
| NIFTY / BANK NIFTY spot | Market quote endpoint, configured index instrument key | Direct quote, subject to entitlement and instrument availability |
| Option-chain CE/PE OI | Option Chain endpoint; sums call/put OI and OI change if returned | Direct chain fields; change may be computed from `oi - prev_oi` when both exist |
| Price action/candles | Historical Candle endpoint documented; current version shows spot snapshot/OHLC if present | Candle API available; chart currently uses quote snapshot fields |
| India VIX | Market quote using configurable VIX instrument key | Direct quote if instrument is available |
| PCR | Calculated as total put OI / total call OI from returned chain | Derived only when both sides and valid OI are present |
| Volume | Market quote and option-chain response fields, when returned | Direct fields |
| IV | Option chain fields when returned | Direct fields; not assumed for every contract |
| Futures price/OI | Configure a current futures instrument key and quote it | Direct quote for that contract; expiry selection is operator-configured |
| Support/resistance | Not fabricated by this release | Not directly supplied; future derived levels require an explicit methodology |
| Global markets / GIFT NIFTY | No fixed global instrument assumption; configure only verified keys | Instrument coverage must be verified; unavailable by default |
| Market breadth | No Upstox breadth endpoint assumed | Requires an instrument universe and derived aggregation or another provider |
| Option Greeks | Option-chain fields if present | Available only when returned for the requested chain/contracts |
| FII/DII activity | No direct Upstox flow data assumed | Requires a separately configured source |
| Sector performance | Can be derived from configured sector index quotes, not as a dedicated breadth API | Not included in this initial dashboard |
| Economic events | No structured macro calendar assumed | Requires another configured source |

Do not treat this matrix as a guarantee of Upstox entitlement or service availability. Confirm endpoint schemas and exchange data permissions before production use.

## Run locally

Requirements: Java 21+, Maven 3.9+, Node.js 20+, npm. Upstox API access token is optional for local startup; without it the app displays an explicit unavailable state.

```bash
cp .env.example .env
# Fill UPSTOX_ACCESS_TOKEN on the backend only; configure instrument keys/expiry as required.
cd backend && mvn spring-boot:run
# in another terminal
cd frontend && npm install && npm run dev
```

Backend defaults to `http://localhost:8080`; frontend to `http://localhost:5173`. The Vite dev server proxies `/api` to the backend. Do not commit `.env` or expose credentials in client-side environment variables.

## Configuration

See `.env.example`. `UPSTOX_ACCESS_TOKEN` must be a server-side read-only market-data token. The defaults for index keys are configuration examples; verify keys using Upstox's instrument master before use. `UPSTOX_EXPIRY_DATE` is optional and should be a valid expiry in `yyyy-MM-dd` format. A futures instrument key can be configured separately.

## API

- `GET /api/v1/dashboard?symbol=NIFTY|BANKNIFTY` — normalized snapshot and signal.
- `GET /api/v1/status` — provider/configuration status.
- `GET /api/v1/history?symbol=NIFTY|BANKNIFTY&interval=1minute&to=YYYY-MM-DD&from=YYYY-MM-DD` — proxy historical candles when configured.
- `GET /api/v1/predictions?symbol=NIFTY|BANKNIFTY` — in-memory latest prediction history (not durable storage).
- `GET /api/v1/stream?symbol=NIFTY|BANKNIFTY` — SSE snapshots, refreshed at configured polling interval.

Sample dashboard (values are illustrative schema only, not market data):

```json
{
  "symbol": "NIFTY",
  "asOf": "2025-01-01T10:00:00Z",
  "provider": "Upstox",
  "status": "PARTIAL",
  "metrics": {
    "spot": {"value": 24000.0, "unit": "index points", "status": "AVAILABLE", "source": "Upstox market quote", "asOf": "2025-01-01T10:00:00Z", "message": null},
    "indiaVix": {"value": null, "unit": "index points", "status": "UNAVAILABLE", "source": "Upstox market quote", "asOf": null, "message": "Not returned or not configured"},
    "pcr": {"value": null, "unit": "ratio", "status": "UNAVAILABLE", "source": "Calculated from option-chain OI", "asOf": null, "message": "Option chain unavailable"}
  },
  "outlook": {"direction": "INSUFFICIENT_DATA", "probability": null, "horizon": "intraday", "score": 0, "explanation": "Insufficient valid signals", "signals": []},
  "disclaimer": "Analytics only, not investment advice. Market risk is substantial."
}
```

## Signal model and limitations

The initial rule-based score is intentionally modest and explainable: it uses the spot move from the quote's previous close and PCR when valid. It returns insufficient data without adequate inputs, exposes contributing signals, and is not trained/calibrated or a claim of accuracy. Probability is a heuristic score mapping—not a statistically validated probability. Backtesting and out-of-sample evaluation are not implemented; do not infer historical performance. Support/resistance, macro, external global data, and breadth are not invented.

## Tests

```bash
cd backend && mvn test
cd frontend && npm test
```

This is a starter implementation; before production, review Upstox's latest schemas, OAuth/token lifecycle, data licensing, API limits, operational monitoring, persistence, security, and backtesting methodology. No credentials or example prices are included.
