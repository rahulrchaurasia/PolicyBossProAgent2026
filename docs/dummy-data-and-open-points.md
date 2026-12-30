# Dummy data and open points

One place for everything in the app that is sample data, not clear yet, or must be checked before release.

**Last checked against the code:** 30 Dec 2026, branch `feature/posp`

| Status | Meaning |
|---|---|
| <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy | Sample data is shown when the app runs |
| <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open | Needs an answer or a check |
| <img src="images/status-done.svg" width="10" height="10" alt="">&nbsp;Done | Fixed and checked |

> The sample values are not limited to debug builds. A release build made today would show them too.

## 1. Dummy data

| ID | Screen | What is sample data | What is needed | Where in the code | Status |
|---|---|---|---|---|---|
| D1 | Home: earnings | "₹20,000 This month's earnings", "₹1,20,000 potential this month" | Earnings API | `HomeRepositoryImpl.getEarningsSummary` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D2 | Home: numbers | "06 Policy expiring in 7 days", "24 Policies sold this month" | API | `HomeRepositoryImpl.getHomeMetrics` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D3 | Home: leads | Top leads and renewal leads | Leads API | `HomeRepositoryImpl.getTopLeads`, `getRenewalLeads` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D4 | Home: promo banners | Banners with earning amounts | API or approved content | `HomeRepositoryImpl.getPromoBanners` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D5 | Dashboard tab | Everything: earnings, chart, policies sold, leads, missed opportunities, business snapshot | Dashboard API | `DashboardRepositoryImpl` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D6 | Dashboard: chart | Shows sample points when the real list is empty | Show an empty chart instead | `EarningsWebViewChart` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D7 | Sales tab | Policy list, policy details, filters | Sales API | `SalesRepositoryImpl` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D8 | Leads tab | The whole list; edits are lost when the app closes | Leads API | `LeadRepositoryImpl` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D9 | Grow tab | Banner, contests, templates, posters, articles | API or approved content | `GrowRepositoryImpl` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D10 | Sync contacts | "₹1,00,000" average earnings, "₹1,25,000" potential, "5,000" Boss Coins | Real numbers or API | `AppDummyData.SyncContacts` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D11 | Home POSP card | 1,000 Boss Coins | Real rule or API | `PospManualStatus.kt` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |
| D12 | Home POSP card | Percentage points: start 20, training 30, documents and KYC 30, payment 20 | Real rule | `PospManualStatus.kt` | <img src="images/status-dummy.svg" width="10" height="10" alt="">&nbsp;Dummy |

The sample values are in `feature/dummyData/AppDummyData.kt` and `feature/dashboard/model/DashboardDummyData.kt`.

**Real already:** on the Home POSP card, the training time and the document, KYC and payment statuses come from the server.

## 2. Not clear: business team

| ID | Question | Affects | Status |
|---|---|---|---|
| Q1 | How is "potential this month" calculated? | D1 | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q2 | Does every new POSP get 1,000 Boss Coins, or does it depend on the plan? | D11 | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q3 | Who should see the POSP card? Today every logged-in user can, unless the server says their POSP is completed. | Home | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q4 | Are Home's quote tabs, quick links, trust points and partner logos final? They are fixed in the app. | Home | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q5 | Is this consent wording approved: "I confirm that my details are correct and I agree to complete the POSP training."? | POSP documents | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q6 | Which YouTube video should "View Benefits" play? Until then it opens the website's POSP page. | POSP card | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| Q7 | Is the "New NCB" rule final? No claim moves one level up (0, 20, 25, 35, 45, 50); a claim shows N/A. | Motor quotes | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |

## 3. Not clear: backend team

| ID | Question | Affects | Status |
|---|---|---|---|
| B1 | When does `Training_Status` become `Completed`: at 30 hours, after some days, or both? | Training, exam | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B2 | How should the app get a live session for vehicle lookup? The fixed one expires, and then lookup by number fails. | Motor quotes | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B3 | Does the server confirm the ₹999 payment with Razorpay before marking it as paid? | POSP payment | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B4 | Is `update_posp_user_test` the right live address for saving the POSP profile? The website uses it too. | POSP documents | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B5 | May the POSP exam use the training OTP? The website's exam has none. | Exam | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B6 | Are there approved agents without a KYC record? The app keeps the exam closed for them. | Exam | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| B7 | Which API should Profile use to save changes? Today they are kept on the phone only. | Profile | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |

## 4. Before release

| ID | Check | Status |
|---|---|---|
| R1 | Replace or hide every Dummy item in section 1 | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R2 | Replace the hand-set POSP status (`PospManualStatus`) with the server's | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R3 | Decide when to switch on the app's own POSP screens in release (`PospSetupConfig.USE_NATIVE_DOCS`). They are on in debug builds only. | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R4 | Delete the debug-only test exam (`PospExamTestRun`) | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R5 | Decide whether to remove the debug-only test login (`VerifyOtpViewModel`) | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R6 | Run one full training: all hours, then the exam opens | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R7 | Run one full real exam: answers, result, certificate | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R8 | Test one full ₹999 payment on the test server, with Razorpay's test key | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |
| R9 | Replace the hand-drawn exam pictures with the Figma ones | <img src="images/status-open.svg" width="10" height="10" alt="">&nbsp;Open |

## 5. Done

| Date | What |
|---|---|
| 30 Dec 2026 | Home and the training dashboard show the server's training time with minutes, the time left and the start date. Checked on a phone. |

## How to keep this up to date

- Update this file in the same commit that fixes an item, and move the item to section 5.
- Add new sample data here on the day it goes into the app.
- Before a release, search the code for `DummyData` and `TODO(before release)` and compare the results with this list.
- Never write personal data, passwords, tokens or security details here. Share those privately with the backend team.

Related: [POSP training flow](posp-training-flow.md), [POSP documents to KYC flow](posp-documents-to-kyc-flow.md)
