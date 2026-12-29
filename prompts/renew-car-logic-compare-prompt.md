# Prompt: compare Renew Car logic (form validation + quote retrieval)

**For:** Umesh. Open your project in Claude Code and give it this whole file.
**Reference:** Rahul's branch `feature/posp`, commit `c49441d`, read on 24 Dec 2026.
**Scope:** Renew Car in full. New Car only as a short comparison (section 12).

---

## 0. Instructions for Claude (read first)

Compare the code in **this** project with the reference logic below.

1. **Do not change any code.** Compare and report only. Change code only after Umesh approves specific items.
2. Find the matching code by class, function and field name. File paths and names may differ here.
3. Check every case ID (E1, X1, Q1 ...). Read the real code; do not guess from names or comments.
4. Fill the table in section 14 with one result per case:
   - **MATCH**: same behaviour, even if the code is written differently
   - **DIFFERENT**: say what this project does, with `file:line`
   - **MISSING**: the logic is not here
   - **EXTRA**: this project has a rule that the reference does not have
5. The reference is what Rahul's code does today. **It is not always the correct business rule.** Section 13 lists its known gaps. If this project handles one of those better, say so.
6. Do not print `secret_key`, `client_key`, session id or device id values in the report. A different `SESSION_ID` or device id setting is not a mismatch.
7. Never complete an online payment while testing.

### Where the logic is in the reference

Base folder: `app/src/main/java/com/policyboss/policybosspro/`

| What | File | Main names |
|---|---|---|
| Car number check on Home | `feature/home/util/VehicleRegistrationValidator.kt` | `getValidationError`, `sanitizeInput` |
| Field visibility, form validity | `feature/carInsurance/model/NewCarUiState.kt` | `shouldShow...`, `isFormValid`, `newNcbText` |
| Form screen | `feature/carInsurance/ui/NewCarScreen.kt` | `NewCarScreen` |
| Actions, quotes, retry | `feature/carInsurance/viewmodel/NewCarViewModel.kt` | `startVehicleLookup`, `handleGetQuotes`, `runPremiumQuoteBundle` |
| Lookup response to form | `feature/carInsurance/data/mapper/VehicleInfoMapper.kt` | `toDomain`, `toNewCarUiState`, `resolveRtoAutoBind` |
| Form to quote input | `feature/carInsurance/model/PremiumInitiate.kt` | `toPremiumInitiateInput` |
| Quote input to request body | `feature/carInsurance/data/mapper/PremiumInitiateRequestMapper.kt` | `buildPremiumInitiateRequest`, `isPolicyExpired` |
| Order of the three quote APIs | `feature/carInsurance/data/repository/PremiumQuoteBundle.kt` | `runWith` |
| API calls and polling | `feature/carInsurance/data/repository/CarInsuranceRepository.kt` | `sendPremiumInitiate`, `pollPremiumQuotes` |
| Quote response to cards | `feature/carInsurance/data/mapper/PremiumQuoteMapper.kt` | `isValidPlan`, `toPremiumQuoteList` |

---

## 1. Entry modes

| ID | Case | Expected |
|---|---|---|
| E1 | Agent enters a car number on Home | Mode `WITH_CAR_NUMBER`. The vehicle lookup runs, then the form opens filled in |
| E2 | Lookup succeeds, but a locked field is missing (see L3) | Mode changes to `WITHOUT_CAR_NUMBER` so the agent can complete the form. Values that were found stay filled, and the lookup vehicle is kept |
| E3 | Agent picks "continue without car number" | Mode `WITHOUT_CAR_NUMBER`. Blank manual form, no lookup |
| E4 | Agent picks new car | Mode `NEW_CAR`. See section 12 |

**Important:** E2 and E3 have the same mode name but get quotes in different ways. E2 has a lookup vehicle, so it uses `premium_initiate`. E3 has none, so it uses the old API (gap G1).

### Car number check on Home

Input is upper-cased, and spaces and hyphens are removed.

| ID | Case | Expected |
|---|---|---|
| N1 | Blank | `Please enter car number` |
| N2 | Standard number | Must match `^[A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}$` |
| N3 | BH series number | Must match `^[0-9]{2}BH[0-9]{4}[A-Z]{1,2}$` |
| N4 | Anything else | `Please enter a valid car number (e.g. RJ14CV0002 or 22BH1234AA)` |
| N5 | Valid, but offline | `Internet connection required to fetch live quotes.` The form does not open |

