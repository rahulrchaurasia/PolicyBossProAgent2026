# POSP training flow (native)

**Checked:** 27 Dec 2026 against the live website scripts (`posp-training-dashboard`, `training-module-chapter`) and the live read APIs.

| Mark | Meaning |
|---|---|
| ✅ Live | Read from the live API |
| 🧪 Test | Checked with automated tests against a fake server |
| 📄 Code | Read in the website's script, not run |
| ❓ Open | Needs an answer from the backend team |

## 1. Short answer

- Training opens in the app's own screens instead of the website. There is no sample data: hours, sections, chapters and text all come from the API.
- 30 hours in total, 15 for General Insurance and 15 for Life Insurance. 10 chapters, 345 pages. ✅
- Time counts only while a chapter is open on the screen. The app saves it every 3 minutes, and when the user leaves.
- **Only the server completes the training.** The app never does.
- Switched on in debug builds only (`PospSetupConfig.USE_NATIVE_DOCS`), like the documents and exam. Release builds still open the website.

## 2. Flow

```mermaid
flowchart TD
    H[Home: Training & exam] --> X{Exam open, passed,<br/>or something to fix?}
    X -->|Yes| E[Exam screen]
    X -->|No| D[Training dashboard]
    D --> S{Training status}
    S -->|Not started| B1[Start training] --> R
    S -->|Started| B2[Start / Resume training] --> R[Chapter reader]
    S -->|Completed| B3[Go to exam] --> E
    R --> T[Read saved total, then start the clock]
    T --> P[Read pages: Next / Previous]
    P -->|Every 3 minutes| V[Save time] --> P
    P -->|Back, phone locked, other app| W[Stop clock and save]
    W --> D
    P -->|15 h in a section, or 30 h| W
    V -->|Save failed| N[Clock stops, Try again]
    N --> T
    E -->|Training left| D
```

## 3. Screens

| Screen | Shows | Button |
|---|---|---|
| Home card | Total time with minutes, e.g. "21m of 30h done" | Opens the training |
| Dashboard | Total time, time left, start date, time per section, chapters with page counts | Start training / Resume training / Go to exam / Get certificate |
| Reader | Section, running clock, chapter, page number, text, pictures, tables | Previous / Next (or Previous chapter / Next chapter) |
| Loading, failed | Progress circle, or the reason | Try again |

Rules:

- Before the training starts, chapters are locked.
- **Resume** opens the last page read. If that section is finished, it opens Chapter 1 of the other one.
- A section with 15 hours closes while the other still needs time.
- After completion, all chapters stay open for revision. No time is counted and nothing is sent.

## 4. APIs

Base: `https://api.policyboss.com:5443`

### Read

| When | Call |
|---|---|
| Open | `GET https://api.policyboss.com:5443/onboarding/get_training_details?Training_Type=POSP` → `Training_Id` 12, `Training_Timing` 30:00:00 ✅ |
| Open | `GET https://api.policyboss.com:5443/onboarding/get_module_details?Training_Id=12` → sections 3 and 20 ✅ |
| Open | `GET https://api.policyboss.com:5443/onboarding/get_module_content_details?Module_Ids=3,20` → every page, about 650 KB ✅ |
| Open, and after reading | `GET https://api.policyboss.com:5443/onboarding/get_posp_user_status?Ss_Id={ssid}` → status, hours, last page ✅ |
| Open, and after reading | `GET https://api.policyboss.com:5443/onboarding/get_section_timer/?User_Id={ssid}` → hours per section ✅ |

The three course calls run once and are kept while the app runs, so pages turn without waiting.

### Write 🧪

| When | Call |
|---|---|
| Start training | `GET https://api.policyboss.com:5443/onboarding/start_training_call?ss_id={ssid}` |
| Reader opens: read the total | `POST https://api.policyboss.com:5443/onboarding/training-schedule` with `User_Id, Training_Id, Section_Id, Section_Name` |
| Reader opens: start | `POST https://api.policyboss.com:5443/onboarding/save_training_history` with `Training_Slot=Start, Mobile_Number, User_Id, timer, Training_Id, Section_Id, Section_Name, Training_Timing, Session_Id` |
| Every page | `GET https://api.policyboss.com:5443/onboarding/update_content_status?mobileno=&User_Id=&Module_Id=&Content_Id={chapter}&Module_Name=&Page_Id=` |
| Save: end | `POST https://api.policyboss.com:5443/onboarding/save_training_history` with `Training_Slot=End`, `timer` = total time, other fields as above |
| Save: total | `POST https://api.policyboss.com:5443/onboarding/training-schedule` with `Mobile_Number, User_Id, completed_hours, remaining_hours, training_timing, Training_Id, Section_Id, Section_Name` |

`training-schedule` always gets the first section (3, General Insurance), as on the website. 📄

## 5. How the time stays safe 🧪

`completed_hours` **replaces** the saved total. A wrong number could wipe a user's hours, so:

1. The clock starts only after the server has told the saved total. If that call fails, nothing is sent.
2. The app never sends less than the total it has already seen, or more than 30:00:00.
3. If a save fails, the clock stops and the user sees "Your training time has stopped" with **Try again**. The same minutes are then sent again.
4. Leaving with unsaved minutes asks first.
5. A crash or empty battery loses about 3 minutes at most.
6. The clock can't be changed with the phone's date and time.

## 6. Differences from the website

| Website | App | Why |
|---|---|---|
| Saves time on every page change | Every 3 minutes and on leaving | Fewer calls; pages turn at once |
| Counts while the tab is open, even in the background | Counts only while the chapter is on screen | Honest hours |
| Asks for an OTP if a chapter link is opened before the training has started | Starts without an OTP | Uses the same start call as the app's agreement step |
| Finished section → other section at the *old* chapter number | Other section at Chapter 1 | Nothing is skipped |
| One picture is broken (`images/Training-Images/PhyHaz.png` gives 404) | Shown from `https://origin-cdnh.policyboss.com/website/UI22/images/PhyHaz.png` | Same picture, working address |
| Life Insurance, Chapter 5 has two pages numbered 3; only the first can be read | Both are shown | All text is readable |
| No reading after completion | Chapters stay open | Useful before the exam |

## 7. Open points

| # | Question | For |
|---|---|---|
| 1 ❓ | How does the server count a **section's** 15 hours: from its own Start/End times, or from `timer`? | Backend |
| 2 ❓ | When does `Training_Status` become `Completed`: at 30 hours, or after some days too? | Backend |
| 3 ❓ | Is an empty `Session_Id` fine in `save_training_history`? The app has no website login session. | Backend |
| 4 ❓ | May the training start without the OTP? | Backend |
| 5 | One real run with a user who has training left. The test user 25674 has already completed it, so saving time has not been checked on the live server. | Team |

## 8. Code

| Part | File |
|---|---|
| API | `feature/pospDocs/data/api/PospOnboardingApi.kt` (training section) |
| Data | `feature/pospTraining/data/PospTrainingRepositoryImpl.kt`, `PospTrainingMapper.kt` |
| Clock and saving | `feature/pospTraining/data/PospReadingSession.kt` |
| Course text to blocks | `feature/pospTraining/model/PospTrainingHtml.kt` |
| State and rules | `feature/pospTraining/model/PospTrainingState.kt`, `viewmodel/PospTrainingViewModel.kt` |
| Screens | `feature/pospTraining/ui/` |
| From Home | `feature/home/viemodel/HomeViewModel.kt` → `openPospStep` |
| Tests | `app/src/test/.../feature/pospTraining/` |

Related: `docs/posp-documents-to-kyc-flow.md`
