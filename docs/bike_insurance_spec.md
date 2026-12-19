# PolicyBoss Bike (Two-Wheeler) Insurance — Live Web & API Specification

> **Source observed:** `https://www.policyboss.com/two-wheeler-insurance` (live Chrome DevTools inspection)  
> **New Bike test run:** `HONDA MOTORS`, `ACTIVA`, `PETROL`, `125 BSVI (DISC) (125CC)`, RTO `MH01` (`rto_id = 579`), `CRN = 12817691` (`1CH_4TP`, `0CH_5TP`, `1OD_0TP`)  
> **Renew Bike test run:** `MH-05-FN-6435` (`BAJAJ AUTO LTD`, `PULSAR RS 200`, `PETROL`, `199.5CC`), RTO `MH05 - Kalyan` (`rto_id = 583`), `CRN = 12817979` (`1CH_0TP`, `0CH_1TP`, `1OD_0TP`)  
> **Comparison baseline:** Existing Car Insurance module (`app/src/main/java/com/policyboss/policybosspro/feature/carInsurance/`)

---

## 0. Capture Completeness & Known Gaps

- **Fully captured live (updated with POSP session `ss_id = 150253` & Angular UI22 verification):** Landing page, **New Bike** full journey (`1CH_4TP`, `0CH_5TP`, `1OD_0TP`), **Renew Bike** full journey (`1CH_0TP`, `0CH_1TP`, `1OD_0TP`), **Zextra Switch** (`addon_bundle`, `rsa_cpa_bundle_breakup`, `motor_pb_rates.json["10"]`), **Zextra Plus** (`premium_initiate_zextra_plus`, dual OD+TP card layout), **Compare Quotes** modal, `Set Your Own IDV`, all 7 Add-ons, Additional Covers, Discounts, CPA toggles, Policy Details / Premium Breakup, and all XHR/Fetch payloads (`premium_initiate`, `premium_initiate_zextra_plus`, `save_user_data`, `premium_summary`, `premium_list_db`, `get_bundle_payment_details`).
- **Minor capture notes:**
  1. **`POST /quote/pb_vehicle_info` request/response body:** Observed in the DevTools network sequence (`[200]`) when submitting `MH-05-FN-6435`; all Vahan values populated from it (`vehicle_id`, `rto_id`, `vahan_full`, `match_vehicle_full`, `vahan_source`, `chassis_number`, `engin_number`, `customer_name`, `permanent_pincode`, `previous_policy_number`) were captured verbatim in downstream `premium_initiate` and `premium_list_db` payloads. Note: Android Car mobile uses `POST quote/vehicle_info_user` (`product_id=1`), so Bike mobile supports `vehicle_info_user` with `product_id=10`.
  2. **`Zextra Plus` backend quote fulfillment on UAT/Prod session:** `POST /quote/premium_initiate_zextra_plus` returned `200 OK` with the exact payload (`is_zextra_plus="yes"`, `is_bundle_cpa_rsa="no"`, `od_policy_crn=0`, `od_policy_udid=0`, `od_policy_srn=0`); `premium_list_db` schema & UI bindings (`Plus_Insurer`, `od_logo_image`, `tp_logo_image`, `lm_net_premium`, `changeCpaTab`) were verified directly from the Angular production bundle (`main.52cd806380c2780182b3.bundle.js`).

---

## 1. Screen-by-Screen UI & Behavior Specification (Bike vs Car)

### 1.1 Landing / Entry Screen (`https://www.policyboss.com/two-wheeler-insurance`)

| Aspect | Bike Web (Observed) | Existing Car Android (`carInsurance`) |
|---|---|---|
| Entry mode switcher | Renew Bike registration form is the primary screen (`Enter Bike Number` + Google reCAPTCHA + `View Quote`); **"New Bike, Click Here?"** link below CTA opens the New Bike modal (no reCAPTCHA). | Three dedicated entry modes in `CarEntryMode`: `WITH_CAR_NUMBER`, `WITHOUT_CAR_NUMBER`, `NEW_CAR`. |
| "Continue without registration number" | **Not present** on the Bike web landing page (unlike Car web/mobile). | Supported via `CarEntryMode.WITHOUT_CAR_NUMBER` ("Continue without car number"). |
| Legal / PA Disclaimer | `"NOTE - CPA Owner Driver PA Cover is mandatory unless the customer already holds a valid PA cover of INR 15 lakhs (or such other amount as may be specified from time to time by IRDAI) or does not hold a valid driving license"` | Similar CPA disclaimer on Policy Details & Quote Results. |

---

### 1.2 Vehicle & Policy Form (`New Bike` Modal vs `Renew Bike` `"Policy Information"` Modal)

#### A. New Bike Modal Fields (exact order)
1. **Customer name** — `"Enter Full Name"`
2. **Registration Details** — `"Place of Registration"` autocomplete powered by `GET /rtos/list` / `GET /vehicles/getrto/` (e.g., typing `MH01` shows `"MH01 Mumbai-Tardeo"`, `"MH01 MUMBAI CENTRAL"` -> maps to numeric `rto_id`, e.g., `579`).
3. **Bike Details** — Readonly selector `"Make, Model, Fuel and Variant"` opening a 3-tab selector:
   - **Tab 1 (`Make Model` / `"Select Bike Brand"`):** Search input `"Search bike brand"` + 6 preferred models from `GET /vehicles/get_preferred/make_model?ss_id=0&product_id=10` (`HONDA MOTORS, ACTIVA`, `HERO MOTOCORP, SPLENDOR`, `BAJAJ, PULSAR`, `HONDA MOTORS, SHINE`, `TVS, JUPITER`, `HERO MOTOCORP, PASSION`) + alphabetical list from `GET /vehicles/model_list?product_id=10`.
   - **Tab 2 (`Fuel`):** Auto-selected if the selected model only has 1 fuel (`PETROL`).
   - **Tab 3 (`Variant` / `"Select Bike Variant"`):** `"Search bike variant"` + radio list formatted `"{Variant_Name} ({Cubic_Capacity}CC)"` (e.g., `"125 BSVI (DISC) (125CC)"`).
   - Combined parent display: `"HONDA MOTORS, ACTIVA, PETROL, 125 BSVI (DISC) (125CC)"`.
