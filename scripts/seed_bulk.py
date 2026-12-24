#!/usr/bin/env python3
"""
Load a realistic VOLUME of data for performance work (M2): ~50 stations and
200 generated trains with routes, fares and 60 days of trips.

    python3 scripts/seed_bulk.py [base_url] [train_count]

Run scripts/seed.py first (it creates the 15 core stations and 3 hand-made trains).
Deterministic (fixed random seed), and safe to re-run: existing trains are skipped.
"""
import datetime as dt
import json
import random
import sys
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
COUNT = int(sys.argv[2]) if len(sys.argv) > 2 else 200
rng = random.Random(42)

EXTRA_STATIONS = [
    ("LKO", "Lucknow Charbagh", "Lucknow"), ("JP", "Jaipur Junction", "Jaipur"), ("ADI", "Ahmedabad Junction", "Ahmedabad"),
    ("PUNE", "Pune Junction", "Pune"), ("SBC", "KSR Bengaluru", "Bengaluru"), ("MAS", "Chennai Central", "Chennai"),
    ("SC", "Secunderabad Junction", "Hyderabad"), ("NGP", "Nagpur Junction", "Nagpur"), ("ET", "Itarsi Junction", "Itarsi"),
    ("BSB", "Varanasi Junction", "Varanasi"), ("PNBE", "Patna Junction", "Patna"), ("GHY", "Guwahati", "Guwahati"),
    ("CDG", "Chandigarh", "Chandigarh"), ("ASR", "Amritsar Junction", "Amritsar"), ("JAT", "Jammu Tawi", "Jammu"),
    ("UDZ", "Udaipur City", "Udaipur"), ("JU", "Jodhpur Junction", "Jodhpur"), ("INDB", "Indore Junction", "Indore"),
    ("JBP", "Jabalpur Junction", "Jabalpur"), ("R", "Raipur Junction", "Raipur"), ("BBS", "Bhubaneswar", "Bhubaneswar"),
    ("VSKP", "Visakhapatnam Junction", "Visakhapatnam"), ("BZA", "Vijayawada Junction", "Vijayawada"),
    ("ERS", "Ernakulam Junction", "Kochi"), ("TVC", "Thiruvananthapuram Central", "Thiruvananthapuram"),
    ("MAO", "Madgaon Junction", "Goa"), ("CSMT", "Mumbai CSMT", "Mumbai"), ("HYB", "Hyderabad Deccan", "Hyderabad"),
    ("GKP", "Gorakhpur Junction", "Gorakhpur"), ("DBRG", "Dibrugarh", "Dibrugarh"), ("RNC", "Ranchi Junction", "Ranchi"),
    ("DDN", "Dehradun", "Dehradun"), ("HW", "Haridwar Junction", "Haridwar"), ("AII", "Ajmer Junction", "Ajmer"),
    ("BKN", "Bikaner Junction", "Bikaner"),
]
NAMES = ["Express", "Superfast Express", "Mail", "Sampark Kranti", "Humsafar Express", "Duronto Express", "Garib Rath", "Jan Shatabdi"]
BAY8 = ["LOWER", "MIDDLE", "UPPER", "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER"]
BAY6 = ["LOWER", "UPPER", "LOWER", "UPPER", "SIDE_LOWER", "SIDE_UPPER"]

def call(method, path, body=None):
    req = urllib.request.Request(BASE + path, method=method,
                                 data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req) as r:
            return r.status, json.loads(r.read() or "null")
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or "null")

def coach(code, cls):
    if cls == "AC2":
        return {"code": code, "classType": cls, "seats": [{"seatNumber": str(i + 1), "berthType": BAY6[i % 6]} for i in range(48)]}
    n = 72 if cls == "SLEEPER" else 64
    return {"code": code, "classType": cls, "seats": [{"seatNumber": str(i + 1), "berthType": BAY8[i % 8]} for i in range(n)]}

def main():
    for code, name, city in EXTRA_STATIONS:
        call("POST", "/api/admin/stations", {"code": code, "name": name, "city": city})
    codes = [s["code"] for s in call("GET", "/api/stations")[1]]
    by_code = {s["code"]: s for s in call("GET", "/api/stations")[1]}
    existing = {t["number"] for t in call("GET", "/api/admin/trains")[1]}
    today = dt.date.today()

    for n in range(COUNT):
        number = str(13000 + n * 7)
        if number in existing:
            continue
        stops = rng.sample(codes, rng.randint(4, 9))
        # Make the busiest hub appear often, like real networks.
        if "NDLS" not in stops and rng.random() < 0.45:
            stops[0] = "NDLS"
        if rng.random() < 0.5:
            stops.reverse()
        coaches = [coach(f"S{i+1}", "SLEEPER") for i in range(rng.randint(2, 5))]
        coaches += [coach(f"B{i+1}", "AC3") for i in range(rng.randint(1, 3))]
        coaches += [coach(f"A{i+1}", "AC2") for i in range(rng.randint(0, 2))]
        name = f"{by_code[stops[0]]['city']} {by_code[stops[-1]]['city']} {rng.choice(NAMES)}"[:100]
        status, body = call("POST", "/api/admin/trains", {"number": number, "name": name, "coaches": coaches})
        if status != 201:
            print("skip", number, status, body); continue
        tid = body["id"]

        minute = rng.randint(0, 23 * 60)
        km = 0
        route = []
        for i, code in enumerate(stops):
            arr = None if i == 0 else f"{(minute // 60) % 24:02d}:{minute % 60:02d}"
            if i > 0:
                minute += rng.choice([2, 5, 10])
            dep = None if i == len(stops) - 1 else f"{(minute // 60) % 24:02d}:{minute % 60:02d}"
            route.append({"stationCode": code, "distanceKm": km, "arrivalTime": arr, "departureTime": dep})
            leg = rng.randint(60, 420)
            km += leg
            minute += int(leg / rng.uniform(55, 80) * 60)
        call("PUT", f"/api/admin/trains/{tid}/route", {"stops": route})

        classes = {c["classType"] for c in coaches}
        base = {"SLEEPER": 0.6, "AC3": 1.6, "AC2": 2.3}
        fares = []
        for cls in classes:
            for i in range(len(route)):
                for j in range(i + 1, len(route)):
                    dist = route[j]["distanceKm"] - route[i]["distanceKm"]
                    fares.append({"classType": cls, "fromSequence": i + 1, "toSequence": j + 1,
                                  "amount": max(120, round(dist * base[cls] / 5) * 5)})
        call("PUT", f"/api/admin/trains/{tid}/fares", {"fares": fares})
        call("POST", f"/api/admin/trains/{tid}/trips",
             {"fromDate": today.isoformat(), "toDate": (today + dt.timedelta(days=59)).isoformat()})
        if (n + 1) % 25 == 0:
            print(f"{n + 1}/{COUNT} trains")
    print("done:", len(call("GET", "/api/admin/trains")[1]), "trains,", len(codes), "stations")

if __name__ == "__main__":
    main()