---

## 2. Vehicle lookup

`POST https://api.policyboss.com:5443/quote/vehicle_info_user`

Body: `secret_key`, `client_key`, `RegistrationNumber`, `product_id` = 1, `ss_id`, `session_id`, `g-recaptcha-response` = `""`. The interceptor adds `source` and `device_id`.

These master lists load at the same time:

- `GET https://api.policyboss.com:5443/vehicles/model_list?product_id=1`
- `GET https://api.policyboss.com:5443/vehicles/get_preferred/make_model?ss_id={ss_id}&product_id=1`
- `GET https://api.policyboss.com:5443/insurers/getPrevInsurer/1`
- `GET https://api.policyboss.com:5443/vehicles/getrto/`

After a successful lookup: `GET https://api.policyboss.com:5443/vehicles/beta_GetFuelVariant/{modelId}/1/{makeName}`

The interceptor also adds `source` and `device_id` as query parameters on these GET calls.

| ID | Case | Expected |
|---|---|---|
| L1 | Is the vehicle found? | `status` / `Result` has no failure word (fail, error, false, not found, invalid, no record), **and** `Make_Name` and `Model_Name` are present |
| L2 | Not found, or the call fails | The loader shows an error with "Try again" and close (X). The app never fills in made-up vehicle data |
| L3 | Locked fields needed to stay in `WITH_CAR_NUMBER` | Owner name, RTO code or RTO name, registration date, manufacturing month, manufacturing year. If any is missing, see E2 |
| L4 | L3 fails | Message: `Some vehicle details weren't found. Please review and complete the form.` |
| L5 | A master list fails | The lookup does not fail because of it |
| L6 | `Pyp_Insurer_Name` is present | Existing policy = **Yes**. Previous insurer and expiry are filled from `Pyp_Insurer_Id`, `Pyp_Insurer_Name`, `Pyp_Policy_Expiry_Date` |
| L7 | `Pyp_Insurer_Name` is blank | Existing policy = **No**. Insurer and expiry stay blank, even if the API sent an expiry date |
| L8 | Insurer is present, expiry is missing or invalid | Existing policy = Yes and expiry is blank, so "View quotes" stays disabled until the agent picks a date |
| L9 | Claim and NCB | Not filled by the lookup. Defaults: claim = No, NCB = 0% |

---

## 3. Which fields show

Rules in `NewCarUiState`:

```text
showExistingPolicySection = mode is not NEW_CAR
showExpiry                = section shown AND existingPolicy = Yes
showPreviousInsurer       = section shown AND existingPolicy = Yes
showTpInsurer             = section shown AND policyType = OD Only   (existingPolicy does not matter)
showClaimAndNcb           = section shown AND existingPolicy = Yes AND policyType is OD Only or Comprehensive
```

| ID | Policy type | Existing policy | Expiry | Previous insurer | TP insurer | Claim + NCB |
|---|---|---|---|---|---|---|
| V1 | Comprehensive | Yes | Yes | Yes | No | Yes |
| V2 | Comprehensive | No | No | No | No | No |
| V3 | OD Only | Yes | Yes | Yes | Yes | Yes |
| V4 | OD Only | No | No | No | **Yes** | No |
| V5 | TP Only | Yes | Yes | Yes | No | No |
| V6 | TP Only | No | No | No | No | No |

| ID | Case | Expected |
|---|---|---|
| V7 | Question text | TP Only: `Do You Have Existing Policy?` Others: `Do You Have Existing Comprehensive Policy?` |
| V8 | Default policy type | Comprehensive |
| V9 | Default existing policy | With car number: from the lookup (L6, L7). Manual form: Yes |
| V10 | Agent switches Yes → No → Yes | Hidden values are kept in state, not cleared. They come back on Yes |

### Read-only fields

| ID | Field | `WITH_CAR_NUMBER` | `WITHOUT_CAR_NUMBER` |
|---|---|---|---|
| R1 | Customer name | Locked | Editable |
| R2 | Registration date | Locked | Editable |
| R3 | Manufacturing month and year | Locked | Editable |
| R4 | RTO | Opens. The list shows only cities with the lookup's RTO code | Full list (E3), or locked to the lookup's code (E2) |
| R5 | Car details | Editable | Editable |
| R6 | Expiry, insurers, claim, NCB, policy type, ownership | Editable | Editable |

