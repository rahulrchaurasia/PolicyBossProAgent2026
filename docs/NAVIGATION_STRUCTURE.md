# PolicyBoss Pro — Navigation Structure

> How the app's screens are organised: Root graph → Auth / Main graph → Tab graphs → Screens.
> Built on **Jetpack Navigation Compose, type-safe routes** (`@Serializable` objects/classes, no string routes).

---

## 1. The big picture (one diagram)

```
MainActivity
 └── RootViewModel ──► decides startDestination (Splash / AuthGraph / MainGraph)
 └── AppRoot (Scaffold + BottomBar + Snackbar + Back handling)
      └── NavHost  ◄── ROOT GRAPH (one NavHost, one NavController for the whole app)
           │
           ├── Dest.CustomSplash                      (single screen)
           │
           ├── Dest.AuthGraph      ── authGraph()      (nested graph: logged-out flow)
           │     ├── Welcome  (onboarding pager)   ◄ default start
           │     ├── Login
           │     ├── Register
           │     ├── VerifyAccount(fullName, mobile, source, loginInput, ssId)
           │     ├── WelcomeSyncContact            ◄ start if logged in but sync not done
           │     ├── SyncContact
           │     └── SyncContactProcess  ──► navigateToHome() → MainGraph
           │
           └── Dest.MainGraph      ── mainGraph()      (nested graph: logged-in app)
                 │   startDestination = HomeGraph
                 │
                 ├── Dest.HomeGraph      ── homeGraph()      TAB 1 "Home"
                 │     ├── Home                 ◄ tab root (bottom bar visible)
                 │     ├── Menu
                 │     ├── Profile → EditPersonalInfo
                 │     ├── CommonWebView(url, title)
                 │     ├── SyncContact → SyncContactProcess
                 │     └── Car insurance flow
                 │           NewCarInsurance(entryMode, carNumber)
                 │             → CarQuoteLoading
                 │             → MotorQuoteResults
                 │                 ├── EditCarDetails → CarQuoteLoading
                 │                 ├── MotorQuoteFilter
                 │                 └── MotorPolicyDetail
                 │
                 ├── Dest.ClaimGraph     ── leadGraph()      TAB 2 "Leads"
                 │     ├── Leads                ◄ tab root
                 │     └── LeadDetails(leadId)
                 │
                 ├── Dest.DashboardGraph ── dashboardGraph() TAB 3 "Dashboard"
                 │     └── Dashboard            ◄ tab root
                 │
                 ├── Dest.SalesGraph     ── salesGraph()     TAB 4 "Sales"
                 │     ├── Sales                ◄ tab root
                 │     ├── SalesFilter
                 │     └── PolicyDetails(policyId)
                 │
                 └── Dest.VaultGraph     ── growGraph()      TAB 5 "Grow"
                       └── Grow                 ◄ tab root
```

**Three levels, remember them like this:**

| Level | What it is | Examples | Purpose |
|---|---|---|---|
| **Root graph** | The `NavHost` itself | `NavHost` in `AppRoot` | Holds everything; one per app |
| **Flow graphs** | `navigation<Dest.X>{}` directly under root | `AuthGraph`, `MainGraph` | Switch between *logged-out* and *logged-in* worlds |
| **Tab / feature graphs** | `navigation<Dest.X>{}` inside `MainGraph` | `HomeGraph`, `ClaimGraph`, `SalesGraph`… | One per bottom tab; owns its screens & back stack |
| **Destination** | `composable<Dest.X>{}` | `Home`, `Login`, `LeadDetails` | One screen |

---

## 2. Files and responsibilities

