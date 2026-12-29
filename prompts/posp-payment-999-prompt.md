# POSP onboarding payment (₹999) in the app

**Status:** built on 28 Dec 2026 for debug builds only; a real payment was never made. Branch `feature/posp`, module `app`, package `feature/pospPayment`.
Release builds still say "Payment is coming soon" until section 6 is answered.

Act as a senior Android architect. Build the "Pay ₹999" step of Home's "Complete POSP set up" card:
the app's own screens before and after, and the website's own Razorpay page for the payment itself.

> **Never pay.** Nobody building or testing this makes a real payment. Do not tap BUY NOW on the live page,
> and do not open a `/razorpay-transaction-status/...` address by hand: it reports a payment result to the server.

**Source:** `https://www.policyboss.com/razorpay/` and `posp_document_testing.js`, source read on 28 Dec 2026.
The page was read, not run. What the server does after the payment could not be seen (section 6).

## 1. What the website does

1. The training dashboard shows **Pay** while `Payment_Status` is not `Success`. It does not check documents,
   training or KYC, so the user can pay at any time.
2. `makePayment()` opens `https://www.policyboss.com/razorpay/?ss_id={ssid}&source=POSP_ONBOARD` in a new tab.
   The page needs no login.
3. The page reads `get_posp_user_status` and decides, in this order:

| Server data | Page |
|---|---|
| `Payment_Status` = `Success` | "Transaction Already Closed." |
| `Payment_Subscription_Mode` empty and (`POSP_Sources` = `TESTUSER`, or `TPOS` with `Sources` 40, 41 or 44) | "Payment mode selection pending", link to `/posp-training-dashboard` |
| `Payment_Subscription_Mode` = `Pay-As-You-Sell`, or `POSP_Sources` = `NPOS` | "Your payment is Waived" |
| anything else | ₹999, **BUY NOW** and **CANCEL** |
| no POSP record | calls `schedule_posp_training` by itself and tries again |

   The dashboard also shows the fee as WAIVED for `Sources` 31; the payment page does not check that.
   The app counts 31 as waived, so nobody is asked for money they do not owe.
4. **BUY NOW** opens Razorpay Checkout: ₹999 (99900 paise, fixed in the page), with name, email and mobile filled in,
   and the note `POSP_ONBOARDING_{ssid}_{fbaId}`. There is **no `order_id`**.
5. Paid: the browser goes to `https://horizon.policyboss.com/razorpay-transaction-status/{ssid}/Success/{payment_id}/POSP_ONBOARD`.
   Closed: the same address with `/Cancel/NA/`. **That page load is what tells the server.** Never block it.

## 2. APIs

| When | Method and URL | Read |
|---|---|---|
| Opening the screen, coming back, Home | `GET https://api.policyboss.com:5443/onboarding/get_posp_user_status?Ss_Id={ssid}` | `Payment_Status`, `PayId`, `Paid_On`, `POSP_Sources`, `Sources`, `Payment_Subscription_Mode` |
| Pay | open `https://www.policyboss.com/razorpay/?ss_id={ssid}&source=POSP_ONBOARD` | — |

The app calls nothing else and never writes the payment status. `Package_Amount` and `RegAmount` are 0 for a
new user, so the amount stays the app's one constant, `PospSetupConfig.ONBOARDING_FEE_LABEL`.

## 3. Decision: where the payment page opens

| | Custom Tab (**chosen**) | App WebView | Razorpay Android SDK |
|---|---|---|---|
| UPI apps (GPay, PhonePe) | Work as in Chrome | Need extra code, and a flag the page does not set | Work |
| Bank popups | Work | Need extra code | Work |
| User sees the real address and lock | Yes | No | Razorpay's own screen |
| Backend work | None | None | Order + signature APIs needed |
| Closes by itself | No, the user closes it | Yes | Yes |

Razorpay's documentation advises against web checkout in a WebView. The SDK is the best end state, once the backend
creates orders and checks signatures. Put opening the page behind one function so it can be replaced.

## 4. Build

- `model/PospPayment.kt`: `enum class PospPaymentStatus { DUE, PAID, WAIVED, PLAN_NEEDED, UNKNOWN }`.
  One pure function maps the server data, in the order of section 1. Only `Success` is Paid.
  `Pending`, `Cancel`, `Cancle` (the page's own spelling) and unknown words are not.
- `data/PospPaymentRepository` + Impl: reads `getUserStatus` through `PospResult`, on `PospOnboardingApi`.
- `viewmodel/PospPaymentViewModel`: `StateFlow` state, sealed actions, `Channel` events. Phases:
  `LOADING → READY → CHECKING → PAID | NOT_CONFIRMED`, plus `WAIVED`, `PLAN_NEEDED`, `LOAD_FAILED`.
- `ui/PospPaymentScreen.kt` (stateless) + Route; `Dest.PospPayment`; Home's row opens it.
- `Pay ₹999` first reads the status again, and opens the page only if the answer is still `DUE`.
- Save "payment page opened" in `SavedStateHandle`, so the result is still checked if Android closes the app.
- On return: read the status at once, then every 3 seconds, 5 times at most. Stop on Paid. Then NOT_CONFIRMED.
- **NOT_CONFIRMED never says "failed".** Money may have left the account. Main button: **Check again**.
  "Pay again" is a smaller second choice, behind a warning to check the bank account first.
- PAID uses the tick and confetti of the final submit. Done and Back both lead Home.
- Home: `PospStatus.withPayment()` gives `Completed` for paid, "Waived" for waived; unknown changes nothing.
  The Boss Coins banner asks for the payment, so it is hidden once that is done.
- No Custom Tab browser: open the normal browser. None at all: say so.
- Every state gets an `@Preview` with sample data. Only AppColors and AppTypography.

## 5. Never

- Trust a web address, or the user coming back, as proof of payment. Only the server's `Payment_Status` counts.
- Put card, UPI or bank details in the app, or a Razorpay secret key.
- Call `schedule_posp_training`, or open the page for a user without a POSP record.
- Make a payment to test.

## 6. Questions for the backend team (before release)

1. Does `/razorpay-transaction-status` check the payment with Razorpay (paid, ₹999, this SSID)? The status and payment
   id come from the browser in the address, without a signature.
2. Can the server create an `order_id` and check the signature? Razorpay's documentation says payments without
   an order are refunded automatically.
3. Is there a Razorpay webhook, for a user who pays and closes the page before the result address loads?
4. The page fills in name, email and mobile for any SSID, without a login. Can it ask for a token?
5. Is there a QA account? The page uses Razorpay's **test key** on a `qa` address, so a full test costs nothing.
6. Is the fee ₹999 for everyone, tax included? Who gets an invoice, and when (`Is_Invoice_Generated`)?

## 7. Tests

- Mapping: every row of section 1, `Cancel`, `Cancle`, empty and missing fields.
- ViewModel: already paid opens nothing; Pay re-checks first; paid on the 3rd check; never paid gives NOT_CONFIRMED;
  no internet; Check again; app closed and reopened while the page is open; double tap opens one page.
- Home: due, paid, waived, unknown.
- Phone: open the app's screen and every preview. **Stop before BUY NOW.**
  A full payment is tested only on QA with the test key.
