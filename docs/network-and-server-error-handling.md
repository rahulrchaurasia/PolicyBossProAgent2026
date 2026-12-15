# Network and server-error handling — context for AI agents

You are working on **PolicyBoss Pro Agent**, an Android app (Kotlin, Jetpack Compose, Hilt, MVVM with `StateFlow`). The app cannot work without the network.
This document explains how the app handles **no internet** and **server not responding**. It covers both the app as a whole and the motor (car) insurance **quote results** screen.
Read it before changing anything in this area, and keep to the rules below.

Commit that introduced this: `8ce3136` on `feature/vehicle-quote-display`.

---

## 1. Hard rules (do not break these)

1. **Real data only.** Never show dummy or sample quotes at runtime, in debug or release builds.
   - `MotorQuoteDefaults.generateDefaultQuotes()` may be used **only** in `@Preview` functions and unit tests.
   - `AppConfig.USE_DUMMY_DATA` must **not** be used to fill quote lists.
2. **Offline is shown in one place, app-wide:** the connectivity banner in `AppRoot`.
   - Screens do not open their own "no internet" dialog.
   - Do not add an automatic popup dialog for offline. It blocks the screen and keeps popping up on a weak signal.
3. **Server errors are handled by each screen,** never in the app-wide banner. Each screen shows its own message and Retry.
4. **Never clear real quotes** because of a network or server failure. Quotes stay valid until their "valid upto" time.
5. **Network failures retry on their own when the connection returns.**
   - This applies to `ErrorKind.NO_INTERNET` and `TIMEOUT`.
   - **Server failures never auto-retry** (`SERVER_UNAVAILABLE`, 5xx). The user taps Retry or pulls down, so a struggling server isn't hammered.
6. **All error text comes from one place:**
   - network and server text: `core/network/ErrorMessages.kt`;
   - quote-flow text: `feature/carInsurance/model/MotorQuoteMessages.kt`.
   - Never show a raw exception message.

---

## 2. Building blocks (already in the codebase)

| Piece | File | Role |
|---|---|---|
| `ConnectivityObserver` | `core/network/ConnectivityObserver.kt` | `isConnected: Flow<Boolean>` (a live signal of whether the internet is validated) and `isCurrentlyConnected()` (a one-off check). |
| `NetworkConnectivityObserver` | `core/network/NetworkConnectivityObserver.kt` | Singleton implementation based on `ConnectivityManager`, provided in `core/di/NetworkModule.kt`. |
| `ErrorKind` | `core/network/ErrorMessages.kt` | `SERVER_UNAVAILABLE`, `TIMEOUT`, `NO_INTERNET`, `ACCESS_DENIED`, `REQUEST_REJECTED`, `BAD_RESPONSE`, `VALIDATION`, `UNKNOWN`. Each kind carries `isRetryable`. |
| `ErrorMessages` / `AppError` | `core/network/ErrorMessages.kt` | Turns HTTP codes and exceptions into an `AppError(kind, message, title, code)`. Use `ErrorMessages.forThrowable(e)` and `ErrorMessages.forHttpCode(code)`. |

---

## 3. App-wide offline banner

**Files**
- `ui/components/offline/ConnectivityBanner.kt` (new)
- `root/RootViewModel.kt`
- `MainActivity.kt`
- `navigation/AppRoot.kt`

**How it works**
- `RootViewModel.isOnline: StateFlow<Boolean>` comes from `ConnectivityObserver.isConnected`.
  - Going **offline** is debounced by 1.5 s, so a Wi-Fi → mobile data switch doesn't flash the banner.
  - Coming back **online** is reported at once.
  - The constructor parameter is `ConnectivityObserver? = null`. When it's null (in tests), the app counts as always online.
- `MainActivity` collects `isOnline` and passes it to `AppRoot(isOnline = …)`.
- `AppRoot` is laid out as `Column { ConnectivityBanner; Box(weight 1f) { Scaffold + NavHost } }`.
  - The banner pushes every screen down; it does not overlap them.
  - While the banner is visible, the content `Box` applies `consumeWindowInsets(WindowInsets.statusBars)`. Screens using `statusBarsPadding()`, `windowInsetsPadding` or Scaffold insets therefore don't pad the top twice.
- `rememberConnectivityBannerState(isOnline)` produces one of three states:
  - `OFFLINE`: red, "No internet connection";
  - `BACK_ONLINE`: green, "Back online", shown for 2 s, and only if the app was offline first;
  - `HIDDEN`.
- `LocalStatusBarCoveredByBanner` is a CompositionLocal set by `AppRoot` while the banner shows.
  - Use `statusBarTopPadding()` instead of `WindowInsets.statusBars.asPaddingValues().calculateTopPadding()`; the raw value ignores the banner and leaves a gap.
  - These already use it: `CollapsingScaffold`, `HomeScreen`, `HomeLoaderScreen`, `MenuScreen`, `NewCarScreen`, `MotorQuoteResultsScreen`. The last one also zeroes the display-cutout padding while the banner shows.
  - **Any new screen that reads the status-bar height must use `statusBarTopPadding()`.**