| File | Role |
|---|---|
| `MainActivity.kt` | Entry point. Splash screen, edge-to-edge, gets `RootViewModel`, creates the `NavController`, calls `AppRoot`. |
| `root/RootViewModel.kt` | Reads login/sync state from DataStore and decides the **start destination**. |
| `navigation/AppRoot.kt` | The app shell: `Scaffold` + bottom bar + snackbar + back handler + the **`NavHost` (root graph)**. |
| `navigation/Dest.kt` | **Every route** in the app (`sealed class Dest`). Graph IDs and screen IDs. |
| `navigation/AppNavigator.kt` | Wrapper around `NavController`. The **only** thing screens use to navigate. |
| `navigation/graphs/AuthGraph.kt` | `authGraph()` — logged-out flow. |
| `navigation/graphs/MainGraph.kt` | `mainGraph()` — just plugs in the 5 tab graphs. |
| `feature/home/graph/HomeGraph.kt` | `homeGraph()` — Home tab + Profile, Menu, Car insurance flow, WebView. |
| `feature/lead/navigation/LeadGraph.kt` | `leadGraph()` — Leads tab. |
| `feature/dashboard/navigation/DashboardGraph.kt` | `dashboardGraph()` — Dashboard tab. |
| `feature/sales/navigation/SalesGraph.kt` | `salesGraph()` — Sales tab. |
| `feature/grow/navigation/GrowGraph.kt` | `growGraph()` — Grow tab. |
| `navigation/NavDestinationExt.kt` | `isInGraph()` — "is this screen inside graph X?" (used for tab highlight). |
| `mainScreen/customBottomNavBar/CustomBottomNavigationBar.kt` | Bottom bar UI + `BottomNavItem`. |
| `core/LocalNavController.kt` | CompositionLocal that exposes the `NavController` to the tree. |
| `anim/NavigationAnimations.kt` | Shared enter/exit transitions (slide / fade). |

---

## 3. Startup: how MainActivity decides where to go

```
App launch
   │
   ▼
installSplashScreen()  ── system splash stays while RootViewModel.isLoading == true
   │
   ▼
RootViewModel.checkSession()  (reads AppDataManager)
   │
   ├── not logged in                 → startDestination = CustomSplash
   │                                    authStartDestination = Welcome
   ├── logged in, contact sync NOT done → startDestination = AuthGraph
   │                                    authStartDestination = WelcomeSyncContact
   └── logged in, sync done          → startDestination = MainGraph  (lands on Home)
   │
   ▼
uiState.startDestination != null  → render PolicyBossTheme { AppRoot(...) }
```

Key points in `MainActivity`:

1. **`setKeepOnScreenCondition { uiState.isLoading }`** – the system splash is held until we know the start destination, so the user never sees a wrong first screen.
2. **`uiState.startDestination?.let { … }`** – `NavHost` is only composed once the start destination is known. `NavHost`'s start destination cannot be changed later, so it must be correct the first time.
3. **`rememberNavController()`** – the single `NavHostController` for the whole app.
4. **`CompositionLocalProvider(LocalNavController provides navController)`** – puts the controller in the Compose tree (rarely needed; prefer `AppNavigator`).
5. **`EXTRA_START_DESTINATION` intent extra** – lets an external caller (e.g. notification / another Activity) open a specific screen. Today only `DEST_SYNC_CONTACT` is handled: `AppRoot` runs a `LaunchedEffect` that calls `navigateTo(Dest.SyncContact)`.

After startup, the user moves between flows like this:

```
CustomSplash ──(timeout)──► AuthGraph            (Splash popped)
AuthGraph … SyncContactProcess ──navigateToHome()──► MainGraph   (whole back stack cleared: popUpTo(0))
MainGraph … Menu → Logout ──navigateToLoginAfterLogout()──► Login (MainGraph popped)
```

---

## 4. AppRoot — the app shell

`AppRoot` is composed once and wraps every screen. It does five jobs:

```
AppRoot
 ├── appNavigator = remember { AppNavigator(navController) }
 ├── CompositionLocalProvider(LocalAppSnackbar, LocalHomeTourRegistry)
 └── Box
      ├── Scaffold
      │    ├── snackbarHost  = global SnackbarHost
      │    ├── bottomBar     = CustomBottomNavigationBar  (only on tab roots)
      │    └── content       = NavHost(startDestination) {
      │                           composable<CustomSplash>
      │                           authGraph(...)
      │                           mainGraph(..., padding)
      │                        }
      └── SpotlightCoachMarkOverlay (Home tour, on top of everything)
```

