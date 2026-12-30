# Car renewal journey

What happens on each car insurance screen, and why. For requests and responses, see the
[Car API reference](car-api-reference.md).

**Checked on:** 30 Dec 2026, against the code and on a phone, with one real car search.

**About the pictures and prices.** One car is followed from start to end: a Mahindra Scorpio-N, diesel,
registered in July 2025. The prices are real answers from that day and will change. The customer name,
car number and CRN are replaced with samples. A red number in a picture matches the table under it.

**Contents**

1. [Short answer](#1-short-answer)
2. [Words to know](#2-words-to-know)
3. [The full flow](#3-the-full-flow)
4. [Home: Get Quotes](#4-home-get-quotes)
5. [New Car form](#5-new-car-form)
6. [Results screen](#6-results-screen)
7. [Filter screen](#7-filter-screen)
8. [What changes by itself](#8-what-changes-by-itself)
9. [How the price is calculated](#9-how-the-price-is-calculated)
10. [Policy details and Compare](#10-policy-details-and-compare)
11. [Case finder](#11-case-finder)
12. [When something goes wrong](#12-when-something-goes-wrong)
13. [Open points](#13-open-points)

---

## 1. Short answer

1. The agent types a car number on Home, or says there is no number.
2. The New Car form opens. With a number, most of it is already filled.
3. "View Quote" asks the insurers for prices. The list opens on the first answer and keeps growing.
4. The results open with **Zextra** on for an individual, and **No CPA** for a company.
5. Changing cover, add-ons, car value or variant asks for new prices on the same screen.

## 2. Words to know

| Word | Meaning |
|---|---|
| OD | Own Damage: covers the customer's own car |
| TP | Third Party: covers damage to others |
| Comprehensive | OD and TP together |
| IDV | Car value used for insurance |
| NCB | No Claim Bonus: a discount for not claiming |
| CPA | Compulsory Personal Accident cover for the owner-driver |
| RSA | RoadSide Assistance |
| Zextra | A bundle of CPA + RSA, sold on top of the insurer's price |
| Add-on | Extra cover, such as Zero Depreciation |
| À la carte | The insurer prices each add-on separately |
| Buffet | The insurer sells add-ons only in fixed plans |
| Vahan | The government vehicle record |
| RTO | The office where the car is registered |
| CRN | The customer's reference number for this search |

## 3. The full flow

```mermaid
flowchart TD
    H[Home: Car tab] --> Q{Car number?}
    Q -->|Typed| L[Fetching car details]
    Q -->|No number| S[Choose how to continue]
    S -->|Used car, no number| N[Please Note popup] --> F
    S -->|New car| F
    L -->|Found| F[New Car form]
    L -->|Not found or error| LE[Error: Try again or close]
    F -->|View Quote| W[Quote loader]
    W -->|Validation message| F
    W -->|First prices| R[Results]
    R -->|Car value, Addons, Additional Cover| X[Filters]
    X -->|Apply: new prices| R
    R --> D[Policy details]
    R --> C[Compare, up to 3]
    R --> B[Buy Now summary]
    B -->|Confirm| I[Insurer's page]
```

---

## 4. Home: Get Quotes

<img src="images/car/01-home.jpg" alt="Get Quotes card on Home" width="333">

| No. | Part | What it does |
|---|---|---|
| 1 | Car number | Typed by the agent; the app adds the dashes |
| 2 | Get quotes | Checks the number, then finds the car (case A) |
| 3 | I don't have a registration number | For a car without a number (case B) |

### Case A: the agent types a car number

| Check | Result |
|---|---|
| Format is wrong | Error under the field. No API call |
| No internet | "Internet connection required to fetch live quotes." |
| Format is right | "We are fetching your car details!" |

Accepted formats: normal, such as `MH02AB1234`, and Bharat series, such as `22BH1234AA`.

After the lookup:

| Lookup result | What the agent sees |
|---|---|
| Everything found | Form with the car filled in, main fields locked |
| Car found, some details missing | Same form, but open for editing, and "Some vehicle details weren't found. Please review and complete the form." |
| Not found | "We couldn't find vehicle details for …" with Try again and close |
| Number belongs to a bike or CV | "The vehicle number you have entered belongs to product Bike" |

The "main details" are owner name, RTO, registration date, and manufacturing month and year. If any
of them is missing, the form is not locked.

### Case B: "I don't have a registration number"

A sheet asks "How would you like to continue?"

<img src="images/car/02-no-number.jpg" alt="How would you like to continue" width="305">

| Choice | Next |
|---|---|
| "Continue without a registration number" | Popup: "Without vehicle number you will only allow to view quotes." Then an empty form |
| "Bought a new car? No registration number yet" | New car form, no popup |

### The three form modes

| Mode in code | When | Title on the form |
|---|---|---|
| `WITH_CAR_NUMBER` | Number found with all main details | Continue with Car Number |
| `WITHOUT_CAR_NUMBER` | Used car, no number or details missing | Continue without car number |
| `NEW_CAR` | New car | New Car |

**API used:** [vehicle_info_user](car-api-reference.md#31-vehicle_info_user), plus the
[lists](car-api-reference.md#37-list-apis) for cars, insurers and RTOs.<br/>
**In the code:** `HomeRoute.kt`, `HomeViewModel.OnGetQuotesClick`, `NewCarViewModel.startVehicleLookup`

---

## 5. New Car form

<img src="images/car/03-form-top.jpg" alt="Top of the New Car form after a car number search" width="333">

| No. | Field | In this case | Where it came from |
|---|---|---|---|
| 1 | Vahan Data | Scorpio-N, diesel, 2184 CC | Government record. Shown only after a search |
| 2 | Customer name | Locked | Government record |
| 3 | Car Details | Scorpio-N Z8 Select | Government record; the pencil opens the car lists |
| 4 | Preferred policy | **OD** | Chosen by the app: the car is under 3 years old |
| 5 | Existing policy | **Yes** | Chosen by the app: a previous insurer was found |

<img src="images/car/04-form-rest.jpg" alt="Policy card and Car Registration card" width="672">

| No. | Field | In this case | Changes the price? |
|---|---|---|---|
| 6 | Expiry Date | 03-Jul-2028 | Yes: expired policies lose NCB |
| 7 | Previous Insurer | SBI General | Sent to insurers |
| 8 | Policy TP Insurer | Empty, must be filled | Sent for OD only |
| 9 | Claim in previous policy | No | Yes: a claim removes NCB |
| 10 | NCB | 0% | Yes: a discount on own damage |
| 11 | RTO | MH05 - Kalyan | Yes |
| 12 | Registration date | Locked | Yes: age of the car |
| 13 | Manufacturing date | Locked | Yes: age of the car |

**Choosing another car.** The pencil on Car Details opens three lists, one after the other:

<img src="images/car/07-car-lists.jpg" alt="Make and model list, fuel list, variant list" width="924">

The make found in the search is shown first. The variant decides the engine size and the car value, so
it changes the price. The API behind each list is in the
[Car API reference](car-api-reference.md#37-list-apis).

### 5.1 Policy type: what shows and hides

For a used car, with or without a number:

<img src="images/car/05-policy-types.jpg" alt="The form with TP, OD and Comprehensive" width="924">

| Field | TP | OD | Comprehensive |
|---|---|---|---|
| "Do You Have Existing … Policy?" | Shown | Shown | Shown |
| Expiry Date | If Yes | If Yes | If Yes |
| Previous Insurer | If Yes | If Yes | If Yes |
| Policy TP Insurer | Hidden | **Always shown** | Hidden |
| Claim and NCB | **Hidden** | If Yes | If Yes |

For OD the TP insurer is shown even when the answer is **No**, because an OD policy needs a separate
running TP policy. For TP the question reads "Do You Have Existing Policy?"; for the other two it
reads "Do You Have Existing Comprehensive Policy?"

**New car:** the only choices are "TP (3 Yr)" and "OD (1 Yr) + TP (3 Yr)". There is no OD-only. The
whole existing policy part is hidden, with no claim and no NCB.

**First choice after a lookup:** OD when the car is under 3 years old (this year minus registration
year is less than 3). Otherwise Comprehensive.

### 5.2 Existing policy: Yes or No

| Answer | On the form | Sent to the server |
|---|---|---|
| Yes | Expiry and insurer appear, filled from the lookup if known | What is on the form |
| No | They are cleared; claim becomes No, NCB 0% | Expiry = today minus 91 days, insurer 0, claim "yes", NCB 0, break-in "yes" |

<img src="images/car/06-existing-no.jpg" alt="Existing policy No, for OD and Comprehensive" width="615">

With **No**, OD still asks for the TP insurer. Comprehensive hides the whole Policy card.

After a lookup, the answer starts as Yes only when the record has a previous insurer.

### 5.3 Policy expired more than 90 days ago

- Claim and NCB disappear, and NCB becomes 0%.
- The request says claim "yes" and NCB 0.
- Exactly 90 days is still fine. Day 91 is not.

Any expiry before today is also sent as a break-in.

### 5.4 Claim and NCB

NCB levels: 0%, 20%, 25%, 35%, 45%, 50%. The NCB picked is the **previous** policy's. The new one,
shown in policy details, is worked out like this:

| Case | New NCB |
|---|---|
| No claim, previous 20% | 25% (one level up) |
| No claim, previous 50% | 50% (highest level) |
| Claim made | N/A |
| Claim and NCB hidden | 0% |

With claim = Yes, the NCB field stays open and its value is still sent, along with claim "yes".

### 5.5 Individual or Company

| | Individual | Company |
|---|---|---|
| Results open on | Zextra | No CPA |
| Additional Cover shows | Owner-driver PA | Employee Legal Liability |

### 5.6 What can be edited

| Field | With number | Without number | New car |
|---|---|---|---|
| Customer name | Locked | Open | Open |
| Car details | Open | Open | Open |
| RTO | Same RTO code only | Open | Open |
| Registration date | Locked | Open | Open, starts as today |
| Manufacturing month, year | Locked | Open | Open |

**Different engine size.** After a lookup, a variant from another engine group is refused. The groups
are 600 to 999 CC, 1000 to 1499 CC, and 1500 CC or more. The alert says "You are not allowed to change
vehicle other than vahan provided cubic capacity." and the original car comes back. Electric cars are
not checked.

**Outside CNG or LPG kit.** When the fuel is an externally fitted kit, its value is asked: ₹10,000 to
₹60,000.

### 5.7 Date limits

| Date | Allowed |
|---|---|
| Registration, used car without number | 25 years ago to 6 months ago |
| Registration, new car | 6 months ago to today |
| Policy expiry | 120 days ago to 2 months ahead |
| Manufacture | Not after the registration month, and at most 2 calendar years before the registration year |

Without a number, picking the registration date also fills the manufacturing month and year.

### 5.8 View Quote

The button is always active, except while loading. If something is wrong, the first matching message
is shown and the empty fields turn red.

| Order | Problem | Message |
|---|---|---|
| 1 | Required field empty | Please fill required data |
| 2 | Manufacture and registration do not fit | Registration date must be after the manufacturing month and year. / Manufacturing date can't be more than 2 years before the registration date. |
| 3 | Kit value wrong | The value CNG/LPG kit should be between 10000 & 60000 |
| 4 | Consent not ticked | *You must agree to the Notice for Consent before submitting. |

Consent is ticked when the form opens.

**The server can also say no.** In this case the policy ends on 03-Jul-2028, so the server answered that
it is too early. The form stays as it was, and the agent can correct the date:

<img src="images/car/09-too-early.jpg" alt="Quote Validation Notice" width="305">

For the prices below, the policy type was changed to Comprehensive and the expiry date to 20 Jan 2027.

**API used:** [premium_initiate](car-api-reference.md#32-premium_initiate), then summary and list.<br/>
**In the code:** `NewCarScreen.kt`, `NewCarUiState.shouldShow…`, `formErrorMessage`, `handleGetQuotes`

---

## 6. Results screen

<img src="images/car/11-results-top.jpg" alt="Top of the results and the buttons that change the price" width="700">

| No. | Part | Meaning |
|---|---|---|
| 1 | Quotes and Min. Premiums | How many insurers gave a price, and the lowest one |
| 2 | Zextra switch | On at the start for an individual |
| 3 | CPA line | The cover now selected; the pencil changes it |
| 4 | CRN | Reference number of this search |
| 5 | Car Value (IDV) | "Auto" = the lowest value; opens Set IDV |
| 6 | Addons | Opens Add-ons |
| 7 | Additional Cover | Opens Additional Cover |

**One quote card, with Zextra on**

<img src="images/car/12-card-parts.jpg" alt="IFFCO Tokio quote card with Zextra on" width="362">

| No. | Part | How it is made |
|---|---|---|
| 1 | Premium | Insurer price ₹9,827 + Zextra ₹300. Before GST |
| 2 | Crossed-out price | Price with this insurer's own CPA |
| 3 | Reduced by | 10,157 − 10,127 = ₹30 |
| 4 | Car Value (IDV) | Value this insurer used |
| 5 | Zextra Switch Cover | Price of the bundle |

### 6.1 How the list fills

<img src="images/car/10-quote-loader.jpg" alt="Loader while prices are fetched" width="305">

| Stage | What is shown |
|---|---|
| Waiting for the first price | Loader, with "6 of 18 insurers responded" when known |
| Prices still coming | "Fetching more quotes…" under the list |
| All insurers answered | The list is final |
| 60 seconds passed | "Some insurers didn't respond in time" |
| Three failed calls in a row | Prices stay, with a Retry card |

**Recommended** is the cheapest price on screen. It can change while prices arrive. Once the agent
uses that card, it stays on top until all prices are in. Insurers that refused the car are not
listed; they are only counted in the message shown when nobody gave a price.

Prices are valid until 11:59 PM the next day.

### 6.2 The three cover choices

| | Zextra | Insurer CPA | No CPA |
|---|---|---|---|
| What it is | CPA + RSA bundle | The insurer's own CPA | No personal accident cover |
| Card price | Insurer price + bundle | Price already includes CPA | Insurer price only |
| Text under the switch | Special Zextra Bundle (CPA + RSA) included | Insurer CPA included | CPA: Don't have Personal Accident cover |
| Owner Driver PA tick | Off | **On** | Off |

<img src="images/car/13-cover-status.jpg" alt="Switch and CPA line for the three choices" width="924">

**How to change it**

| Action | What opens |
|---|---|
| Turn Zextra **off**, or tap the pencil | "Remove Zextra Bundle?" sheet: choose Insurer CPA or No CPA, then Confirm |
| Turn Zextra **on** | "Bundle Information" popup: the agent confirms the bundle |
| Close the sheet or popup | Nothing changes |

<img src="images/car/15-cover-popups.jpg" alt="The Remove Zextra sheet and the Bundle Information popup" width="924">

After Confirm, new prices are fetched on the same screen.

### 6.3 Car value, Addons, Additional Cover

| Button | Text on it | Opens | Hidden for |
|---|---|---|---|
| Car Value (IDV) | "Auto · ₹…", or the chosen value | Set IDV | TP |
| Addons | "Select" or "3 Selected" | Add-ons | TP |
| Additional Cover | "Select" or "2 Selected" | Additional Cover | Never |

For TP only Additional Cover is left, because car value and add-ons belong to own damage:

<img src="images/car/22-tp-results.jpg" alt="Results for TP" width="305">

### 6.4 Other actions

| Action | What happens |
|---|---|
| Change variant | Popup "Variant changed". On "Re-calculate" the car is priced as a new customer, with a new CRN |
| Edit (bottom bar) | Back to the form. Car details are locked, and the CRN stays |
| Back from that edit | Changes are dropped and the results return |
| Sort by | Recommended, High to Low, Low to High |
| Compare | Up to 3. A fourth shows "You can compare up to 3 quotes at a time." |
| Share on a card | PDF of that quote |
| Share in the bottom bar | PDF of the ticked quotes. None ticked: "Select atleast 1 Insurer" |
| Feedback | 4 or 5 stars is saved as Positive, 3 or less as Negative |

**After Edit**, Car Details turns grey and cannot be changed:

<img src="images/car/27-edit-locked.jpg" alt="Form opened with Edit" width="305">

### 6.5 Buy Now

A sheet shows the plan, IDV, NCB, premium parts and Final Premium. Confirm opens the insurer's page.

<img src="images/car/24-buy-now.jpg" alt="Buy Now summary for Zuno" width="305">

Here 11,095 + 7,897 + GST 3,419 = **₹22,411**. The card showed ₹18,992, because the card is before GST.

| Blocked when | Message |
|---|---|
| No internet | You're offline. Connect to the internet to continue. |
| The insurer sent no link | The buy link for this insurer isn't available. Please refresh the quotes and try again. |

**In the code:** `MotorQuoteResultsScreen.kt`, `QuoteSummaryCard.kt`, `InsurerQuoteCard.kt`

---

## 7. Filter screen

### 7.1 Which groups appear

| Group | TP | OD | Comprehensive |
|---|---|---|---|
| Set IDV | No | Yes | Yes |
| Add-ons | No | Yes | Yes |
| Additional Cover: liability and passengers | Yes | No | Yes |
| Additional Cover: accessories | No | Yes | Yes |
| Discounts | No | Yes | Yes |

### 7.2 What each group has

The pictures show one change at a time, starting from No CPA with no filters.

**Set IDV.** Slider and number field, between the lowest and highest value the insurers allow. A
value outside is moved to the nearest limit. If it is not changed, the server picks the value.

<img src="images/car/16-idv.jpg" alt="Car value filter and its result" width="615">

| Future Generali | Car value | Card price |
|---|---|---|
| Before | ₹13,58,180 | ₹9,713 |
| After | ₹18,00,000 | **₹10,304** |

A higher car value means a higher own damage premium.

**Add-ons.** 17 add-ons and "Select All". Zero Depreciation also asks for the claim limit: 1, 2 or
Unlimited. It starts at 1 each time it is ticked. Pictures and sums are in
[9.5](#95-à-la-carte-pay-only-for-what-is-ticked) and [9.6](#96-buffet-pay-for-the-whole-plan).

**Additional Cover**

| Option | Who sees it | Limit |
|---|---|---|
| Mandatory Personal Accident Cover For Owner-Insured | Individual | |
| Employee Legal Liability | Company | |
| Legal Liability For Occupants | Both | |
| Personal Accident for Occupants | Both | No, ₹50,000, ₹1,00,000, ₹2,00,000 |
| Electrical and Non-Electrical Accessories | Both | ₹10,000 to ₹50,000 each |

<img src="images/car/19-additional-cover.jpg" alt="Additional Cover filter and its result" width="615">

SBI General: 9,710 + legal liability 350 + passenger cover 350 = **₹10,410**.

**Discounts.** Anti Theft Device, Garage Benefit, Pay As You Drive, automobile association member, and
Voluntary Excess (₹2,500 to ₹15,000). Pay As You Drive opens two more fields: odometer reading and
kilometres to insure. Turning it off clears both.

<img src="images/car/20-discount.jpg" alt="Discount filter and its result" width="615">

SBI General: ₹9,710 became **₹9,075**, which is ₹635 less. The card shows a discount of ₹793. The two
differ because the 20% NCB is taken after this discount: 793 less 20% is about 634.

### 7.3 Apply, Reset, Back

| Button | What it does |
|---|---|
| Apply | Saves the choices and **always** fetches new prices, even if nothing changed |
| Reset | Clears the choices on this screen. For TP, only Additional Cover. Nothing is final until Apply |
| Back or X | Drops the changes |

Apply is off while an accessory amount or a Pay As You Drive value is not valid.

**In the code:** `MotorQuoteFilterScreen.kt`, `MotorQuoteFilterModels.kt`, `NewCarViewModel.ApplyFilter`

---

## 8. What changes by itself

### 8.1 When the cover choice changes

| When I do this | The app also does this | Popup |
|---|---|---|
| Tap View Quote | Goes back to Zextra (Individual) or No CPA (Company), and unticks Owner Driver PA | No |
| Turn Zextra on | Unticks **RoadSide Assistance** and Owner Driver PA. Other add-ons stay | Yes |
| Choose Insurer CPA (Individual) | Ticks Owner Driver PA | Sheet |
| Choose No CPA | Unticks Owner Driver PA | Sheet |
| Choose Insurer CPA in **OD** | Asks for prices once with Insurer CPA, then the choice shows No CPA | Sheet |
| Switch Individual / Company on the form | Sets that owner's default choice and removes the cover the other owner cannot have | No |

**Example: ticking RSA while Zextra is on**

<img src="images/car/21-rsa-turns-zextra-off.jpg" alt="RSA ticked, then Zextra is off" width="672">

| No. | What happened |
|---|---|
| 1 | The agent ticked RoadSide Assistance and tapped Apply |
| 2 | Zextra turned off by itself, and the choice became No CPA |

RoadSide Assistance and Zextra never stay on together, because Zextra already includes it.

### 8.2 When filters are applied

| When I apply this | The app also does this |
|---|---|
| Owner Driver PA ticked (Individual, not OD) | Choice becomes **Insurer CPA** |
| Owner Driver PA unticked, and it was on before | Choice becomes **No CPA** |
| RoadSide Assistance ticked while on Zextra (Individual, OD or Comprehensive) | Zextra turns off and the choice becomes **No CPA**. RSA stays ticked |
| Both RSA and Owner Driver PA ticked | Choice becomes Insurer CPA |

None of these shows a popup.

### 8.3 Several changes in one Apply

All changes are used together; none is lost. Only the first step differs: if add-ons changed, they
are saved on the server first, then new prices are fetched.

### 8.4 If fetching the new prices fails

| What was changed | What happens to it |
|---|---|
| Cover choice (Zextra, Insurer CPA, No CPA) | Goes back to the earlier choice |
| RSA unticked by turning Zextra on | Ticked again, unless the server had already saved the change |
| Filters | Stay as chosen. Retry uses them |
| Insurer CPA in OD | Ends on No CPA either way |

---

## 9. How the price is calculated

> **Remember:** the big "Premium" on a card is **before GST**. The price with GST is "Final Premium",
> in the Buy Now sheet and in policy details.

The prices below are from the same car, on 30 Dec 2026. The app keeps the decimals and rounds only what
it shows, so a sum can differ by ₹1.

### 9.1 No CPA, no add-ons

**Rule:** show the insurer's price as it is.

```json
{
  "Insurer_Id": 17,
  "Premium_Breakup": { "net_premium": 9709.74, "service_tax": 1747.75, "final_premium": 11457 }
}
```

| SBI General | Amount |
|---|---|
| Card price (`net_premium`) | **₹9,710** |
| GST (`service_tax`) | ₹1,748 |
| Final Premium | ₹11,457 |

### 9.2 Insurer CPA

**Rule:** the app asks for CPA (`is_pa_od = yes`), and the insurer includes it in the price. The app
adds nothing.

<img src="images/car/14-cover-cards.jpg" alt="SBI General with Insurer CPA and with No CPA" width="672">

| No. | SBI General | Insurer CPA | No CPA |
|---|---|---|---|
| 1 | Card price | **₹10,035** | **₹9,710** |
| 2 | CPA, already inside the price | ₹325 | Not included |

### 9.3 Zextra

**Rule:** card price = insurer price + bundle price. The app does this addition.

```json
{
  "Insurer_Id": 7,
  "Premium_Breakup": {
    "net_premium": 9827,
    "service_tax": 1768.86,
    "final_premium": 11596,
    "rsa_cpa_bundle_breakup": { "bundle_net_premium": 300 }
  }
}
```

| IFFCO Tokio | Amount |
|---|---|
| Card price | 9,827 + 300 = **₹10,127** |
| Final Premium in policy details | ₹11,596 |
| Bundle, shown separately | ₹300 |

The bundle is **not** inside Net, GST or Final Premium in policy details. It has its own section there.

**"Reduced by ₹30 with Zextra"** compares the bundle with the insurer's own CPA price, which comes
from a separate [rates file](car-api-reference.md#38-motor_pb_ratesjson):

```text
Saving      = insurer's CPA 330 − bundle 300 = 30
Crossed out = card price 10,127 + 30         = 10,157
```

It is not shown when the bundle is not cheaper, or when the insurer is not in the rates file. SBI General
is not in that file, so its card shows only the price.

### 9.4 The three side by side

| IFFCO Tokio | No CPA | Insurer CPA | Zextra |
|---|---|---|---|
| Card price | ₹9,827 | ₹10,157 | ₹10,127 |
| Extra cover | None | CPA ₹330 | CPA + RSA ₹300 |
| Who adds the cover price | Nobody | Insurer | App |
| `is_pa_od` | no | yes | no |
| `is_bundle_cpa_rsa` | no | no | yes |

### 9.5 À la carte: pay only for what is ticked

**Rule:** add each ticked add-on that the insurer prices, then 18% GST on those add-ons.

Ticked: Zero Depreciation, Engine Protection, Consumables.

<img src="images/car/17-addons-alacarte.jpg" alt="Add-ons filter, Zuno card and IFFCO Tokio card" width="982">

```json
{
  "Insurer_Id": 46,
  "Addon_Mode": "ALACARTE",
  "Premium_Breakup": { "net_premium": 10206, "service_tax": 1837.08 },
  "Addon_List": {
    "addon_zero_dep_cover": 5699,
    "addon_engine_protector_cover": 1727,
    "addon_consumable_cover": 1250,
    "addon_key_lock_cover": 518
  }
}
```

| Zuno | Sum | Result |
|---|---|---|
| Add-ons (2) | 5,699 + 1,727 + 1,250 | 8,676 |
| Card price (1) | 10,206 + 8,676 | **₹18,882** |
| GST | 1,837 + 18% of 8,676 | ₹3,399 |
| Final Premium | 18,882 + 3,399 | **₹22,281** |

- Key Cover has a price but is not ticked, so it is not charged.
- **IFFCO Tokio** sells only Zero Depreciation here: 9,827 + 3,030 = **₹12,857**. The other two show "N/A"
  and add nothing. It looks cheapest, but it covers less.

### 9.6 Buffet: pay for the whole plan

**Rule:** find the plan closest to what is ticked, then pay for that whole plan. The closest plan is:

1. the one with the **most matching** add-ons;
2. if equal, the **cheapest**;
3. if still equal, the one with **fewer add-ons**.

The same three add-ons are ticked:

<img src="images/car/18-addons-buffet.jpg" alt="Future Generali, SBI General, and the extra add-ons popup" width="982">

**SBI General** has these plans, among others:

| Plan | Matches | Price | |
|---|---|---|---|
| Gold | 1 of 3 (Zero Depreciation) | ₹4,676 | |
| **GoldPlus** | **3 of 3** | **₹6,845** | Chosen: most matches |
| Titanium | 2 of 3 | ₹7,794 | Fewer matches |
| TitaniumPlus | 3 of 3 | ₹8,743 | Same matches, but costs more |

```json
{
  "Insurer_Id": 17,
  "Addon_Mode": "BUFFET",
  "Plan_List": [ {
    "Plan_Name": "GoldPlus", "Plan_Addon_Premium": 6844.73,
    "Plan_Addon_Breakup": {
      "addon_zero_dep_cover": 3796, "addon_engine_protector_cover": 949,
      "addon_consumable_cover": 1220, "addon_road_assist_cover": 130,
      "addon_key_lock_cover": 500, "addon_personal_belonging_loss_cover": 250 }
  } ]
}
```

| SBI General | Sum | Result |
|---|---|---|
| Card price (1) | 9,709.74 + 6,844.73 | **₹16,554** |
| GST | 1,747.75 + 18% of 6,844.73 | ₹2,980 |
| Final Premium | 16,554 + 2,980 | **₹19,534** |

The plan also has RoadSide Assistance, Key Cover and Loss of Personal Belonging. They were not ticked,
so the card shows **+3**. Tapping it opens "Extra Add-ons Included".

**Future Generali:** plan ZD-CN-E has exactly the three ticked add-ons for ₹4,754, so the card price is
9,713 + 4,754 = **₹14,467**, with no extras.

The app uses `Plan_Addon_Premium` for the plan price. It never adds up the single add-on prices.

### 9.7 Special cases

| Case | Result |
|---|---|
| Nothing ticked | The insurer's own price, for both types |
| TP | Add-ons are never added |
| Buffet, nothing matches | The cheapest plan is used. If it costs ₹0, the price does not change |
| À la carte, no ticked add-on is sold | Price does not change, rows show "N/A" |
| Decimals | Added first, rounded at the end |
| Insurer is neither type | No add-on price is added by the app |

### 9.8 Order of the list

Prices are worked out again each time new answers arrive. The cheapest **shown** price is Recommended,
so the order can change after ticking add-ons or switching Zextra.

### 9.9 Who calculates what

| By the server or insurer | By the app |
|---|---|
| Base premium, OD, TP, NCB discount | Adding ticked add-ons and their GST |
| Insurer CPA | Adding the Zextra bundle to the card |
| GST on the base premium | Choosing the buffet plan |
| Additional covers and discounts | "Reduced by …" saving |
| Bundle price, IDV range | New NCB, Recommended, sorting |

**In the code:** `AlacartePricing.kt`, `BuffetPricing.kt`, `MotorQuote.effectivePremium`, `InsurerCpaRates.saving`

---

## 10. Policy details and Compare

### 10.1 Policy details

<img src="images/car/23-policy-details.jpg" alt="Policy details for Future Generali with Zextra on" width="953">

| No. | Part | Future Generali, Zextra on |
|---|---|---|
| 1 | Net Insurance Premium | ₹9,714 |
| 2 | GST | ₹1,748 |
| 3 | Final Premium | 9,714 + 1,748 = **₹11,462** |
| 4 | Bundle Details | ₹300, not inside the Final Premium |

The card for this quote shows ₹10,013: 9,713 + 300. The ₹1 difference from box 1 is only rounding.

| Section | Contains |
|---|---|
| Section I | Basic third party premium, kit, TPPD discount |
| Section II | Legal liability to occupants, paid driver, employee |
| Section III | Personal accident cover. Insurer CPA appears here |
| Section IV | Own damage, NCB, discounts, accessories **and add-ons** |
| Net Insurance Premium | Final Premium minus GST |
| Taxes | GST |
| Final Premium | The price to pay the insurer |
| Bundle Details | Zextra, on top of the Final Premium |

For TP, Section IV shows "N/A", and IDV and NCB are hidden. For an individual on No CPA who is not on
OD, a note says the customer already has a PA cover of 15 lakhs or no valid driving license.

### 10.2 Compare

<img src="images/car/25-compare.jpg" alt="Compare Zuno and HDFC ERGO" width="305">

HDFC ERGO: 4,523 (A) + 7,897 (B) + 7,174 (C) + 3,527 (D) = **₹23,121**, the price on its blue button.

Up to 3 insurers side by side: Own Damage (A), Third Party (B), Addon Details (C) and GST (D). Add-ons
are a separate section here, while policy details keeps them inside Section IV. A missing amount shows
"N/A". The PDF can be downloaded or shared.

---

## 11. Case finder

| If I do this | I see this | Because |
|---|---|---|
| Enter a car registered last year | OD is selected | The car is under 3 years old |
| Choose TP | Claim and NCB disappear | NCB is an own damage discount |
| Choose OD and existing policy No | TP insurer still shows | OD needs a separate TP policy |
| Pick an expiry 100 days ago | Claim and NCB disappear | Over 90 days, NCB is lost |
| Set claim to Yes with 35% NCB | New NCB is N/A | A claim loses the bonus |
| Choose previous NCB 50% | New NCB is 50% | It is the highest level |
| Choose New Car | No existing policy part | There is no earlier policy |
| Open results as Company | No CPA is selected | CPA is for an individual owner |
| Open results for TP | Only Additional Cover shows | IDV and add-ons are own damage |
| Compare a card with Buy Now | Buy Now is higher | The card is before GST |
| Turn Zextra on | RSA is unticked | The bundle already has RSA |
| Tick RSA while on Zextra | Zextra turns off, No CPA | The two never stay together |
| Tick Owner Driver PA and Apply | Insurer CPA is selected | They are the same cover |
| Untick Owner Driver PA and Apply | No CPA is selected | The cover was removed |
| Choose Insurer CPA in OD | Choice returns to No CPA | It is sent only once for OD |
| Tick an add-on that shows N/A | The price does not change | The insurer does not sell it |
| Tick one add-on and see "+3" | Three more are included | The insurer sells fixed plans |
| Tick more add-ons on a buffet insurer | The plan name changes | Another plan is now closer |
| Apply without changing anything | Prices load again | Apply always asks again |
| Change the variant | The CRN changes | It is priced as a new customer |
| Edit from the results | Car details are locked | The CRN belongs to this car |
| Tap View Quote after an edit | Zextra is selected again | Every new search starts on the default |
| Tick a fourth quote | A message, and no tick | Compare holds 3 |
| Turn Zextra on and see no "Reduced by" | Only the price shows | The bundle is not cheaper, or the rate is not known |

## 12. When something goes wrong

| Problem | Title | What to do |
|---|---|---|
| No internet | No internet connection | On the results, prices load again by themselves once online |
| Server took too long | Server is taking too long | Try again |
| Server down | Server not responding | Try again in a few minutes |
| Lookup session expired | Request not authorised | Trying again does not help; a new session is needed |
| Server refused the details | The server's own title | Read the message and correct the form |
| No insurer gave a price | "none of the … insurers could quote this vehicle." | Change the policy type or details |
| App was closed for long | Your quotes have expired. Please fetch them again. | The form opens; tap View Quote |

A failed re-quote never shows sample prices. The choices stay, and Retry uses them.

## 13. Open points

| # | Point | Who decides |
|---|---|---|
| 1 | In "Remove Zextra Bundle?", the Insurer CPA choice reads "**Already have** Personal Accident (CPA) cover", but it **adds** the insurer's CPA. This can mislead an agent | Business |
| 2 | A **company** can still turn Zextra on or choose Insurer CPA. The request always sends "no" for both, so the text on screen may not match the price | Business |
| 3 | In OD, the prices were asked with Insurer CPA but the screen then shows No CPA. The prices are not fetched again | Business |
| 4 | New NCB is worked out in the app, and the rule is still being discussed | Business |
| 5 | If a policy is edited to TP after setting IDV, add-ons or accessories, those old values are still sent | Backend: are they ignored for TP? |
| 6 | With claim = Yes, the NCB percent is still sent | Backend: is it ignored? |
| 7 | When a car is not found, the message says to enter details manually, but that screen has only Try again and close | App |
| 8 | Earnings are not in the quote APIs, so the earnings part of the card stays hidden | Backend |
| 9 | The search can return an expiry date far in the future (03-Jul-2028 here, exactly 3 years after a new car's first policy). It looks like the end date of the 3-year third party cover. The server then says it is too early, until the agent corrects the date | Backend: which date should come? |
| 10 | A card listing the insurers that refused, with reasons, is built but no screen shows it | Business |

**What was checked how**

| Checked on the phone | Checked only in the code |
|---|---|
| Car number search, form, TP / OD / Comprehensive fields | New car, and a used car without a number |
| Results for Comprehensive and TP | Results for OD |
| Zextra, Insurer CPA, No CPA | Company as the owner |
| IDV, add-ons, additional cover, discount, RSA rule | What happens when fetching prices fails |
| Policy details, Compare, Buy Now summary | The insurer's page after Buy Now |
