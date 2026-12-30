# Prompt: Car renewal documentation (two documents)

Act as a Senior Android Engineer (Kotlin, Jetpack Compose, MVVM, StateFlow, Hilt) who writes for a
new joiner. Document the car module as it works **today**. Do not change app code. Do not commit.

## Goal

A person who has never seen the app reads the first document from top to bottom and understands:
which screen they are on, what they can do there, what appears or disappears, what changes by
itself, how the price is calculated, and which API is behind it.

## Deliverables

| # | File | For | Answers |
|---|---|---|---|
| 1 | `docs/car-renewal-journey.md` | Everyone | What happens on each screen, and why |
| 2 | `docs/car-api-reference.md` | Developers, testers, backend | Which API is called, with what, and which screen uses the answer |

Rules live only in document 1. Full requests and responses live only in document 2. They link to
each other, so nothing is written twice.

## Where to look

All paths are under `app/src/main/java/com/policyboss/policybosspro/feature/`.

| Topic | Files |
|---|---|
| Home, Get Quotes | `home/ui_home/HomeScreen.kt`, `HomeRoute.kt`, `home/component/home/card/GetQuotesCard.kt`, `carInsurance/component/NoRegistrationBottomSheet.kt` |
| New Car form | `carInsurance/ui/NewCarScreen.kt`, `carInsurance/model/NewCarUiState.kt` (the `shouldShow...` values), `NewCarDateRules.kt`, `VahanCcRule.kt` |
| Results | `carInsurance/ui/carQuoteResult/` |
| Filters | `carInsurance/ui/carQuoteFilter/`, mainly `model/MotorQuoteFilterModels.kt` |
| Auto changes | `carInsurance/viewmodel/NewCarViewModel.kt`: `ApplyFilter`, `applyCpaCoverageOption`, `showNoCpaAfterOdInsurerCpa`, `saveAddonsAndRequote` |
| Prices | `carInsurance/model/AlacartePricing.kt`, `BuffetPricing.kt`, `MotorQuote.kt`, `carInsurance/data/repository/InsurerCpaRates.kt`, `carInsurance/data/mapper/PremiumQuoteMapper.kt` |
| Policy details, compare | `carInsurance/ui/carPolicyDetail/`, `carInsurance/ui/carCompare/` |
| APIs | `carInsurance/data/api/CarInsuranceApi.kt`, `data/model/`, `data/repository/PremiumQuoteBundle.kt` |
| Proof | `app/src/test/java/com/policyboss/policybosspro/feature/carInsurance/` |

The code is the source of truth. If a comment, an older document or this prompt disagrees with the
code, follow the code and list the difference at the end of your report.

---

# Document 1: `docs/car-renewal-journey.md`

## 1.1 Order

1. **Short answer**: the whole journey in 5 lines.
2. **Words to know**: IDV, NCB, OD, TP, Comprehensive, CPA, RSA, Zextra, add-on, à la carte, buffet,
   Vahan, CRN, RTO. One line each.
3. **Flow diagram** (Mermaid), Home to Buy Now, with both entry paths and the main failures.
4. **Screens**, in journey order (section 1.3 below).
5. **What changes by itself** (section 1.4).
6. **How the price is calculated** (section 1.5).
7. **Case finder**: a table "If I do this → I see this → because", at least 20 real cases.
8. **When something goes wrong**: expired session, no internet, no plans, some insurers late,
   validation message. What the user sees and what they can do.
9. **Open points**: anything not clear from the code.

## 1.2 Same layout for every screen

- **Where am I**: how the user got here
- **What it looks like**: a screenshot, or a simple text sketch if there is none
- **What I can do**: each field or button and what it does
- **Show and hide**: table "Field | Shown when | Hidden when"
- **What must be filled** before the button works
- **API used**: name and link to document 2
- **Next**: where each button leads
- **In the code**: file and function, one line, at the end

## 1.3 Screens to cover

**A. Home, Get Quotes (Car).** Two paths:
- Car number typed → Get Quotes → lookup → form filled from the Vahan record.
- "I don't have a registration number" → its sheet and both choices in it, the "Please Note" popup,
  and the form it opens. Explain the three modes: `WITH_CAR_NUMBER`, `WITHOUT_CAR_NUMBER`, `NEW_CAR`.

