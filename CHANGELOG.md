# Changelog

## 1.0.4
- Fixed: auto mode could stop working after the cover lock was turned on by hand. Folding the phone drops that lock, but the app still thought it was on and kept auto mode waiting. It now notices and auto mode takes over again.

## 1.0.3
- Fixed: with auto mode on, the camera preview was mirrored while the phone was closed. Auto mode now leaves a closed phone alone and turns the cover lock on as you open it.

## 1.0.2
- Turning on auto mode now explains why it needs "Display over other apps" before opening settings.
- Settings now open on Fold Fix's own page with the right option highlighted, instead of the list of every app.
- Auto mode turns on by itself once you allow it and come back.

## 1.0.1
- Fixed: a full-screen video could turn into a floating window when you folded the phone with auto mode on.

## 1.0.0
- First release.
- Cover lock: keep only the cover screen on, however far you open the phone.
- Quick Settings tile to turn the cover lock on and off.
- Auto mode: cover screen until you open past your angle, then the inner screen.
- "Turn off" button in the notification while the cover lock is on.
- Updates itself from GitHub.
