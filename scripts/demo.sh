#!/usr/bin/env bash
# End-to-end demo of the booking saga against a running stack.
# Assumes services are up (./scripts/run-all.sh) and movie-service seeded show 1.
set -euo pipefail

BOOKING=${BOOKING_URL:-http://localhost:8083}
SEAT=${SEAT_URL:-http://localhost:8082}

echo "== Successful booking (seats A1,A2 on show 1) =="
curl -s -X POST "$BOOKING/api/bookings" \
  -H 'Content-Type: application/json' \
  -d '{"showId":1,"seatIds":["A1","A2"],"holderId":"alice","currency":"USD","cardNumber":"4111111111111111","forceDecline":false}'
echo; echo

echo "== Double-book A1 (should 409 SEAT_UNAVAILABLE) =="
curl -s -o /dev/null -w '%{http_code}\n' -X POST "$BOOKING/api/bookings" \
  -H 'Content-Type: application/json' \
  -d '{"showId":1,"seatIds":["A1"],"holderId":"bob","currency":"USD","cardNumber":"4111111111111111","forceDecline":false}'
echo

echo "== Declined payment compensates and frees the lock (seat A3) =="
curl -s -o /dev/null -w '%{http_code}\n' -X POST "$BOOKING/api/bookings" \
  -H 'Content-Type: application/json' \
  -d '{"showId":1,"seatIds":["A3"],"holderId":"carol","currency":"USD","cardNumber":"4000000000000000","forceDecline":true}'

echo "== A3 should be AVAILABLE again after compensation =="
curl -s "$SEAT/api/shows/1/seats" | tr ',' '\n' | grep -i '"A3"' || true
echo
