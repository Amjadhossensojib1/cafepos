# Answers
O1-O6 and Q6 are checked by: ./gradlew test -i --rerun-tasks
Q2-Q5 are worked by hand.

## Q1
O1 347, O2 876, O3 988, O4 1213, O5 520, O6 970. Day total: 4914 BDT.

## Q2
Cash: 347 + 488 + 520 + 970 = 2325 BDT.
Card: 876 + 500 + 1213 = 2589 BDT.

## Q3
Croissant, 9 units (1 + 2 + 6).

## Q4 (O3, 16:59)
- Iced Tea Large: 150 x 3 = 450.00
- Chicken Sandwich: 320 x 2 = 640.00
- P1: no bakery = 0
- P2: 10% of 450.00 = 45.00
- Subtotal: 1090.00 - 45.00 = 1045.00
- DEVS10: 104.50, larger than T1 80.00
- Discounted: 940.50
- VAT: 47.025, half-up to 47.03
- Total: 987.53, payable 988
- Card 500, cash 488

## Q5 (card 1077; card wrapper only, app flow not built)
- 0 s: charge() is called once. The terminal takes the money.
- 0-15 s: no callback, the wrapper waits.
- 15 s: queryStatus(ref) returns APPROVED.
- The wrapper returns Approved. Charges at the terminal: 1.

## Q6
Payable 1216. Bakery units become 5, floor(5/3) is still 1, so P1 stays 120.
Subtotal 1278, DEVS10 capped at 120, VAT 57.90, total 1215.90.