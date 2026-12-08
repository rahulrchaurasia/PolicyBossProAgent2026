# PolicyBossPro — Visual Navigation Architecture Guide

> Companion visual guide to [NAVIGATION_STRUCTURE.md](./NAVIGATION_STRUCTURE.md).  
> Designed as a graphical reference for how **MainActivity**, **RootViewModel**, **AppRoot (`NavHost`)**, **AuthGraph**, **MainGraph**, the **5 Tab Graphs**, and **AppNavigator** fit together.

---

## 1. App Startup & Entry Flow (`MainActivity` → `NavHost`)

```mermaid
flowchart TD
    Launch["App Launch -> MainActivity.onCreate()"] --> SplashAPI["System Splash (installSplashScreen)"]
    SplashAPI --> RootVM["RootViewModel.checkSession()"]
    RootVM -->|"uiState.isLoading = true"| HoldSplash["Hold System Splash Screen"]
    RootVM -->|"!isLoggedIn"| StartSplash["startDestination = Dest.CustomSplash"]
    RootVM -->|"isLoggedIn && !isSyncDone"| StartAuth["startDestination = Dest.AuthGraph (authStart = WelcomeSyncContact)"]
    RootVM -->|"isLoggedIn && isSyncDone"| StartMain["startDestination = Dest.MainGraph"]

    StartSplash --> AppRoot["AppRoot(navController, startDestination) -> Single NavHost"]
    StartAuth --> AppRoot
    StartMain --> AppRoot
```

### How `MainActivity` Manages Startup
In [MainActivity.kt](../app/src/main/java/com/policyboss/policybosspro/MainActivity.kt):
1. Installs the Android 12+ system splash (`installSplashScreen()`) and sets transparent edge-to-edge system bars.
2. Observes `RootViewModel.uiState` ([RootViewModel.kt](../app/src/main/java/com/policyboss/policybosspro/root/RootViewModel.kt)) and holds the splash via `setKeepOnScreenCondition { uiState.isLoading }`.
3. Only renders `AppRoot(...)` once `uiState.startDestination != null`, creating a single `rememberNavController()` and passing `authStartDestination`, `EXTRA_START_DESTINATION`, and `pendingHomeTour`.

---

## 2. Login Split & Full Graph-Wise Structure (`RootGraph` → `AuthGraph` & `MainGraph`)

### 2A. Login, Contact Sync & Logout Split Flow

```mermaid
flowchart LR
    Splash["Dest.CustomSplash"] -->|"Timeout (pop Splash)"| Welcome["Dest.Welcome"]
    Welcome -->|"Onboarding Done"| Login["Dest.Login"]
    Login -->|"New Agent"| Register["Dest.Register"]
    Login -->|"Existing Agent / OTP"| Verify["Dest.VerifyAccount (OTP)"]
    Register -->|"Registration Success (pop Login)"| WelcomeSync["Dest.WelcomeSyncContact"]
    Verify -->|"Verified & Sync Pending"| WelcomeSync
    WelcomeSync --> SyncContacts["Dest.SyncContact"]
    SyncContacts --> SyncProcess["Dest.SyncContactProcess"]
    SyncProcess -->|"navigateToHome() - popUpTo(0)"| MainGraph["Dest.MainGraph (Dest.Home)"]
    MainGraph -->|"Menu -> Logout (pop MainGraph)"| Login
```

### 2B. Full Graph Hierarchy (Mermaid)

```mermaid
flowchart TD
    Root["AppRoot (Single NavHost + Global Scaffold)"]
    Root --> CustomSplash["Dest.CustomSplash"]
    Root --> AuthGraph["authGraph() -> Dest.AuthGraph"]
    Root --> MainGraph["mainGraph() -> Dest.MainGraph"]

    subgraph Auth["Logged-Out Flow (AuthGraph)"]
        AuthGraph --> Welcome["Dest.Welcome (OnboardingPager)"]
        AuthGraph --> Login["Dest.Login"]
        AuthGraph --> Register["Dest.Register"]
        AuthGraph --> Verify["Dest.VerifyAccount (OTP)"]
        AuthGraph --> WelcomeSync["Dest.WelcomeSyncContact"]
        AuthGraph --> AuthSync["Dest.SyncContact"]
        AuthGraph --> AuthSyncProc["Dest.SyncContactProcess"]
    end

    subgraph Main["Logged-In App (MainGraph -> 5 Bottom Tabs)"]
        MainGraph --> HomeGraph["homeGraph() -> Dest.HomeGraph (TAB 1: Home)"]
        MainGraph --> LeadGraph["leadGraph() -> Dest.ClaimGraph (TAB 2: Leads)"]
        MainGraph --> DashGraph["dashboardGraph() -> Dest.DashboardGraph (TAB 3: Dashboard)"]
        MainGraph --> SalesGraph["salesGraph() -> Dest.SalesGraph (TAB 4: Sales)"]
        MainGraph --> GrowGraph["growGraph() -> Dest.VaultGraph (TAB 5: Grow)"]
    end
```

