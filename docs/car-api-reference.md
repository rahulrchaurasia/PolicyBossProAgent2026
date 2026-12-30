# Car API reference

Every API the car screens call: when, with what, and what the app does with the answer. For the
screens and rules, see [Car renewal journey](car-renewal-journey.md).

**Written from the code on:** 30 Dec 2026. All values are invented. `"<secret_key>"` and similar mark
private values that must never be written here. Samples are shortened to the fields that matter.

**Contents**

1. [Which API on which screen](#1-which-api-on-which-screen)
2. [How prices are fetched](#2-how-prices-are-fetched)
3. [The APIs](#3-the-apis)
4. [From response to screen](#4-from-response-to-screen)
5. [What asks for new prices](#5-what-asks-for-new-prices)
6. [Errors](#6-errors)

---

## 1. Which API on which screen

| Screen | APIs, in order |
|---|---|
| Home, number typed | `vehicle_info_user`, with the car, insurer and RTO lists at the same time |
| New Car form | `beta_GetFuelVariant`, when a car is chosen |
| View Quote | `premium_initiate` → `premium_summary` → `premium_list_db` (repeated) |
| Results, add-ons changed | `save_user_data`, then the three above |
| Results, anything else changed | The three above |
| Results, Feedback | `pb_feedbacks/save`, then `pb_feedbacks/update` if there is a comment |
| Filters, Policy details, Compare | None of their own |

**Common fields.** Calls to `api.policyboss.com` also carry `source` and `device_id`, added by
`QuoteRequestIdentityInterceptor`: in the body for POST, in the URL for GET. `premium_initiate` is the
exception and goes without them.

## 2. How prices are fetched

```mermaid
sequenceDiagram
    participant A as App
    participant S as Server
    A->>S: premium_initiate (car, policy, covers)
    S-->>A: CRN and search reference
    A->>S: premium_summary (once)
    S-->>A: 6 of 18 insurers answered
    loop Until complete, or 60 seconds
        A->>S: premium_list_db
        S-->>A: Prices so far
    end
```

| Rule | Value |
|---|---|
| Calls to `premium_list_db` | At 0, 1, 4, 7 and 10 seconds, then every 10 seconds |
| Stops when | `Summary.Status` is `complete`, or nothing is pending |
| Longest wait | 60 seconds of waiting between calls |
| First call fails | Error is shown |
| A later call fails | Tried again; stops after 3 failures in a row, and the prices stay |
| `premium_summary` fails | Ignored, prices are still fetched |

New answers are merged by insurer: the newer one replaces the older one.

**In the code:** `PremiumQuoteBundle.kt`, `CarInsuranceRepository.pollPremiumQuotes`

---

## 3. The APIs

### 3.1 vehicle_info_user

Finds a car by its number. Called from Home.

`POST https://api.policyboss.com:5443/quote/vehicle_info_user`

```json
{
  "secret_key": "<secret_key>", "client_key": "<client_key>",
  "session_id": "<session_id>",
  "RegistrationNumber": "MH02AB1234",
  "product_id": 1,
  "ss_id": 10001,
  "g-recaptcha-response": ""
}
```

```json
{
  "status": "Success", "Product_Id": 1,
  "Make_Name": "MARUTI", "Model_Name": "SWIFT", "Variant_Name": "VXI", "Variant_Id": 5001,
  "Fuel_Type": "PETROL", "Cubic_Capacity": "1197",
  "Registration_Date": "15/06/2020", "Manufacture_Month": "May", "Manufacture_Year": "2020",
  "RTO_Code": "579", "RTO_Name": "Mumbai",
  "Owner_Name": "ASHA VERMA",
  "Pyp_Insurer_Name": "Insurer A", "Pyp_Insurer_Id": "9", "Pyp_Policy_Expiry_Date": "20/01/2027"
}
```

| Response field | Used for |
|---|---|
| `Make_Name`, `Model_Name` | Both are needed, otherwise the car counts as not found |
| `Product_Id` | 10 is a bike and 12 a commercial vehicle: a message is shown instead of the form |
| `Variant_Id` | Sent later as `vehicle_id` |
| `RTO_Code` | Sent later as `rto_id` |
| `Pyp_Insurer_Name` | If present, "existing policy" starts as Yes |
| `FastlaneResponse_Obj` | Vahan banner; first choice for the owner name |

### 3.2 premium_initiate

Starts a price search. Called by View Quote and by every change on the results.

`POST https://api.policyboss.com:5443/quote/premium_initiate`

```json
{
  "product_id": 1, "vehicle_id": 5001, "rto_id": 579,
  "vehicle_insurance_type": "renew", "vehicle_insurance_subtype": "1CH_0TP",
  "registration_no": "MH-02-AB-1234",
  "vehicle_registration_date": "2020-06-15", "vehicle_manf_date": "2020-05-01",
  "policy_expiry_date": "2027-01-20", "prev_insurer_id": 9,
  "is_policy_exist": "yes", "is_breakin": "no", "is_claim_exists": "no", "vehicle_ncb_current": "20",
  "vehicle_registration_type": "individual",
  "is_bundle_cpa_rsa": "yes", "is_pa_od": "no",
  "addon_applied": "no", "vehicle_expected_idv": 0,
  "customer_name": "Asha Verma", "crn": 0, "ss_id": 10001,
  "secret_key": "<secret_key>", "client_key": "<client_key>"
}
```

```json
{ "Summary": { "Request_Unique_Id": "SRN-SAMPLE-1", "crn": 100001 } }
```

`Request_Unique_Id` is the search reference used by all the following calls.

**Policy and customer**

| Field | Value |
|---|---|
| `vehicle_insurance_type` | `new` for a new car, otherwise `renew` |
| `vehicle_insurance_subtype` | TP `0CH_1TP`, OD `1OD_0TP`, Comprehensive `1CH_0TP` |
| `vehicle_registration_type` | `individual` or `corporate` |
| `tp_insurer_id` | OD only |
| `registration_no` without a number | RTO code + `-AA-1234`, such as `MH-02-AA-1234` |
| `is_external_bifuel`, `external_bifuel_type`, `external_bifuel_value` | Outside CNG or LPG kit |

**No existing policy, or expired over 90 days**

| Field | Policy = No | Expired over 90 days |
|---|---|---|
| `policy_expiry_date` | Today minus 91 days | The real date |
| `is_policy_exist` | no | yes |
| `is_claim_exists` | yes | yes |
| `vehicle_ncb_current` | 0 | 0 |
| `prev_insurer_id` | 0 | The real one |
| `is_breakin` | yes | yes |

A new car sends no expiry date and "no" for policy, claim and break-in.

**Cover choice (Individual)**

| Field | Zextra | Insurer CPA | No CPA |
|---|---|---|---|
| `is_bundle_cpa_rsa` | yes | no | no |
| `is_pa_od` | no | yes | no |
| `is_opted_standalone_cpa` | yes | yes | no |
| `pa_owner_driver_si`, first search | 1500000 | 1500000 | 1500000 |
| `pa_owner_driver_si`, later searches | 0 | 1500000 | 0 |

A company always sends "no" for `is_bundle_cpa_rsa` and `is_pa_od`.

**Filters**

| Filter | Field | Value |
|---|---|---|
| Car value | `vehicle_expected_idv` | The value, or 0 if not changed |
| Any add-on | `addon_applied` | yes |
| Zero Depreciation claims | `zd_no_of_claim` | 1, 2 or Unlimited |
| Occupants liability | `is_ll_occupants` | yes |
| Employee liability | `is_ll_emp` | yes, company only |
| Accident cover for occupants | `is_pa_occupants`, `pa_unnamed_passenger_si` | yes, amount |
| Accessories | `electrical_accessory`, `non_electrical_accessory` | Amount |
| Discounts | `is_antitheft_fit`, `is_garage_benefit`, `is_aai_member` | yes |
| Pay As You Drive | `pay_as_you_drive`, `odometer_red`, `insured_no_of_kms` | yes, reading, km |
| Voluntary Excess | `voluntary_deductible` | Amount |

Liability and passenger fields are "no" or 0 for OD. Discounts are "no" or 0 for TP.

**Customer number (`crn`)**

| Case | `crn` | `prev_crn` | `search_reference_number` |
|---|---|---|---|
| First search | 0 | Left out | Left out |
| Change on results, or edit | Current CRN | Current CRN | Latest reference |
| Variant changed | 0 | 0 | Left out |

**When the server refuses the details**

```json
{ "Status": "VALIDATION", "Msg": "Not Valid Request",
  "Details": ["Sample reason from the server.", "TOKEN-SAMPLE"] }
```

The lines in `Details` are shown in a popup. The `TOKEN-` line is kept apart as a reference for support.

### 3.3 premium_summary

How many insurers have answered. Called once per search.

`POST https://api.policyboss.com:5443/quote/premium_summary`

```json
{ "search_reference_number": "SRN-SAMPLE-1",
  "secret_key": "<secret_key>", "client_key": "<client_key>" }
```

```json
{ "Summary": { "Status": "pending", "Total": 18, "Pending": 12, "Success": 5, "Fail": 1 } }
```

Shown as "6 of 18 insurers responded" (`Total` − `Pending`).

### 3.4 premium_list_db

The prices. Same request as `premium_summary`.

`POST https://api.policyboss.com:5443/quote/premium_list_db`

```json
{
  "Summary": { "Status": "complete", "PB_CRN": 100001, "Idv_Min": 400000, "Idv_Max": 600000 },
  "Response": [
    {
      "Insurer_Id": 9, "Insurer": { "Insurer_Code": "Insurer A" }, "Error_Code": "",
      "Addon_Mode": "ALACARTE", "Addon_List": { "addon_zero_dep_cover": 2000 },
      "Premium_Breakup": {
        "own_damage": { "od_final_premium": 6000 }, "liability": { "tp_final_premium": 4000 },
        "net_premium": 10000, "service_tax": 1800, "final_premium": 11800,
        "rsa_cpa_bundle_breakup": { "bundle_net_premium": 400 }
      },
      "Plan_List": [ { "Plan_Name": "Basic", "Proposal_Url": "https://example.test/buy" } ]
    },
    { "Insurer_Id": 12, "Error_Code": "LM009",
      "Error_Msg": "PREMIUM :: LM009 :: Vehicle Underwriting Restriction" }
  ]
}
```

- A row is a price only when `Error_Code` is blank and `net_premium` is above 0.
- There is one card per insurer.
- Prices for add-ons: see [à la carte and buffet](car-renewal-journey.md#95-à-la-carte-pay-only-for-what-is-ticked).

### 3.5 save_user_data

Saves the ticked add-ons, just before new prices are fetched.

`POST https://api.policyboss.com:5443/quote/save_user_data`

```json
{
  "data_type": "addon",
  "search_reference_number": "SRN-SAMPLE-1",
  "addon_standalone": { "addon_zero_dep_cover": "yes", "addon_consumable_cover": "yes" },
  "secret_key": "<secret_key>", "client_key": "<client_key>"
}
```

```json
{ "Msg": "Success", "Id": 7001 }
```

Only ticked add-ons are sent. With none ticked, `addon_standalone` is empty. If this call fails, no new
prices are fetched, and Retry saves again first.

### 3.6 Feedback

`POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/save`

```json
{
  "customer_name": "Asha Verma", "crn": 100001, "udid": "SAMPLE", "ss_id": 10001,
  "agent_name": "Test Agent", "agent_uid": "10001", "quote_url": "", "feedback": "Positive",
  "secret_key": "<secret_key>", "client_key": "<client_key>"
}
```

```json
{ "Status": "SUCCESS", "Data": "feedback-1" }
```

If the agent wrote a comment, the returned `Data` is used in a second call:

`POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/update`

```json
{ "PB_Feedback_Id": "feedback-1", "Feedback_Positive": [], "Feedback_Negative": [],
  "Remarks": "Good prices", "secret_key": "<secret_key>", "client_key": "<client_key>" }
```

"Thank you for your feedback!" appears only when `Status` is `SUCCESS`.

### 3.7 List APIs

Each list is kept in memory until the app closes.

| Used for | API |
|---|---|
| All makes and models | `GET https://api.policyboss.com:5443/vehicles/model_list?product_id=1` |
| The agent's usual cars, shown first | `GET https://api.policyboss.com:5443/vehicles/get_preferred/make_model?ss_id=10001&product_id=1` |
| Fuel and variants of one model | `GET https://api.policyboss.com:5443/vehicles/beta_GetFuelVariant/{modelId}/1/{makeName}` |
| Previous and TP insurers | `GET https://api.policyboss.com:5443/insurers/getPrevInsurer/1` |
| RTO offices | `GET https://api.policyboss.com:5443/vehicles/getrto/` |

One record of each, in the same order. The fuel list and the RTO list are nested:

```json
{ "Model_ID": 101, "Make_Name": "MARUTI", "Model_Name": "SWIFT" }
```

```json
{ "Model_ID": 101, "Make_Name": "MARUTI", "Model_Name": "SWIFT", "Count_Make_Model": 12 }
```

```json
{ "VariantList": [ { "Vehicle_ID": 5001, "Variant_Name": "VXI", "Fuel_Name": "PETROL", "Cubic_Capacity": 1197 } ] }
```

```json
{ "0": { "insurer_id": 9, "insurer_name": "Insurer A" } }
```

```json
[ { "State_Name": "MAHARASHTRA", "Rtolist": [ { "VehicleCity_Id": 579, "VehicleCity_RTOCode": "MH02", "RTO_City": "Mumbai" } ] } ]
```

### 3.8 motor_pb_rates.json

Each insurer's own CPA price. Used only for "Reduced by … with Zextra".

`GET https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json`

```json
{ "1": { "9": { "cpa": "700" } } }
```

`1` is the product (car) and `9` the insurer. The app waits at most 3 seconds. Without this file prices
still show, only without the saving.

---

## 4. From response to screen

| Response field | Name in the app | Where it is seen |
|---|---|---|
| `net_premium` | `finalPremium` | "Premium" on the card, before GST |
| `service_tax` | `breakupSnapshot.serviceTax` | GST |
| `final_premium` | `breakupSnapshot.finalPremium` | "Final Premium" |
| `bundle_net_premium` | `zextraBundlePremium` | Zextra Switch Cover |
| `Addon_List` | `alacarteBase.addonPrices` | À la carte add-on prices |
| `Plan_List[].Plan_Addon_Premium` | `BuffetPlan.addonPremium` | Buffet plan price |
| `Plan_List[].Proposal_Url` | `buyNowUrl` | Buy Now |
| `LM_Custom_Request.vehicle_expected_idv` | `idvValue` | Car Value (IDV) on the card |
| `Idv_Min`, `Idv_Max` | `minIdv`, `maxIdv` | Set IDV slider |
| `Summary.crn` | `crnNumber` | CRN |

**Careful with one name:** in the app, `MotorQuote.finalPremium` holds the price **before** GST. The
server's `final_premium` is the price **with** GST.

## 5. What asks for new prices

| Change | Calls |
|---|---|
| Add-ons, or the Zero Depreciation claim limit | `save_user_data`, then the three price calls |
| Car value, covers, discounts, or Apply with no change | The three price calls |
| Zextra, Insurer CPA, No CPA | The three price calls |
| Zextra turned on while RSA is ticked | `save_user_data` first, because RSA is unticked |
| Variant | The three price calls, as a new customer |
| Retry after a failed change | The same calls again |
| Retry after prices stopped arriving | Only `premium_list_db` |
| Sort, Compare, Policy details | None |

The three price calls are `premium_initiate`, `premium_summary` and `premium_list_db`.

## 6. Errors

| Server answer | Title | Message |
|---|---|---|
| 401, 403 | Request not authorised | The server couldn't verify this request. Please try again. |
| 408, or no answer in time | Server is taking too long | The server didn't respond in time. Please try again. |
| 429, 500 to 599 | Server not responding | Our server is temporarily unavailable. Your details are safe. Please try again in a few minutes. |
| Other 400 to 499 | Request not accepted | We couldn't process this request. Please review the details or contact support. |
| Empty or broken answer | Unexpected server response | We received an incomplete response from our server. Please try again. |
| No internet | No internet connection | Please check your mobile data or Wi-Fi and try again. |

All texts are in `core/network/ErrorMessages.kt`.
