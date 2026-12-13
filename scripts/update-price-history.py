#!/usr/bin/env python3
"""Incrementally fetches Spanish PVPC daily prices from Red Eléctrica (ESIOS Archive 70)
and writes compact history datasets (`history-pcb.json`, `history-cym.json`).

Uses Python standard library only so it runs anywhere (local or GitHub Actions).
"""

from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import date, datetime, timedelta
import json
from pathlib import Path
import sys
import time
from typing import Any
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ESIOS_URL = "https://api.esios.ree.es/archives/70/download_json?locale=es&date={iso_date}"
DEFAULT_START_DATE = "2021-06-01"
LOW_HOURS = frozenset(range(0, 8))
MEDIUM_HOURS = frozenset({8, 9, 14, 15, 16, 17, 22, 23})
HIGH_HOURS = frozenset({10, 11, 12, 13, 18, 19, 20, 21})
ZONES = ("PCB", "CYM")


def parse_eur_per_kwh(raw: str | None) -> float | None:
    if not raw:
        return None
    try:
        return float(raw.replace(",", ".")) / 1000.0
    except ValueError:
        return None


def parse_start_hour(hour_range: str | None) -> int | None:
    if not hour_range:
        return None
    token = hour_range.split("-", 1)[0].strip()
    try:
        hour = int(token)
    except ValueError:
        return None
    return hour if 0 <= hour <= 23 else None


def summarize_day(iso_date: str, entries: list[dict[str, Any]], zone: str) -> dict[str, Any] | None:
    hourly: dict[int, float] = {}
    for entry in entries:
        hour = parse_start_hour(entry.get("Hora"))
        price = parse_eur_per_kwh(entry.get(zone))
        if hour is not None and price is not None and hour not in hourly:
            hourly[hour] = price

    if not hourly:
        return None

    values = list(hourly.values())
    weekday = date.fromisoformat(iso_date).weekday()  # 0=Mon .. 5=Sat, 6=Sun
    is_weekend = weekday >= 5

    if is_weekend:
        low_vals = values
        med_vals: list[float] = []
        high_vals: list[float] = []
    else:
        low_vals = [v for h, v in hourly.items() if h in LOW_HOURS]
        med_vals = [v for h, v in hourly.items() if h in MEDIUM_HOURS]
        high_vals = [v for h, v in hourly.items() if h in HIGH_HOURS]

    def avg_or_none(vals: list[float]) -> float | None:
        return round(sum(vals) / len(vals), 4) if vals else None

    return {
        "d": iso_date,
        "min": round(min(values), 4),
        "avg": round(sum(values) / len(values), 4),
        "max": round(max(values), 4),
        "low": avg_or_none(low_vals),
        "med": avg_or_none(med_vals),
        "high": avg_or_none(high_vals),
    }


def fetch_day(iso_date: str, max_retries: int = 3) -> tuple[str, dict[str, dict[str, Any]] | None]:
    url = ESIOS_URL.format(iso_date=iso_date)
    for attempt in range(max_retries):
        try:
            req = Request(url, headers={"Accept": "application/json", "User-Agent": "LuzhoraHistoryBot/1.0"})
            with urlopen(req, timeout=15) as resp:
                if resp.status != 200:
                    raise HTTPError(url, resp.status, "Unexpected status", resp.headers, None)
                payload = json.loads(resp.read().decode("utf-8"))
            entries = payload.get("PVPC") or []
            if not entries:
                return iso_date, None
            summaries: dict[str, dict[str, Any]] = {}
            for zone in ZONES:
                summary = summarize_day(iso_date, entries, zone)
                if summary is not None:
                    summaries[zone] = summary
            return iso_date, summaries if summaries else None
        except HTTPError as exc:
            if exc.code in (400, 404):
                return iso_date, None
            if attempt + 1 < max_retries:
                time.sleep(0.6 * (2**attempt))
        except (URLError, TimeoutError, json.JSONDecodeError):
            if attempt + 1 < max_retries:
                time.sleep(0.6 * (2**attempt))
    return iso_date, None


def load_existing(path: Path) -> dict[str, dict[str, Any]]:
    if not path.is_file():
        return {}
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        return {item["d"]: item for item in data.get("days", []) if "d" in item}
    except (json.JSONDecodeError, KeyError):
        return {}


