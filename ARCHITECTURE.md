# GestionBudget architecture

```
 Screens (Compose)          ui/...Screen.kt        draw state, send user actions up
        |  state ↑   actions ↓
 AppViewModel               ui/AppViewModel.kt     holds screen state, survives rotation
        |
 Repositories               data/*Repository.kt    the ONLY door to data
   |                 |
 Room (phone)     DataStore (phone)                offline-first: writes go here first
 data/local/      data/UserPreferencesRepository.kt
   |
 SyncManager                data/sync/             uploads dirty rows, downloads server changes
   |
 Supabase (cloud)           data/remote/           Auth (accounts) + Postgres tables
```

**AppContainer** (`AppContainer.kt`) builds every long-lived object once and hands it out
(manual dependency injection). `GestionBudgetApplication` owns the container.

## Where each kind of data lives

| Data | On the phone | In the cloud |
|---|---|---|
| Transactions, bills | Room tables `transactions`, `bills` | Supabase tables with the same names |
| Profile, categories | DataStore | table `profiles` (one row per user) |
| Profile photo | `filesDir/avatar.jpg` | Storage bucket `avatars/<user id>/avatar.jpg` |
| Theme, language, notifications | DataStore | not synced (they belong to the phone, not the person) |
| Saved accounts | DataStore (`saved_accounts`, JSON) | no: each phone has its own list |
| Offline accounts' data while another account is in use | `filesDir/accounts/<key>.json` + `.jpg` | no |

## How sync works

1. Every change is saved to Room with `dirty = 1` and a new `updatedAt`.
2. The repository calls `sync.requestSync()`. After 1.5 s of calm, the SyncManager:
   - **push**: uploads dirty rows (upsert), then marks them clean;
   - **pull**: downloads rows whose server `synced_at` is newer than the last pull,
     and keeps them unless the phone has a newer version (last write wins).
3. Deletes are "soft": the row gets `deleted = 1` so other devices learn about it.
4. Row Level Security in Postgres guarantees each user only ever sees their own rows.

Profile sync (`data/sync/ProfileSync.kt`) runs inside the same sync: if the profile or photo
changed on this phone it's uploaded, otherwise a newer server copy is downloaded.

## Saved accounts and switching

`data/accounts/AccountSwitcher.kt` moves the phone from one person to another:

1. **Leave** the current account: a cloud account uploads its last changes and keeps its newest
   refresh token (the "stay signed in" key) in the saved list; an offline account is packed into
   a snapshot file.
2. **Empty** the phone: database, profile, photo.
3. **Enter** the new one: a cloud account resumes its session from the saved refresh token
   (no password) and downloads everything; an offline account unpacks its snapshot.

Switching never calls `signOut()` (that would cancel the saved key on the server). Only
"Sign out" in the Account screen does, and it also removes the account from the phone's list.
During a switch, the automatic "sync on sign-in" is paused (`busy`), so one person's data is
never uploaded into another person's account.

## Setup (once)

1. Create a project at supabase.com.
2. SQL Editor → paste `supabase/schema.sql` → Run (running it again later is safe; it also creates
   the `profiles` table and the private `avatars` photo bucket).
3. Project Settings → API: copy the Project URL and the `anon` public key into `local.properties`:
   ```
   supabase.url=https://YOUR-PROJECT.supabase.co
   supabase.anonKey=YOUR-ANON-KEY
   ```
4. (For testing) Authentication → Sign In / Providers → Email: turn off "Confirm email".
5. Sync Gradle, Run.

## Languages (English, French, Arabic)

- Every text lives in `res/values/strings.xml`; `values-fr/` and `values-ar/` hold the same names, translated.
  Screens call `stringResource(R.string.x)`; never hardcode visible text.
- `ui/Localization.kt` → `ProvideAppLanguage` wraps the whole app (in `MainActivity`): it swaps the
  resources for the chosen language and sets right-to-left for Arabic. Switching is instant, no restart.
- The data layer (Stats, VibeCheck, AntRatio, ViewModel messages) returns `Txt` (see `data/Txt.kt`):
  "which sentence + which values". The screen turns it into words with `.text()`.
- Enum choices store `@StringRes` ids (`ExpenseCategory.label`), not text.
- Kept left-to-right on purpose in Arabic: the keypad and the bar chart. Gauges are mirrored to match their labels.
- Not translated on purpose: transaction notes and bill names (user data), language names, server error messages.

## The money plan (budget, bills, savings goals)

- One function answers "how am I doing this month?": `monthSummary()` in `data/Budget.kt`.
  Home, the Plan tab and the ant all read it, so they can never disagree:
  `left to spend = budget - spent - bills still to pay - money put into goals`.
- Budget source, in order: the monthly budget you set, else this month's income, else your profile's income range.
- Bills are paid by logging a normal expense that carries `billId`. Its id is `bill-<billId>-<yyyyMM>`,
  so a bill can only be paid once per month, even from two phones.
- Savings goals (`data/Goal.kt`, table `goals`) hold no balance themselves: the balance is the sum of the
  transfers pointing at them (`Transaction.goalId`). Deposits are expense-side, withdrawals income-side.
  Transfers are NOT spending: stats, the vibe check and the ant leave them out (`Transaction.isExpense`).
- Auto-save: on the first launch of a month, `TransactionRepository.runAutoSavings` adds one deposit per goal
  (id `auto-<goalId>-<yyyyMM>`), starting the month after the goal was created. Deleting it keeps it deleted.
- Database version 2 (`AppDatabase.MIGRATION_1_2`) added `billId/goalId/source`, `bills.category` and `goals`.
  The server side is `supabase/update-2-plan.sql` (run it once in the Supabase SQL editor).
- Bill reminders: `notifications/BillReminders.kt`. A daily inexact alarm (~9:00) wakes `BillReminderReceiver`,
  which notifies for unpaid bills due within the chosen days. `BootReceiver` re-arms it after a restart.
- Currency (`UserSettings.currency`) only changes the label and the app's own thresholds; amounts are never converted.
- Developer tools (load demo data, clear entries) are hidden: tap the version in Settings 7 times.
  Demo people on the sign-in screen only show in debug builds.