Car details become read-only after Edit from the results screen, in every mode (section 11).

---

## 4. Expiry date, case by case

Expiry is a **renewal** rule. New Car has no expiry field.

Core logic:

```text
expiryToSend  = existingPolicy = Yes ? formExpiry as yyyy-MM-dd : ""
is_breakin    = expiryToSend is valid AND expiryToSend < today   ? "yes" : "no"
is_policy_exist = expiryToSend is not blank                      ? "yes" : "no"
```

`today` is the phone's date. Only dates are compared, not times.

| ID | Case | Form | `policy_expiry_date` | `is_breakin` | `is_policy_exist` |
|---|---|---|---|---|---|
| X1 | Existing = Yes, expiry blank | **Button disabled** | not sent | - | - |
| X2 | Expiry = yesterday or earlier | Allowed | that date | **yes** | yes |
| X3 | Expiry = **today** | Allowed | today | **no** | yes |
| X4 | Expiry = tomorrow or later | Allowed | that date | no | yes |
| X5 | Existing = No, old expiry still in state | Allowed | `""` | no | no |
| X6 | Expiry far in the future | Allowed by the app. The **server** may reject it (X9) | that date | no | yes |
| X7 | Expiry expired long ago, e.g. 90+ days | Allowed. **No special rule**: NCB is not reset | that date | yes | yes |

| ID | Case | Expected |
|---|---|---|
| X8 | Date picker range | No limit. Any past or future date can be picked |
| X9 | Server returns `"Status": "VALIDATION"`, e.g. renewing too early | Go back to the form, keep every value, show the popup (section 9) |
| X10 | Accepted date formats | `dd/MM/yyyy`, `yyyy-MM-dd`, `dd-MM-yyyy`, `yyyy/MM/dd`, `dd-MMM-yyyy`, `dd MMM yyyy`, `yyyy-MM-dd'T'HH:mm:ss`. Invalid becomes blank |
| X11 | Agent changes the filled expiry | The changed form value is sent, not the lookup value |
| X12 | Break-in message in the app | None. Break-in is only a request flag |

**Example, if today is 24 Dec 2026:** 23 Dec 2026 → break-in `yes`. 24 Dec 2026 → `no`. 25 Dec 2026 → `no`.

---

## 5. Other form validation

"View quotes" is enabled only when `isFormValid` is true and no quote request is loading.

| ID | Field | Rule for renewal |
|---|---|---|
| F1 | Customer name | Not blank after trim. There is no length or letters-only rule |
| F2 | RTO | A row from the RTO list with id > 0, or another selected RTO option |
| F3 | Consent | Must be ticked. It is ticked by default |
| F4 | Car details | A car summary, or model + variant + fuel, must be present |
| F5 | Registration date | Not blank. No range limit |
| F6 | Manufacturing month and year | Not blank. Not compared with the registration date |
| F7 | Expiry date | Required when existing policy = Yes, for all three policy types |
| F8 | Previous insurer | Required when existing policy = Yes, for all three policy types |
| F9 | TP insurer | Required for OD Only, **even when existing policy = No** |
| F10 | Claim | Always has a value, so it never blocks the button |
| F11 | NCB | Always has a value, so it never blocks the button |

If the action still runs with an invalid form:

| ID | Case | Message |
|---|---|---|
| F12 | Name blank | Under the field: `Customer name is required` |
| F13 | RTO invalid | Under the field: `Please select a valid RTO from the dropdown` |
| F14 | Any invalid field | Toast: `Please fill all mandatory fields and give consent` |
| F15 | Tap again while a quote request is running | Ignored |

### RTO auto-fill after the lookup

| ID | Step | Expected |
|---|---|---|
| T1 | 1st | Match the lookup's city id with `VehicleCity_Id` |
| T2 | 2nd | Match the RTO code, then the city name (exact match first, then partial) |
| T3 | 3rd | Code matches but city does not: show only the code. The agent **must** pick a city, so the button stays disabled |
| T4 | Agent already picked an RTO | A list that loads later does not overwrite it |

---

## 6. Claim and NCB

> **Provisional.** The new NCB rule is still open for discussion. Report differences, but do not call either side wrong.