### 4.1 Bottom bar — when is it shown?

`bottomNavItems` is the single source of truth for the 5 tabs:

| Tab | `graphDestination` (where to go) | `rootScreen` (when to show bar) |
|---|---|---|
| Home | `Dest.HomeGraph` | `Dest.Home` |
| Leads | `Dest.ClaimGraph` | `Dest.Leads` |
| Dashboard | `Dest.DashboardGraph` | `Dest.Dashboard` |
| Sales | `Dest.SalesGraph` | `Dest.Sales` |
| Grow | `Dest.VaultGraph` | `Dest.Grow` |

- **Visible** only when the current screen *is exactly* one of the `rootScreen`s (leaf match).
  On `Profile`, `LeadDetails`, `MotorQuoteResults`… the bar is hidden.
- **Selected tab** is decided by `isInGraph(graphDestination)` → walks the destination's `hierarchy`, so a screen deep inside `SalesGraph` still highlights "Sales".
- **Tab click** → `appNavigator.navigateToTab(graphDestination)`.

### 4.2 Back button

| Where you are | Back does |
|---|---|
| `Home` (tab root) | Shows **Exit App** dialog |
| Root of another tab (`Leads`, `Dashboard`, `Sales`, `Grow`) | Goes to **Home tab** |
| Any inner screen | Normal pop (handled by NavHost) |

The `BackHandler` is only *enabled* on tab roots, so inner screens keep default behaviour.

### 4.3 `padding`

The `Scaffold` padding (space for the bottom bar) is passed `AppRoot → mainGraph → each tab graph → screen`, so tab screens don't draw under the bar. Auth screens don't need it.

---

## 5. NavHost / NavController / AppNavigator — who does what

```
NavHost            = the container that SHOWS the current screen and owns the graph
NavHostController  = the ENGINE (back stack, navigate, pop, saved state)
AppNavigator       = OUR WRAPPER around the engine — the only API screens/graphs use
```

**Why AppNavigator?**

- One place for all navigation rules (popUpTo, singleTop, save/restore state).
- Screens never touch `NavController` → no "wrong controller / wrong back stack" crashes.
- Screens stay testable: they receive lambdas (`onBack`, `onNavigateToX`), graphs call `AppNavigator`.

**Rule:** if a screen needs a new navigation capability, **add a small method to `AppNavigator`** — never pass the raw `NavController` down.

### 5.1 AppNavigator API

| Group | Method | What it does |
|---|---|---|
| Basic | `navigateTo(dest)` / `navigateTo(dest) { options }` | Push a screen (optionally with `popUpTo`, `launchSingleTop`…) |
| | `navigateBack()` | `popBackStack()` |
| Tabs | `navigateToTab(graph)` | `popUpTo<MainGraph>{ saveState }` + `launchSingleTop` + `restoreState` → each tab keeps its own history |
| Stack | `popBackToRoute(dest, inclusive)` | Pop until `dest` |
| | `safePopBackToRoute(dest, inclusive, fallback)` | Same, with fallback if `dest` isn't in the stack |
| | `popBackToHome()` | Jump straight back to `Home` in one transaction (no flashing screens) |
| | `popBackToNewCar()` | Back to the car form, or open it if missing |
| Flows | `navigateToWelcome()` | Splash → Welcome |
| | `navigateToLogin()` / `navigateToRegister()` / `navigateToWelcomeSyncContact()` | Auth helpers |
| | `navigateToHome()` / `navigateToMainAndClear()` | Go to `MainGraph`, **clear everything** (`popUpTo(0)`) |
| | `navigateToLoginAndClear()` | Go to Login, clear everything |
| | `navigateToLoginAfterLogout()` | Go to Login, pop the whole `MainGraph` |
| | `navigateBackToMainGraph()` | Close a sub-flow, return to MainGraph state |
| UI state | `currentDestination()` / `currentRouteAsState()` | Observe the current screen (used by bottom bar & back handler) |
| Scoping | `getBackStackEntry<T>()` / `findBackStackEntryOrNull<T>()` | Get a parent entry to **share a ViewModel** |

