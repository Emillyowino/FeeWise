# FeeWise

## Elevator pitch

FeeWise shows how mobile-money fees add up and estimates whether splitting a payment is worth the extra steps.

## Inspiration

A KES 7 fee can feel small when you pay it once. How much does it add up to across a month of rides, lunches and errands? I wanted to answer that question while accounting for the time it takes to make extra transfers.

## What it does

Choose a student, small business or professional profile to compare three months of synthetic payments. Set a transfer limit and a value for your time. Then try a single payment to see the proposed amounts, fee savings and net benefit.

## How I built it

I built the calculation engine in Java 21. It uses binary search for fee lookups and dynamic programming to choose transfers. Java HttpServer exposes the monthly analysis and payment planner as JSON endpoints. The browser dashboard uses HTML, CSS and JavaScript. I used AI assistance for review, web integration, frontend implementation, synthetic data and documentation.

## Challenges

Trying every possible split became expensive as amounts grew. Within a flat fee band, I could choose the largest feasible first transfer because the fee stayed the same and the remaining amount decreased. I retained the original algorithm to test that shortcut.

## Accomplishments

The two implementations agreed on minimum costs across 20,020 test combinations. For KES 10,000, the optimized version took a median 3.15 ms versus 448.77 ms in a local benchmark. In the synthetic student profile, estimated fees fell from KES 1,045 to KES 373 over three months. After accounting for effort, the simulated benefit was KES 336.

## What I learned

Two extra steps can turn KES 7 of fee savings into KES 1 of net benefit. Showing both numbers makes it easier to decide whether the extra effort is worthwhile.

## What's next

I want to test the interface with mobile-money users, version the tariff data and model what happens when a transfer fails. FeeWise currently simulates payments using sample data. It sends no money.

## Built with

Java 21, Maven, JUnit 5, Gson, Java HttpServer, HTML, CSS, JavaScript, CSV

[GitHub repository](https://github.com/Emillyowino/FeeWise)
