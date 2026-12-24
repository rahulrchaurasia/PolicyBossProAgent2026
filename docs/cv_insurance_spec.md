# PolicyBoss Commercial Vehicle (CV) Insurance — Live Web & API Specification

> **Source observed:** `https://www.policyboss.com/commercial-vehicle-insurance` (live Chrome DevTools inspection, POSP session `ss_id = 150253`)  
> **New CV test run:** `Truck` (`gcv_public_otthw`, `vehicle_class_code = 24`) — `ASHOK LEYLAND`, `1015`, `DIESEL`, `2850MM WB BSVI (3839CC, 11200GVW, 3 SC)`, `vehicle_id = 116062`, RTO `MH01` (`rto_id = 579`), `CRN = 12841213`, `SRN = SRN-JIZ3DEOK-EIJ5-N7NQ-NRRV-K97IMEJEBO2W_21421445` (initial) / `SRN-1FPK28OP-F7D4-O7ZB-DG7D-OYAU8SXM3IYQ_21421458` (with 7 add-ons)  
> **Renew CV test run:** `MP-09-HH-6439` — `Truck` (`gcv_public_otthw`, `vehicle_class_code = 24`, `vehicle_sub_class_type = "Tanker"`) — `MAHINDRA`, `BLAZO`, `37 TANKER`, `DIESEL (42000 GVW)`, `vehicle_id = 107080`, RTO `MP09 - Indore` (`rto_id = 531`), `CRN = 12841236`, `SRN = SRN-IKNASWX7-UWSJ-UFD1-XLPZ-Z9ZOWO6KJ4M7_21421509` / `SRN-ZOBAWLZ8-9PMR-TCXB-UUFH-SYSFAPIFKNKS_21421521`  
> **Proposal URL observed:** `https://www.policyboss.com/commercial-vehicle-insurance/proposal?ClientID=2&ARN=ARN-7222PY3J-EA00-DBJF-M3PQ-0H3DBE4UTXCP_512131211_21421530&POSP=NonPOSP&SsID=150253`  
> **Comparison baseline:** Existing **Bike Insurance** module (`app/src/main/java/com/policyboss/policybosspro/feature/bikeInsurance/` and [bike_insurance_spec.md](file:///c:/Umesh/Android/PolicyBossPro_New_2027/docs/bike_insurance_spec.md))

---

## 0. Capture Completeness & Known Gaps

- **Fully captured live:**
  - Landing page (`Enter Vehicle Number`, `Continue without Vehicle number?`, `New vehicle, Click Here?`).
  - **New CV** modal (all 11 Vehicle Classes, `Make/Model/Fuel/Variant` format with `CC`, `GVW`, `SC`, RTO, ownership, policy type, registration/manufacturing date).
  - **Renew CV** modal (`Continue with cv number` + Vahan banner, `Do You Have Existing Comprehensive Policy?`, expiry date, previous insurer, claim history, NCB).
  - **CV Quotes screen** for both **New CV** and **Renew CV** (top bar, variant dropdown with GVW, `Insurer CPA` / `No CPA`, `Set IDV`, all **7 CV Add-ons**, all **15 CV Additional Covers**, quote cards with/without add-ons, split headers `"2 Plans found with Add-ons"` / `"2 Plans found without Add-ons"`).
  - **Proposal screen** (4-step tabs: `Basic Details`, `Nominee Details`, `Address`, `Vehicle Details`).
  - **All core XHR/Fetch APIs & JSON payloads:** `list_make_model_class`, `cv_beta_GetFuelVariant_adv`, `cv_beta_GetFuelVariant`, `getPrevInsurer/12`, `rtos/list`, `getrto/`, `vehicle_info_user`, `get_vehicle_data/{id}`, `mapping_initiate/{id}`, `premium_initiate` (New + Renew + Add-ons + Covers), `save_user_data`, `premium_summary`, `premium_list_db`.
- **Minor capture notes (to confirm before UI polish):**
  1. **Policy Details (Premium Breakup) modal:** User proceeded directly from Quote Results to the Proposal screen during the session, so the exact rendered modal chrome (section headers/subtitles/footer) was **not** screenshotted directly. However, the complete backend `Premium_Breakup` JSON schema (including both standard and `Shriram General` null-field variants) was captured verbatim from `premium_list_db` in Section 2.5.
  2. **Discounts filter & `TP Only` quote screen:** Not clicked during the live run; verify CV-specific discount fields (e.g., `Own Premises`, `Other Use`, `IMT 23`) and `0CH_1TP` payload before implementing those toggles.
  3. **PCV / Non-GCV vehicle classes** (e.g., Bus, Taxi, Auto Rickshaw): Only `Truck` (`GCV`, `gcv_public_otthw`, `vehicle_class_code = 24`) was submitted. `conductor_ll`, `fairing_paying_passenger`, `non_fairing_paying_passenger` are present in the API contract for PCV classes.
  4. **Standalone `vehicle_info_user` response body:** Request body was captured verbatim; response body was evicted from DevTools buffer after navigation (`content-length: 10312`), while all resolved Vahan values were captured verbatim from `get_vehicle_data/107080` and downstream `premium_initiate`.

---

## 1. Screen-by-Screen UI & Field Differences (CV vs. Bike)

### 1.1 Landing / Entry Screen (`https://www.policyboss.com/commercial-vehicle-insurance`)

| Aspect | CV Web (Observed) | Bike Web / Android (`bikeInsurance`) |
|---|---|---|
| Primary form | `Enter Vehicle Number` + `View Quote` | `Enter Bike Number` + reCAPTCHA + `View Quote` |
| **"Continue without Vehicle number?"** | **Present** (`javascript:void(0)` link directly under CTA) | **Not present** on Bike web landing page (added on Android via `BikeEntryMode.WITHOUT_BIKE_NUMBER`) |
| **"New vehicle, Click Here?"** | **Present** (opens **New vehicle** modal) | Present (`"New Bike, Click Here?"`) |
| Legal / PA Disclaimer | `"NOTE - CPA Owner Driver PA Cover is mandatory unless the customer already holds a valid PA cover of INR 15 lakhs (or such other amount as may be specified from time to time by IRDAI) or does not hold a valid driving license"` | Identical disclaimer text |
| Product categories explained on landing page | **GCV** (`Truck`, `Tractor`, `Tanker`, `crane`, `Delivery Van`, `Dumper`) & **PCV** (`Taxi`, `Bus`, `Auto`, `Ambulance`, `Pick Up Van`, `Delivery Scooter`) | Two-Wheelers (Scooter / Motorcycle) |

---

### 1.2 Vehicle & Policy Form (`New vehicle` Modal vs. `Renew CV` Modal)

#### A. **New CV** Modal Fields (exact order)
1. **Customer name** — `"Enter Full Name"` (e.g., `"Rahul Chaurasia"`)
2. **Vehicle Class** *(CV-only, mandatory)* — Readonly selector `"Select Vehicle Class"` opening a **11-item list** populated from `GET /vehicles_insurers_mappings/make_model_class/list_make_model_class`:
   1. `Passenger Carrying Rickshaw`
   2. `Goods Carrying Rickshaw`
   3. `Pick Up Van`
   4. `Truck`
   5. `Tanker`
   6. `Dumper Tipper`
   7. `Trailer`
   8. `Goods Carrying Tractor`
   9. `School Bus`
   10. `Other Bus`
   11. `Taxi`
3. **CV Details** — `"Make, Model, Fuel and Variant"` (**disabled** until `Vehicle Class` is selected). Formatted with **CC, GVW, and Seating Capacity**:
   - Example: `"ASHOK LEYLAND, 1015, DIESEL, 2850MM WB BSVI (3839CC, 11200GVW, 3 SC)"`
   - Bike format only shows CC: `"HONDA MOTORS, ACTIVA, PETROL, 125 BSVI (DISC) (125CC)"`.
4. **Registration Details** — `"Place of Registration"` autocomplete (`GET /rtos/list` / `GET /vehicles/getrto/`).
5. **CV is registered on** — Radio: `Individual` (default) | `Company`.
6. **Select your preferred policy** — **Only 2 options** on CV (NO `OD Only` / SAOD, NO 5-year TP!):
   - `TP Only` -> `0CH_1TP`
   - `Comprehensive` *(default)* -> `1CH_0TP` *(unlike New Bike which uses `1CH_4TP` and `0CH_5TP`!)*
7. **CV Registration & Manufacturing Date**:
   - `Registration` datepicker (defaults to today, e.g., `23-Dec-2026`)
   - `Registration` `Month` (e.g., `Dec`)
   - `Manufacturing` `Year` (e.g., `2026`)
8. **Consent Checkbox** (checked by default) — `"I hereby give consent to process my personal information, as specified in Notice for Consent"` (`https://www.policyboss.com/consent_aspd`).
9. **Validation error text** (when submitting missing RTO): `"Please fill required data"` (red text above `View Quote` button).
10. **CTA:** `"View Quote"` -> navigates to `/commercial-vehicle-insurance/quotes?SID=<SRN>&ClientID=2`.

#### B. **Renew CV** `"Continue with cv number"` Modal Fields (exact order)
Header displays Vahan match inline:
> **`Continue with cv number`**  
> **`Vahan Data : MAHINDRA & MAHINDRA LIMITED, BLAZO37 PUSHER10X2 66CR3BS41SC, DIESEL(42000 GVW)`**

1. **Customer name** — `disabled` when populated from Vahan (e.g., `"HAYAT KHAN"`).
2. **Vehicle Class** — `readonly` (e.g., `"Truck"`).
3. **CV Details** — `readonly`, formatted `"MAHINDRA - BLAZO - 37 TANKER - DIESEL - (42000 GVW)"`.
4. **Registration Details** — `disabled` when populated from Vahan (e.g., `"MP09 - Indore"`).
5. **CV is registered on** — Radio: `Individual` (default) | `Company`.
6. **Select your preferred policy** — Radio: `TP Only` | `Comprehensive` *(default)* (NO `OD Only` / SAOD!).
7. **CV Registration & Manufacturing Date** — All 3 inputs (`05-Mar-2019`, `Jan`, `2019`) **`disabled`** when populated from Vahan.
8. **Do You Have Existing Comprehensive Policy?** — Radio: `Yes` *(default)* | `No`.
9. **Conditional Previous Policy & NCB Fields** (when `Comprehensive` + `Yes`):
   - `Expiry Date` (`DD-MM-YYYY`, e.g., `18-Feb-2027`)
   - `Previous Insurer` (`Select Insurer`, e.g., `"SHRIRAM GENERAL INSURANCE  CO. LTD."`)
   - `Made any claim in previous policy?`: Radio `Yes` | `No`
   - `Select NCB` (`No Claim Bonus`): default `0%` *(submitted as `"20"` in our captured re-init after user edit)*.
10. **Consent Checkbox** (checked by default) + **`View Quote`** CTA.

---

### 1.3 Quote Results Screen (`/commercial-vehicle-insurance/quotes?SID=...&ClientID=2`)

#### Top Bar & Controls
- Validity strip: `"Quotes are valid upto 24 Dec, 2026 23:59:59"` + Info icon
- Vehicle & Variant selector: `"Ashok Leyland, 1015, Diesel,"` + expandable dropdown **`"2850MM WB BSVI (11200 GVW)"`** *(shows **GVW**, NOT CC!)*
- Metadata pill / chip: **`CRN 12841213`** (New CV) / **`CRN 12841236`** (Renew CV), RTO (`MH-01`)
- Mobile bottom bar (visible on narrow viewport): **`Vehicle Details`** | **`Filter`**
- Filter trigger pills:
  - **`CV Value (IDV): Set IDV`** *(Bike says `Bike Value (IDV)`)*
  - **`Addons: Select Addons`** / **`Addons: 7 Addon Selected`**
  - **`Additional Covers: 1 Covers Selected`** / **`Additional Covers: 4 Covers Selected`**
- Action buttons: **`IDV Range`** | **`KYC Status`** | **`Feedback`** | **WhatsApp Share icon**
- Section headings:
  - Default: **`"4 Plans found"`** + Help icon
  - With add-ons selected: **`"2 Plans found with Add-ons"`** + Help icon and **`"2 Plans found without Add-ons"`**

#### CPA / Zextra Rules (Major Difference vs. Bike!)

| Feature | CV Web (`product_id = 12`) | Bike Web (`product_id = 10`) |
|---|---|---|
| **Zextra Switch** (`is_bundle_cpa_rsa`) | **NOT PRESENT** | Present on New & Renew Bike (Individual) |
| **Zextra Plus** (`is_zextra_plus`) | **NOT PRESENT** | Present on New Bike `1CH_4TP` (Individual) |
| **Insurer CPA** radio | **Present** (`Insurer CPA Help`, checked by default) | Present |
| **No CPA** radio | **Present** (`No CPA Help`) | Present |
| `pa_owner_driver_si` type | **Quirk:** `"100000"` (JSON **string**) on initial landing submit, then `1500000` (JSON **int**) on quote-screen re-init! | `1500000` (JSON **int**) |

#### CV Quote Card Layout (Exact Text & Labels)
- Top row: Insurer logo + Compare checkbox (top-right)
- Price CTA pill: **`₹32,098 Ex. GST`** (without add-ons) / **`₹ 51,478 Ex. GST`** (with add-ons)
- IDV box (blue tint):
  - **`CV Value (IDV) : ₹29,78,742`** *(Bike: `Bike Value (IDV) :`)*
  - **`IDV From : ₹29,78,642 To : ₹38,95,148`**
- Selected Add-on rows (when Add-ons applied — exact order & casing):
  - `Zero Depreciation : ₹13,404` *(or `N/A`)*
  - `RoadSide Assistance : ₹365` *(or `N/A`)*
  - `Engine Protection : N/A`
  - `Consumables : N/A`
  - `Tyre Cover : N/A`
  - `Invoice Cover : N/A`
  - `Legal Assistance : ₹1,300` *(or `N/A`)*
- Selected Additional Covers rows (when selected — exact wording):
  - `Mandatory Personal Accident Cover For Owner-Insured : ₹315`
  - `Paid Driver Legal Liability : ₹50` *(or `N/A`)*
  - `Paid Driver PA Cover : ₹60` *(or `N/A`)*
  - `Limited 3rd Party Damage of 6,000 : ₹200` *(or `N/A`)*
- Footer link: **`Policy Details`**

---

### 1.4 Filter Bar Comparison (CV vs. Bike)

#### A. **7 CV Add-ons** (vs. 7 Bike Add-ons)

| # | CV Web Label (`product_id = 12`) | API Key | Bike (`product_id = 10`) |
|---|---|---|---|
| 1 | `Zero Depreciation` | `addon_zero_dep_cover` | Same |
| 2 | `RoadSide Assistance` | `addon_road_assist_cover` | Same |
| 3 | `Engine Protection` | `addon_engine_protector_cover` | Same |
| 4 | `Consumables` | `addon_consumable_cover` | Same |
| 5 | **`Tyre Cover`** *(CV-only vs Bike)* | **`addon_tyre_coverage_cover`** | **Replaced by `Hydrostatic Lock`** (`addon_hydrostatic_lock_cover`) on Bike |
| 6 | `Invoice Cover` | `addon_invoice_price_cover` | Same |
| 7 | `Legal Assistance` | `addon_legal_assistance_cover` | Same |

> Applying Add-ons on **BOTH** New CV and Renew CV calls:
> 1. `POST /quote/save_user_data` (`data_type: "addon"`, `addon_standalone: { ... }`)
> 2. `GET /postservicecall/create/token` (JWT)
> 3. `POST /quote/premium_initiate` (`addon_applied: "yes"`, `selected_addons: [...]`) with `Authorization: bearer <JWT>`

#### B. **CV Additional Covers** (15 controls — Major Difference vs. Bike!)

| Label (exact UI text) | Input Type / Options | API Request Key (`premium_initiate`) | In Bike? |
|---|---|---|---|
| `Mandatory Personal Accident Cover For Owner-Insured` | Checkbox | `is_pa_od` (`"yes"`/`"no"`), `pa_owner_driver_si` | Yes |
| `Paid Driver Legal Liability` | Checkbox | `is_llpd` (`"yes"`/`"no"`) | No (Car/CV only) |
| `Paid Driver PA Cover` | Checkbox | `pa_paid_driver_si` (`"0"` / `"100000"`) | No (Car/CV only) |
| `Limited 3rd Party Damage of 6,000` | Checkbox | `is_tppd` (`"yes"`/`"no"`) | In Bike API only |
| **`Mudguard`** | Checkbox | *(check `od_mudguard` in response)* | **CV-only** |
| **`Legal Liability to Paid Cleaner:`** | Radio `Yes` / `No` | `cleaner_ll` (`"yes"`/`"no"`) | **CV-only** |
| **`Geographical Area Extended:`** | Radio `Yes` / `No` | `geographicalareaext` (`"yes"`/`"no"`) | **CV-only** |
| **`Additional Towing:`** | Radio `Yes` / `No` | `additionaltowing` (`"yes"`/`"no"`) | **CV-only** |
| **`Fibre Glass Fuel Tank Fitted:`** | Radio `Yes` / `No` | `fibreglasstankfitted` (`"yes"`/`"no"`) | **CV-only** |
| **`IMT 23:`** | Radio `Yes` / `No` | `imt23` (`"yes"`/`"no"`) | **CV-only** |
| **`Personal Accident Cover For Employee:`** | Radio `Yes` / `No` | `emp_pa` (`"yes"`/`"no"`) | **CV-only** |
| **`Legal Liability to Paid Coolie:`** | Radio `Yes` / `No` | `coolie_ll` (`"yes"`/`"no"`) | **CV-only** |
| `Un-Named Passenger Cover :` | Radio `No`, `₹ 50,000`, `₹ 1,00,000`, `₹ 2,00,000` | `pa_unnamed_passenger_si` (`"0"`/`"50000"`/`"100000"`/`"200000"`) | Bike calls it `Personal Accident for Occupants` |
| `Electrical Accessories:` | Numeric (`Min: 10,000 To Max: 50,000`) | `electrical_accessory` (int) | Bike range is `5,000–50,000` |
| `Non-Electrical Accessories:` | Numeric (`Min: 10,000 To Max: 50,000`) | `non_electrical_accessory` (int) | Bike range is `5,000–50,000` |

> Also present in the `premium_initiate` payload for other CV classes (PCV / Misc-D): `conductor_ll`, `fairing_paying_passenger`, `non_fairing_paying_passenger`, `other_use`, `own_premises`.

---

### 1.5 Proposal Screen (Observed)

URL: `/commercial-vehicle-insurance/proposal?ClientID=2&ARN=<Service_Log_Unique_Id>&POSP=NonPOSP&SsID=150253`
- Header: `Go Back` link (back to Quotes SRN) + `"Proposal link is valid upto 24 Dec, 2026 23:59:59"`
- 4 Tabs: **`Basic Details 1`** | **`Nominee Details 2`** | **`Address 3`** | **`Vehicle Details 4`**
- Tab 1 fields: `Registration No*` (disabled), `Customer Name*`, `Email*`, `Mobile*`, `Gender*` (`Male`/`Female`), `Proposer Date of Birth*` (`DD`/`MM`/`YYYY`), `Marital Status*`, `Pan No*`, `Gst No (Eg. 12ABCDE3456F7ZG) (optional)`, `KYC Document Type*` (`PAN`), `KYC Pan No*`, `Send Proposal Link`, `Next`.
- Sidebar: Insurer logo + heading (`IFFCO Insurance`) + `View Info`.

---

### 1.6 Policy Details (Premium Breakup) — Data-to-Label Mapping

> **Important GST Rule (Verified in Live CV Responses):**  
> Do **NOT** assume flat `18%` GST on CV quotes! In **Goods Carrying Vehicles (GCV)**, Third Party Basic is taxed at a **lower GST slab** (resulting in a blended effective tax rate around `~7%–11%`), whereas Own Damage & Add-ons are taxed at `18%`. Always display the exact `Premium_Breakup.service_tax` and `final_premium` returned by the server:
> - `United India` (`Insurer_Id = 14`): `net_premium = 32098.02`, `service_tax = 2243` (`~7.0%`), `final_premium = 34341`
> - `Shriram General` (`Insurer_Id = 18`): `net_premium = 51478`, `service_tax = 5758` (`~11.2%`), `final_premium = 57236`
> - `Bajaj Allianz` (`Insurer_Id = 1`): `net_premium = 42875`, `service_tax = 4210` (`~9.8%`), `final_premium = 47085`
> - `Bajaj Allianz` (Renew `12841236`): `net_premium = 128989.2`, `service_tax = 9870` (`~7.65%`), `final_premium = 138859`

Mapping of `Premium_Breakup` keys to UI breakup sections (consistent with Bike/Car Android `MotorPolicyDetailModels.kt`):
- **Own Damage Premium (A)** (`own_damage`):
  - `od_basic` -> Basic OD
  - `od_disc` -> OD Discount
  - `od_disc_ncb` -> No Claim Bonus
  - `od_elect_access` -> Electrical Accessories
  - `od_non_elect_access` -> Non-Electrical Accessories
  - `od_cng_lpg` -> Bi Fuel Kit
  - `od_disc_anti_theft` -> Anti Theft Discount
  - `od_disc_vol_deduct` -> Voluntary Discount
  - `od_disc_aai` -> Automobile Association Discount
  - `od_disc_own_premises` -> Own Premises Discount *(CV)*
  - `od_cover_geographicalareaext` / `od_geo_extension` -> Geographical Area Extension *(CV)*
  - `od_mudguard` -> Mudguard *(CV)*
  - `od_towing` / `add_towing` -> Additional Towing *(CV)*
  - `tp_cover_imt23` -> **IMT 23** *(⚠️ Note: Shriram returns `7823.67` under `own_damage.tp_cover_imt23`, even though the key starts with `tp_cover_`!)*
  - `tp_cover_fibreglasstankfitted` -> Fibre Glass Fuel Tank Fitted *(CV)*
- **Third Party Premium (B)** (`liability`):
  - `tp_basic` -> Basic Third Party Premium
  - `tp_cng_lpg` -> Bi Fuel Kit Liability
  - `tp_cover_owner_driver_pa` -> Mandatory Personal Accident Cover For Owner-Insured
  - `tp_cover_paid_driver_ll` -> Paid Driver Legal Liability
  - `tp_cover_paid_driver_pa` -> Paid Driver PA Cover
  - `tp_cover_tppd` -> Limited 3rd Party Damage of 6,000
  - `tp_cover_unnamed_passenger_pa` -> Un-Named Passenger Cover
  - `tp_cover_cleaner_ll` -> Legal Liability to Paid Cleaner *(CV)*
  - `tp_cover_conductor_ll` -> Legal Liability to Conductor *(CV)*
  - `tp_cover_coolie_ll` -> Legal Liability to Paid Coolie *(CV)*
  - `tp_cover_emp_pa` -> Personal Accident Cover For Employee *(CV)*
  - `tp_cover_employee_ll` -> Legal Liability to Employee *(CV)*
  - `tp_cover_fairing_paying_passenger` -> Fare Paying Passenger *(CV/PCV)*
  - `tp_cover_non_fairing_paying_passenger` -> Non-Fare Paying Passenger *(CV/PCV)*
  - `tp_cover_geographicalareaext` -> Geographical Area Extension *(CV)*
  - `tp_cover_additionaltowing` -> Additional Towing *(CV)*
  - `tp_cover_fibreglasstankfitted` -> Fibre Glass Fuel Tank Fitted *(CV)*
  - `tp_cover_imt23` -> IMT 23 *(CV)*
  - `tp_basic_other_use` -> Other Use *(CV)*
- **Addons (C)** (`Addon_List`):
  - `addon_zero_dep_cover`, `addon_road_assist_cover`, `addon_engine_protector_cover`, `addon_consumable_cover`, `addon_tyre_coverage_cover`, `addon_invoice_price_cover`, `addon_legal_assistance_cover`
- **Taxes & Final Premium:**
  - `net_premium` -> Net Premium (Ex. GST)
  - `service_tax` -> GST / Service Tax *(use exact server value!)*
  - `final_premium` -> Final Premium

---

## 2. Complete API Endpoints & JSON Contracts (New CV & Renew CV)

**Base URL:** `https://api.policyboss.com:5443/`  
**Common Body Credentials:**
- `secret_key`: `"SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW"`
- `client_key`: `"CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"`
- **`product_id`:** **`12`** (Bike is `10`, Car is `1`)
- Quote-screen re-initiation sends header `Authorization: bearer <JWT>` obtained from `GET /postservicecall/create/token`.

### 2.1 Master Data & CV-Specific Lookup Endpoints (GET)

| Purpose | Method & URL | Difference vs. Bike (`product_id = 10`) |
|---|---|---|
| **CV Vehicle Class + Make/Model List** | `GET /vehicles_insurers_mappings/make_model_class/list_make_model_class` | **CV-only!** Returns object keyed by the 11 Vehicle Class strings -> `[{ "Make": "...", "Model": "..." }]` |
| **CV Fuel & Variant (New CV form)** | `GET /vehicles/cv_beta_GetFuelVariant_adv/{modelName}/12/{makeName}` *(e.g., `/1015/12/ASHOK%20LEYLAND`)* | Bike uses `beta_GetFuelVariant/{modelId}/10/{makeName}` (numeric `modelId`). CV adv takes `modelName`! |
| **CV Fuel & Variant (Quotes screen)** | `GET /vehicles/cv_beta_GetFuelVariant/{modelId}/12/{classCode}/{subClass}/{makeName}` *(e.g., `/3668/12/24/gcv_public_otthw/ASHOK%20LEYLAND`)* | **CV-only!** Adds `classCode` (`24`) and `subClass` (`gcv_public_otthw`) path segments! |
| **Previous Insurers (CV)** | `GET /insurers/getPrevInsurer/12` | Same index-keyed JSON object `{"0": {"insurer_id": 45, "insurer_name": "Acko"}, ...}`, with `productId = 12` |
| **Flat RTO List** | `GET /rtos/list` | Identical to Bike / Car |
| **Grouped RTO List** | `GET /vehicles/getrto/` | Identical to Bike / Car |
| **Vahan Vehicle Data** | `GET /postservicecall/get_vehicle_data/{vehicleId}` *(e.g., `107080`)* | Called right after `vehicle_info_user` succeeds |
| **Variant Mapping Initiate** | `GET /quote/vehicle/mapping_initiate/{vehicleId}` | Identical to Bike / Car |
| **Quotes Session Token** | `GET /postservicecall/create/token` | Identical to Bike / Car |
| **KYC Status Check** | `GET /postservicecall/kyc/records/completed?crn={crn}` | Identical to Bike / Car |

#### CV Variant Object Keys (`cv_beta_GetFuelVariant_adv` / `cv_beta_GetFuelVariant`)
```json
{
  "FuelList": ["DIESEL"],
  "VariantList": [
    {
      "Vehicle_ID": 116062,
      "Variant_Name": "2850MM WB BSVI",
      "Model_ID": 3668,
      "Cubic_Capacity": 3839,
      "Fuel_ID": 2,
      "Seating_Capacity": 3,
      "ExShoroomPrice": 1935000,
      "Product_Id_New": 12,
      "Make_Name": "ASHOK LEYLAND",
      "Model_Name": "1015",
      "Fuel_Name": "DIESEL",
      "Description": "ASHOK LEYLAND 1015 2850MM WB BSVI",
      "Make_ID": 105,
      "Product_Sub_Category_Code": 24,
      "Capacity_Type": 0,
      "Gross_Vehicle_Weight": 11200,
      "Product_Type": "GCV",
      "Product_Sub_Category_Class_CODE": 62,
      "Product_Sub_Category_Class_Name": "A1 Public Other than 3W",
      "Number_of_wheels": 6,
      "PB_DIGIT_CODE": 1400515643,
      "BODY_TYPE": "Tipper"
    }
  ]
}
```

---

### 2.2 Vahan / Vehicle Lookup (Renew CV)

- **Endpoint:** `POST https://api.policyboss.com:5443/quote/vehicle_info_user` (`[200]`)
- **Request Body (captured verbatim):**
```json
{
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9",
  "RegistrationNumber": "MP09HH6439",
  "product_id": 12,
  "ss_id": 150253,
  "source": "PB-BETA",
  "session_id": "CXoqFTQ9gW8cNGXkWw4foMvRwOW5av16",
  "g-recaptcha-response": ""
}
```
- **Subsequent calls:** `GET /postservicecall/get_vehicle_data/107080` and `GET /quote/vehicle/mapping_initiate/107080`.

---

### 2.3 `POST https://api.policyboss.com:5443/quote/premium_initiate`

#### A. Initial **New CV** Request (`1CH_0TP`, Truck, captured verbatim)
```json
{
  "product_id": 12,
  "vehicle_id": 116062,
  "rto_id": 579,
  "vehicle_insurance_type": "new",
  "vehicle_registration_date": "2026-12-23",
  "vehicle_manf_date": "2026-12-01",
  "policy_expiry_date": "2026-09-23",
  "prev_insurer_id": "0",
  "vehicle_registration_type": "individual",
  "vehicle_ncb_current": "0",
  "is_claim_exists": "no",
  "is_ownership_transfer": "no",
  "method_type": "Premium",
  "execution_async": "yes",
  "electrical_accessory": 0,
  "non_electrical_accessory": 0,
  "is_fastlane_rto": "no",
  "registration_no": "MH-01-AA-1234",
  "regno_rtocode": "MH-01",
  "is_llpd": "no",
  "is_antitheft_fit": "no",
  "is_external_bifuel": "no",
  "is_aai_member": "no",
  "fuel_type": "DIESEL",
  "external_bifuel_type": "",
  "external_bifuel_value": "0",
  "pa_owner_driver_si": "100000",
  "is_pa_od": "no",
  "is_having_valid_dl": "no",
  "is_opted_standalone_cpa": "yes",
  "pa_paid_driver_si": "0",
  "first_name": "NO",
  "middle_name": "",
  "last_name": "NAME",
  "mobile": "9999999999",
  "email": "abc@gmail.com",
  "crn": 0,
  "ss_id": 150253,
  "sub_fba_id": 0,
  "client_id": 2,
  "fba_id": 121743,
  "geo_lat": 19.0467,
  "geo_long": 72.8522,
  "agent_source": "",
  "app_version": "PolicyBoss.com",
  "vehicle_insurance_subtype": "1CH_0TP",
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9",
  "is_breakin": "no",
  "is_inspection_done": "no",
  "is_policy_exist": "no",
  "client_name": "PolicyBoss",
  "udid": "",
  "ui_source": "UI24",
  "is_financed": "no",
  "is_oslc": "no",
  "oslc_si": 0,
  "ip_address": "",
  "ip_city_state": "",
  "is_helmet_cover": "no",
  "helmet_cover_si": 0,
  "search_from": "diy",
  "is_quick_quote": "no",
  "chassis_number": "",
  "engin_number": "",
  "is_fastlane_manufacture": "no",
  "is_fastlane_registration": "no",
  "visitor_id": "6751165",
  "addon_applied": "no",
  "vehicle_expected_idv": 0,
  "pa_unnamed_passenger_si": "0",
  "voluntary_deductible": "0",
  "is_tppd": "no",
  "pucc_end_date": "",
  "pucc_number": "",
  "imt23": "no",
  "non_fairing_paying_passenger": "no",
  "fairing_paying_passenger": "no",
  "other_use": "no",
  "own_premises": "no",
  "emp_pa": "no",
  "conductor_ll": "no",
  "coolie_ll": "no",
  "cleaner_ll": "no",
  "geographicalareaext": "no",
  "additionaltowing": "no",
  "fibreglasstankfitted": "no",
  "vehicle_sub_class": "",
  "vehicle_class": "",
  "vehicle_class_code": null,
  "customer_name": "Rahul Chaurasia",
  "vehicle_sub_class_type": "Truck"
}
```

#### B. **Renew CV** Re-initiation Request with 7 Add-ons (`1CH_0TP`, `MP-09-HH-6439`, captured verbatim)
> Sent with header `Authorization: bearer <JWT>`. Notice `prev_insurer_id` is **int** `18` on Renew (vs. string `"0"` on initial New), `pa_owner_driver_si` is **int** `1500000`, and `vehicle_class`, `vehicle_sub_class`, `vehicle_class_code`, `vehicle_sub_class_type`, `vahan_full`, `vahan_source`, `match_vehicle_full` are all populated.

```json
{
  "product_id": 12,
  "vehicle_id": 107080,
  "client_id": 2,
  "rto_id": 531,
  "vehicle_insurance_type": "renew",
  "vehicle_registration_date": "2019-03-05",
  "vehicle_manf_date": "2019-01-01",
  "policy_expiry_date": "2026-12-26",
  "prev_insurer_id": 18,
  "vehicle_registration_type": "individual",
  "vehicle_ncb_current": "20",
  "is_claim_exists": "yes",
  "method_type": "Premium",
  "execution_async": "yes",
  "electrical_accessory": 0,
  "non_electrical_accessory": 0,
  "registration_no": "MP-09-HH-6439",
  "regno_rtocode": "MP-09",
  "is_llpd": "no",
  "is_ll_emp": "no",
  "is_antitheft_fit": "no",
  "is_external_bifuel": "no",
  "is_aai_member": "no",
  "pa_unnamed_passenger_si": "0",
  "fuel_type": "DIESEL",
  "external_bifuel_type": "",
  "external_bifuel_value": "0",
  "pa_owner_driver_si": 1500000,
  "is_pa_od": "yes",
  "insured_no_of_kms": "0",
  "is_having_valid_dl": "no",
  "is_opted_standalone_cpa": "yes",
  "pa_paid_driver_si": "0",
  "first_name": "HAYAT",
  "middle_name": "9RRMS6V22S",
  "last_name": "KHAN",
  "mobile": "9999999999",
  "email": "abc@gmail.com",
  "crn": 12841236,
  "voluntary_deductible": "0",
  "ss_id": 150253,
  "fba_id": 121743,
  "sub_fba_id": 0,
  "geo_lat": 19.0467,
  "geo_long": 72.8522,
  "ip_city_state": "Mumbai_Maharashtra",
  "agent_source": "",
  "vehicle_expected_idv": 0,
  "app_version": "PolicyBoss.com",
  "vehicle_insurance_subtype": "1CH_0TP",
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9",
  "is_breakin": "no",
  "is_inspection_done": "no",
  "is_policy_exist": "yes",
  "client_name": "PolicyBoss",
  "udid": "",
  "is_financed": "no",
  "is_fastlane_rto": "yes",
  "search_reference_number": "SRN-IKNASWX7-UWSJ-UFD1-XLPZ-Z9ZOWO6KJ4M7_21421509",
  "is_oslc": "no",
  "oslc_si": 0,
  "ui_source": "UI24",
  "is_quick_quote": "no",
  "ip_address": "49.248.9.46",
  "chassis_number": "MA1PHAPHDK6A71138",
  "engin_number": "VCKZA10454",
  "customer_name": "HAYAT KHAN",
  "permanent_pincode": "999999",
  "pucc_number": "MP04500070002830",
  "pucc_end_date": "2027-02-17",
  "is_ownership_transfer": "no",
  "previous_policy_number": "214018/31/26/014836",
  "pay_as_you_drive": "no",
  "is_garage_benefit": "no",
  "is_helmet_cover": "no",
  "helmet_cover_si": 0,
  "quote_od_discount": "0",
  "is_ll_occupants": "no",
  "is_pa_occupants": "no",
  "odometer_red": 0,
  "posp_erp_id": "",
  "is_fastlane_manufacture": "yes",
  "is_fastlane_registration": "yes",
  "is_tppd": "no",
  "visitor_id": "6751165",
  "search_from": "diy",
  "addon_applied": "yes",
  "imt23": "no",
  "non_fairing_paying_passenger": "no",
  "fairing_paying_passenger": "no",
  "other_use": "no",
  "own_premises": "no",
  "emp_pa": "no",
  "conductor_ll": "no",
  "coolie_ll": "no",
  "cleaner_ll": "no",
  "geographicalareaext": "no",
  "additionaltowing": "no",
  "fibreglasstankfitted": "no",
  "vehicle_class": "gcv",
  "vehicle_class_code": 24,
  "vehicle_sub_class": "gcv_public_otthw",
  "is_recommended_vehicle": "no",
  "selected_addons": [
    "addon_zero_dep_cover",
    "addon_road_assist_cover",
    "addon_engine_protector_cover",
    "addon_consumable_cover",
    "addon_tyre_coverage_cover",
    "addon_invoice_price_cover",
    "addon_legal_assistance_cover"
  ],
  "vahan_full": "MAHINDRA & MAHINDRA LIMITED|BLAZO37 PUSHER10X2 66CR3BS41SC|DIESEL|42000GVW",
  "vahan_source": "Aadrila",
  "match_vehicle_full": "MAHINDRA|BLAZO|37 TANKER|DIESEL|42000 GVW",
  "vehicle_sub_class_type": "Tanker"
}
```

---

### 2.4 `POST https://api.policyboss.com:5443/quote/save_user_data` (CV Add-ons)

```json
{
  "data_type": "addon",
  "search_reference_number": "SRN-IKNASWX7-UWSJ-UFD1-XLPZ-Z9ZOWO6KJ4M7_21421509",
  "addon_standalone": {
    "addon_zero_dep_cover": "yes",
    "addon_road_assist_cover": "yes",
    "addon_engine_protector_cover": "yes",
    "addon_consumable_cover": "yes",
    "addon_tyre_coverage_cover": "yes",
    "addon_invoice_price_cover": "yes",
    "addon_legal_assistance_cover": "yes"
  },
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"
}
```

---

### 2.5 `POST https://api.policyboss.com:5443/quote/premium_summary` & `premium_list_db`

**Request Body (identical to Bike/Car):**
```json
{
  "search_reference_number": "SRN-...",
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"
}
```

**Sample CV Quote with Add-ons (`Shriram General`, `Insurer_Id = 18`, New CV `SRN-1FPK28OP...`):**
> ⚠️ **DTO Parsing Gotcha:** `Shriram General` returns **`null`** (not `0`) for unused fields in `own_damage` and `liability`, returns **floats** (`52157.77`, `8997.220000000001`), omits `rsa_cpa_bundle_breakup`, and places `IMT 23` at `own_damage.tp_cover_imt23`. Make all breakup fields nullable `Double? = null`.

```json
{
  "Insurer_Id": 18,
  "Insurer_Code": "Shriram General",
  "LM_Custom_Request": {
    "vehicle_expected_idv": 2978742,
    "vehicle_normal_idv": 3273234,
    "vehicle_min_idv": 2978642,
    "vehicle_max_idv": 3895148
  },
  "Premium_Breakup": {
    "own_damage": {
      "od_basic": 52157.77,
      "od_elect_access": null,
      "od_non_elect_access": null,
      "od_cng_lpg": null,
      "od_disc_ncb": null,
      "od_disc_vol_deduct": null,
      "od_disc_anti_theft": null,
      "od_disc_aai": null,
      "od_loading": null,
      "od_disc": 44334.1,
      "od_disc_own_premises": null,
      "od_final_premium": 8997.220000000001,
      "od_disc_detariff": null,
      "od_cover_geographicalareaext": null,
      "tp_cover_imt23": 7823.67
    },
    "liability": {
      "tp_basic": 27186,
      "tp_cover_owner_driver_pa": 315,
      "tp_cover_unnamed_passenger_pa": null,
      "tp_cover_named_passenger_pa": null,
      "tp_cover_paid_driver_pa": 60,
      "tp_cover_paid_driver_ll": 50,
      "tp_cng_lpg": null,
      "tp_cover_tppd": 200,
      "tp_cover_fairing_paying_passenger": null,
      "tp_cover_non_fairing_paying_passenger": null,
      "tp_basic_other_use": null,
      "tp_cover_emp_pa": null,
      "tp_final_premium": 27411,
      "tp_cover_conductor_ll": null,
      "tp_cover_cleaner_ll": null,
      "tp_GR36A-PA": null,
      "tp_cover_geographicalareaext": null
    },
    "net_premium": 51478,
    "service_tax": 5758,
    "final_premium": 57236
  },
  "Addon_List": {
    "addon_zero_dep_cover": 13404,
    "addon_road_assist_cover": 365,
    "addon_legal_assistance_cover": 1300
  }
}
```

---

## 3. Summary Checklist of Key Differences: CV vs. Bike Implementation

| Area | Bike (`bikeInsurance`) | CV (`product_id = 12`) |
|---|---|---|
| `product_id` | `10` | **`12`** |
| Vehicle Class Step | None | **Required** (11 classes via `list_make_model_class`) |
| Fuel/Variant Endpoint (Form) | `beta_GetFuelVariant/{modelId}/10/{make}` | **`cv_beta_GetFuelVariant_adv/{modelName}/12/{make}`** |
| Fuel/Variant Endpoint (Quotes) | `beta_GetFuelVariant/{modelId}/10/{make}` | **`cv_beta_GetFuelVariant/{modelId}/12/{classCode}/{subClass}/{make}`** |
| Variant Display | `"{Variant} ({CC}CC)"` | **`"{Variant} ({CC}CC, {GVW}GVW, {SC} SC)"`** (top pill shows GVW) |
| Policy Subtypes | New: `1CH_4TP`, `0CH_5TP`, `1OD_0TP`; Renew: `1CH_0TP`, `0CH_1TP`, `1OD_0TP` | **Both New & Renew:** `1CH_0TP` (`Comprehensive`) & `0CH_1TP` (`TP Only`) |
| **Zextra Switch / Zextra Plus** | Supported | **Not present** (only `Insurer CPA` & `No CPA`) |
| Add-on #5 | `Hydrostatic Lock` (`addon_hydrostatic_lock_cover`) | **`Tyre Cover`** (`addon_tyre_coverage_cover`) |
| Electrical/Non-Electrical Range | `5,000` – `50,000` | **`10,000` – `50,000`** |
| CV-only `premium_initiate` Keys | N/A | `imt23`, `cleaner_ll`, `coolie_ll`, `conductor_ll`, `emp_pa`, `own_premises`, `other_use`, `geographicalareaext`, `additionaltowing`, `fibreglasstankfitted`, `fairing_paying_passenger`, `non_fairing_paying_passenger`, `vehicle_class`, `vehicle_sub_class`, `vehicle_class_code`, `vehicle_sub_class_type` |
| GST Calculation | Standard `18%` | **Blended / slab-based on GCV (~7%–11%)** — always use server `service_tax`! |
| Breakup Null Safety | Mostly `0` | **Must allow `null` & `Double`** (`Shriram General` returns `null` + floats + `own_damage.tp_cover_imt23`) |
| `pa_owner_driver_si` JSON Type | `Int` (`1500000`) | **Mixed on web** (`"100000"` string on initial New, `1500000` int on Quotes re-init — use `JsonElement` if mirroring web) |
| `prev_insurer_id` JSON Type | `JsonElement` (`"0"` or int) | **`JsonElement`** (`"0"` on New, `18` int on Renew) |