### 5.2 How tab switching keeps state

```
navigateToTab(Dest.SalesGraph):
  1. popUpTo<MainGraph> { saveState = true }   → save current tab's stack, pop to MainGraph
  2. launchSingleTop = true                      → no duplicate if already there
  3. restoreState = true                         → bring back Sales' saved stack (e.g. SalesFilter)
```

That is why every tab is its own `navigation<>{}` graph — the graph is the unit whose stack is saved/restored.

---

## 6. Dest.kt — how routes are defined

```kotlin
@Serializable sealed class Dest {
    // Graph IDs          → data object  (AuthGraph, MainGraph, HomeGraph, ClaimGraph, …)
    // Screens, no args   → data object  (Home, Login, Profile, …)
    // Screens with args  → data class   (VerifyAccount(...), LeadDetails(leadId), NewCarInsurance(...))
}
```

- Navigate: `appNavigator.navigateTo(Dest.LeadDetails(leadId = id))`
- Read args in the graph: `val args = backStackEntry.toRoute<Dest.LeadDetails>()`
- Register a screen: `composable<Dest.LeadDetails> { … }`
- Register a graph: `navigation<Dest.SalesGraph>(startDestination = Dest.Sales) { … }`

> Naming note: some graph names are historical — `ClaimGraph` is the **Leads** tab and `VaultGraph` is the **Grow** tab. `PrivilegeGraph` and `MainScreen` exist in `Dest` but are not used in any graph right now.

---

## 7. ViewModel scoping across screens

Screens in one flow often share a ViewModel. We scope it to a **parent back stack entry**:

| Flow | Owner entry | Shared ViewModel | Screens |
|---|---|---|---|
| Leads | `getBackStackEntry<Dest.ClaimGraph>()` | `LeadViewModel` | `Leads`, `LeadDetails` |
| Sales | `getBackStackEntry<Dest.SalesGraph>()` | `SalesViewModel` | `Sales`, `SalesFilter` |
| Car insurance | `findBackStackEntryOrNull<Dest.NewCarInsurance>()` (fallback: own entry) | `NewCarViewModel` | `NewCarInsurance`, `CarQuoteLoading`, `MotorQuoteResults`, `EditCarDetails`, `MotorQuoteFilter`, `MotorPolicyDetail` |
| Others | own entry (`hiltViewModel()`) | per screen | `Dashboard`, `Grow`, `PolicyDetails`, … |

```kotlin
composable<Dest.SalesFilter> {
    val parentEntry = remember(it) { appNavigator.getBackStackEntry<Dest.SalesGraph>() }
    val viewModel: SalesViewModel = hiltViewModel(parentEntry)   // same instance as Sales screen
}
```

The ViewModel lives as long as the owner entry is on the back stack, and is cleared when that graph/screen is popped.

---

## 8. Standard pattern for a graph file

```kotlin
fun NavGraphBuilder.salesGraph(appNavigator: AppNavigator, padding: PaddingValues) {
    navigation<Dest.SalesGraph>(startDestination = Dest.Sales) {

        composable<Dest.Sales> { entry ->
            SalesScreen(
                padding = padding,
                onPolicyClick = { id -> appNavigator.navigateTo(Dest.PolicyDetails(id)) },
                onFilterClick = { appNavigator.navigateTo(Dest.SalesFilter) }
            )
        }

        composable<Dest.PolicyDetails>(
            enterTransition = { NavigationAnimations.slideInRight },
            exitTransition  = { NavigationAnimations.slideOutLeft },
            popEnterTransition = { NavigationAnimations.slideInLeft },
            popExitTransition  = { NavigationAnimations.slideOutRight }
        ) { entry ->
            val args = entry.toRoute<Dest.PolicyDetails>()
            PolicyDetailsScreen(policyId = args.policyId, onBack = appNavigator::navigateBack)
        }
    }
}
```

