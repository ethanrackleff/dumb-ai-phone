# Dumb AI Phone

**Still** is the working name of the Android prototype. The first device is a BOOX Palma 3 running its existing OS. A native Linux image is a longer-term experiment.

[Palma setup and tests](docs/PALMA.md) · [Linux design notes](LINUX.md)

Still tests one question. Can a single writing surface replace the trip through an app drawer when you have a thought, a question, or a familiar task?

This is a native Android 10+ preview, version 0.1. It works as a regular app and optionally as the Home screen. It does not flash a phone, change default apps automatically, disable the system browser or lock you in. It has no dialer, emergency dialer, SMS client, or lock screen. Keep your primary phone available. Use expendable test notes.

## Try it in two minutes

1. Install the signed preview APK on a spare Android phone. Open Still like any other app. If installation from this source needs a temporary Android permission, turn it off again afterward.
2. Type “I want to try reading outside after lunch” and tap **Save**. Open **Notebook** to check that it was stored. Tap a note to read or delete it.
3. Type “What did I write about reading?” and tap **Ask**. Tap **Save this search** and name it **Books**. Save another note containing “reading”. Type **Books** and tap **Ask**. Both notes should now appear. This tests reusing an instruction against changing information.
4. Tap **Voice**, grant microphone access if desired, speak for a few seconds, then **Stop and save**. Open the entry in Notebook and tap **Play audio**. A typed draft becomes the audio note’s caption. Recording ends on leaving the screen or after ten minutes.
5. Tap **Try a prompt** and choose the weather example. Save it as **Ride**. Try the E Ink question and answer the follow-up before you reveal the explanation.
6. Optionally open **••• → Android Home settings** and select Still. To undo, use the same control to choose your previous launcher. The system Settings app also has a default Home app selector. Restore your launcher before uninstalling.

## What runs locally

- The notebook stores typed notes, captions, dates, named prompts and the active text draft locally. Audio lives in the app’s private files. Removing a shortcut leaves notes intact. Uninstalling or clearing storage removes the app’s data. There is no export, sync or recovery service.
- A saved command stores the original question, never a frozen answer. Lookups use literal, contiguous text in notes and captions, with ASCII case folding. Use **Find** followed by a phrase or “What did I write about …?” Audio is not transcribed.
- Two fixed, labeled examples show a forecast and a short tutorial. Neither uses a network, live weather, or an AI model. The tutorial describes [E Ink’s two-particle display](https://www.eink.com/tech/detail/How_it_works). Other questions can be saved by name, but remain unanswered until an AI service is added.
- Android’s only requested permission is RECORD_AUDIO, requested when you choose Voice. The app contains no browser, Internet permission, analytics, external SDK, model or account integration. System services such as your keyboard remain under Android’s control.

## Build and test

**Android Studio.** Open the project root, sync Gradle 8.13 and select the app module. Use the debug variant. On a new checkout, run `bash build.sh` before the first sync if you plan to switch between builds from the script and Android Studio. Otherwise Studio uses its standard debug key. Keep the private signer out of version control.

**Command line.** Use macOS or Linux with JDK 17 or 21, Android SDK Platform 35, Build Tools 35.0.0, Bash, zip and OpenSSL. The script detects the usual macOS Android Studio paths. Set ANDROID_HOME and JAVA_HOME when needed.

```sh
bash build.sh
bash test.sh
```

The APK is written to `build/Still-preview.apk`. The build script checks the signature and alignment. It generates a private preview signer in `build/.signing` on first use. Keep that directory private. An independent build creates its own signer and cannot replace a differently signed installation in place. Uninstalling deletes notes.

The initial preview passed build, signature, alignment and Android lint checks. The prompt suite includes 44 checks. Device validation is pending. Use the [Palma checklist](docs/PALMA.md) before relying on the preview for real notes.

## Where to work next

- `MainActivity.java` implements the writing surface, notebook, answer screens, and Home role. `Prompts.java` maps supported phrases to actions. `Notebook.java` stores notes and aliases. `Voice.java` records and plays AAC audio.
- Read [the Linux build plan](LINUX.md) for the product design and the path from a preview to a device-specific image.
