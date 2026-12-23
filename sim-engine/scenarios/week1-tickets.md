# Week 1 Tickets — ACME Orders

Pick these up one at a time on feature branches, open a PR against `main`, and verify CI checks locally with `scripts\verify.ps1` before wrapping up.

---

### ACME-1 — Chore
**Title:** Get it running locally and fix the README where it's wrong

Hey, welcome to the team! First task is onboarding: get the DB, backend, and frontend running on your machine using the README. Someone mentioned a couple of steps didn't work for them last month, so please fix whatever's outdated or missing in the README as you go.

---

### ACME-2 — Bug
**Title:** Customers say order totals are sometimes off by a few sen

Support forwarded a couple of complaints saying the final total on some orders looks off by 1–3 sen compared to what finance expects. Can you take a look and make sure our calculations match?

---

### ACME-3 — Bug
**Title:** The order summary shows yesterday's orders as today's

Ops noticed the daily summary numbers don't match what they see in the orders list—some orders seem to be showing up under the wrong day. Please investigate and fix.

---

### ACME-4 — Feature
**Title:** Add pagination to the orders endpoint

The orders list endpoint currently returns everything in one go. That's fine for dev data, not great once order volume grows. Please add pagination with sensible defaults.

---

### ACME-5 — Task
**Title:** Add tests for PaymentService

We're trying to tighten up coverage around payments before adding another provider later. Please add proper unit tests for `PaymentService`.

---

### ACME-6 — Review
**Title:** Please review the order-notes change from the other branch

A teammate pushed a branch (`teammate/order-notes`) adding optional notes to orders. They asked for a quick review before merging—please check the diff and leave concrete review feedback (and flag anything risky).

---

### ACME-7 — Bug
**Title:** CI is red on main sometimes

People have had to re-run the backend build on `main` occasionally because a test fails out of nowhere, then passes on retry. Mind tracking down why it's flaky and stabilizing it?

---

### ACME-8 — Chore
**Title:** Dependabot flagged a vulnerable library

We got a security alert about an outdated dependency in the backend. Please find it, check whether it affects us, and clean it up.