Rules:
1. Screens get **lambdas**, not `AppNavigator` / `NavController` (exception today: `VerifyAccountScreen` takes `navigator`).
2. Graph files call `AppNavigator` inside those lambdas.
3. Use `NavigationAnimations` for transitions.

---

## 9. Checklists

### Add a new screen to an existing tab
1. Add `@Serializable data object/class X : Dest()` in `Dest.kt`.
2. Add `composable<Dest.X> { … }` in that tab's graph file.
3. Navigate with `appNavigator.navigateTo(Dest.X)`.
4. Need a shared ViewModel? Use `hiltViewModel(appNavigator.getBackStackEntry<Dest.TabGraph>())`.

### Add a new bottom tab
1. In `Dest.kt`: add `NewTabGraph` and its root screen `NewTab`.
2. Create `feature/newtab/navigation/NewTabGraph.kt` with `navigation<Dest.NewTabGraph>(startDestination = Dest.NewTab) { … }`.
3. Call `newTabGraph(navigator, padding)` inside `mainGraph()`.
4. Add a `BottomNavItem(graphDestination = Dest.NewTabGraph, rootScreen = Dest.NewTab::class)` to `bottomNavItems` in `AppRoot`.
   Back handling and bar visibility update automatically.

### Add a new auth step
1. Add the `Dest`, add `composable<>` in `authGraph()`.
2. Leaving auth for the app must use `navigateToHome()` (clears auth from the stack).

---

## 10. Things to know (current quirks)

- `SyncContact` and `SyncContactProcess` are registered in **both** `authGraph` and `homeGraph`. Navigation picks the copy in the *current* graph first, so post-registration sync stays in Auth and "Sync contacts" from Home stays in the Home tab — keep both copies in step when you change them.
- `AppNavigator.navController` is currently `val` (public) so the `inline reified` helpers can reach it. Don't use it directly from screens.
- `LocalNavController` is provided but no screen reads it today — `AppNavigator` is the preferred path.

---

## 11. Basic navigation vs our structure (why we have more layers)

**Core rule (same in both):** the UI should not know how navigation works. A screen only reports *what the user did* (`onProfileClick()`), and someone above it decides *where to go*.

### 11.1 The basic structure (small app)

```
MainActivity
 └── AppNavHost   (owns NavController + NavHost)
      ├── Home     → HomeRoute → HomeScreen
      ├── Profile  → ProfileRoute → ProfileScreen
      └── Settings → SettingsRoute → SettingsScreen
```

| File | Responsibility |
|---|---|
| `AppRoutes.kt` | Defines destinations (`@Serializable data object Home`) |
| `AppNavHost.kt` | Defines the navigation graph; only place that touches `navController` |
| `XRoute.kt` | Connects ViewModel/state to the screen |
| `XScreen.kt` | Draws UI only, exposes callbacks |
| `XViewModel.kt` | Business logic and state |

**Click flow:**
```
User taps "Go to Profile"
 → HomeScreen calls onProfileClick()      (only reports the action)
 → HomeRoute passes it up
 → AppNavHost: navController.navigate(Profile)
 → Profile shows
```

**Good:** screens are easy to preview/test, all navigation is in one file, routes are type-safe.
**Limits:** flat list, one file, fixed start screen, no login flow, no tabs, no shared state. Fine for roughly 3–10 screens.

### 11.2 Our structure

```
MainActivity            → splash + RootViewModel decides the first screen
 └── AppRoot            → Scaffold, bottom bar, back button, snackbar, NavHost
      └── NavHost (root)
           ├── CustomSplash
           ├── AuthGraph  → authGraph()
           └── MainGraph  → mainGraph()
                 ├── HomeGraph / ClaimGraph / DashboardGraph / SalesGraph / VaultGraph
                 └── (one graph file per feature)

All navigation calls go through AppNavigator (wrapper around NavController)
```