| ID | Case | Expected |
|---|---|---|
| C1 | NCB options | 0, 20, 25, 35, 45, 50 |
| C2 | Meaning of the selected NCB | The **previous** policy's NCB |
| C3 | Claim = Yes | The NCB field stays editable and is **not** reset to 0. The selected value is still sent. (An old comment in `ClaimAndNcbSection.kt` says it locks to 0%, but the code does not) |
| C4 | `is_claim_exists`, OD Only or Comprehensive, existing = Yes | The Yes/No answer on the form |
| C5 | `is_claim_exists`, TP Only, existing = Yes | Always `yes` |
| C6 | `is_claim_exists`, existing = No | Always `no` |
| C7 | `vehicle_ncb_current` | Selected NCB when claim + NCB are shown, otherwise `"0"` |
| C8 | "New NCB" display, claim = No | One level up: 0→20→25→35→45→50, and 50 stays 50 |
| C9 | "New NCB" display, claim = Yes | `N/A` |
| C10 | "New NCB" display, existing = No | `0%` |
| C11 | "New NCB" display, TP Only | Hidden in Policy Details. `N/A` in the compare PDF |

"New NCB" is display only. It is not sent to the server.

---

## 7. `premium_initiate` request for renewal

`POST https://api.policyboss.com:5443/quote/premium_initiate`

### Policy and vehicle fields

| ID | Field | Value |
|---|---|---|
| P1 | `vehicle_insurance_type` | `renew` |
| P2 | `vehicle_insurance_subtype` | TP Only `0CH_1TP`, OD Only `1OD_0TP`, Comprehensive `1CH_0TP` |
| P3 | `product_id` | 1 |
| P4 | `vehicle_id` | The form's variant id if it is numeric, otherwise the lookup's |
| P5 | `rto_id` | The selected RTO's `VehicleCity_Id`, otherwise the lookup's RTO code. Not a number → 0 |
| P6 | `vehicle_registration_date` | The **lookup's** date first. The form date is used only if the lookup had none |
| P7 | `vehicle_manf_date` | `yyyy-MM-01`. The **lookup's** value first, then the form's |
| P8 | `policy_expiry_date`, `is_breakin`, `is_policy_exist` | Section 4 |
| P9 | `prev_insurer_id` | Selected insurer id, otherwise the lookup's. Not a number → 0. Existing = No does **not** clear it (gap G4) |
| P10 | `tp_insurer_id` | Selected TP insurer id for OD Only, otherwise `""` |
| P11 | `is_tp_policy_exists` | Always `no`, also for OD Only |
| P12 | `is_claim_exists`, `vehicle_ncb_current` | Section 6 |
| P13 | `vehicle_registration_type` | Individual → `individual`, Company → `corporate` |
| P14 | `registration_no`, `regno_rtocode` | `MH01BB0197` → `MH-01-BB-0197` and `MH-01` |
| P15 | `first_name`, `middle_name`, `last_name` | One word: first only. Two: first + last. Three or more: all inner words go to middle |
| P16 | `chassis_number`, `engin_number`, `permanent_pincode`, `previous_policy_number`, `vahan_*`, `match_vehicle_full` | From the lookup |
| P17 | `ss_id`, `app_version` | Logged-in agent and app version |
| P18 | `fba_id`, `sub_fba_id` | 0. This is fine, because the server uses `ss_id` |
| P19 | `source`, `device_id` | **Not** added to `premium_initiate`. The interceptor skips this API |
| P20 | `mobile`, `email` | Fixed placeholder values, not the customer's |

### Customer number and search reference

| ID | Case | `crn` | `prev_crn` | `search_reference_number` |
|---|---|---|---|---|
| K1 | New search from the form | 0 | field left out | field left out |
| K2 | Results re-quote (IDV, add-on, cover, CPA, filter) | last CRN | same as `crn` | last `Request_Unique_Id` |
| K3 | Edit from results, then View quotes | last CRN | same as `crn` | last `Request_Unique_Id` |
| K4 | Variant change on results | **0** | **0** | field left out |
| K5 | Retry on the loader | same as the failed request | same | same |

"Field left out" means the key is not in the JSON. It is not sent as `null`.

### CPA (Personal Accident cover)