4. **Bike is registered on** — Radio: `Individual` (default) | `Company`.
5. **Select your preferred policy** (New Bike options):
   - **`TP (5 Yr)`** -> `vehicle_insurance_subtype = "0CH_5TP"`
   - **`OD (1 Yr)`** -> `vehicle_insurance_subtype = "1OD_0TP"` *(immediately shows SAOD confirmation modal with `"OK"`, then reveals `"Policy TP Insurer"` dropdown from `GET /insurers/getPrevInsurer/10` -> `tp_insurer_id: <int>`)*
   - **`OD (1 Yr) + TP (5 Yr)`** *(default)* -> `vehicle_insurance_subtype = "1CH_4TP"`
6. **Bike Registration & Manufacturing Date**:
   - `Registration` datepicker (defaults to today, e.g. `18-Dec-2026`)
   - `Registration` `Month` (defaults to current month, e.g. `Dec`)
   - `Manufacturing` `Year` (allows current year and previous 2 years: `2026`, `2025`, `2024`)
7. **Consent Checkbox** (checked by default) — `"I hereby give consent to process my personal information, as specified in Notice for Consent"` (`https://www.policyboss.com/consent_aspd`).
8. **CTA:** `"View Quote"` -> navigates to `/two-wheeler-insurance/quotes?SID=<Request_Unique_Id>&ClientID=2`.

#### B. Renew Bike `"Policy Information"` (Edit) Modal Fields (exact order)
Shown after Vahan lookup succeeds with green banner:
> `"Congratulations! Vehicle Details found for MH-05-FN-6435 from Vahan Database! We have updated the same in your Quote automatically."`

1. **Bike is registered on** — Radio: `Individual` (default) | `Company`.
2. **Select your preferred policy** (Renew Bike options):
   - **`TP Only`** -> `vehicle_insurance_subtype = "0CH_1TP"`
   - **`OD Only`** -> `vehicle_insurance_subtype = "1OD_0TP"` *(triggers SAOD alert modal -> `OK` -> reveals `Policy TP Insurer`)*
   - **`Comprehensive`** *(default)* -> `vehicle_insurance_subtype = "1CH_0TP"`
3. **Bike Registration & Manufacturing Date**:
   - `Registration` (`Select Date`, e.g., `10-Apr-2024`) — **`disabled`** when populated from Vahan.
   - `Manufacturing` `Month` (`Jan`) & `Year` (`2024`) — **`disabled`** when populated from Vahan.
4. **Conditional Previous Policy & NCB Fields:**
   - **`Comprehensive` (`1CH_0TP`):**
     - `Expiry Date` (`DD-MM-YYYY`, e.g. `31-Dec-2026`)
     - `Previous Insurer` (`Select Insurer`, e.g. `Acko General`)
     - `Made any claim in previous policy?`: Radio `Yes` | `No` *(when `Yes`, `No Claim Bonus` stays visible at `0%`)*
     - `Select NCB` (`No Claim Bonus`): **`0%`**, **`20%`**, **`25%`**, **`35%`**, **`45%`**, **`50%`**
   - **`TP Only` (`0CH_1TP`):**
     - Displays label `"Do You Have Existing Policy?"` above `Expiry Date` & `Previous Insurer`.
     - **Hides** `Policy TP Insurer`, `Made any claim in previous policy?`, and `Select NCB`.
   - **`OD Only` (`1OD_0TP`):**
     - Shows SAOD popup alert: *"Note : For taking/renewing SAOD Motor Insurance, please check your vehicle has a valid Liability Only Motor Insurance Policy and also ensure that proposed vehicle is covered under a valid Liability only policy during proposed insurance period."* (`OK`).
     - Shows `Expiry Date`, `Previous Insurer`, **`Policy TP Insurer`** (insurer dropdown from `getPrevInsurer/10`), `Made any claim in previous policy?` (`Yes`/`No`), and `Select NCB`.
5. **Submit:** `"Confirm"` button.

> **New Car (`PolicyType.kt` / `CarInsuranceData.kt`) vs Bike Subtype Mapping:**
> - **Car** uses `0CH_1TP` (`TP Only` — though New Car UI can label `TP (3 Yr)`), `1OD_0TP` (`OD Only`), `1CH_0TP` (`Comprehensive` — `1CH_2TP` on new car backend when applicable).
> - **New Bike** uses `0CH_5TP` (`TP (5 Yr)`), `1OD_0TP` (`OD (1 Yr)`), `1CH_4TP` (`OD (1 Yr) + TP (5 Yr)`).
> - **Renew Bike** uses `0CH_1TP` (`TP Only`), `1OD_0TP` (`OD Only`), `1CH_0TP` (`Comprehensive`).

---

### 1.3 Quote Results Screen (`/two-wheeler-insurance/quotes?SID=...&ClientID=2`)

#### Top Summary Bar
- Validity strip: `"Quotes are valid upto <DD MMM, YYYY HH:mm:ss>"` + Info icon
- Vahan strip (Renew only): `"Vahan Data : BAJAJ AUTO LTD, PULSAR RS 200, PETROL, 199.5CC"`
- Vehicle & Variant selector: `"Honda Motors, Activa, Petrol,"` + expandable dropdown `"125 BSVI (DISC) (125 CC)"` (or `"Bajaj, Pulsar, Petrol,"` + `"RS 200 (199 CC)"`)
  - *Note:* On Renew Bike initial load with Vahan CC (`199.5`), the variant catalog call passes CC bounds in the URL: `GET /vehicles/beta_GetFuelVariant/{modelId}/10/{makeName}/150/350`. On subsequent reloads, it omits CC bounds: `GET /vehicles/beta_GetFuelVariant/{modelId}/10/{makeName}`.
- Metadata row:
  - `CRN: <PB_CRN>` | `<RTO / Registration No>` (`MH-01` for New Bike; `MH-05-FN-6435` for Renew Bike)
  - `Reg Date` | `New NCB` (`N/A` on New Bike & TP Only; `20%` on Renew Comprehensive/OD) | `Claim` (`N/A` on New Bike & TP Only; `No`/`Yes` on Renew) | `Exp Date` (`N/A` on New Bike) | `Previous NCB` (`N/A` on New Bike & TP Only) | `Policy Type` (`OD (1 Yr) + TP (5 Yr)`, `TP (5 Yr)`, `Comprehensive`, `TP Only`, `OD Only`)
  - `"Edit"` link opens the New Bike / Policy Information modal.