**Click flow (lead in the Leads list):**
```
User taps a lead
 → LeadsScreen calls onLeadClick(lead)          (still only reports the action — same as basic)
 → leadGraph(): appNavigator.navigateTo(Dest.LeadDetails(id))
 → AppNavigator → navController.navigate(...)
 → LeadDetails shows; bottom bar hides automatically
```

Same idea, plus two layers: **graphs** and **AppNavigator**.

### 11.3 Differences one by one, and why

**① Routes: loose objects vs `sealed class Dest`**
Basic uses separate `data object Home`, `data object Profile`. We use `sealed class Dest { … }`.
*Why:* every route shares the parent type `Dest`, so code can accept "any destination" (e.g. `startDestination: Dest` in `RootViewModel`), and all 40+ routes live in one list. Both are type-safe.

**② Who creates the NavController / start screen**
Basic: `AppNavHost` creates it and always starts at `Home`. Ours: `MainActivity` creates it and `RootViewModel` picks the start screen.
*Why:* our first screen depends on login and contact-sync state (Splash / Sync / Home). `NavHost` can't change its start screen later, so we wait behind the system splash until we know.

**③ Flat graph vs nested graphs (Auth / Main / tabs)**
A graph is a *group of screens treated as one unit*. That gives us:
1. **Clean login/logout:** "pop the whole MainGraph" on logout is one line, so Back can't reopen Home after logout.
2. **Each tab keeps its own history:** Sales → Filter, switch to Home, come back, and Filter is still there. Save/restore works per graph.
3. **Shared ViewModel:** `Sales` and `SalesFilter` share `SalesViewModel`, scoped to `SalesGraph`, and it's cleared automatically when the graph is left.
4. **Bottom-bar highlight:** "is this screen inside SalesGraph?" highlights Sales, even on inner screens.

**④ Direct `navController.navigate()` vs `AppNavigator`**
Our navigation calls carry rules (tab switch = popUpTo MainGraph + saveState + singleTop + restoreState; after login = clear everything). Writing those by hand in 20 places means someone eventually gets one wrong and you get a crash or broken back stack. `AppNavigator` writes each rule **once** with a clear name, and keeps the raw controller out of feature code.

**⑤ One file vs graph file per feature**
40+ screens in one `AppNavHost.kt` would be thousands of lines and cause merge conflicts. Each feature owns its navigation file (`homeGraph()`, `salesGraph()`, …).

**⑥ Route → Screen split**
Same idea in both. We follow it in e.g. `NewCarRoute`, `SyncContactsRoute`.
⚠️ Exception: `VerifyAccountScreen` receives `navigator` directly, which breaks the "UI doesn't know navigation" rule. Worth cleaning up.

**⑦ App shell (`AppRoot`) — not in the basic example**
Bottom bar (only on tab roots), back button (Exit dialog on Home, go-to-Home from other tabs), global snackbar and the Home tour overlay. All of it wraps the `NavHost` **once** instead of being repeated in every screen.

### 11.4 Summary

| Topic | Basic | Ours | Benefit |
|---|---|---|---|
| Screen knows navigation? | No (callbacks) | No (callbacks) | Same rule ✅ |
| Routes | Loose objects | `sealed class Dest` | One list, common type |
| Start screen | Fixed | Decided by `RootViewModel` | Correct first screen for every user |
| Graph | Flat | Nested (Auth / Main / Tabs) | Clean logout, saved tab history, shared ViewModel |
| Navigate call | `navController` directly | `AppNavigator` | Rules written once, fewer bugs |
| Files | 1 | One per feature | Scales; fewer merge conflicts |
| Shell UI | None | `AppRoot` | Bottom bar & back logic in one place |

### 11.5 When to use which

- **Basic:** small app, no login, no bottom tabs, under ~10 screens.
- **Ours:** login/logout, bottom tabs with their own history, flows that share data (car quote flow), many screens and many developers.

Each extra layer solves one real problem: **graphs** handle history and grouping, **AppNavigator** keeps the rules safe, and **AppRoot** holds the shared UI.