| ID | Choice | `is_bundle_cpa_rsa` | `is_pa_od` | `is_opted_standalone_cpa` |
|---|---|---|---|---|
| A1 | Zextra Switch (Individual default) | yes | no | yes |
| A2 | Insurer CPA | no | yes | yes |
| A3 | No CPA (Company default) | no | no | no |

| ID | Case | Expected |
|---|---|---|
| A4 | `pa_owner_driver_si` when `crn` = 0 | Always 1500000, also for Company |
| A5 | `pa_owner_driver_si` when `crn` > 0 | 1500000 for Insurer CPA, otherwise 0 |
| A6 | New search or Edit → View quotes | CPA goes back to the default for the ownership type |
| A7 | TP Only with `crn` > 0 | Also sends `is_ll_emp` = no, `is_recommended_vehicle` = no, `posp_erp_id` = `""`, `quote_od_discount` = `"0"` |

### Filter values

| ID | Field | Rule |
|---|---|---|
| I1 | `vehicle_expected_idv` | 0 unless the agent changed the IDV |
| I2 | `addon_applied` | `yes` when any add-on is selected |
| I3 | `zd_no_of_claim` | `1`, `2` or `Unlimited` with Zero Dep, otherwise `0` |
| I4 | `is_llpd`, `pa_paid_driver_si`, `is_tppd`, `pa_unnamed_passenger_si` | From the filter. Forced to no / 0 for OD Only |
| I5 | `is_antitheft_fit`, `is_garage_benefit`, `pay_as_you_drive`, `odometer_red`, `insured_no_of_kms`, `voluntary_deductible` | From the filter. Forced to no / 0 for TP Only |
| I6 | `electrical_accessory`, `non_electrical_accessory` | From the filter, for every policy type (gap G6) |

---

## 8. Quote retrieval

```text
View quotes
  → loader screen
  → 1. premium_initiate   gives Summary.Request_Unique_Id and the CRN
  → 2. premium_summary    called once, only for "6 of 18 insurers responded"
  → 3. premium_list_db    called again and again until complete
  → results open on the first premium_list_db answer, and more cards are added
```

- `POST https://api.policyboss.com:5443/quote/premium_summary`
- `POST https://api.policyboss.com:5443/quote/premium_list_db`

Body for both: `search_reference_number` (= `Request_Unique_Id`), `secret_key`, `client_key`. The interceptor adds `source` and `device_id`.

| ID | Case | Expected |
|---|---|---|
| Q1 | `premium_initiate` gives no `Request_Unique_Id` | Error "Unexpected server response". Steps 2 and 3 do not run |
| Q2 | `premium_summary` fails | Log it and continue to `premium_list_db` |
| Q3 | Wait between `premium_list_db` calls | 1 s, 3 s, 3 s, 3 s, then 10 s each |
| Q4 | Calls happen at (waiting time only) | 0, 1, 4, 7, 10, 20, 30, 40, 50, 60 s |
| Q5 | Overlapping calls | Never. The next wait starts after the last answer |
| Q6 | Complete | `Status` = `complete`, or total > 0 and pending = 0 |
| Q7 | 60 s of waiting reached, still pending | Stop as `TIMED_OUT`. Quotes stay on screen |
| Q8 | First `premium_list_db` call fails | Show an error. No results |
| Q9 | A later call fails | Keep the quotes and try again at the next wait |
| Q10 | 3 failures in a row after quotes were shown | Stop as `STOPPED_ON_ERROR`. Keep the quotes and show Retry |
| Q11 | New answer arrives | The new answer wins. An insurer missing from it keeps its old card |
| Q12 | Valid quote row | `Error_Code` is blank **and** `Premium_Breakup.net_premium` > 0 |
| Q13 | Any other row | Shown under declined insurers, with its reason |
| Q14 | Card order | Cheapest first. The cheapest price shown is "Recommended" |
| Q15 | Agent uses the Recommended card while polling | That card stays on top until polling ends |
| Q16 | Complete with no valid quotes | Say that no quotes are available. **Never show sample quotes** |
| Q17 | Agent closes the loader | Cancel the request and the polling, then go to Home |
| Q18 | Agent leaves the results | Stop polling |
| Q19 | Price shown | `net_premium`, plus the Zextra bundle when Zextra Switch is on |
| Q20 | `Addon_Mode` = `ALACARTE` | Add the selected add-ons from `Addon_List` to the net premium, and 18% GST on them to the tax |
| Q21 | `Addon_Mode` = `BUFFET` | Use the plan with the most matching add-ons. If equal, the cheapest wins |