#### Actions & Sorting
- **`Email`** button (seen on TP `0CH_5TP` / Renew), **`Whatsapp share Share`** button (clicking with 0 quotes checked shows `"Please select atleast 1 insurer"` + `"Ok"`), **`Sort By:`** (`Low to High` / `High to Low`).
- **Count Header:** `"14 Plans found"` (or split headings `"9 Plans found with Add-ons"` and `"1 Plans found without Add-ons"` when add-ons are applied).

#### CPA, Zextra Switch & Zextra Plus Control (Verified in POSP Session + Angular Bundle)
- **Zextra Switch** (`selectedCpaOption = "zextra"`, `is_bundle_cpa_rsa = "yes"`):
  - **Visibility:** Shown on Bike Quote Results (BOTH **Renew Bike** and **New Bike**, across `Comprehensive`, `OD Only`, and `TP Only` when `ss_id > 0` and `vehicle_registration_type == "individual"`).
  - **Banner:** `"THIS SEARCH QUALIFIES FOR SPL. ZEXTRA BUNDLE - CPA/RSA."` (`Zextra Switch` Help tooltip: `"Special Cover"` — *"Replaces Insurer CPA with Zextra Switch combo offering CPA + RSA benefits along with special payout."*).
  - **Consent Dialog (`Bundle Information`):** Tapping `Zextra Switch` opens the consent popup before re-quoting:
    *"I hereby confirm that I am voluntarily opting for the bundled product (CPA + RSA) and acknowledge that the Company is acting solely as a facilitator, offering this bundle as a value-added service for the benefit of its customers. I understand that all underlying services and benefits associated with this product will be provided directly by the respective product providers."*
  - **API Flow on Confirm:** First calls `POST /quote/save_user_data` with `data_type: "addon_bundle"`, `is_bundle_cpa_rsa: "yes"`, `is_opted_standalone_cpa: "yes"`, `pa_owner_driver_si: 0`, and `addon_standalone` -> then calls `POST /quote/premium_initiate`.
  - **Pricing & Display on Card / Policy Details / Compare:**
    - Card shows top-left **Zextra Switch** yellow-black badge (`zextraawitch-horizontal.png`) and row **`Zextra Switch Cover : ₹300`** (or insurer-specific `bundle_net_premium`, e.g., `₹200`–`₹400`).
    - When `rsa_cpa_bundle_breakup` is present on `Premium_Breakup` and `!is_zextra_payment_done`:
      - `net_premium += bundle_net_premium`
      - `service_tax += bundle_service_tax`
      - `final_premium += bundle_final_premium`
    - **Strikethrough Price Comparison (`motor_pb_rates.json["10"]`):**
      Uses `motor_pb_rates.json["10"][insurer_id].cpa` (e.g., Bajaj `331`, National `250`/NR, SBI `375`, HDFC `375`, Tata `375`...): sets `lm_pb_cpa_rates = Number(cpa)`, `lm_net_premium = orig_net_premium + cpa`, which renders struck-through next to the discounted Zextra Switch `net_premium` when `cpa > bundle_net_premium`.
- **Zextra Plus** (`selectedCpaOption = "zextra-plus"`, `is_zextra_plus = "yes"`):
  - **Visibility Condition:** Strictly shown when `ss_id > 0 && product_id == 10 && vehicle_insurance_type == "new" && vehicle_insurance_subtype == "1CH_4TP"` (`OD (1 Yr) + TP (5 Yr)` on **New Bike** when Individual).
  - **Help Tooltip:** `"Special Combo"` — *"OD (Digit/Indusind) + TP (Zuno) + Zextra Switch."*
  - **API Flow on Click:** Immediately triggers **`POST /quote/premium_initiate_zextra_plus`** (no Bundle consent modal) with:
    - `is_zextra_plus: "yes"`, `is_bundle_cpa_rsa: "no"`, `is_pa_od: "no"`, `od_policy_crn: 0`, `od_policy_udid: 0`, `od_policy_srn: 0`, `quote_zextra_switch: "no"`, `quote_insurer_cpa: "no"`, `quote_no_cpa: "no"`, and `crn: 0` when switching between `zextra-plus` and any other option.
    - When switching **away** from `zextra-plus` back to `zextra` / `insurer-cpa` / `no`: resets `crn = 0` and sends `quote_zextra_switch = "yes"` OR `quote_insurer_cpa = "yes"` OR `quote_no_cpa = "yes"`.
  - **Dual Insurer Card Display:** Renders `zextra-plus.png` top ribbon, twin logos side-by-side (**OD Coverage** from `Insurer` logo + **TP Coverage** from `Plus_Insurer` logo), combined price pill, IDV/range, brokerage/payout block, and `Policy Details` (also showing TP Insurer logo and `OD_CRN` when available).
- **Insurer CPA** (`selectedCpaOption = "insurer-cpa"`, `is_pa_od = "yes"`, `is_bundle_cpa_rsa = "no"`, `is_zextra_plus = "no"`):
  - Immediately re-initiates `premium_initiate` without consent popup (`pa_owner_driver_si = 1500000`, `is_opted_standalone_cpa = "yes"`). Help tooltip: `"Normal quote with default Insurer CPA."`
- **No CPA** (`selectedCpaOption = "no"`, `is_pa_od = "no"`, `is_bundle_cpa_rsa = "no"`, `is_zextra_plus = "no"`):
  - Shows declaration consent popup: *"By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license."* -> Confirm calls `save_user_data` (`data_type: "addon_bundle"`, `is_bundle_cpa_rsa: "no"`) -> `premium_initiate`.
- **Company (`corporate`) Ownership:** Hides Zextra Switch / Zextra Plus / Insurer CPA; defaults to No CPA.

#### Insurer Quote Card Layout
- Insurer Logo + Zextra Switch / Zextra Plus badge + Compare checkbox (top-right)
- Primary Price CTA / pill: optional strikethrough (`lm_net_premium`) + active price `"₹ 3,944 Ex. GST"` / `"₹ 5,234 Ex. GST"`
- **`Bike Value (IDV) : ₹64,447`** + **`IDV From : ₹64,347 To : ₹84,146`** (hidden in TP Only / TP 5 Yr)
- Selected Add-on rows + **`Zextra Switch Cover : ₹300`** (when Zextra Switch active) with price or `N/A`
- Selected Additional Covers & Discounts rows (when selected):
  - `Mandatory Personal Accident Cover For Owner-Insured : ₹360`
  - `Legal Liability for Occupant : ₹250`
  - `PA Cover for Occupants : ₹280`
  - `Anti Theft Device : ₹15`
  - `Voluntry Excess : ₹198` or `N/A`
