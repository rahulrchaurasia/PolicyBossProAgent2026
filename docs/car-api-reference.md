# Car API reference

Every API the car screens call: when, with what, and what the app does with the answer. For the
screens and rules, see [Car renewal journey](car-renewal-journey.md).

**Checked on:** 30 Dec 2026, against the code and the answers of one real car search. The customer name,
car number, CRN and search references are samples. `"<secret_key>"` and similar mark private values that
must never be written here. Answers are shortened to the fields that matter.

**How to read it:** first the picture, then the API that fills it. A red number in a picture matches the
table under it.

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
| New Car form | `beta_GetFuelVariant`, for the car found, and again when another model is chosen |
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

**1. The agent types the number and taps Get quotes**

<img src="images/car/01-home.jpg" alt="Get Quotes card on Home" width="333">

```json
{
  "secret_key": "<secret_key>", "client_key": "<client_key>",
  "session_id": "<session_id>",
  "RegistrationNumber": "MH05AB1234",
  "product_id": 1,
  "ss_id": 10001,
  "g-recaptcha-response": ""
}
```

**2. The server answers**

```json
{
  "status": "Success", "Product_Id": 1,
  "Make_Name": "MAHINDRA", "Model_Name": "SCORPIO", "Model_ID": 109,
  "Variant_Name": "N Z8 SELECT DIESEL AT 2WD 7 STR", "Variant_Id": 11315,
  "Fuel_Type": "DIESEL", "Cubic_Capacity": "2184",
  "Vahan_Make": "MAHINDRA & MAHINDRA LIMITED", "Vahan_Model": "SCORPIO-N D AT 2WD Z8 S 7S",
  "Owner_Name": "SAMPLE CUSTOMER",
  "Registration_Date": "05/07/2025", "Manufacture_Month": "Apr", "Manufacture_Year": 2025,
  "RTO_Code": 583, "RTO_Name": "Kalyan",
  "Pyp_Insurer_Name": "SBI GENERAL", "Pyp_Insurer_Id": 17,
  "Pyp_Policy_Expiry_Date": "03/07/2028"
}
```

**3. The app fills the form**

<img src="images/car/03-form-top.jpg" alt="Top of the form" width="333">

| No. | On the form | Response field |
|---|---|---|
| 1 | Vahan Data | `Vahan_Make`, `Vahan_Model`, `Vahan_Fuel`, `Vahan_Cubic_Capacity` |
| 2 | Customer name | `Owner_Name` |
| 3 | Car Details | `Make_Name`, `Model_Name`, `Variant_Name`, `Fuel_Type`, `Cubic_Capacity` |
| 4 | OD selected | Worked out from `Registration_Date`: under 3 years old |
| 5 | Existing policy: Yes | `Pyp_Insurer_Name` is present |

<img src="images/car/04-form-rest.jpg" alt="Rest of the form" width="672">

| No. | On the form | Response field |
|---|---|---|
| 6 | Expiry Date | `Pyp_Policy_Expiry_Date` |
| 7 | Previous Insurer | `Pyp_Insurer_Name`, `Pyp_Insurer_Id` |
| 8 | Policy TP Insurer | Not in the answer; the agent chooses |
| 9, 10 | Claim, NCB | Not in the answer; start as No and 0% |
| 11 | RTO | `RTO_Code`, matched with the RTO list |
| 12 | Registration date | `Registration_Date` |
| 13 | Manufacturing date | `Manufacture_Month`, `Manufacture_Year` |

**Other fields the app checks**

| Response field | Used for |
|---|---|
| `Make_Name`, `Model_Name` | Both are needed, otherwise the car counts as not found |
| `Product_Id` | 10 is a bike and 12 a commercial vehicle: a message is shown instead of the form |
| `Variant_Id` | Sent later as `vehicle_id` |
| `RTO_Code` | Sent later as `rto_id` |

### 3.2 premium_initiate

Starts a price search. Called by View Quote and by every change on the results.

`POST https://api.policyboss.com:5443/quote/premium_initiate`

```json
{
  "product_id": 1, "vehicle_id": 11315, "rto_id": 583,
  "vehicle_insurance_type": "renew", "vehicle_insurance_subtype": "1CH_0TP",
  "registration_no": "MH-05-AB-1234",
  "vehicle_registration_date": "2025-07-05", "vehicle_manf_date": "2025-04-01",
  "policy_expiry_date": "2027-01-20", "prev_insurer_id": 17,
  "is_policy_exist": "yes", "is_breakin": "no", "is_claim_exists": "no", "vehicle_ncb_current": "0",
  "vehicle_registration_type": "individual",
  "is_bundle_cpa_rsa": "yes", "is_pa_od": "no",
  "addon_applied": "no", "vehicle_expected_idv": 0,
  "customer_name": "SAMPLE CUSTOMER", "crn": 0, "ss_id": 10001,
  "secret_key": "<secret_key>", "client_key": "<client_key>"
}
```

```json
{ "Summary": { "Request_Unique_Id": "SRN-SAMPLE-1", "crn": 100001 } }
```

