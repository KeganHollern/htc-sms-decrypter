#!/usr/bin/env python3
"""
parse_sms.py -- turn a decrypted HTC SMS dump into a tidy CSV (and optional
human-readable text).

The decrypted file (produced by HtcSmsDecrypt) is a pipe-delimited ("|") table:
the first line is the column header, each following line is one SMS. Fields may
contain escaped pipes (\\|) and escaped \\' \\r \\n.

Usage:
    python3 parse_sms.py <decrypted.txt> [out.csv] [--readable out.txt]

No third-party dependencies (standard library only).
"""
import sys, re, csv, argparse, datetime

SPLIT = re.compile(r'(?<!\\)\|')          # split on pipes that are not escaped

def unescape(s: str) -> str:
    return (s.replace("\\|", "|").replace("\\'", "'")
             .replace("\\r", "\r").replace("\\n", "\n"))

def fmt_date(ms: str) -> str:
    try:
        return datetime.datetime.fromtimestamp(int(ms) / 1000,
                                                datetime.timezone.utc
                                                ).strftime("%Y-%m-%d %H:%M:%S")
    except (ValueError, OverflowError, OSError):
        return ""

def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("input", help="decrypted HTC SMS dump (pipe-delimited)")
    ap.add_argument("csv", nargs="?", default="messages.csv", help="output CSV path")
    ap.add_argument("--readable", help="also write a chronological human-readable .txt")
    args = ap.parse_args()

    with open(args.input, "r", encoding="utf-8", errors="replace") as fh:
        lines = fh.read().split("\n")
    if not lines:
        sys.exit("empty input")

    header = lines[0].split("|")
    col = {name: i for i, name in enumerate(header)}
    # the columns we care about (HTC names); fall back gracefully if absent
    def get(fields, name):
        i = col.get(name, -1)
        return unescape(fields[i]) if 0 <= i < len(fields) else ""

    rows = []
    for line in lines[1:]:
        if not line.strip():
            continue
        f = SPLIT.split(line)
        if len(f) < len(header) - 2:   # skip clearly malformed lines
            continue
        date = get(f, "date")
        rows.append({
            "datetime": fmt_date(date),
            "epoch_ms": date,
            "direction": {"1": "received", "2": "sent"}.get(get(f, "type"), get(f, "type")),
            "number": get(f, "address"),
            "body": get(f, "body"),
        })
    rows.sort(key=lambda r: int(r["epoch_ms"]) if r["epoch_ms"].isdigit() else 0)

    with open(args.csv, "w", newline="", encoding="utf-8") as out:
        w = csv.DictWriter(out, fieldnames=["datetime", "direction", "number", "body", "epoch_ms"])
        w.writeheader()
        w.writerows(rows)

    if args.readable:
        with open(args.readable, "w", encoding="utf-8") as out:
            for r in rows:
                arrow = "<<" if r["direction"] == "received" else (">>" if r["direction"] == "sent" else "--")
                out.write(f'[{r["datetime"] or "????"}] {arrow} {r["number"]}: {r["body"]}\n')

    print(f"parsed {len(rows)} messages -> {args.csv}"
          + (f" and {args.readable}" if args.readable else ""))

if __name__ == "__main__":
    main()