- `"Policy Details"` link -> opens Policy Details / Premium Breakup screen.

#### Compare Quotes Modal (Live Verified on Bike)
- Selecting 1–3 quote checkboxes shows floating bottom Compare bar (`<insurer logos + premium + IDV> | Compare <count>`).
- Opening **Comparison** renders 1–3 equal insurer columns with Top `Premium` CTA pill, `IDV`, and collapsible accordion rows:
  1. **`Own Damage Premium (A)`**: `Basic OD`, `O.D. Discount`, `Bi Fuel Kit`, `Non Electrical Accessories`, `Electrical Accessories`, `Anti Theft Discount`, `Member of Auto Mobile Association`, `Voluntary Discount`, `No Claim Bonus` (plus `Zextra Switch Cover` when Zextra active).
  2. **`Third Party Premium (B)`**: `Basic 3rd Party Premium`, `Bi Fuel Kit Liability`, `Mandatory Personal Accident Cover For Owner-Insured`, `PA Cover for Occupants`, `Legal Liability To Occupants`, `PA Paid Driver`, `Legal Liability To Paid Driver`, `Legal Liability To Employee`, `Third Party Property Damage`, etc.
  3. **`Addon Details (C)`**: Selected Bike add-ons (`Zero Depreciation`, `RoadSide Assistance`, `Engine Protection`, `Consumables`, `Invoice Cover`, `Hydrostatic Lock`, `Legal Assistance`, plus any buffet add-ons present), showing `₹...` or `N/A`.
  4. **`Service Tax/GST (D)`** summary row & **`Download`** PDF button.

---

### 1.4 Filter Bar (`Set IDV`, `Addons`, `Additional Covers`, `Discounts`)

> When **`TP Only` (`0CH_1TP`)** or **`TP (5 Yr)` (`0CH_5TP`)** is active, `Bike Value (IDV)`, `Addons`, and `Discounts` filters are **hidden**, leaving only `Additional Covers` + `Insurer CPA` / `No CPA`.

| Filter Section | Bike Web (Observed) | Existing Car Android (`MotorQuoteFilterModels.kt`) |
|---|---|---|
| **Set IDV** | `"Set Your Own IDV"` numeric spinbutton + range slider (`Idv_Min`..`Idv_Max`), `Reset`, `Apply`. **Re-initiates `premium_initiate` with `vehicle_expected_idv: "<idv>"` (string)** when applied (default is int `0`). | Slider + numeric box (`defaultIdv`, `minIdv`, `maxIdv`), `Reset`, `Apply`. Sends `vehicle_expected_idv` (int). |
| **Addons** | **7 Bike Add-ons** (plus `Select All`):<br>1. `Zero Depreciation` (`addon_zero_dep_cover`)<br>2. `RoadSide Assistance` (`addon_road_assist_cover`)<br>3. `Invoice Cover` (`addon_invoice_price_cover`)<br>4. `Hydrostatic Lock` (`addon_hydrostatic_lock_cover`)<br>5. `Engine Protection` (`addon_engine_protector_cover`)<br>6. `Consumables` (`addon_consumable_cover`)<br>7. `Legal Assistance` (`addon_legal_assistance_cover`)<br>*(Note: On New Bike, Apply called `save_user_data` then `premium_initiate` with `addon_applied: "yes"`; on Renew Bike, Apply called `save_user_data` without re-initiating `premium_initiate`.)* | **17 Car Add-ons** (`MotorQuoteFilterData.addOns`), includes `Key Cover`, `Tyre Cover`, `NCB Protect`, `Daily Allowance`, `Loss of Personal Belonging`, `Emerg Transport & Hotel`, `Accident Shield`, `Inconvenience Allowance`, `Mandatory Deduction Protect`, `Passenger Assistance`, plus Zero Dep claim-limit radio (`1 Claim` / `2 Claim(s)` / `Unlimited`). |
| **Additional Covers** | - `Mandatory Personal Accident Cover For Owner-Insured` -> `is_pa_od: "yes"\|"no"`<br>- `Legal Liability For Occupants` -> `is_ll_occupants: "yes"\|"no"`<br>- `Personal Accident for Occupants :` `No` (default), `₹ 50,000`, `₹ 1,00,000`, `₹ 2,00,000` -> `pa_unnamed_passenger_si: "0"\|"50000"\|"100000"\|"200000"` *(also `is_pa_occupants` in re-init payload)*<br>- `Electrical Accessories:` numeric, hint `"Min: 5,000 To Max: 50,000"` (`electrical_accessory`: int)<br>- `Non-Electrical Accessories:` numeric, hint `"Min: 5,000 To Max: 50,000"` (`non_electrical_accessory`: int) | - `Owner Driver PA Cover` (`owner_driver_pa`)<br>- `Paid Driver Legal Liability` (`paid_driver_liability` -> `is_llpd`)<br>- `Paid Driver PA Cover` (`paid_driver_pa` -> `pa_paid_driver_si`)<br>- `Limited 3rd Party Damage of 6,000` (`limited_tp_damage` -> `is_tppd`)<br>- `Un-named Passenger Cover`: `No`, `₹ 50,000`, `₹ 1,00,000`, `₹ 2,00,000`<br>- Electrical / Non-Electrical Accessories: **Min `10,000` to Max `50,000`**. |
| **Discounts** | - `Anti Theft Device:` `Yes` \| `No` (`is_antitheft_fit: "yes"\|"no"`)<br>- `Voluntry Excess:` `No`, **`₹500`**, **`₹750`**, **`₹1,000`**, **`₹1,500`**, **`₹3,000`** (`voluntary_deductible: "0"\|"500"\|"750"\|"1000"\|"1500"\|"3000"`)<br>*(No `Garage Benefit`, no `Pay As You Drive`)* | - `Anti Theft Device`<br>- `Garage Benefit` (`is_garage_benefit`)<br>- `Pay As You Drive` (`pay_as_you_drive`, odometer, insured KMs)<br>- `Voluntary Excess`: `No`, **`2,500`**, **`5,000`**, **`7,500`**, **`15,000`**. |

---

### 1.5 Policy Details / Premium Breakup Modal (Bike Web Observed vs Car Android)

#### Bike Web `"Premium Breakup"` Modal Structure (Sections I–IV + Taxes)
Header tab: `"Premium Breakup"` | Subtitle: `"Illustrative premium breakup · Not an insurer quotation · <N> selected add-on(s) unavailable"`  
Right sidebar summary: Insurer Logo & Name, `Bike Model`, `IDV`, `CRN`, `Reg Date`, `New NCB`, `Plan Name` (`Basic`), `"Buy Now"` CTA.

