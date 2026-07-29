#!/usr/bin/env python3
"""Estimate local/central log storage for an explicit retention window."""
from __future__ import annotations

import argparse
import json
import math
from dataclasses import dataclass

SECONDS_PER_DAY = 86_400
GIB = 1024 ** 3

@dataclass
class Channel:
    name: str
    eps: float
    avg_bytes: float
    compression_ratio: float


def parse_channel(raw: str) -> Channel:
    parts = raw.split(":")
    if len(parts) not in (3, 4):
        raise argparse.ArgumentTypeError("channel must be NAME:EPS:AVG_BYTES[:COMPRESSION_RATIO]")
    try:
        channel = Channel(parts[0], float(parts[1]), float(parts[2]), float(parts[3]) if len(parts) == 4 else 0.22)
    except ValueError as exc:
        raise argparse.ArgumentTypeError(str(exc)) from exc
    if not channel.name or channel.eps < 0 or channel.avg_bytes <= 0 or not 0 < channel.compression_ratio <= 1:
        raise argparse.ArgumentTypeError("invalid channel values")
    return channel


def calculate(channel: Channel, days: int, replicas: int, headroom: float) -> dict[str, float | str]:
    raw = channel.eps * SECONDS_PER_DAY * days * channel.avg_bytes
    compressed = raw * channel.compression_ratio
    protected = compressed * replicas * headroom
    return {
        "channel": channel.name,
        "raw_gib": round(raw / GIB, 2),
        "compressed_gib": round(compressed / GIB, 2),
        "recommended_gib": round(protected / GIB, 2),
        "recommended_cap": f"{max(1, math.ceil(protected / GIB))}GB",
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--channel", action="append", type=parse_channel,
                        help="repeatable NAME:EPS:AVG_BYTES[:COMPRESSION_RATIO]")
    parser.add_argument("--events-per-second", type=float, help="legacy single-channel input")
    parser.add_argument("--avg-bytes", type=float, default=900)
    parser.add_argument("--compression-ratio", type=float, default=0.22)
    parser.add_argument("--days", type=int, default=186)
    parser.add_argument("--replicas", type=int, default=1,
                        help="stored copies including primary; local file mode normally 1")
    parser.add_argument("--headroom", type=float, default=1.30)
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    channels = list(args.channel or [])
    if args.events_per_second is not None:
        channels.append(Channel("all", args.events_per_second, args.avg_bytes, args.compression_ratio))
    if not channels:
        parser.error("provide --channel or --events-per-second")
    if args.days < 1 or args.replicas < 1 or args.headroom < 1:
        parser.error("days/replicas must be positive and headroom must be >= 1")

    results = [calculate(channel, args.days, args.replicas, args.headroom) for channel in channels]
    total = round(sum(float(item["recommended_gib"]) for item in results), 2)
    output = {"days": args.days, "replicas": args.replicas, "headroom": args.headroom,
              "channels": results, "total_recommended_gib": total,
              "total_recommended_cap": f"{max(1, math.ceil(total))}GB"}
    if args.json:
        print(json.dumps(output, ensure_ascii=False, indent=2))
    else:
        for item in results:
            print(f"{item['channel']}: raw={item['raw_gib']}GiB compressed={item['compressed_gib']}GiB "
                  f"recommended={item['recommended_gib']}GiB cap={item['recommended_cap']}")
        print(f"TOTAL recommended={total}GiB cap={output['total_recommended_cap']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
