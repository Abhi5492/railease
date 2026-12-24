#!/usr/bin/env python3
"""
Fire N simultaneous bookings for ONE seat and count how many succeed.

    python3 scripts/race.py [base_url] [users]

Picks tomorrow's Mumbai Rajdhani trip and the first AVAILABLE AC3 seat.
M3 (naive): several succeed -> the seat is sold more than once.
M4 (fixed): exactly 1 succeeds, the rest get 409.
"""
import datetime as dt
import json
import sys
import threading
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
USERS = int(sys.argv[2]) if len(sys.argv) > 2 else 50

def call(method, path, body=None):
    req = urllib.request.Request(BASE + path, method=method,
                                 data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return r.status, json.loads(r.read() or "null")
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or "null")

day = (dt.date.today() + dt.timedelta(days=1)).isoformat()
_, results = call("GET", f"/api/trains/search?from=NDLS&to=BCT&date={day}")
trip = next(r for r in results if r["trainNumber"] == "12951")
_, seatmap = call("GET", f"/api/trips/{trip['tripId']}/seatmap?classType=AC3")
seat = next(s for c in seatmap["coaches"] for s in c["seats"] if s["status"] == "AVAILABLE")
coach = next(c["code"] for c in seatmap["coaches"] if seat in c["seats"])
print(f"Trip {trip['tripId']} ({trip['trainName']}, {day}) — racing for seat {coach}-{seat['seatNumber']} with {USERS} users\n")

body = {"tripId": trip["tripId"], "fromSequence": trip["from"]["sequence"], "toSequence": trip["to"]["sequence"],
        "contactEmail": "racer@example.com",
        "passengers": [{"seatId": seat["seatId"], "name": "Racer", "age": 30, "gender": "MALE"}]}
gate = threading.Barrier(USERS)
codes, pnrs = [], []
lock = threading.Lock()

def racer():
    gate.wait()  # everyone starts at the same instant
    status, resp = call("POST", "/api/bookings", body)
    with lock:
        codes.append(status)
        if status == 201:
            pnrs.append(resp["pnr"])

threads = [threading.Thread(target=racer) for _ in range(USERS)]
for t in threads: t.start()
for t in threads: t.join()

won = codes.count(201)
print(f"201 Created : {won}")
print(f"409 Conflict: {codes.count(409)}")
print(f"other       : {len(codes) - won - codes.count(409)}")
print(f"\nPNRs holding the SAME seat: {', '.join(pnrs)}")
print("\n❌ DOUBLE BOOKING — one seat sold", won, "times" if won > 1 else "\n✅ Exactly one winner")
