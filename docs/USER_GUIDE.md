# User Guide

This describes the intended end-user experience for the finished app.
**Most of what's below is aspirational** — this build is a scaffold, so
almost none of it works yet in the current codebase. Treat this as the
target spec for the "user guide" a real release would need, kept here so
UX and engineering stay aligned as features get built.

## Getting started

1. Install the app on both phones you want to connect.
2. On either phone, open **Device Pairing** and choose a pairing method:
   scan a QR code shown on the other phone, or let Bluetooth/Wi-Fi
   discovery find nearby devices automatically.
3. Confirm the pairing code matches on both screens, then approve on
   both devices. Paired devices are remembered and reconnect
   automatically when both are nearby (toggle this per-device if you'd
   rather approve every reconnect manually).

## Dashboard

The **Dashboard** is the home screen — every paired device shows its
battery level, charging state, storage and RAM usage, and whether it's
currently online. Tap a device to see more detail or manage the
connection (rename, forget, disable auto-reconnect).

## Everyday features

- **Clipboard Sync** — copy on one phone, paste on the other. Works
  automatically by default; can be switched to manual sync per device if
  you'd rather not share clipboard contents automatically.
- **File Transfer** — drag and drop files or whole folders between
  paired phones over a direct, encrypted Wi-Fi Direct connection.
  Transfers resume automatically if interrupted.
- **Shared Gallery** — browse and download photos stored on a paired
  phone without moving them permanently.
- **Notifications** — see and reply to notifications from your other
  phone. You can filter which apps mirror over.

## Screen mirroring & remote control

**Screen Mirroring** streams one phone's screen to the other. Where
Android allows it, **Remote Control** lets you interact with the mirrored
screen directly from the other device (touch, keyboard, scroll, volume).
Some interactions aren't possible on stock Android without special
permissions the OS doesn't grant to third-party apps — in those cases the
app falls back to showing the mirrored screen with any input handled on
the source phone itself, rather than silently failing.

## Calling & SMS

Incoming calls and texts on one phone can show up on both. You can accept
or decline calls and reply to texts from either device. Note: actually
answering a call *from* the other phone isn't something Android exposes
a public API for on most devices — where that's the case, the app will
tell you to answer on the original phone instead of pretending it worked.

## Automation

Set up rules like "unlock my tablet when my phone unlocks" or "keep Do
Not Disturb in sync across both devices" from the **Automation** screen.
Rules only use behaviors Android's public APIs actually support — the app
won't offer a rule it can't reliably deliver on.

## Privacy & data

- Pairing and all data sync uses end-to-end encryption between your own
  devices — nothing routes through a third-party server.
- You can forget a paired device at any time from the Dashboard, which
  immediately revokes its access.
- See the in-app permissions screen for exactly what each feature needs
  and why, before you grant it.