1. **Section I — `Liability to Third Parties`** (`Mandatory` badge, total = TP basic + bifuel):
   - `Basic Third Party Premium` (`Mandatory`) -> formatted `₹...`
   - `Bi Fuel Kit Liability` (`Included`) -> `₹0` or `N/A`
2. **Section II — `Legal Liability to Occupants / Pillion Rider`** (`Choice pending` badge, total):
   - `Legal Liability to Occupants / Pillion Rider` (`Choice pending · excluded from initial estimate`) -> `₹250` or `N/A`
3. **Section III — `Personal Accident Cover`** (`Choice pending` badge, total):
   - `III (i) Mandatory Personal Accident Cover For Owner-Insured` (`Insurer CPA`) -> `₹360` or `N/A`
   - `III (ii) PA Cover for Occupants / Pillion Rider` (`Choice pending · excluded from initial estimate`) -> `₹280` or `N/A`
4. **Section IV — `Loss of or Damage to the Vehicle Insured`** (`Included` badge, total = `od_final_premium + addon_total`):
   - `Basic OD` (`₹...`)
   - `OD Discount` (`Deduction`, `₹...`)
   - `No Claim Bonus` (`Deduction`, `₹...` or `N/A`)
   - `Non Electrical Accessories` (`Included`, `N/A` or `₹...`)
   - `Electrical Accessories` (`Included`, `N/A` or `₹...`)
   - `Bi Fuel Kit` (`Included`, `N/A` or `₹...`)
   - `Anti Theft Discount` (`Deduction`, `₹...` or `N/A`)
   - `Voluntary Discount` (`Deduction`, `N/A` or `₹...`)
   - Add-on rows displayed in breakup (`Zero Depreciation` `(1 Claim)`, `Roadside Assistance`, `Engine Protection`, `Consumables`, `Key Cover`, `Tyre Cover`, `NCB Protect`, `Invoice Cover`, `Daily Allowance`, `Loss of Personal Belonging`, `Emergency Transport & Hotel`, `Accident Shield`, `Hydrostatic Lock`, `Inconvenience Allowance`, `Mandatory Deduction Protect`, `Passenger Assistance`, `Legal Assistance` — showing formatted `₹...` or `N/A`).
5. **Summary & Taxes:**
   - `Net Insurance Premium (Excl. GST)` -> `net_premium`
   - **`Taxes` — `Applicable GST (illustrative 18%)`** -> `Motor Insurance GST` -> `service_tax`
   - **`Final Premium`** -> `final_premium`