**B. New Car form.** One table for the three policy types side by side:

| Field | TP | OD | Comprehensive |
|---|---|---|---|
| Existing policy question | | | |
| Previous insurer, expiry date | | | |
| TP insurer | | | |
| Claim and NCB | | | |

Then go one level deeper, each as its own small table:
- Existing policy Yes / No. Include OD with "No": the TP insurer is still shown.
- Policy expired more than 90 days ago: claim and NCB disappear. What is sent instead?
- Claim Yes / No, previous NCB and the new NCB.
- Individual / Company.
- Fuel with an external CNG/LPG kit: the extra value field and its limits.
- Which fields are locked after a lookup, and what happens when the picked car is in another CC group.
- Date limits for registration, manufacture and expiry.
- What makes "View Quote" active, and each error message.

**C. Results (`MotorQuoteResultsScreen`).**
- Loading, first plans, more plans arriving, finished, stopped.
- Default choice: Individual opens on Zextra, Company on No CPA.
- The three choices: Zextra, Insurer CPA, No CPA. Each one's popup or sheet.
- **Car value (IDV)**, **Add-ons**, **Additional Cover**: what opens and what comes back.
- Variant change, sort, filter count, compare, share, policy details, Buy Now and why it can be blocked.

**D. Filters.** Which groups exist for TP, OD and Comprehensive; every option; limits; what Reset
clears; what Back does with changes that were not applied.

**E. Policy details and Compare.** What each price row means and where it comes from.

## 1.4 What changes by itself

One table: **When I do this | The app also changes this | Popup? | New quotes?**
Check each of these in the code, then add any others you find:

| When I do this | The app also changes this |
|---|---|
| Start a new search | Choice goes back to Zextra (Individual) or No CPA (Company); Owner Driver PA is removed |
| Turn Zextra on | RoadSide Assistance is unticked, because Zextra already has it. Owner Driver PA is removed |
| Choose Insurer CPA (Individual) | Owner Driver PA is ticked in Additional Cover |
| Choose No CPA | Owner Driver PA is removed |
| Tick Owner Driver PA and Apply (Individual, not OD) | Choice moves to Insurer CPA |
| Untick Owner Driver PA and Apply | Choice moves to No CPA |
| Tick RoadSide Assistance and Apply while on Zextra (not TP, Individual) | Zextra turns off; choice moves to No CPA; no popup |
| Choose Insurer CPA in OD | It is sent once, then the choice shows No CPA |
| Company | Owner Driver PA hidden, Employee Legal Liability shown |
| The new quotes fail after a CPA change | What is rolled back, and what is not |

Also explain which change wins when add-ons, car value and covers are all changed before one Apply.

## 1.5 How the price is calculated

Write each case as: **rule in one sentence → small sample JSON → the sum, line by line → what the
card shows**. Use round, invented numbers, and the same car in every case.

1. **Base price**: no add-ons, No CPA. Say clearly whether the card shows the price before or after
   GST, and where GST is shown.
2. **No CPA / Insurer CPA / Zextra** in one table, same insurer. For each: what is sent
   (`is_pa_od`), what is added on the phone, what the server has already added.
   Zextra adds `rsa_cpa_bundle_breakup.bundle_net_premium` on top of the insurer's price; it is
   not part of the insurer's Final Premium in policy details. Also explain the "you save" amount.
3. **À la carte** (`Addon_Mode = ALACARTE`): only ticked add-ons with a price are added, plus 18% GST.
   Example to check: net 10,000, GST 1,800; Zero Depreciation 2,000 and Consumables 500 are ticked.
   Net = 12,500, GST = 2,250, Final = 14,750.