---

## 4. Dummy data removed

These runtime fallbacks are gone:

| Where | Behaviour now |
|---|---|
| `CarInsuranceRepository.getCarQuotes` | Returns `Resource.Error` (`buildDevFallbackResponse` was deleted). |
| `CarQuoteResponse.toDomainQuotes()` | Returns an empty list when there are no quotes. |
| `NewCarUiState.displayQuotes` | Returns `quotes` only. |
| `NewCarViewModel.ensureQuotesLoaded()` | With no real quotes, shows the snackbar `QUOTES_EXPIRED` and navigates back to the form. It never creates quotes. |
| `HomeViewModel` / `LeadViewModel` | The offline check now also runs in debug builds. Before, `!USE_DUMMY_DATA &&` skipped it. |

---

## 5. Quote results screen (`MotorQuoteResultsScreen`)

### 5.1 State (in `NewCarUiState`)
- `isOnline: Boolean`: the device's connectivity, kept up to date by `NewCarViewModel`.
- `isQuoteRefreshFailed`: an in-place re-quote failed before any plan came back, so the quote list is empty. This already existed.
- `isQuotePollingStopped` (new):
  - means `premiumPollStatus == STOPPED_ON_ERROR && quotes.isNotEmpty()`;
  - in other words, polling stopped (lost network or server errors) after real plans were already shown.

### 5.2 How quotes are fetched (for context)
`PremiumQuoteBundle` runs three calls in order:
1. `premium_initiate` returns the search reference.
2. `premium_summary` returns progress.
3. `premium_list_db` is polled through `CarInsuranceRepository.pollPremiumQuotes`. Polling stops on `COMPLETE`, on `TIMED_OUT` (60 s), or after 3 failures in a row (`STOPPED_ON_ERROR`).

Every change made on the results screen (IDV, add-ons, CPA, variant, filters) re-quotes **in place** through `runPremiumQuoteBundle(trigger)`. This empties the list until the first answer arrives.

### 5.3 Scenario 1: no quotes yet, and the fetch fails
A placeholder card replaces the list: `QuoteRefreshErrorCard`, which now changes by `ErrorKind`. The summary row stays at 0 / ₹0. No quote cards are drawn.

- **`NO_INTERNET`**
  - Title "You're offline" (`MotorQuoteMessages.TITLE_OFFLINE`), with a red wifi-off icon.
  - Text: "Your selections are saved. Quotes load as soon as you're back online."
  - A Retry button is also shown.
  - Re-runs **on its own** when the network returns.
- **`SERVER_UNAVAILABLE` / `TIMEOUT` / `BAD_RESPONSE`**
  - The server's own title and message, with an **amber** cloud-off icon (it's a problem on our side, not the phone).
  - Retry button, the hint "or pull down to retry", and the error code line.
  - **No** automatic retry.
- **`REQUEST_REJECTED` / `VALIDATION`**: no Retry; the agent changes their selections. This is unchanged.

### 5.4 Scenario 2: quotes already shown, then the network drops or the server stops answering
- The real plans stay on screen.
- `QuotePollingStoppedCard` (new file in `ui/carQuoteResult/component/`) appears below the list when either:
  - `isQuotePollingStopped`, or
  - polling is still running while `!isOnline`.
- **Offline:** pause icon and "Paused while you're offline…", with no button. Polling resumes on its own on reconnect.
- **Online but the server stopped answering:** "Some insurers didn't respond. Tap Retry to check again.", with a Retry button.
- Resuming (`resumePremiumPolling()`):
  - polls `premium_list_db` again for the **same search reference**, with no new `premium_initiate`, so the CRN and search stay the same;
  - merges each answer into the plans already shown with `PremiumQuoteList.mergedWith`, so no card disappears;
  - if it fails again, the status goes back to `STOPPED_ON_ERROR` and the card returns. A snackbar shows the error, but only when online.

### 5.5 Pull to refresh
- The LazyColumn uses `Modifier.pullToRefresh` from Material3 1.4, with `PullToRefreshDefaults.Indicator`.
- It is **enabled only** when `isQuoteRefreshFailed || isQuotePollingStopped`. A healthy list has nothing to refresh.
- It sends `NewCarAction.OnPullToRefreshQuotes`, which retries the failed re-quote or resumes polling.

