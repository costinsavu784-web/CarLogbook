# Car Logbook (Android)

A free, personal car service logbook for Android. No account, no server, no ads. All data stays on your phone.

## What it does

- **Garage:** add several cars (name, make, model, year, odometer). The app reopens on the car you used last.
- **Add car wizard and Car settings:** a new car is set up in steps: the car, its engine (fuel, hybrid, turbo, timing belt or chain, AdBlue), gearbox and driven wheels, then brakes, steering, springs, headlights and spare wheel. Car settings (gear icon on the car screen) changes the same answers later.
- **Preloaded car models:** in the wizard and in Car settings, pick brand, model and engine version from searchable lists (Fiat, Volkswagen, BMW, Toyota, Renault, Peugeot, Ford and Opel, models from 2000 on). The pick fills in the answers that version decides; anything uncertain stays a question. The list is `app/src/main/assets/car_models.json`, written by hand; `ModelCatalogTest` checks it.
- **Parts list per car:** the answers decide which components the car lists. A diesel gets glow plugs and no spark plugs, an automatic no clutch, a front-wheel-drive car no transfer case oil, an LPG car its LPG filters. "Don't know" never hides a part, and a part with logged services always stays visible.
- **History:** every service for a car, newest first. Tap one to edit or delete it.
- **Add service:** what you did (with quick-pick suggestions), date, kilometres, notes, and an optional "repeat every X km / Y months".
- **Reminders:** a daily check (around 09:00) sends a notification when something is due soon or overdue. It also asks you to update your kilometres after 30 days, because the app cannot read the car's odometer.
- **Per-car warning time:** by default 1,000 km and 14 days before a service is due. You can change it in Car settings.

## How to run it (free)

1. Install **Android Studio** (free): https://developer.android.com/studio
2. In Android Studio choose **File > Open** and select this `CarLogbook` folder. Wait for the first Gradle sync (a few minutes, it downloads libraries).
   - If it offers to update the Android Gradle Plugin or Gradle, you can accept.
3. On your phone: Settings > About phone > tap **Build number** 7 times. Then Settings > Developer options > turn on **USB debugging**.
4. Plug the phone into the computer with USB and accept the prompt on the phone.
5. Press the green **Run** button in Android Studio and pick your phone. The app installs and opens. No Play Store needed.

If Android Studio cannot open the project, create a new "Empty Activity" project with package name `com.carlogbook.app`, then copy the `app/src/main` folder and the dependencies from `app/build.gradle.kts` into it.

## How to test the reminders quickly

1. Add a car with, for example, 60,000 km.
2. Add a service "Oil change" at 50,000 km, today's date, and **Every … km = 10000**.
3. Open the car, tap **Update km** and enter 59,500. That is within 1,000 km of the next oil change (at 60,000 km).
4. Tap the bell icon (Reminders). The oil change shows as "Due soon".
5. Tap the refresh icon at the top right to run the check now. You should get a notification. Allow notifications when Android asks.

## How the reminders work

- For each job (matched by name, ignoring upper and lower case), the app takes the most recent entry and adds your interval to it.
- It uses the most recent interval you entered for that job, so you do not need to retype it every time.
- A job with both km and months is due at whichever comes first.
- If notifications never arrive on some phones (Xiaomi, Huawei, Samsung power saving), allow the app to run in the background and turn off battery optimisation for it.

## Updates

The app updates itself from this repository's GitHub Releases. Once a day it checks for a
newer release and shows a card in the garage screen; you can also tap the update icon at the
top right. The first time, Android asks you to allow Car Logbook to install apps.

Install the latest APK from https://github.com/costinsavu784-web/CarLogbook/releases/latest.
See `RELEASING.md` for how to publish a new version.

## Not yet

- Choosing a car model and engine to fill in the service intervals automatically.
- Photos of receipts, cost tracking, charts.
- Export and import of your history to a file.

## Project layout

```
app/src/main/java/com/carlogbook/app/
  data/     Room database: Car (with its CarSpecs), Service, DAOs, LastCar, backup file
  domain/   Component catalogue, Fitment (which parts a car has), reminders, text formatting
  notify/   Notification channel, daily background check
  ui/       Compose screens: Cars, Car overview and history, Service form, Add car wizard, Car settings
```