### 2C. Compact Graph-Wise Tree (Universal Preview)

```text
MainActivity -> RootViewModel -> AppRoot (Single NavHost + Global Scaffold)
 ├── Dest.CustomSplash
 ├── Dest.AuthGraph  [authGraph()]
 │     ├── Dest.Welcome
 │     ├── Dest.Login
 │     ├── Dest.Register
 │     ├── Dest.VerifyAccount(args)
 │     ├── Dest.WelcomeSyncContact
 │     ├── Dest.SyncContact
 │     └── Dest.SyncContactProcess ──► navigateToHome() (clears Auth stack)
 └── Dest.MainGraph  [mainGraph(), startDestination = Dest.HomeGraph]
       ├── Dest.HomeGraph      [homeGraph()]      ── TAB 1: Home
       │     ├── Dest.Home                        (Bottom bar visible)
       │     ├── Dest.Menu
       │     ├── Dest.Profile -> Dest.EditPersonalInfo
       │     ├── Dest.CommonWebView(url, title)
       │     ├── Dest.SyncContact -> Dest.SyncContactProcess
       │     └── Dest.NewCarInsurance(entryMode, carNumber)
       │           └─► Dest.CarQuoteLoading ─► Dest.MotorQuoteResults
       │                                          ├── Dest.EditCarDetails ─► CarQuoteLoading
       │                                          ├── Dest.MotorQuoteFilter
       │                                          └── Dest.MotorPolicyDetail
       ├── Dest.ClaimGraph     [leadGraph()]      ── TAB 2: Leads
       │     ├── Dest.Leads                       (Bottom bar visible)
       │     └── Dest.LeadDetails(leadId)
       ├── Dest.DashboardGraph [dashboardGraph()] ── TAB 3: Dashboard
       │     └── Dest.Dashboard                   (Bottom bar visible)
       ├── Dest.SalesGraph     [salesGraph()]     ── TAB 4: Sales
       │     ├── Dest.Sales                       (Bottom bar visible)
       │     ├── Dest.SalesFilter
       │     └── Dest.PolicyDetails(policyId)
       └── Dest.VaultGraph     [growGraph()]      ── TAB 5: Grow
             └── Dest.Grow                        (Bottom bar visible)
```

### How `MainGraph` Splits Into Feature Tab Graphs

In [MainGraph.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/graphs/MainGraph.kt), `navigation<Dest.MainGraph>(startDestination = Dest.HomeGraph)` plugs in 5 nested tab graphs:

| Bottom Tab | Graph Route | Tab Root Screen | Child / Inner Screens | Graph File |
|---|---|---|---|---|
| **Home** | `Dest.HomeGraph` | `Dest.Home` | `Dest.Menu`, `Dest.Profile`, `Dest.EditPersonalInfo`, `Dest.CommonWebView`, `Dest.SyncContact`, `Dest.SyncContactProcess`, Car Insurance flow | [HomeGraph.kt](../app/src/main/java/com/policyboss/policybosspro/feature/home/graph/HomeGraph.kt) |
| **Leads** | `Dest.ClaimGraph` | `Dest.Leads` | `Dest.LeadDetails` | [LeadGraph.kt](../app/src/main/java/com/policyboss/policybosspro/feature/lead/navigation/LeadGraph.kt) |
| **Dashboard** | `Dest.DashboardGraph` | `Dest.Dashboard` | — | [DashboardGraph.kt](../app/src/main/java/com/policyboss/policybosspro/feature/dashboard/navigation/DashboardGraph.kt) |
| **Sales** | `Dest.SalesGraph` | `Dest.Sales` | `Dest.SalesFilter`, `Dest.PolicyDetails` | [SalesGraph.kt](../app/src/main/java/com/policyboss/policybosspro/feature/sales/navigation/SalesGraph.kt) |
| **Grow** | `Dest.VaultGraph` | `Dest.Grow` | — | [GrowGraph.kt](../app/src/main/java/com/policyboss/policybosspro/feature/grow/navigation/GrowGraph.kt) |

### Car Insurance Sub-Flow (Inside `HomeGraph`)