4. **Buffet** (`Addon_Mode = BUFFET`): the insurer sells fixed plans, so the whole plan is paid for.
   Which plan wins: most matching add-ons → lowest add-on price → fewer add-ons.
   Example to check: net 10,000, GST 1,800; only Zero Depreciation is ticked. Plan A has Zero
   Depreciation + Consumables for 3,000. Plan B has only Zero Depreciation for 3,500. Both match one,
   so A wins on price: net 13,000, GST 2,340, Final 15,340, and Consumables is shown as an extra.
   Add a second example where a dearer plan wins because it matches more.
5. **Special cases**: nothing ticked, add-on not sold by the insurer, TP (no add-ons), missing plan
   price, rounding.
6. **Sorting**: when plans are priced again and why the order can change.
7. A final table: **Calculated by the server | Calculated by the app**.

---

# Document 2: `docs/car-api-reference.md`

1. **Which API on which screen**: one table, in call order.
2. **Quote sequence** (Mermaid): `premium_initiate` → `premium_summary` (once; a failure does not
   stop the quotes) → `premium_list_db` (repeated). Give the real waiting times and the stop rules.
3. **One section per API**, same layout: purpose, when it is called, method and full URL, request
   fields (table: field, example, where the value comes from), short response with only the fields
   the app reads, what the app does with it, errors.
4. **Field map**: response field → name in the app → where it is seen on screen.
5. **What triggers new quotes**: car value, add-ons, covers, discounts, CPA, variant, retry. For each:
   which APIs run, and in what order.

APIs to cover. Check `CarInsuranceApi.kt` for others:

| API |
|---|
| `POST https://api.policyboss.com:5443/quote/vehicle_info_user` |
| `GET https://api.policyboss.com:5443/vehicles/model_list?product_id=1` |
| `GET https://api.policyboss.com:5443/vehicles/get_preferred/make_model?ss_id={ssid}&product_id=1` |
| `GET https://api.policyboss.com:5443/vehicles/beta_GetFuelVariant/{modelId}/{productId}/{makeName}` |
| `GET https://api.policyboss.com:5443/insurers/getPrevInsurer/1` |
| `GET https://api.policyboss.com:5443/vehicles/getrto/` |
| `POST https://api.policyboss.com:5443/quote/premium_initiate` |
| `POST https://api.policyboss.com:5443/quote/premium_summary` |
| `POST https://api.policyboss.com:5443/quote/premium_list_db` |
| `POST https://api.policyboss.com:5443/quote/save_user_data` |
| `POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/save` |
| `POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/update` |
| `GET https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json` |

---

# Rules for both documents

**Writing**
- Simple English, short sentences. Explain a term the first time it is used.
- Use the exact words on the screen in quotes. Use one name per thing: "Zextra", "Insurer CPA", "No CPA".
- Tables for rules, numbered steps for actions. No emoji. No table wider than 5 columns.
- Each JSON sample has at most about 15 lines. Use `...` for what is left out.

**Truth**
- Every rule must come from the code. Note the file and function.
- If you cannot confirm something, write "Not confirmed" and add it to Open points. Never guess.
- Check every worked example against `AlacartePricingTest` and `BuffetPricingTest`, or by running the
  function in a temporary test that you delete afterwards.

**Privacy: the GitHub repo is public**
- Never include a session ID, secret key, client key, token or device ID. Write `"<session_id>"`.
- Use invented names, mobile numbers and car numbers, in text, JSON and screenshots.
- Do not describe security weaknesses. Report those privately.

**Screenshots**
- Save new ones in `docs/images/car/`, with names such as `results-zextra.png`.
- Take them with invented customer details. Reuse one from `docs/screenshots/` only after checking
  that it matches today's screen and shows no real person or car.
- Never tap Buy Now through to a payment.

# Work in this order

1. Read the code and send the outline of both documents, plus a list of anything unclear. **Stop and
   wait for approval.**
2. Write document 1, then document 2.
3. Check: every link opens, every diagram renders, every example adds up, no private data.
4. Report what was confirmed from code, what was seen on a phone, and what is still open.

# Done when

- A new joiner can say what the card price will be for each of the cases in 1.5 without opening the code.
- Every show/hide rule and every automatic change in the code is in document 1.
- Every call in `CarInsuranceApi.kt` is in document 2.
- Bike and commercial vehicle are not covered, except one line where they behave differently.