---

## 9. Errors and the validation popup

| ID | Case | Title | Retry button |
|---|---|---|---|
| Z1 | HTTP 5xx or 429 | Server not responding | Yes |
| Z2 | Timeout or HTTP 408 (network timeouts are 30 s) | Server is taking too long | Yes |
| Z3 | No internet | No internet connection | Yes |
| Z4 | HTTP 401 or 403 | Request not authorised | Yes |
| Z5 | Other HTTP 4xx | Request not accepted | **No** |
| Z6 | Empty or unreadable response | Unexpected server response | Yes |

**`"Status": "VALIDATION"` from `premium_initiate`**, in a 2xx or an error response:

| ID | Rule | Expected |
|---|---|---|
| Z7 | Message | The lines in `Details`, then `Msg`, then `Please review your details and try again.` |
| Z8 | Title | `Msg`. If it is blank or `Not Valid Request`, use `Quote Validation Notice` |
| Z9 | `TOKEN-...` line in `Details` | Removed from the message and kept as a reference |
| Z10 | Started from the form | Back to the form, keep all values, show the popup with "Got it" |
| Z11 | Started from the results screen | Stay there, show the popup, and roll back a CPA change |

---

## 10. Re-quote on the results screen

Every row runs all three quote APIs again and stays on the results screen. The loader shows for at least 700 ms.

| ID | Change | Expected |
|---|---|---|
| S1 | Variant | Popup "Variant changed". Re-quote only after "Re-calculate". Sent as a new customer (K4) |
| S2 | Same variant picked | No re-quote, unless the last fetch failed |
| S3 | IDV | Limited to the min and max IDV, then re-quote |
| S4 | Add-ons, or the Zero Dep claim limit | First `POST https://api.policyboss.com:5443/quote/save_user_data`, then re-quote |
| S5 | `save_user_data` fails | Do not re-quote. Retry saves the add-ons again first |
| S6 | Covers, accessories or discounts | Re-quote |
| S7 | Filter Apply with no change | Still re-quotes |
| S8 | CPA to Zextra Switch or No CPA | Consent popup first, then re-quote |
| S9 | CPA to Insurer CPA | Re-quote straight away, with no popup |
| S10 | CPA re-quote fails | The CPA choice goes back to the old value |
| S11 | OD Only + Insurer CPA | Sent once as `is_pa_od` = yes, then the toggle moves to No CPA |
| S12 | Turn on Zextra Switch | RoadSide Assistance is removed. If it was selected, save the add-ons first |
| S13 | Apply RoadSide Assistance while on Zextra Switch (not TP Only) | CPA moves to No CPA, with no popup |
| S14 | Re-quote fails | Selections stay (except S10). An error card with Retry is shown |
| S15 | Internet returns after an offline or timeout failure | Retry runs by itself |
| S16 | Polling stopped, then Retry | Continue `premium_list_db` with the same reference. No new `premium_initiate` |

`save_user_data` body: `data_type` = `addon`, `search_reference_number`, `secret_key`, `client_key`, and `addon_standalone`, e.g. `{ "addon_zero_dep_cover": "yes" }`. The interceptor adds `source` and `device_id`.

---

## 11. Edit from the results screen

| ID | Case | Expected |
|---|---|---|
| D1 | Tap Edit | The form opens with the same values. Car details are read-only |
| D2 | View quotes after Edit | Same customer: keeps the CRN and search reference (K3) |
| D3 | Back without View quotes | Form changes are dropped. The old quotes come back |
| D4 | Server `VALIDATION` after Edit | Back to the **Edit** form with the popup |
| D5 | Change policy type, expiry, claim or NCB | Only possible through Edit. The results screen has no control for them |

---

## 12. New Car: how it differs

