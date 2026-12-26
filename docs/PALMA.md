# BOOX Palma 3 · First device test

Start with the stock Android installation. Keep the BOOX launcher selected. The goal is to get back to the book quickly after a thought, then recall it later.

## Install a preview

Use one installation path consistently. An APK signed by another developer cannot replace your current build in place. Do not uninstall to fix a signature error if you need your notes. This preview has no export or sync.

**Direct install.** Copy the signed preview APK to the device, open it in the file manager, and review the installation prompt. If Android requires permission for this source, revoke that permission afterward. Open **Still** as an ordinary application. It only needs microphone access to record.

**Android Studio.** Open the repository root, sync Gradle and use the app run configuration. Connect the Palma with a USB data cable and authorize this computer on the device. In the device selector verify the model and select the Palma before pressing Run. If you see another phone, leave it alone. You can also build with `bash build.sh` and install the signed file with Platform Tools.

```sh
adb devices -l
# Replace the value with the serial for the Palma. Confirm the model first.
PALMA_SERIAL='replace-with-palma-serial'
adb -s "$PALMA_SERIAL" shell getprop ro.product.model
adb -s "$PALMA_SERIAL" install -r build/Still-preview.apk
adb -s "$PALMA_SERIAL" shell am start -n org.stillphone.preview/.MainActivity
```

Do not unlock the bootloader, wipe storage or replace Android for this experiment.

## Test from a book

| Check | Procedure | Pass condition |
| --- | --- | --- |
| Capture | Start reading. Open Still, type “Reading outdoors is easier on E Ink”, save and return to the book. | Note exists once. The reading position is unchanged. |
| Recall | Ask “What did I write about reading?” and save the search as **Books**. Add a second matching note. Ask **Books**. | Both notes appear, latest first. |
| Voice | Record a short question and play it from Notebook. Deny microphone access in a separate test. | The recording is intelligible. Typing still works without audio permission. |
| Sleep | Record a test note, let the screen sleep, wake the Palma and reopen Still. Repeat with an unsaved typed draft. | Verify the recording ends and the draft returns. Record any failures. |
| Display | Try the keyboard, long notes, lists, back navigation and the sample lesson under everyday refresh settings. | Text and controls remain legible. Note ghosting, clipped controls or distracting flashes. |
| Persistence | Reopen the app after a reboot and run **Books** again. | Notes, audio and saved searches survive. |

Only after these checks, optionally test **••• → Android Home settings**. Verify you can restore the BOOX launcher before choosing Still. Some firmware may not offer a third-party Home choice. Still has no app drawer or dialer.

## Record after a week

How often did a thought interrupt reading? Which commands were worth naming? How many seconds passed from leaving a book to returning to it? Which saved questions were worth revisiting? Prioritize the most frequent source of friction before adding AI.