> **Mobile Parity Note:** In existing Car Android ([MotorPolicyDetailModels.kt](file:///c:/Umesh/Android/PolicyBossPro_New_2027/app/src/main/java/com/policyboss/policybosspro/feature/carInsurance/ui/carPolicyDetail/model/MotorPolicyDetailModels.kt)), mobile groups breakup into `Base Cover — Own Damage Premium (A)`, `Third Party Cover — Third Party Premium (B)`, `Addons — Addon Details` (strictly matching synced Card Quote selected add-ons + `N/A` when unavailable, plus `Zextra Switch Cover` / `rsa_cpa_bundle_breakup` when Zextra Switch is active), and `Taxes — GST@18` -> `Final Premium`. For Bike mobile UI parity, map Bike's `tp_cover_occupants_ll` (`Legal Liability for Occupants`), `tp_cover_occupants_pa` (`PA Cover for Occupants`), and Zextra Switch bundle breakup (`rsa_cpa_bundle_breakup`) identically, while omitting Car-only rows (`Garage Benefit`, `Paid Driver PA` unless present).

---

## 2. Complete API Endpoints & JSON Contracts (New Bike & Renew Bike)

**Base URL:** `https://api.policyboss.com:5443/`  
**Required Auth Keys (in JSON body):**
- `secret_key`: `"SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW"`
- `client_key`: `"CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"`
- Quotes-screen re-initiation / updates also fetch a short-lived token and send HTTP header `Authorization: bearer <JWT>`.

### 2.1 Master Data & Supporting Endpoints (GET)

| Purpose | Method & URL | Notes / Key Response Fields |
|---|---|---|
| Flat RTO List | `GET /rtos/list` | `[{ VehicleCity_Id, State_Id, VehicleTariff_Zone, VehicleCity_RTOCode, RTO_City, IsActive, State_Name }]` |
| Grouped RTO List | `GET /vehicles/getrto/` | `[{ _id, VehicleCity_RTOCode, State_Name, Rtolist: [{ RTO_City, VehicleTariff_Zone, VehicleCity_RTOCode, VehicleCity_Id }] }]` *(identical to Car)* |
| Previous Insurers (Bike) | `GET /insurers/getPrevInsurer/10` | Index-keyed JSON object `{"0": {"insurer_id": 45, "insurer_name": "Acko"}, ..., "22": {"insurer_id": 46, "insurer_name": "Zuno"}}` (`productId = 10` instead of Car `1`) |
| Bike Make/Model List | `GET /vehicles/model_list?product_id=10` | `[{ Model_ID, Make_Name, Model_Name, vehicle_name }]` (`product_id = 10` instead of Car `1`) |
| Popular Bike Models | `GET /vehicles/get_preferred/make_model?ss_id=0&product_id=10` | Top 6 models (`Model_ID`, `Make_Name`, `Model_Name`, `Count_Make_Model`) (`product_id = 10`) |
| Fuel & Variants | `GET /vehicles/beta_GetFuelVariant/{modelId}/10/{makeName}` *(initial Vahan load adds `/{ccMin}/{ccMax}`, e.g. `/150/350`)* | `{"FuelList":["PETROL"],"VariantList":[{"Vehicle_ID":52687,"Variant_Name":"125 BSVI (DISC)","Model_ID":1034,"Cubic_Capacity":125,"Fuel_ID":1,"Seating_Capacity":2,"ExShoroomPrice":83325,"Product_Id_New":10,"Make_Name":"HONDA MOTORS","Model_Name":"ACTIVA","Fuel_Name":"PETROL","Vehicle_Segmant":"Scooter"}]}` |
| Variant Mapping | `GET /quote/vehicle/mapping_initiate/{vehicleId}` | Triggered after variant/vehicle resolution (`52687`, `50034`). |
| Quotes Session Token | `GET /postservicecall/create/token` | Returns JWT sent as `Authorization: bearer <token>` when modifying quotes on Quotes page. |
| KYC Status Check | `GET /postservicecall/kyc/records/completed?crn={crn}` | Polled/checked on Quotes page (`crn=12817691`). |

---

### 2.2 Vahan / Vehicle Lookup (Renew Bike)

- **Web Bike Endpoint Observed:** `POST https://api.policyboss.com:5443/quote/pb_vehicle_info` (`[200]`)
- **Car Mobile Reference:** `POST https://api.policyboss.com:5443/quote/vehicle_info_user` with `product_id = 1` (`VehicleInfoRequest.kt`).
- *Note:* The standalone request/response JSON body of `pb_vehicle_info` was evicted from Chrome's DevTools buffer; verify in Part 2 whether mobile uses `quote/vehicle_info_user` (`product_id = 10`) or `quote/pb_vehicle_info`. All Vahan fields populated downstream into `premium_initiate` & `premium_list_db` were observed:
  - `vehicle_id` (`50034`), `rto_id` (`583`), `registration_no` (`"MH-05-FN-6435"`), `regno_rtocode` (`"MH-05"`), `vehicle_registration_date` (`"2024-04-10"`), `vehicle_manf_date` (`"2024-01-01"`), `policy_expiry_date` (`"2026-12-31"`), `prev_insurer_id` (`45`), `previous_policy_number` (`"OG-25-9906-1826-00000337"`), `chassis_number`, `engin_number`, `customer_name`, `first_name`, `middle_name`, `last_name`, `permanent_pincode`, `vahan_full`, `vahan_source`, `match_vehicle_full`, `is_fastlane_rto: "yes"`, `is_fastlane_manufacture: "yes"`, `is_fastlane_registration: "yes"`.

---

### 2.3 `POST https://api.policyboss.com:5443/quote/premium_initiate`

#### A. Initial **New Bike** Request Payload (`1CH_4TP`, `OD 1 Yr + TP 5 Yr`)
```json
{
  "product_id": 10,
  "vehicle_id": 52687,
  "rto_id": 579,
  "vehicle_insurance_type": "new",
  "vehicle_registration_date": "2026-12-18",
  "vehicle_manf_date": "2026-12-01",
  "policy_expiry_date": "2026-09-18",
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
  "fuel_type": "PETROL",
  "external_bifuel_type": "",
  "external_bifuel_value": "0",
  "pa_owner_driver_si": 1500000,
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
  "ss_id": "0",
  "sub_fba_id": "0",
  "client_id": 2,
  "fba_id": "0",
  "geo_lat": 19.0467,
  "geo_long": 72.8522,
  "agent_source": "",
  "app_version": "PolicyBoss.com",
  "vehicle_insurance_subtype": "1CH_4TP",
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
  "visitor_id": "6732801",
  "addon_applied": "no",
  "vehicle_expected_idv": 0,
  "pa_unnamed_passenger_si": "0",
  "voluntary_deductible": "0",
  "is_tppd": "no",
  "pucc_end_date": "",
  "pucc_number": "",
  "customer_name": "Test User"
}
```
*New Bike subtype & filter variations:*
- `TP (5 Yr)` -> `"vehicle_insurance_subtype": "0CH_5TP"`
- `OD (1 Yr)` -> `"vehicle_insurance_subtype": "1OD_0TP"`, `"tp_insurer_id": 1` *(int)*
- Re-initiation on Quotes page uses `Authorization: bearer <JWT>`, includes `"crn": 12817691`, `"search_reference_number": "SRN-..."`, and adds re-init fields (`is_ll_emp`, `insured_no_of_kms`, `permanent_pincode`, `previous_policy_number`, `pay_as_you_drive`, `is_garage_benefit`, `quote_od_discount`, `is_ll_occupants`, `is_pa_occupants`, `odometer_red`, `posp_erp_id`, `od_disc_perc`, `is_recommended_vehicle`).

#### B. **Renew Bike** Request Payload (`1CH_0TP`, Comprehensive + Filters applied)
```json
{
  "product_id": 10,
  "vehicle_id": 50034,
  "client_id": 2,
  "rto_id": 583,
  "vehicle_insurance_type": "renew",
  "vehicle_registration_date": "2024-04-10",
  "vehicle_manf_date": "2024-01-01",
  "policy_expiry_date": "2026-12-31",
  "prev_insurer_id": 45,
  "vehicle_registration_type": "individual",
  "vehicle_ncb_current": "0",
  "is_claim_exists": "no",
  "method_type": "Premium",
  "execution_async": "yes",
  "electrical_accessory": 0,
  "non_electrical_accessory": 0,
  "registration_no": "MH-05-FN-6435",
  "regno_rtocode": "MH-05",
  "is_llpd": "no",
  "is_ll_emp": "no",
  "is_antitheft_fit": "yes",
  "is_external_bifuel": "no",
  "is_aai_member": "no",
  "pa_unnamed_passenger_si": "200000",
  "fuel_type": "PETROL",
  "external_bifuel_type": "",
  "external_bifuel_value": "0",
  "pa_owner_driver_si": 1500000,
  "is_pa_od": "yes",
  "insured_no_of_kms": "0",
  "is_having_valid_dl": "no",
  "is_opted_standalone_cpa": "yes",
  "pa_paid_driver_si": "0",
  "first_name": "SHIRISH",
  "middle_name": "SUDHAKAR",
  "last_name": "MAHAJAN",
  "mobile": "9999999999",
  "email": "abc@gmail.com",
  "crn": 12817979,
  "voluntary_deductible": "3000",
  "ss_id": 0,
  "fba_id": "",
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
  "search_reference_number": "SRN-XFPSY4RT-DSPD-FFPW-VIFU-KRNB40KQBWV3_21356729",
  "is_oslc": "no",
  "oslc_si": 0,
  "ui_source": "UI24",
  "is_quick_quote": "no",
  "ip_address": "49.248.9.46",
  "chassis_number": "MD2A55FX5RCK34793",
  "engin_number": "DTXCRK98427",
  "customer_name": "SHIRISH SUDHAKAR MAHAJAN",
  "permanent_pincode": "421202",
  "pucc_number": "",
  "pucc_end_date": "",
  "is_ownership_transfer": "no",
  "previous_policy_number": "OG-25-9906-1826-00000337",
  "pay_as_you_drive": "no",
  "is_garage_benefit": "no",
  "is_helmet_cover": "no",
  "helmet_cover_si": 0,
  "quote_od_discount": "0",
  "is_ll_occupants": "yes",
  "is_pa_occupants": "no",
  "odometer_red": 0,
  "posp_erp_id": 0,
  "is_fastlane_manufacture": "yes",
  "is_fastlane_registration": "yes",
  "is_tppd": "no",
  "od_disc_perc": 0,
  "visitor_id": "6732801",
  "search_from": "diy",
  "addon_applied": "yes",
  "is_recommended_vehicle": "no",
  "vahan_full": "BAJAJ AUTO LTD|PULSAR RS 200|PETROL|199.5CC",
  "vahan_source": "Surepass",
  "match_vehicle_full": "BAJAJ|PULSAR|RS 200|PETROL|199 CC"
}
```
*Renew Bike subtype & IDV deltas:*
- **`TP Only`:** `"vehicle_insurance_subtype": "0CH_1TP"`, `"is_claim_exists": "yes"`, `"is_pa_od": "no"`, `"is_ll_occupants": "no"`, `"pa_unnamed_passenger_si": "0"`, `"is_antitheft_fit": "no"`, `"voluntary_deductible": "0"`.
- **`OD Only`:** `"vehicle_insurance_subtype": "1OD_0TP"`, `"tp_insurer_id": 1` *(int — note existing Car Android `PremiumInitiateRequest.tpInsurerId` is `String`, so deserialize/send carefully)*, `"vehicle_expected_idv": 0`.
- **Custom IDV (`Apply`):** `"vehicle_expected_idv": "90000"` *(sent as **string** when user edits IDV vs int `0` by default — mobile DTOs should either serialize cleanly or backend accepts numeric/string)*.

---

### 2.3A `POST https://api.policyboss.com:5443/quote/premium_initiate_zextra_plus`
Triggered when clicking **Zextra Plus** on New Bike `1CH_4TP` (`ss_id > 0`). Sends the standard `premium_initiate` payload with:
- `"is_bundle_cpa_rsa": "no"`
- `"is_zextra_plus": "yes"`
- `"is_zextra_payment_done": "no"`
- `"is_pa_od": "no"`
- `"od_policy_crn": 0`
- `"od_policy_udid": 0`
- `"od_policy_srn": 0`
- `"quote_zextra_switch": "no"`
- `"quote_insurer_cpa": "no"`
- `"quote_no_cpa": "no"`

*(Switching FROM Zextra Plus back to Zextra Switch / Insurer CPA / No CPA calls `/quote/premium_initiate` with `crn: 0` and `"quote_zextra_switch": "yes"` or `"quote_insurer_cpa": "yes"` or `"quote_no_cpa": "yes"`.)*

### 2.4 `POST https://api.policyboss.com:5443/quote/save_user_data` & `GET /postservicecall/get_bundle_payment_details`

1. **Add-ons filter save (`data_type: "addon"`):**
```json
{
  "data_type": "addon",
  "search_reference_number": "SRN-T5KQVRIT-0E9F-EF5Y-HPNC-XVRJATZO63KR_21356705",
  "addon_standalone": {
    "addon_zero_dep_cover": "yes",
    "addon_road_assist_cover": "yes",
    "addon_engine_protector_cover": "yes",
    "addon_consumable_cover": "yes",
    "addon_invoice_price_cover": "yes",
    "addon_hydrostatic_lock_cover": "yes",
    "addon_legal_assistance_cover": "yes"
  },
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"
}
```
2. **Zextra Switch / No CPA bundle consent save (`data_type: "addon_bundle"`):**
```json
{
  "data_type": "addon_bundle",
  "search_reference_number": "SRN-USCVTSBJ-3OXC-PNJA-E0GT-BZTFQG4TQBDT_21358967",
  "is_bundle_cpa_rsa": "yes",
  "is_opted_standalone_cpa": "yes",
  "pa_owner_driver_si": 0,
  "addon_standalone": { ... },
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"
}
```
When opting out to `No CPA`, send `"is_bundle_cpa_rsa": "no"` (omitting `is_opted_standalone_cpa`/`pa_owner_driver_si`) + current `addon_standalone` -> then call `premium_initiate`.
3. **Bundle payment status check:** `GET /postservicecall/get_bundle_payment_details?crn={crn}` -> `{"Status":"SUCCESS"|"FAIL", "MSG":...}`.
4. **Two-Wheeler CPA rates JSON:** `GET https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json` -> `["10"][insurer_id].cpa` (used to compute strikethrough original net premium `lm_net_premium = net_premium + cpa` when Zextra Switch is active).

---

### 2.5 `POST https://api.policyboss.com:5443/quote/premium_summary` & `POST https://api.policyboss.com:5443/quote/premium_list_db`

**Request Body (both endpoints):**
```json
{
  "search_reference_number": "SRN-...",
  "secret_key": "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW",
  "client_key": "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"
}
```

**Observed `premium_list_db` Response Fields:**
- `Summary`:
  - `Request_Id`, `PB_CRN`, `Status` (`"pending"` -> `"complete"`), `Total`, `Pending`, `Complete`, `Success`, `Fail`
  - `Idv_Min`, `Idv_Max`, `vehicle_min_idv`, `vehicle_max_idv` (`0` in TP-only modes)
  - `Premium_Min`, `Premium_Max`, `Insurer_Cnt`, `Insurer_Success_Count`, `Plan_Success_Count`
  - `Common_Addon`: map of add-on key (`addon_zero_dep_cover`, `addon_engine_protector_cover`, `addon_consumable_cover`, `addon_road_assist_cover`, `addon_invoice_price_cover`, `addon_legal_assistance_cover`, `addon_medical_expense_cover`) -> `{ min, max }` (`{}` in TP-only)
  - `Request_Product`: includes `vehicle_age_month`, `vehicle_age_year`, `vehicle_ncb_current`, `vehicle_ncb_next` (`"20"` on Renew when `is_claim_exists="no"`, `"0"` on TP Only & New Bike), `pre_policy_start_date`, `policy_start_date`, `policy_end_date`, `policy_od_tenure` (`1` or `0`), `policy_tp_tenure` (`5` on New `1CH_4TP`/`0CH_5TP`, `1` on Renew `1CH_0TP`/`0CH_1TP`, `0` on `1OD_0TP`), `addon_mode` (`"BUFFET"` / `"ALACARTE"`), `addon_package_name` (e.g. `"bike_tp"`)
  - `Request_Core`: echoed normalized request including `rto_full` (e.g., `"MH05|Kalyan|MAHARASHTRA|B"`), `vehicle_sub_type: "BIKE"`, `tp_insurer_id`
- `Response[]` (same `InsurerPremiumDto` shape as Car):
  - `Service_Log_Id`, `Insurer_Id`, `Insurer` (`Product_Id: [1, 2, 10, 12]`), `Addon_Mode`, `Addon_List`, `Plan_List`, `LM_Custom_Request`, `Error_Code`, `Error_Msg`
  - `Premium_Breakup`:
    - `own_damage`: `od_basic`, `od_disc`, `od_disc_ncb`, `od_elect_access`, `od_non_elect_access`, `od_disc_anti_theft`, `od_disc_vol_deduct`, `od_final_premium`
    - `liability`: `tp_basic`, `tp_cover_owner_driver_pa`, **`tp_cover_occupants_ll`**, **`tp_cover_occupants_pa`**, `tp_final_premium`
    - `addon`: per-addon price map (`addon_zero_dep_cover`, `addon_road_assist_cover`, etc.)
    - **`rsa_cpa_bundle_breakup`** (present when `is_bundle_cpa_rsa = "yes"`): `{ bundle_net_premium, bundle_service_tax, bundle_final_premium }` -> added into `net_premium`, `service_tax`, `final_premium` when `!is_zextra_payment_done`
    - **`Plus_Insurer`** (present on Zextra Plus response items): `{ Insurer_ID, Insurer_Code, Insurer_Logo_Name, ... }` providing the TP Coverage insurer logo alongside the OD insurer `Insurer` logo
    - `net_premium`, `service_tax`, `final_premium`

---

## 3. Master Diff Summary: Bike Insurance vs Existing Car Insurance (`feature/carInsurance/`)

| Area | Existing Car Insurance | Bike Insurance Target Spec |
|---|---|---|
| `product_id` | `1` (`VehicleInfoRequest.CAR_PRODUCT_ID`) | **`10`** (`model_list?product_id=10`, `get_preferred/make_model?product_id=10`, `beta_GetFuelVariant/{id}/10/{make}`, `getPrevInsurer/10`, `premium_initiate.product_id = 10`) |
| Fuel Variant CC Filter | `beta_GetFuelVariant/{modelId}/1/{makeName}` | Initial Vahan load sends **`/{ccMin}/{ccMax}`** (e.g. `/150/350`); reload omits CC bounds |
| Vahan Lookup Endpoint | `POST quote/vehicle_info_user` (`product_id=1`) | Web observed `POST quote/pb_vehicle_info` *(verify mobile `vehicle_info_user` with `product_id=10` vs `pb_vehicle_info`)* |
| Subtypes (`vehicle_insurance_subtype`) | `0CH_1TP`, `1OD_0TP`, `1CH_0TP` | **Renew:** `0CH_1TP` (`TP Only`), `1OD_0TP` (`OD Only`), `1CH_0TP` (`Comprehensive`)<br>**New:** `0CH_5TP` (`TP (5 Yr)`), `1OD_0TP` (`OD (1 Yr)`), `1CH_4TP` (`OD (1 Yr) + TP (5 Yr)`) |
| Tenure in `Request_Product` | Car 1+3 (new) / 1+1 (renew) | Bike **1+5** (`policy_od_tenure=1`, `policy_tp_tenure=5`) on New Bike, `0+5` on New TP, `1+1` / `0+1` / `1+0` on Renew |
| New Vehicle Mfg Years | `2026 downTo 2005` (`CarInsuranceData.years`) | New Bike allows **current year and previous 2 years** (`2026`, `2025`, `2024`) |
| CPA Mode & Bundles | 3-way: `Zextra Switch` (`is_bundle_cpa_rsa`) \| `No CPA` \| `Insurer CPA` | **3-way + Zextra Plus:** `Zextra Switch` (`is_bundle_cpa_rsa="yes"`) \| `Insurer CPA` (`is_pa_od="yes"`) \| `No CPA` (Renew & New Bike, Individual), PLUS **`Zextra Plus`** (`premium_initiate_zextra_plus`, dual OD+TP card) when New Bike `1CH_4TP` & `ss_id > 0` |
| Filter Add-ons Count | **17 add-ons** + Zero Dep claim limit | **7 Bike add-ons** (`Zero Depreciation`, `RoadSide Assistance`, `Invoice Cover`, `Hydrostatic Lock`, `Engine Protection`, `Consumables`, `Legal Assistance`) |
| Additional Covers | `owner_driver_pa`, `paid_driver_liability`, `paid_driver_pa`, `limited_tp_damage`, `Un-named Passenger Cover`, Accessories min `10,000` | `Mandatory Personal Accident Cover For Owner-Insured` (`is_pa_od`), **`Legal Liability For Occupants`** (`is_ll_occupants`), **`Personal Accident for Occupants`** (`pa_unnamed_passenger_si` / `is_pa_occupants`), Accessories min **`5,000`** |
| Discounts | `Anti Theft`, `Garage Benefit`, `Pay As You Drive`, Voluntary Excess (`2500/5000/7500/15000`) | `Anti Theft` (`is_antitheft_fit`), Voluntary Excess (**`500/750/1000/1500/3000`**). **No Garage Benefit, no PAYD** |
| Extra `premium_initiate` Fields | `is_llpd`, `pa_paid_driver_si`, `is_tppd`, `is_garage_benefit`, `pay_as_you_drive` | Adds `is_ll_occupants`, `is_pa_occupants`, `is_helmet_cover`, `helmet_cover_si`; `tp_insurer_id` sent as **int** (`1`) in `1OD_0TP`; `vehicle_expected_idv` sent as **string** (`"90000"`) when user applies custom IDV vs int `0` default |
| `Premium_Breakup.liability` Keys | `tp_basic`, `tp_cover_owner_driver_pa`, `tp_cover_unnamed_passenger_pa`, `tp_cover_paid_driver_pa`, `tp_cover_paid_driver_ll`, `tp_tppd` | `tp_basic`, `tp_cover_owner_driver_pa`, **`tp_cover_occupants_ll`**, **`tp_cover_occupants_pa`**, `tp_final_premium` |
| App Entry Point (Part 2 Wiring) | `Dashboard` (`Car`) -> `NewCarRoute` | Existing `DashboardDummyData` (`TW`, `R.drawable.ic_bike`) & vehicle vault/registration utilities in `feature/home/` |
