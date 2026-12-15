# Door Key (Android) — guest mobile key

The guest's phone presents a room key to the door over **NFC** (Host Card Emulation), read by the
door's existing **PN532** — no scanner added to the door. The key is loaded by scanning the
dashboard's **key QR** (a `doorkey://k?t=...` deep link) or by typing the room number.

**TEST/LAB DOORS ONLY** for now — the key is plaintext and forgeable. The signed-token check goes
into the door firmware before any real guest door.

## Flow
1. Guest installs this app (download QR -> GitHub Release APK).
2. Front desk issues the key on the dashboard; the guest **scans the key QR** -> the app opens
   showing **Room <n>**.
3. Guest unlocks the phone and **taps it on the door** (firmware `ENABLE_PHONE_KEYS=1`).

## How it talks to the door
- Door sends: `00 A4 04 00 07  F0 00 11 22 33 44 55  00` (SELECT by AID)
- Phone sends: `<room>|Guest||Room Key` + `90 00`  (firmware parses room|first|last|keyType)

## Build

### Cloud build + public download (recommended)
A GitHub Release gives a **public** APK link for the download QR — but only from a **public** repo
(this app has no secrets). So:
1. Create a new **public** GitHub repo, e.g. `door-key-app`.
2. Push the contents of this `mobile-key-android/` folder as that repo's **root** (so `settings.gradle`
   and `.github/workflows/apk.yml` sit at the top).
3. On push, the workflow builds `app-debug.apk` and publishes it to the `app-latest` release.
4. The public download link is:
   `https://github.com/<owner>/door-key-app/releases/download/app-latest/app-debug.apk`
   Point the dashboard's "Download the app" QR at that URL.

### Local build (optional)
Android Studio: open this folder, let it sync, Run on the phone. Or command line with the Android
SDK + `gradle assembleDebug`.

## Combined guest QR (one QR: install + open key)
`docs/index.html` is a landing page: the guest scans ONE QR (the dashboard points it at
`https://<owner>.github.io/door-key-app/?t=<token>`), and the page offers **Install the app** and
**Open my key (Room N)**. To serve it, enable **GitHub Pages** on the public repo:
Settings -> Pages -> Source: **Deploy from a branch**, branch **main**, folder **/docs**.
Update `APK` in `docs/index.html` and `DOOR_KEY_PAGE_URL` on the dashboard if the owner/repo changes.

## Notes
- The APK is **debug-signed** (installable with "unknown sources"). For production, add a release
  keystore + signing in CI.
- AID is in `KeyHostApduService.kt` and `res/xml/apduservice.xml` — keep both in sync with the
  firmware's `SELECT_APP[]`.