### 5.6 Blocking actions while offline
- `blockIfOffline()` in `NewCarViewModel` checks `connectivityObserver.isCurrentlyConnected()`, falling back to `state.isOnline`.
- When offline it shows the snackbar `OFFLINE_ACTION_BLOCKED` ("You're offline. Connect to the internet to continue.") and stops the action.
- It guards:
  - `OnBuyNowClick` and `OnConfirmBuyNow` (they open the insurer's web page);
  - `OnRetryQuoteRefresh`, `OnRetryQuotePolling` and `OnPullToRefreshQuotes`.
- Share and Policy Details are **not** blocked: they create local PDFs and show data already loaded.

### 5.7 ViewModel wiring (`NewCarViewModel`)
- New constructor parameter `connectivityObserver: ConnectivityObserver?`, injected by Hilt.
- Test constructors:
  - `NewCarViewModel(repository)`: no observer, always online;
  - `NewCarViewModel(repository, connectivityObserver)`.
- The `init` block that collects `isConnected` is **the last thing in the class body**. The first value is handled immediately, so every property it touches must already be initialised. Do not move it up.
- `onConnectivityChanged(connected)`:
  - going offline only updates `isOnline`;
  - coming back online:
    - if `isQuoteRefreshFailed` and the error kind is `NO_INTERNET` or `TIMEOUT`, it calls `retryQuoteRefresh()`;
    - otherwise, if `isQuotePollingStopped`, it calls `resumePremiumPolling()`;
    - server-error kinds are deliberately left alone.
- New actions in `NewCarAction`: `OnRetryQuotePolling` and `OnPullToRefreshQuotes`.
- New messages in `MotorQuoteMessages`:
  - `TITLE_OFFLINE`, `OFFLINE_AUTO_RETRY`, `OFFLINE_ACTION_BLOCKED`;
  - `PULL_TO_RETRY_HINT`, `POLLING_PAUSED_OFFLINE`, `POLLING_STOPPED_SERVER`.

---

## 6. Decision table

| Situation | What the user sees | Retry |
|---|---|---|
| Device offline, any screen | Red banner at the top | n/a |
| Connection returns | Green "Back online" for 2 s | n/a |
| No quotes, no internet | "You're offline" placeholder | Automatic on reconnect, plus a button |
| No quotes, server down or timeout | Server-message placeholder, error code | Button or pull down only |
| Quotes shown, network lost | Plans kept, "Paused…" card | Automatic on reconnect |
| Quotes shown, server stopped answering | Plans kept, "Some insurers didn't respond" card | Button or pull down |
| Buy Now or Retry tapped offline | Snackbar "Connect to the internet to continue" | — |
| Process death, no quotes in memory | Snackbar "quotes expired", back to the form | — |

---

## 7. Tests

- `app/src/test/.../carInsurance/OfflineQuoteHandlingTest.kt` covers:
  - polling resumes on reconnect with plans kept and merged;
  - Retry on the polling card;
  - a `NO_INTERNET` re-quote is retried automatically on reconnect;
  - a server failure is **not** retried automatically;
  - pull to refresh works only on failure;
  - Buy Now and Retry are blocked offline.
  - It uses a `FakeConnectivity` that wraps a `MutableStateFlow<Boolean>`.
- Tests that need a quote list call `vm.seedDemoQuotes()` from `CarInsuranceTestFakes.kt`. Do **not** rely on `ensureQuotesLoaded()` to create quotes.
- Run them with `./gradlew :app:testDebugUnitTest`. At commit `8ce3136` all 525 tests pass.

---

## 8. Extending this to another screen (recommended way)

1. Do **not** add a new offline dialog or banner. The `AppRoot` banner already covers offline.
2. Inject `ConnectivityObserver` into the screen's ViewModel and keep an `isOnline` field in its UI state.
3. On failure, map the error with `ErrorMessages.forThrowable` / `forHttpCode` and keep the `AppError` (with its `kind`) in state.
4. With no data, show a placeholder that depends on `kind`:
   - offline copy for `NO_INTERNET`;
   - server copy, Retry and pull-to-retry for server kinds.
   - Never show sample data.
5. With data already shown, keep it, and report the failure with an inline card or a snackbar.
6. On the offline → online change, retry automatically **only** for `NO_INTERNET` and `TIMEOUT`.
7. Guard actions that need the network (opening URLs, submitting) with an offline check and a snackbar.
8. Read the status-bar height with `statusBarTopPadding()`.
9. Add unit tests with a fake `ConnectivityObserver`.

## 9. Known open points

- Home and Leads still have their own offline UI (`NoInternetContent` / `OfflineBanner`), so they show it as well as the app-wide banner. Removing the duplicates is a possible cleanup.
- `QuoteLoadingScreen` (the loader shown on the first Get Quotes) keeps its own error and Retry. Auto-retry on reconnect was not added there.
- `QuoteVariantRequoteTest` once failed with "Dispatchers.Main was accessed…" and then passed on 3 fresh runs. It looks like an existing intermittent test failure; the cause hasn't been confirmed.