| ID | Topic | Renew Car | New Car |
|---|---|---|---|
| W1 | Existing policy section | Shown | Hidden |
| W2 | Expiry | Sections 3 and 4 | `policy_expiry_date` = `""`, `is_breakin` = no, `is_policy_exist` = no |
| W3 | Claim, NCB, insurers | From the form | no, `"0"`, 0 and `""` |
| W4 | `vehicle_insurance_type` | `renew` | `new` |
| W5 | Policy types | TP Only, OD Only, Comprehensive | `TP (3 Yr)` = `0CH_3TP`, `OD (1 Yr) + TP (3 Yr)` = `1CH_2TP` |
| W6 | Registration date | No range limit | Last 6 months up to today |
| W7 | Manufacturing date | No check | Not after the registration month, and at most 2 years before the registration year |
| W8 | Vehicle data | Lookup + form | Form only |
| W9 | `registration_no` | Real number | RTO code + `-AA-1234`, e.g. `MH-01-AA-1234` |
| W10 | Quote APIs, polling, errors | Sections 8 to 10 | Same |

---

## 13. Known gaps in the reference

Found by reading the code, not by running each case. **Do not copy these as correct rules.** Check whether this project has the same gap or handles it better.

| ID | Gap | Effect |
|---|---|---|
| G1 | The manual form without a car number (E3) does not use `premium_initiate`. It calls the older `POST https://horizon.policyboss.com:5443/car-insurance/quote`, which has fixed fallback values such as `MH-01` and `HONDA` | Quotes for this mode may fail or use a wrong value |
| G2 | The expiry picker has no date limit, and nothing warns about break-in | Wrong dates are caught only by the server, if at all |
| G3 | NCB is not reset when claim = Yes, or when the policy expired long ago | The old NCB is sent as selected. Needs a business decision |
| G4 | Existing policy = No still sends the old `prev_insurer_id` and `previous_policy_number` | The request says "no policy" but has old policy data |
| G5 | In case E2, the agent can edit the registration or manufacturing date, but the lookup's date is sent when it exists | The agent's change is ignored |
| G6 | After Edit from Comprehensive to TP Only, old accessories, add-ons and IDV can still be sent | TP request may have own-damage values |
| G7 | "Back to form" after a loader error clears the saved mode, so the first form loads again | Expiry, NCB and other changes may be lost. Confirm on a device |
| G8 | BH series numbers pass the check, but `regno_rtocode` is sent blank | Confirm with the backend |
| G9 | Manufacturing years are a fixed list, 2026 to 2005 | 2027 and years before 2005 cannot be picked in the manual form |
| G10 | Renewal does not check that manufacturing is before registration | Wrong dates are possible in the manual form |

---

## 14. Report format

Give Umesh this report. Do not change code yet.

**1. Summary:** the count of MATCH, DIFFERENT, MISSING and EXTRA, then the 5 most important differences.

**2. Full table:** one row for every ID, E1 to W10.

| ID | Reference | This project | File:line | Result | Effect on quotes |
|---|---|---|---|---|---|
| X3 | Expiry today → break-in no | | | | |

**3. Known gaps:** for G1 to G10, answer "same gap", "handled better" or "not applicable", with `file:line`.

**4. Extra rules** in this project that the reference does not have.

**5. Suggested changes:** for each difference, say which side looks better and why. Mark business questions (NCB, break-in, expiry limits) as **"needs decision"**.

### Test cases to run in both apps

Use the same car number and the same day in both apps. Compare the `premium_initiate` body, not only the premium.

| # | Policy type | Existing | Expiry | Claim | NCB | Check |
|---|---|---|---|---|---|---|
| 1 | Comprehensive | Yes | today + 10 days | No | 20 | break-in no, claim no, NCB 20 |
| 2 | Comprehensive | Yes | today | No | 20 | break-in **no** |
| 3 | Comprehensive | Yes | yesterday | No | 20 | break-in **yes** |
| 4 | Comprehensive | Yes | today + 10 days | Yes | 20 | claim yes, NCB still 20 |
| 5 | Comprehensive | Yes | blank | No | 0 | button disabled |
| 6 | Comprehensive | No | hidden | hidden | hidden | expiry blank, policy exist no, NCB 0 |
| 7 | OD Only | Yes | today + 10 days | No | 25 | TP insurer required and sent |
| 8 | OD Only | No | hidden | hidden | hidden | TP insurer still required |
| 9 | TP Only | Yes | today + 10 days | hidden | hidden | claim **yes**, NCB 0 |
| 10 | Comprehensive | Yes | today + 6 months | No | 20 | if the server rejects it: popup, and the form keeps its values |

End the report by asking Umesh which items to change. Wait for his answer before editing.
