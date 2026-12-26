# From capture to a Linux phone

## A product test

You are reading and wonder why an E Ink display keeps showing a page when the power goes out. Record that question and go straight back to the book. Later, invoke “Teach me one” and the phone picks one unanswered question you saved. It gives a short explanation, credits a source, asks you to explain one idea back, and stops. You decide whether the answer belongs with the original note.

The critical distinction is who initiates a session. Saving a thought should never cause the device to start teaching. A useful first test is whether you return to your book faster and still revisit the questions you deferred.

## What a saved prompt contains

Keep one human-readable name, an editable instruction, a permitted source, the inputs that must be refreshed, and a limit on the result. Store a version and make each permission visible before saving. A user can create prompts without installing code.

| Spoken name | Stored instruction | Data it may read | Stopping point |
| --- | --- | --- | --- |
| Ride | Is there a dry 90-minute window before noon? | Forecast for a chosen town and local time | One window, wind, rain probability and data timestamp |
| Books | What did I write about reading? | Typed notes and confirmed transcripts | Three recent matches, expandable on request |
| Teach me one | Pick one of my open questions and help me understand it | One chosen question and an approved reference | A brief explanation, one recall question and an optional save |

A saved weather action should call a forecast service every time the data is stale. Use the [National Weather Service API](https://www.weather.gov/documentation/services-web-api) for a US prototype. Select a town manually to avoid background location access. Compute rain windows from the forecast in code. If no current forecast exists, show the last update or state that the forecast is unavailable. The model must never supply missing weather observations.

## One handset, two experiments

1. On Android, use the preview to test the product without flashing anything. Android supports a [default Home role](https://developer.android.com/reference/android/app/role/RoleManager#ROLE_HOME). If a dedicated Android version is needed, a fully managed test phone can use [lock task mode](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode). Test keyguard, incoming calls, settings, emergency access and recovery separately before relying on any restricted configuration.
2. For native mobile Linux, test a bootloader-unlockable Google Pixel 3a with a device-specific [Nura community image](https://nura.eco/install/). Read the [project’s stability notes](https://nura.eco/state/) first. Verify the exact hardware variant, stock restore procedure, backups and [unlock requirements](https://source.android.com/docs/core/architecture/bootloader/locking_unlocking) before changing the bootloader. Unlocking erases the phone. A carrier-unlocked SIM slot does not establish that flashing is possible. Never use a generic image for an arbitrary Android device.

Before building a custom Linux UI, validate touch, microphone recording, audio playback, Wi-Fi reconnect, charging, sleep, wake and overnight idle drain on the stock distribution. If any critical component fails, change the handset or port before investing in the shell. Treat calling as a separate milestone. For example, the [Ubuntu Touch Pixel 3a port](https://devices.ubuntu-touch.io/device/sargo/) lists LTE calling as unavailable. That status is specific to Ubuntu Touch.

## Suggested engineering order

1. Build one [Qt Quick/QML](https://doc.qt.io/qt-6/qtquick-index.html) surface with a keyboard. Prototype on desktop, then launch it as the only visible program under [Cage](https://github.com/cage-kiosk/cage) on Wayland. Nura publishes an [ARM64 base package for Cage](https://pkgs.nura.eco/package/main/postmarketos/aarch64/postmarketos-base-ui-cage). The Android preview is a behavioral reference. Its Java UI does not run directly on native Linux.
2. Save originals to local files and SQLite. Build a durable queue for transcription and optional export. Compare [whisper.cpp](https://github.com/ggml-org/whisper.cpp) base.en and small.en with short voice notes from a quiet room and a noisy street. Measure errors, processing time, energy use and memory on the actual phone. Keep the audio if recognition fails.
3. Use explicit commands for saved actions. For open questions, have the user choose which passages can leave the device. Start with a hosted or self-hosted tutor behind a small service. Keep provider credentials on the service. Keep answers separate from the user’s words. Include source excerpts in the answer view, with no general web navigation. Do not give model output shell access.
4. Add the forgotten phone controls before removing the desktop. Include Wi-Fi setup, time, battery, brightness, volume, lock and unlock, safe reboot, software update, data export and a recovery path. Add a dialer and SMS only after testing the modem and the specific carrier’s LTE voice support.
5. Package the shell and services into a handset-specific image with [pmbootstrap](https://docs.nura.eco/pmbootstrap/main/index.html). Test a clean flash, a failed upgrade and restoration of notes from backup. Publish device compatibility and recovery instructions with any future downloadable image.

## Decide after one week

Track missed captures, seconds until you can put the phone away, prompts reused without rewriting, and whether you remember an explanation the next day. If you rarely repeat a prompt, simplify how commands are named before building an operating system around them.
