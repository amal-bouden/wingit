# Wingit

*Budget so you don't wing it.*

Wingit is a native Android budgeting app. It's built with Kotlin and Jetpack Compose and works offline first, syncing to the cloud through Supabase.

## Features
- **Home:** what's left to spend this month, income, spending and savings at a glance, the next bill due, and a payday card.
- **Plan:**
  - A monthly budget with limits per category.
  - Bills you can mark as paid, with reminder notifications.
  - Savings goals with deadlines and automatic monthly saving.
- **History:** search, filters, edit any entry, swipe to delete, and export to CSV.
- **Stats:** day, week and month views with charts.
- **Vibe check:** a playful verdict on your spending style.
- **Ant of the week:** a mascot that reflects your weekly spending rate.
- **Accounts:** saved accounts with switching, and cloud sync (Room on the device, Supabase in the cloud).
- **Look and feel:** English, French and Arabic (right-to-left), light and dark mode, and a reduce-motion option.

## Setup
1. Open the project in Android Studio and let Gradle sync.
2. Create a Supabase project. In its SQL editor, run `supabase/schema.sql`. In Authentication settings, turn off "Confirm email".
3. Add your keys to `local.properties`. This file is never committed.
   ```
   supabase.url=https://YOUR-PROJECT.supabase.co
   supabase.anonKey=YOUR-ANON-KEY
   ```
4. Click Run.

## Translations
All app text lives in `i18n/parts/*.py`. To regenerate the strings.xml files, run:

```
python3 i18n/gen.py app/src/main/res
```

Don't edit strings.xml by hand.

See [ARCHITECTURE.md](ARCHITECTURE.md) for how the code is organised.
