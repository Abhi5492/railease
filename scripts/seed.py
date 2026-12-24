#!/usr/bin/env python3
"""
Seed RailEase with realistic demo data through the public admin API.

    python3 scripts/seed.py                 # backend on localhost:8080
    python3 scripts/seed.py http://localhost:8081

Safe to run repeatedly: existing stations/trains (409) are skipped, routes and
fares are replaced (PUT), and trip scheduling skips days that already exist.
"""
import datetime as dt
import json
import sys
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"

STATIONS = [
    ("NDLS", "New Delhi", "Delhi"), ("MTJ", "Mathura Junction", "Mathura"),
    ("AGC", "Agra Cantt", "Agra"), ("GWL", "Gwalior Junction", "Gwalior"),
    ("JHS", "Jhansi Junction", "Jhansi"), ("BPL", "Bhopal Junction", "Bhopal"),
    ("KOTA", "Kota Junction", "Kota"), ("RTM", "Ratlam Junction", "Ratlam"),
    ("BRC", "Vadodara Junction", "Vadodara"), ("ST", "Surat", "Surat"),
    ("BCT", "Mumbai Central", "Mumbai"), ("CNB", "Kanpur Central", "Kanpur"),
    ("PRYJ", "Prayagraj Junction", "Prayagraj"), ("DDU", "Pt. Deen Dayal Upadhyaya Jn", "Mughalsarai"),
    ("HWH", "Howrah Junction", "Kolkata"),
]

def sleeper_layout(count):
    """8-berth bays like Indian sleeper/AC3 coaches: L M U L M U SL SU."""
    pattern = ["LOWER", "MIDDLE", "UPPER", "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER"]
    return [{"seatNumber": str(i + 1), "berthType": pattern[i % 8]} for i in range(count)]

def ac2_layout(count):
    """AC2 has no middle berth: L U L U SL SU."""
    pattern = ["LOWER", "UPPER", "LOWER", "UPPER", "SIDE_LOWER", "SIDE_UPPER"]
    return [{"seatNumber": str(i + 1), "berthType": pattern[i % 6]} for i in range(count)]

def chair_layout(count):
    return [{"seatNumber": str(i + 1), "berthType": "LOWER"} for i in range(count)]

TRAINS = [
    {
        "number": "12951", "name": "Mumbai Rajdhani",
        "coaches": [("A1", "AC2", ac2_layout(48)), ("A2", "AC2", ac2_layout(48)),
                    ("B1", "AC3", sleeper_layout(64)), ("B2", "AC3", sleeper_layout(64)),
                    ("B3", "AC3", sleeper_layout(64)), ("H1", "AC1", chair_layout(24))],
        "route": [("NDLS", 0, None, "16:55"), ("KOTA", 465, "21:30", "21:40"), ("RTM", 731, "00:38", "00:41"),
                  ("BRC", 992, "03:47", "03:57"), ("ST", 1121, "05:38", "05:43"), ("BCT", 1384, "08:35", None)],
        "fares": {"AC1": 4900, "AC2": 3600, "AC3": 2400},
    },
    {
        "number": "12002", "name": "Bhopal Shatabdi",
        "coaches": [("C1", "AC3", chair_layout(78)), ("C2", "AC3", chair_layout(78)),
                    ("C3", "AC3", chair_layout(78)), ("E1", "AC1", chair_layout(56))],
        "route": [("NDLS", 0, None, "06:00"), ("MTJ", 141, "07:19", "07:21"), ("AGC", 195, "07:50", "07:55"),
                  ("GWL", 313, "09:23", "09:28"), ("JHS", 410, "10:45", "10:53"), ("BPL", 701, "14:25", None)],
        "fares": {"AC1": 2650, "AC3": 1350},
    },
    {
        "number": "12301", "name": "Howrah Rajdhani",
        "coaches": [("A1", "AC2", ac2_layout(48)), ("B1", "AC3", sleeper_layout(64)),
                    ("B2", "AC3", sleeper_layout(64)), ("S1", "SLEEPER", sleeper_layout(72)),
                    ("S2", "SLEEPER", sleeper_layout(72))],
        "route": [("NDLS", 0, None, "16:50"), ("CNB", 440, "21:55", "22:00"), ("PRYJ", 634, "23:58", "00:00"),
                  ("DDU", 787, "02:05", "02:15"), ("HWH", 1447, "09:55", None)],
        "fares": {"AC2": 3900, "AC3": 2750, "SLEEPER": 1100},
    },
]

def call(method, path, body=None):
    req = urllib.request.Request(BASE + path, method=method,
                                 data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req) as r:
            return r.status, json.loads(r.read() or "null")
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or "null")

def main():
    for code, name, city in STATIONS:
        status, _ = call("POST", "/api/admin/stations", {"code": code, "name": name, "city": city})
        print(f"station {code:5} {'created' if status == 201 else 'exists' if status == 409 else status}")

    existing = {t["number"]: t["id"] for t in call("GET", "/api/admin/trains")[1]}
    today = dt.date.today()
    for t in TRAINS:
        if t["number"] in existing:
            train_id = existing[t["number"]]
            print(f"train {t['number']} exists (id {train_id})")
        else:
            status, body = call("POST", "/api/admin/trains", {
                "number": t["number"], "name": t["name"],
                "coaches": [{"code": c, "classType": k, "seats": s} for c, k, s in t["coaches"]]})
            assert status == 201, body
            train_id = body["id"]
            print(f"train {t['number']} created (id {train_id})")

        stops = [{"stationCode": c, "distanceKm": km, "arrivalTime": a, "departureTime": d} for c, km, a, d in t["route"]]
        status, body = call("PUT", f"/api/admin/trains/{train_id}/route", {"stops": stops})
        assert status == 200, body

        # A fare for every (from, to) pair, priced by distance share of the full-route fare.
        total_km = t["route"][-1][1]
        fares = []
        for cls, full in t["fares"].items():
            for i in range(len(t["route"])):
                for j in range(i + 1, len(t["route"])):
                    km = t["route"][j][1] - t["route"][i][1]
                    amount = max(150, round(full * (0.25 + 0.75 * km / total_km) / 5) * 5)
                    fares.append({"classType": cls, "fromSequence": i + 1, "toSequence": j + 1, "amount": amount})
        status, body = call("PUT", f"/api/admin/trains/{train_id}/fares", {"fares": fares})
        assert status == 200, body

        status, body = call("POST", f"/api/admin/trains/{train_id}/trips",
                            {"fromDate": today.isoformat(), "toDate": (today + dt.timedelta(days=59)).isoformat()})
        assert status == 200, body
        print(f"  route {len(stops)} stops, {len(fares)} fares, trips +{body['created']} (skipped {body['skipped']})")

if __name__ == "__main__":
    main()
