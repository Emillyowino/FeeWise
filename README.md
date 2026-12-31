# FeeWise

**Would you make two extra transfers to save KES 7?**

FeeWise is a mobile-money fee simulator for people who make frequent payments in Kenya. Compare three months of sample transactions or plan a single transfer. Set a limit on how many transfers you would make and decide what each extra step is worth to you.

[Run the dashboard](prototype/README.md) · [Watch demo](https://youtu.be/7sKZ723H7QE) · [View presentation](https://docs.google.com/presentation/d/175bcvk_rMmPzZUG01hANrj_N1jWLBqFp/preview)

## Dashboard preview

![FeeWise student dashboard](prototype/screenshots/student-dashboard.png)

### Additional previews

- [Small business owner (5 transfers, zero effort cost)](prototype/screenshots/business-dashboard.png)
- [Salaried professional](prototype/screenshots/professional-dashboard.png)
- [Mobile dashboard](prototype/screenshots/mobile-dashboard.png)

## Try KES 250

Under the bundled tariff table, sending KES 250 in one transfer costs KES 7 in fees. At an effort value of KES 3 per extra transfer, the planner compares these options.

| Plan | Fees | Value of extra effort | Combined cost |
|---|---:|---:|---:|
| 250 | 7 | 0 | 7 |
| 100 + 100 + 50 | 0 | 6 | 6 |

The split saves KES 7 in fees. After accounting for the two extra steps, the estimated net benefit is KES 1. Effort is a personal estimate. It never leaves the wallet.

## Why I built it

A single matatu fare or lunch payment tells you very little about a month's fees. I wanted to see how those small costs add up and when the extra work of splitting a payment would be worthwhile.

## What the dashboard shows

The three profiles contain 500 synthetic transactions from September through November 2026. These estimates use a maximum of three transfers per payment and KES 3 of effort per additional transfer. All monetary values are in KES.

| Profile | Payments | Original fees | Optimized fees | Fee savings | Net benefit |
|---|---:|---:|---:|---:|---:|
| University student | 216 | 1,045 | 373 | 672 | 336 |
| Small business owner | 191 | 4,571 | 3,286 | 1,285 | 829 |
| Salaried professional | 93 | 1,394 | 1,212 | 182 | 89 |

Only SEND_MONEY transactions are eligible for splitting. The analyzer keeps other transaction fees unchanged.

## How it works

The Java 21 backend loads tariff bands from CSV, sorts each group and rejects overlapping ranges. FeeCalculator uses binary search. MonthlyAnalyzer groups payments by year and month, then shares one optimizer across the analysis. The HTML, CSS and JavaScript dashboard calls two local JSON endpoints served by Java HttpServer and Gson.

- `GET /api/analyze?profile=student&maxTransfers=3&effortCost=3` returns monthly reports.
- `GET /api/optimize?amount=250&maxTransfers=3&effortCost=3` returns a transfer breakdown and its costs.

### The optimization challenge

For each amount and transfer allowance, the dynamic program stores the least combined cost and the first transfer of a plan achieving it. It compares sending the full amount with paying for one transfer, one extra step and the optimal remainder. Following those choices reconstructs a plan.

The baseline tries every possible first transfer. Within a flat fee band, sending more costs the same and leaves less to pay. With continuous coverage from KES 1, nondecreasing fees and nonnegative effort, reducing a payment cannot raise its optimal cost. You can shrink a transfer or remove it when it reaches zero. That makes the largest feasible split in each band sufficient. A tariff with gaps or decreasing fees would need a fresh review of this shortcut.

For maximum amount A, transfer limit K and B bands, the DP work falls from O(KA²) to O(KAB). The tables use O(KA) space. Once built, cost lookup takes O(1) and plan reconstruction takes O(K).

### Testing and performance

The 68-test JUnit suite includes a comparison of minimum costs against the baseline across 20,020 combinations of amounts, transfer limits and effort values. Separate checks cover reconstruction, validation and repeated queries.

| Amount (KES) | Baseline median (ms) | Optimized median (ms) | Speedup |
|---:|---:|---:|---:|
| 500 | 1.6832 | 0.8730 | 1.93× |
| 1,000 | 3.6592 | 0.2097 | 17.45× |
| 2,500 | 26.4860 | 0.6110 | 43.35× |
| 5,000 | 101.9442 | 0.9378 | 108.71× |
| 10,000 | 448.7746 | 3.1483 | 142.55× |

Local Java 21 measurements used five warm-ups and ten timed runs per amount, K = 5 and effort = 3. Each timing included fresh optimizer construction and calculation. Tariff loading was excluded. Timings vary by machine and JVM state. [Reproduce the benchmark](prototype/README.md#benchmark).

## What I learned

The most useful optimization came from understanding how the tariff table behaves. Keeping the slower implementation gave me a way to check the shortcut, and separating fee savings from net benefit changed how I presented the results.

## Limits and next steps

FeeWise uses a [bundled tariff snapshot](src/main/resources/tariffs/safaricom.csv). Estimates depend on its contents. The simulator has no wallet connection and does not execute transactions or verify whether a provider permits a proposed split. Never commit real statements to the public repository.

Next steps include dated tariff versions, feedback from mobile-money users and a simulated ledger for testing partial failures and retries.

## Author

[Emilly Owino](https://github.com/Emillyowino) · Solo developer. I designed and implemented the Java tariff engine, optimizer and analyzer. I used AI assistance for code review, web integration, dashboard design and implementation, synthetic data and documentation.
