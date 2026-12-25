# Decisions

## C1
Double is binary, so values like 0.31 are not exact and can round wrongly.
47.025 BDT = 4702.5 poisha, half-up = 4703 poisha = 47.03 BDT.

## C2
(a) Once: that result is returned.
(b) Twice: the second complete() is ignored.
(c) Never: after 15 s the wrapper calls queryStatus.
(d) After cancel: nobody receives the callback. The money may be taken, so check the saved ref with queryStatus.

## C3 (design only, not implemented)
The order is already in Room as unsynced. On relaunch WorkManager posts it with the same client id.
The server returns duplicate = true, and the app marks it SYNCED.

## C4 (design only, not implemented)
It belongs to 20 November. The day comes from saved server time plus elapsed time, not the phone's date.

## D1 (design only, not implemented)
Save server time with elapsedRealtime() and add the elapsed difference.
After an offline reboot, continue from the last saved time, mark it estimated, and resync later.

## D2 (design only, not implemented)
DRAFT -> PAYING -> UNSYNCED -> SYNCED or FAILED. Retry moves FAILED to UNSYNCED.
The cashier sees: cart, waiting for card, saved, synced, or failed with Retry.

## D3 (design only, not implemented)
Create the client id and card ref and save them in Room before charging.
After a crash the app can query the same ref instead of charging again.

## D4 (design only, not implemented)
Card first, then cash. If cash was already taken and the card is declined,
keep the order unpaid, record the cash, and take another tender or return it.

## D5 (design only, not implemented)
Save names and prices on the order at sale time. Send and print those, even if the catalog changes.

## D6 (design only, not implemented)
orders(clientId, receiptNo, serverTime, businessDate, state, attempts, total)
lines(orderId, name, qty, unitPrice, optionsJson)
payments(orderId, type, amount, cardRef, status)