`Request_Unique_Id` is the search reference used by all the following calls.

While it works, the customer sees this loader. It stays until the first price arrives:

<img src="images/car/10-quote-loader.jpg" alt="Loader" width="305">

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

<img src="images/car/13-cover-status.jpg" alt="The three cover choices" width="924">

| Field | Zextra | Insurer CPA | No CPA |
|---|---|---|---|
| `is_bundle_cpa_rsa` | yes | no | no |
| `is_pa_od` | no | yes | no |
| `is_opted_standalone_cpa` | yes | yes | no |
| `pa_owner_driver_si`, first search | 1500000 | 1500000 | 1500000 |
| `pa_owner_driver_si`, later searches | 0 | 1500000 | 0 |

A company always sends "no" for `is_bundle_cpa_rsa` and `is_pa_od`.

**Filters**

What was added to the request for each filter in the pictures of the
[journey document](car-renewal-journey.md#72-what-each-group-has):

| Filter used | Fields that changed | Result |
|---|---|---|
| Car value ₹18,00,000 | `vehicle_expected_idv`: 1800000 | Future Generali ₹9,713 to ₹10,304 |
| 3 add-ons | `addon_applied`: yes, `zd_no_of_claim`: 1 | Add-on prices are used, see 3.4 |
| 2 covers | `is_ll_occupants`: yes, `is_pa_occupants`: yes, `pa_unnamed_passenger_si`: 100000 | SBI General ₹9,710 to ₹10,410 |
| Voluntary Excess ₹15,000 | `voluntary_deductible`: 15000 | SBI General ₹9,710 to ₹9,075 |

All filter fields:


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
{
  "Status": "VALIDATION", "Msg": "Not Valid Request",
  "Details": [
    "TOKEN-SAMPLE",
    "Hi there, hope you're doing well! It's a bit early to search for your vehicle's insurance renewal quote. ..."
  ]
}
```

<img src="images/car/09-too-early.jpg" alt="The same message in the app" width="305">

This happened because the expiry date was 03-Jul-2028. The lines in `Details` are shown in the popup. The
`TOKEN-` line is kept apart as a reference for support.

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
  "Summary": { "Status": "complete", "PB_CRN": 100001, "Idv_Min": 1089551, "Idv_Max": 2630880 },
  "Response": [
    {
      "Insurer_Id": 7, "Insurer": { "Insurer_Code": "IFFCO Tokio" }, "Error_Code": "",
      "Addon_Mode": "ALACARTE", "Addon_List": { "addon_zero_dep_cover": 3030 },
      "LM_Custom_Request": { "vehicle_expected_idv": 1443060 },
      "Premium_Breakup": {
        "net_premium": 9827, "service_tax": 1768.86, "final_premium": 11596,
        "rsa_cpa_bundle_breakup": { "bundle_net_premium": 300 }
      },
      "Plan_List": [ { "Plan_Name": "Basic", "Proposal_Url": "https://example.test/buy" } ]
    },
    { "Insurer_Id": 12, "Error_Code": "LM009",
      "Error_Msg": "PREMIUM :: LM009 :: Vehicle Underwriting Restriction" }
  ]
}
```

**The top of the results**

<img src="images/car/11-results-top.jpg" alt="Top of the results" width="700">

| No. | On screen | From |
|---|---|---|
| 1 | Quotes, Min. Premiums | Counted by the app from the valid prices |
| 2, 3 | Zextra switch, CPA line | The choice in the app, sent in `premium_initiate` |
| 4 | CRN | `crn` from `premium_initiate` |
| 5 | Car Value (IDV) | `Summary.Idv_Min`, until the agent sets a value |
| 6, 7 | Addons, Additional Cover | The filters in the app |

**One card**

<img src="images/car/12-card-parts.jpg" alt="IFFCO Tokio card" width="362">

| No. | On screen | From |
|---|---|---|
| 1 | Premium | `net_premium` 9,827 + `bundle_net_premium` 300 |
| 2, 3 | Crossed-out price, Reduced by | This insurer's CPA rate, see 3.8 |
| 4 | Car Value (IDV) | `LM_Custom_Request.vehicle_expected_idv` |
| 5 | Zextra Switch Cover | `bundle_net_premium` |

- A row is a price only when `Error_Code` is blank and `net_premium` is above 0.
- There is one card per insurer.
- Prices for add-ons: see [à la carte and buffet](car-renewal-journey.md#95-à-la-carte-pay-only-for-what-is-ticked).

**Policy details** uses the same answer; there is no new call:

<img src="images/car/23-policy-details.jpg" alt="Policy details" width="953">

| No. | On screen | From |
|---|---|---|
| 1 | Net Insurance Premium | `final_premium` − `service_tax` |
| 2 | GST | `service_tax` |
| 3 | Final Premium | `final_premium` |
| 4 | Bundle Details | `bundle_net_premium` |

### 3.5 save_user_data

Saves the ticked add-ons, just before new prices are fetched.

<img src="images/car/17-addons-alacarte.jpg" alt="Add-ons filter and results" width="982">

`POST https://api.policyboss.com:5443/quote/save_user_data`

```json
{
  "data_type": "addon",
  "search_reference_number": "SRN-SAMPLE-1",
  "addon_standalone": {
    "addon_zero_dep_cover": "yes",
    "addon_consumable_cover": "yes",
    "addon_engine_protector_cover": "yes"
  },
  "secret_key": "<secret_key>", "client_key": "<client_key>"
}
```

```json
{ "Msg": "Data saved", "Id": 7001 }
```

Only ticked add-ons are sent. With none ticked, `addon_standalone` is empty. If this call fails, no new
prices are fetched, and Retry saves again first.

### 3.6 Feedback

<img src="images/car/26-feedback.jpg" alt="Feedback dialog" width="305">

`POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/save`

```json
{
  "customer_name": "SAMPLE CUSTOMER", "crn": 100001, "udid": "SAMPLE", "ss_id": 10001,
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

Each list is kept in memory until the app closes, so opening a list again makes no new call. After a car
number search all of them are already loaded.

The three car lists open one after the other from Car Details:

<img src="images/car/07-car-lists.jpg" alt="Make and model, fuel, variant" width="924">

#### List 1: make and model

`GET https://api.policyboss.com:5443/vehicles/model_list?product_id=1`

```json
[ { "Model_ID": 109, "Make_Name": "MAHINDRA", "Model_Name": "SCORPIO", "vehicle_name": "MAHINDRA, SCORPIO" } ]
```

`GET https://api.policyboss.com:5443/vehicles/get_preferred/make_model?ss_id=10001&product_id=1`

```json
[ { "Model_ID": 134, "Make_Name": "MARUTI", "Model_Name": "SWIFT", "Count_Make_Model": 0 } ]
```

| On screen | From |
|---|---|
| Each box, such as "MAHINDRA, SCORPIO" | `Make_Name`, `Model_Name` |
| Order | The make found in the search first, then the agent's usual cars (`get_preferred`), then all others |
| Box tapped | Its `Model_ID` and `Make_Name` are used to get the fuels and variants |

If `get_preferred` fails, the full list is still shown.

#### List 2: fuel

`GET https://api.policyboss.com:5443/vehicles/beta_GetFuelVariant/{modelId}/{productId}/{makeName}`

For this car: `GET https://api.policyboss.com:5443/vehicles/beta_GetFuelVariant/109/1/MAHINDRA`

```json
{
  "FuelList": ["DIESEL", "PETROL"],
  "VariantList": [ {
    "Vehicle_ID": 11315, "Variant_Name": "N Z8 SELECT DIESEL AT 2WD 7 STR 7 SEATER",
    "Fuel_Name": "DIESEL", "Fuel_ID": 2,
    "Cubic_Capacity": 2184, "Seating_Capacity": 7, "ExShoroomPrice": 1934001
  } ]
}
```

| On screen | From |
|---|---|
| DIESEL, PETROL | `FuelList` |
| EXTERNAL FITTED CNG, EXTERNAL FITTED LPG | Added by the app. They show the petrol variants and ask for the kit value |

#### List 3: variant

**No new call.** It uses `VariantList` from the answer above. This model has 180 variants.

| On screen | From |
|---|---|
| Which variants are shown | Only those whose fuel matches the one chosen |
| "N Z8 AT 2WD 7 SEATER (2184CC)" | `Variant_Name`, `Cubic_Capacity` |
| Box tapped | Its `Vehicle_ID` is sent as `vehicle_id` in `premium_initiate` |

#### RTO and insurer lists

<img src="images/car/08-rto-insurer.jpg" alt="RTO list and insurer list" width="615">

`GET https://api.policyboss.com:5443/vehicles/getrto/`

```json
[ {
  "State_Name": "MAHARASHTRA", "VehicleCity_RTOCode": "MH05",
  "Rtolist": [ { "VehicleCity_Id": 583, "VehicleCity_RTOCode": "MH05", "RTO_City": "Kalyan" } ]
} ]
```

| On screen | From |
|---|---|
| "MH05 - Kalyan" | `VehicleCity_RTOCode`, `RTO_City` |
| Only MH05 cities | After a car number search, only the car's own RTO code can be chosen |
| City tapped | Its `VehicleCity_Id` is sent as `rto_id` |

`GET https://api.policyboss.com:5443/insurers/getPrevInsurer/1`

```json
{ "0": { "insurer_id": 17, "insurer_name": "SBI General" } }
```

The same list is used twice. The insurer tapped is sent as `prev_insurer_id` for Previous Insurer, and as
`tp_insurer_id` for Policy TP Insurer (OD only).

### 3.8 motor_pb_rates.json

Each insurer's own CPA price. Used only for "Reduced by … with Zextra".

`GET https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json`

```json
{ "1": { "7": { "cpa": "330" } } }
```

`1` is the product (car) and `7` the insurer, IFFCO Tokio: 330 − bundle 300 = "Reduced by ₹30". The app waits at most 3 seconds. Without this file prices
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