def write_json_if_changed(path: Path, payload: dict[str, Any]) -> bool:
    content = json.dumps(payload, separators=(",", ":"), ensure_ascii=False) + "\n"
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.is_file() and path.read_text(encoding="utf-8") == content:
        return False
    path.write_text(content, encoding="utf-8")
    return True


def write_dataset(path: Path, zone: str, by_date: dict[str, dict[str, Any]], updated_at: str) -> bool:
    ordered = [by_date[k] for k in sorted(by_date.keys())]
    payload = {
        "zone": zone,
        "updatedAt": updated_at,
        "days": ordered,
    }
    return write_json_if_changed(path, payload)


def write_partitioned_datasets(
    out_dir: Path,
    zone: str,
    by_date: dict[str, dict[str, Any]],
    updated_at: str,
) -> list[int]:
    by_year: dict[int, dict[str, dict[str, Any]]] = {}
    for iso_date, summary in by_date.items():
        year = int(iso_date[:4])
        by_year.setdefault(year, {})[iso_date] = summary

    years = sorted(by_year.keys())
    for year in years:
        year_path = out_dir / f"history-{zone.lower()}-{year}.json"
        year_dates = by_year[year]
        # Preserve existing updatedAt on completed past years so their ETag stays stable.
        year_updated_at = max(year_dates.keys())
        write_dataset(year_path, zone, year_dates, year_updated_at)

    index_path = out_dir / f"history-{zone.lower()}-index.json"
    write_json_if_changed(
        index_path,
        {
            "zone": zone,
            "updatedAt": updated_at,
            "years": years,
        },
    )
    return years


def main() -> int:
    parser = argparse.ArgumentParser(description="Update Luzhora PVPC price history JSON datasets.")
    parser.add_argument("--out-dir", type=Path, required=True, help="Output directory for history-*.json")
    parser.add_argument("--start-date", default=DEFAULT_START_DATE, help="First ISO date (YYYY-MM-DD)")
    parser.add_argument("--end-date", default=date.today().isoformat(), help="Last ISO date (YYYY-MM-DD)")
    parser.add_argument("--workers", type=int, default=6, help="Concurrent ESIOS fetch workers")
    args = parser.parse_args()

    start = date.fromisoformat(args.start_date)
    end = date.fromisoformat(args.end_date)
    if end < start:
        print(f"end-date ({end}) is before start-date ({start})", file=sys.stderr)
        return 1

    datasets: dict[str, dict[str, dict[str, Any]]] = {
        zone: load_existing(args.out_dir / f"history-{zone.lower()}.json") for zone in ZONES
    }

    missing_dates: list[str] = []
    cursor = start
    while cursor <= end:
        iso = cursor.isoformat()
        if any(iso not in datasets[zone] for zone in ZONES):
            missing_dates.append(iso)
        cursor += timedelta(days=1)

    if missing_dates:
        print(f"Fetching {len(missing_dates)} missing day(s) ({missing_dates[0]} .. {missing_dates[-1]})...")
        fetched = 0
        failed = 0
        with ThreadPoolExecutor(max_workers=max(1, args.workers)) as pool:
            futures = {pool.submit(fetch_day, iso): iso for iso in missing_dates}
            for i, future in enumerate(as_completed(futures), start=1):
                iso, result = future.result()
                if result:
                    for zone, summary in result.items():
                        datasets[zone][iso] = summary
                    fetched += 1
                else:
                    failed += 1
                if i % 200 == 0 or i == len(missing_dates):
                    print(f"  progress: {i}/{len(missing_dates)} (ok={fetched}, skipped={failed})")
    else:
        print("History datasets are already up to date; ensuring yearly partitions and index exist.")

    updated_at = datetime.now().strftime("%Y-%m-%d")
    for zone in ZONES:
        zone_days = datasets[zone]
        if not zone_days:
            continue
        effective_updated = updated_at if missing_dates else max(zone_days.keys())
        out_path = args.out_dir / f"history-{zone.lower()}.json"
        if missing_dates or not out_path.is_file():
            write_dataset(out_path, zone, zone_days, effective_updated)
        years = write_partitioned_datasets(args.out_dir, zone, zone_days, effective_updated)
        size_kb = out_path.stat().st_size / 1024
        print(f"Synced {out_path} ({len(zone_days)} days, years={years}, {size_kb:.1f} KB)")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