```mermaid
flowchart LR
    Home["Dest.Home"] --> Form["Dest.NewCarInsurance (ViewModel Anchor)"]
    Form -->|"View quotes"| Loading["Dest.CarQuoteLoading"]
    Loading -->|"Quotes Ready (pops Loading)"| Results["Dest.MotorQuoteResults"]
    Results -->|"Filters"| Filter["Dest.MotorQuoteFilter"]
    Results -->|"Policy Details"| Detail["Dest.MotorPolicyDetail"]
    Results -->|"Edit Pencil"| Edit["Dest.EditCarDetails"]
    Edit -->|"Cancel / Back (restores snapshot)"| Results
    Edit -->|"Update quotes"| Loading
    Results -->|"Back (Title or Device)"| Home
```

---

## 3. How `AppRoot` (`NavHost`) Shell Handles Chrome & Back Presses

```mermaid
flowchart TD
    AppRoot["AppRoot Shell"] --> NavHostBox["Single NavHost (Current Screen)"]
    AppRoot --> BarCheck{"currentDestination == tab root?"}
    BarCheck -->|"Yes (Home / Leads / Dashboard / Sales / Grow)"| ShowBar["Show CustomBottomNavigationBar"]
    BarCheck -->|"No (Any Inner Screen)"| HideBar["Hide Bottom Bar"]

    AppRoot --> BackCheck{"System Back Pressed"}
    BackCheck -->|"On Dest.Home"| ExitDialog["Show Exit Confirmation Dialog"]
    BackCheck -->|"On Other Tab Root"| SwitchHome["appNavigator.navigateToTab(Dest.HomeGraph)"]
    BackCheck -->|"On Inner Screen"| DefaultPop["Screen BackHandler or NavHost.popBackStack()"]
```

Key global responsibilities in [AppRoot.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/AppRoot.kt):
- Hosts the single `NavHost` with dynamic `startDestination`.
- Provides `LocalAppSnackbar` and `LocalHomeTourRegistry` via `CompositionLocalProvider`.
- Controls bottom navigation visibility (`shouldShowBottomBar`) by matching only exact tab root screens.
- Renders `SpotlightCoachMarkOverlay` on top of the global `Scaffold` when the Home tour is active.

---

## 4. `AppNavigator` — The Traffic Controller Layer

[AppNavigator.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/AppNavigator.kt) wraps `NavHostController` so UI screens never manipulate the back stack directly:

```mermaid
flowchart LR
    Screen["Screen UI (Pure Compose)"] -->|"Event / Callback"| Route["Feature Route + Graph"]
    Route -->|"Calls Intent Method"| Nav["AppNavigator"]
    Nav -->|"Executes Safely on"| Controller["NavHostController (Engine)"]
```

| Capability | Methods | Why It Exists |
|---|---|---|
| **Standard Push / Pop** | `navigateTo(...)`, `navigateBack()` | Type-safe navigation using [Dest.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/Dest.kt) without string routes. |
| **State-Preserving Tabs** | `navigateToTab(destination)` | `popUpTo<Dest.MainGraph> { saveState = true }`, `launchSingleTop = true`, `restoreState = true`. |
| **Atomic Stack Jumps** | `popBackToHome()`, `popBackToNewCar()`, `navigateToLoginAfterLogout()`, `navigateToMainAndClear()` | Clean single-transaction jumps without flashing intermediate screens. |
| **Live Route Observation** | `currentDestination()`, `currentRouteAsState()` | Drives bottom-bar visibility and smart tab back handling in `AppRoot`. |
| **Flow ViewModel Scoping** | `getBackStackEntry<T>()`, `findBackStackEntryOrNull<T>()` | Shares `NewCarViewModel`, `LeadViewModel`, and `SalesViewModel` cleanly across related screens. |

---

## 5. Golden Rules for Extending Navigation

1. **Register every destination in [Dest.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/Dest.kt)** as a `@Serializable` `data object` or `data class`.
2. **Keep `NavController` out of Screens and ViewModels**: Graphs pass callbacks down to `*Route` composables via `AppNavigator`; `*Screen` composables stay pure UI for `@Preview`.
3. **Add new screens inside their feature graph** (`HomeGraph`, `SalesGraph`, `LeadGraph`, etc.) so `AppRoot` stays thin.
4. **Wrap new `NavController` capabilities on [AppNavigator.kt](../app/src/main/java/com/policyboss/policybosspro/navigation/AppNavigator.kt)** instead of passing the raw controller.
5. **Scope shared ViewModels to the flow's anchor entry** (`findBackStackEntryOrNull<Dest.NewCarInsurance>()` or tab graph entry) so state cleans up automatically when exiting back to Home.
