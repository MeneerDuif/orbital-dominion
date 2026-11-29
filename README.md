# Orbital Dominion

A real-time planet-conquest strategy game: build fleets on your worlds, send ships to capture planets, and wipe out rival empires.

## Install on Android

Go to **Releases → latest** on your phone, download `OrbitalDominion.apk` and open it. Android will ask you to allow installs from your browser the first time.

Every push to `main` rebuilds the APK automatically (GitHub Actions → *Build APK*), and the new version installs over the old one with your progress kept.

## Layout

- `web/src.html`: the game (one file). `web/build.py` makes the phone (`index.html`) and desktop (`desktop.html`) versions.
- `android/`: a minimal full-screen WebView app that runs the phone version offline.
- `android/app/orbital.keystore`: the signing key for this personal sideloaded app (password `orbitaldominion`). Keep the repo private if you don't want others to be able to sign builds as this app.

## Your own planet images

In the game: Settings → Load PNGs. Or put PNGs in `web/planets/`, list them in `PLANET_IMAGE_URLS` at the top of the script in `web/src.html`, and copy them to `android/app/src/main/assets/planets/`.
