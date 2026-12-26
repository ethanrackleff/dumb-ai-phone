package org.stillphone.preview;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;
import static android.view.ViewGroup.LayoutParams.*;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Single-surface concept. It can be opened normally or selected as Home. */
public final class MainActivity extends Activity {
    static final int PAPER = 0xfff8f7f2, INK = 0xff181916, GRAY = 0xff60625b, RULE = 0xffd6d6ce;
    static final String WEATHER = "What is the weather?", LESSON = "How does E Ink work?";
    LinearLayout root, page;
    EditText editor;
    TextView playButton;
    Notebook db;
    Voice voice;
    String draft = "";
    boolean recording, atHome;
    Runnable goBack;
    long started;
    final Handler handler = new Handler(Looper.getMainLooper());

    int dp(float d) {
        return Math.round(d * getResources().getDisplayMetrics().density);
    }
    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void space(LinearLayout l, int h) {
        l.addView(new Space(this), 1, dp(h));
    }
    void stretch(LinearLayout l) {
        l.addView(new Space(this), new LinearLayout.LayoutParams(0, 0, 1));
    }
    void line(LinearLayout l) {
        View v = new View(this);
        v.setBackgroundColor(RULE);
        l.addView(v, MATCH_PARENT, Math.max(1, dp(.8f)));
    }
    TextView label(String s, float size, int color, boolean book) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setTypeface(Typeface.create(book ? "serif" : "sans-serif", Typeface.NORMAL));
        v.setLineSpacing(dp(2), 1);
        v.setIncludeFontPadding(false);
        return v;
    }
    TextView caption(String s) {
        TextView t = label(s.toUpperCase(Locale.US), 11, GRAY, false);
        t.setTypeface(Typeface.create("sans-serif-medium", 0));
        t.setLetterSpacing(.13f);
        return t;
    }
    TextView button(String s, boolean filled, Runnable act) {
        TextView t = label(s, 16, filled ? PAPER : INK, false);
        t.setTypeface(Typeface.create("sans-serif-medium", 0));
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(50));
        t.setPadding(dp(13), dp(11), dp(13), dp(11));
        GradientDrawable g = new GradientDrawable();
        g.setColor(filled ? INK : PAPER);
        g.setCornerRadius(dp(30));
        if (!filled)
            g.setStroke(dp(1), RULE);
        t.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(filled ? 0x44ffffff : 0x18000000), g, null));
        t.setFocusable(true);
        t.setOnClickListener(v -> act.run());
        t.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(
                View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Button");
            }
        });
        return t;
    }
    TextView textButton(String s, Runnable action) {
        TextView t = button(s, false, action);
        t.setBackgroundResource(android.R.drawable.list_selector_background);
        t.setPadding(dp(5), dp(8), dp(5), dp(8));
        return t;
    }
    void say(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
    String date(long ms, String format) {
        return new SimpleDateFormat(format, Locale.US).format(new Date(ms));
    }
    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        db = new Notebook(this);
        voice = new Voice(this);
        draft = getPreferences(0).getString("draft", "");
        root = column();
        root.setBackgroundColor(PAPER);
        root.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, i) -> {
                Insets s = i.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(s.left, s.top, s.right, s.bottom);
                return i;
            });
        }
        setContentView(root);
        home();
    }

    void keepDraft() {
        if (editor != null)
            draft = editor.getText().toString();
        getPreferences(0).edit().putString("draft", draft).apply();
    }
    void clearDraft() {
        if (editor != null)
            editor.setText("");
        draft = "";
        keepDraft();
    }
    void stopSound() {
        voice.stopPlaying();
        if (playButton != null)
            playButton.setText("Play audio");
        playButton = null;
    }
    void reset(Runnable back) {
        keepDraft();
        editor = null;
        stopSound();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(root.getWindowToken(), 0);
        root.removeAllViews();
        root.requestFocus();
        goBack = back;
        atHome = back == null;
        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(false);
        page = column();
        page.setPadding(dp(24), dp(14), dp(24), dp(22));
        scroller.addView(page, MATCH_PARENT, WRAP_CONTENT);
        root.addView(scroller, MATCH_PARENT, MATCH_PARENT);
    }
    void header(String title, Runnable back) {
        reset(back);
        LinearLayout head = row();
        head.addView(textButton("‹  Back", back));
        stretch(head);
        head.addView(caption(title));
        page.addView(head);
        space(page, 10);
        line(page);
        space(page, 26);
    }
    void title(String s) {
        page.addView(label(s, 31, INK, true));
        space(page, 18);
    }
    void body(String s) {
        TextView t = label(s, 18, INK, false);
        t.setLineSpacing(dp(4), 1);
        t.setTextIsSelectable(true);
        page.addView(t);
        space(page, 18);
    }
    void hint(String s) {
        page.addView(label(s, 15, GRAY, false));
        space(page, 18);
    }
    void primary(String s, Runnable r) {
        page.addView(button(s, true, r), MATCH_PARENT, WRAP_CONTENT);
        space(page, 10);
    }
    void secondary(String s, Runnable r) {
        page.addView(button(s, false, r), MATCH_PARENT, WRAP_CONTENT);
        space(page, 10);
    }

    void home() {
        reset(null);
        LinearLayout bar = row();
        TextView word = label("Still", 29, INK, true);
        bar.addView(word);
        stretch(bar);
        bar.addView(textButton("Notebook", () -> notes("", 75)));
        TextView settings = textButton("•••", this::options);
        settings.setMinWidth(dp(49));
        settings.setContentDescription("Settings and shortcuts");
        bar.addView(settings);
        page.addView(bar);
        space(page, 12);
        line(page);
        space(page, 25);
        page.addView(caption(date(System.currentTimeMillis(), "EEEE, MMMM d")));
        space(page, 15);
        editor = new EditText(this);
        editor.setHint("What’s on your mind?");
        editor.setHintTextColor(0xff797a72);
        editor.setTextColor(INK);
        editor.setTextSize(30);
        editor.setTypeface(Typeface.SERIF);
        editor.setGravity(Gravity.START | Gravity.TOP);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editor.setTypeface(Typeface.SERIF);
        editor.setBackground(null);
        editor.setPadding(0, 0, 0, dp(8));
        editor.setFilters(new InputFilter[] {new InputFilter.LengthFilter(16000)});
        editor.setMinLines(3);
        editor.setMaxLines(7);
        editor.setText(draft);
        editor.setSelection(draft.length());
        page.addView(editor, MATCH_PARENT, WRAP_CONTENT);
        page.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1));
        TextView prompts = textButton("Try a prompt   ↗", this::examples);
        prompts.setTextSize(15);
        prompts.setTextColor(GRAY);
        page.addView(prompts);
        line(page);
        space(page, 16);
        LinearLayout actions = row();
        TextView record = button("Voice", false, this::mic);
        record.setContentDescription("Record a voice note");
        if (getResources().getConfiguration().screenWidthDp >= 350
            && getResources().getConfiguration().fontScale <= 1.2f)
            record.setCompoundDrawablesWithIntrinsicBounds(R.drawable.mic, 0, 0, 0);
        record.setCompoundDrawablePadding(dp(6));
        actions.addView(record);
        stretch(actions);
        TextView ask = textButton("Ask", () -> ask(editor.getText().toString().trim()));
        ask.setMinWidth(dp(59));
        actions.addView(ask);
        TextView save = button("Save", true, () -> {
            String text = editor.getText().toString().trim();
            if (text.isEmpty()) {
                say("Write a thought or tap Voice.");
                return;
            }
            saveNote(text, null);
        });
        save.setMinWidth(dp(86));
        actions.addView(save);
        page.addView(actions);
    }

    void saveNote(String text, String file) {
        try {
            db.add(text, file);
        } catch (SQLiteException ex) {
            if (file != null)
                voice.delete(file);
            say("Couldn’t save. Check free space.");
            if (file != null)
                home();
            return;
        }
        clearDraft();
        home();
        say(file == null ? "Saved to notebook" : "Voice note saved");
    }
    void mic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, 12);
            return;
        }
        try {
            voice.start(() -> {
                if (!recording)
                    return;
                recording = false;
                handler.removeCallbacksAndMessages(null);
                home();
                say("Audio interrupted. Recording couldn’t be saved.");
            });
        } catch (Exception ex) {
            say("Microphone unavailable.");
            return;
        }
        recording = true;
        started = SystemClock.elapsedRealtime();
        reset(this::finishRecording);
        space(page, 42);
        page.addView(caption("Voice note"));
        space(page, 22);
        title("Listening…");
        TextView clock = label("00:00", 48, INK, false);
        page.addView(clock);
        space(page, 18);
        hint("Audio stays on this device. Recording stops and saves when you leave this screen or "
             + "after ten minutes.");
        if (!draft.trim().isEmpty())
            body(draft);
        page.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1));
        primary("Stop and save", this::finishRecording);
        secondary("Discard audio", () -> {
            recording = false;
            handler.removeCallbacksAndMessages(null);
            voice.cancel();
            home();
        });
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (!recording)
                    return;
                long secs = (SystemClock.elapsedRealtime() - started) / 1000;
                if (secs >= 600) {
                    finishRecording();
                    return;
                }
                clock.setText(String.format(Locale.US, "%02d:%02d", secs / 60, secs % 60));
                handler.postDelayed(this, 250);
            }
        });
    }
    void finishRecording() {
        if (!recording)
            return;
        recording = false;
        handler.removeCallbacksAndMessages(null);
        String name;
        try {
            name = voice.finish();
        } catch (Exception ex) {
            say("Couldn’t save. Recording too short or interrupted.");
            home();
            return;
        }
        saveNote(draft.trim(), name);
    }
    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 12 && results.length > 0 && results[0] == PERMISSION_GRANTED && atHome)
            mic();
        else if (code == 12)
            say("Recording needs microphone access. You can still type.");
    }
    @Override
    protected void onPause() {
        if (recording)
            finishRecording();
        keepDraft();
        stopSound();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        voice.cancel();
        stopSound();
        db.close();
        super.onDestroy();
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            if (recording)
                finishRecording();
            else
                home();
        }
    }
    @Override
    public void onBackPressed() {
        if (goBack != null)
            goBack.run();
        else if (!getIntent().hasCategory(Intent.CATEGORY_HOME))
            moveTaskToBack(true);
    }

    void examples() {
        header("Prompts", this::home);
        title("Ask once. Keep the question.");
        hint("Name a question, then type its name and tap Ask to run it again.");
        page.addView(caption("On this device"));
        space(page, 14);
        secondary("What did I write about reading?", () -> ask("What did I write about reading?"));
        hint("You can search any word in your notes. Try “Find” followed by a topic.");
        page.addView(caption("Sample answers  ·  offline"));
        space(page, 14);
        secondary(WEATHER, () -> ask(WEATHER));
        secondary(LESSON, () -> ask(LESSON));
        space(page, 14);
        aliases();
    }
    void aliases() {
        try (Cursor c = db.aliases()) {
            if (!c.moveToFirst())
                return;
            page.addView(caption("Saved prompts"));
            space(page, 12);
            do {
                final String name = c.getString(0), prompt = c.getString(1);
                line(page);
                space(page, 6);
                LinearLayout alias = row();
                TextView run = textButton(name, () -> answer(prompt));
                run.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                alias.addView(run, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
                TextView remove =
                    textButton("Remove", () -> confirm("Remove “" + name + "”?", () -> {
                        db.forget(name);
                        examples();
                    }));
                remove.setTextSize(14);
                remove.setTextColor(GRAY);
                alias.addView(remove);
                page.addView(alias);
                hint(prompt);
            } while (c.moveToNext());
        }
    }
    void ask(String text) {
        if (text.isEmpty()) {
            examples();
            return;
        }
        String found = db.resolve(text);
        answer(found == null ? text : found);
    }
    void answer(String prompt) {
        Prompts.Kind kind = Prompts.kind(prompt);
        if (kind == Prompts.Kind.SEARCH) {
            notes(Prompts.keyword(prompt), 75, prompt);
            return;
        }
        header("Ask", this::home);
        page.addView(caption(
            kind == Prompts.Kind.UNSUPPORTED ? "Offline preview" : "Sample answer  ·  offline"));
        space(page, 16);
        title(prompt);
        if (kind == Prompts.Kind.WEATHER) {
            hint("Illustration only. No live forecast or location.");
            line(page);
            space(page, 24);
            page.addView(label("58°F", 52, INK, true));
            space(page, 12);
            body("Overcast. Dry until noon, with light rain expected after 1 pm.");
            hint("Wind from the west at 8 mph.");
        } else if (kind == Prompts.Kind.LESSON) {
            body("Think of a tiny transparent capsule holding black and white particles with "
                 + "opposite electric charges. An electric field brings one color to the surface. "
                 + "Light bounces off that surface, much like ink on paper.");
            line(page);
            space(page, 24);
            body("Why is a typical E Ink page easy to read in bright sunlight?");
            TextView reveal = button("Check your answer", false, () -> {});
            reveal.setOnClickListener(v -> {
                reveal.setText("Sunlight illuminates the page. The display reflects that light "
                               + "back to you, so the image stays visible.");
                reveal.setTextColor(INK);
                reveal.setTextSize(17);
                reveal.setGravity(Gravity.START);
                reveal.setTypeface(Typeface.DEFAULT);
                reveal.setBackground(null);
                reveal.setClickable(false);
                reveal.setPadding(0, 0, 0, dp(8));
            });
            page.addView(reveal, MATCH_PARENT, WRAP_CONTENT);
            space(page, 18);
            hint("Source · E Ink, How It Works (two-particle displays)");
        } else {
            body("This preview can search your notes and show two sample answers. You can keep "
                 + "this question for later.");
            secondary("Try a sample", this::examples);
        }
        space(page, 6);
        primary("Save as shortcut", () -> shortcut(prompt));
        secondary("Done", () -> {
            if (prompt.equals(draft.trim()) || prompt.equals(db.resolve(draft.trim())))
                clearDraft();
            home();
        });
    }
    void shortcut(String prompt) {
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("Short name");
        name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(32)});
        LinearLayout wrap = column();
        wrap.setPadding(dp(22), dp(6), dp(22), 0);
        wrap.addView(name);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Name this prompt")
                                 .setMessage("Type this name and tap Ask next time.")
                                 .setView(wrap)
                                 .setNegativeButton("Cancel", null)
                                 .setPositiveButton("Save", null)
                                 .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (!Prompts.validName(n)) {
                name.setError("Enter a name.");
                return;
            }
            if (Prompts.kind(n) != Prompts.Kind.UNSUPPORTED
                && !Prompts.normalize(n).equals(Prompts.normalize(prompt))
                && (Prompts.kind(n) == Prompts.Kind.SEARCH
                    || Prompts.kind(n) != Prompts.kind(prompt))) {
                name.setError("That’s a built-in command.");
                return;
            }
            if (db.resolve(n) != null) {
                name.setError("Already saved. Pick another name.");
                return;
            }
            try {
                db.create(n, prompt);
            } catch (SQLiteException ex) {
                name.setError("Could not save this name.");
                return;
            }
            dialog.dismiss();
            if (Prompts.normalize(prompt).equals(Prompts.normalize(draft)))
                clearDraft();
            home();
            say("Saved. Type “" + n + "” and tap Ask.");
        });
    }

    void notes(String query, int limit) {
        notes(query, limit, "Find " + query);
    }
    void notes(String query, int limit, String searchPrompt) {
        header("Notebook", this::home);
        title(query.isEmpty() ? "Your notes" : "“" + query + "”");
        if (!query.isEmpty())
            secondary("Save this search", () -> shortcut(searchPrompt));
        boolean more = false;
        try (Cursor c = db.notes(query, limit + 1)) {
            if (c.getCount() == 0) {
                hint(query.isEmpty() ? "Write or record a thought on the home screen. Your notes "
                                       + "will appear here."
                                     : "No matching notes. Try another word.");
            }
            while (c.moveToNext()) {
                if (c.getPosition() >= limit) {
                    more = true;
                    break;
                }
                long id = c.getLong(0), time = c.getLong(1);
                String text = c.getString(2), audio = c.getString(3);
                line(page);
                space(page, 16);
                page.addView(caption(date(time, "MMM d, yyyy   ·   h:mm a")
                    + (audio == null ? "" : "   ·   Voice")));
                String preview = text.isEmpty() ? "Voice note" : text;
                TextView item = textButton(preview,
                    () -> detail(id, time, text, audio, () -> notes(query, limit, searchPrompt)));
                item.setTypeface(Typeface.SERIF);
                item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                item.setTextSize(21);
                item.setPadding(0, dp(8), 0, dp(16));
                item.setMaxLines(3);
                item.setEllipsize(TextUtils.TruncateAt.END);
                page.addView(item, MATCH_PARENT, WRAP_CONTENT);
            }
        }
        if (more)
            secondary("Show older notes", () -> notes(query, limit + 75, searchPrompt));
        if (!query.isEmpty())
            secondary("All notes", () -> notes("", 75));
    }
    void detail(long id, long time, String text, String audio, Runnable back) {
        header("Note", back);
        page.addView(caption(date(time, "MMMM d, yyyy   ·   h:mm a")));
        space(page, 20);
        if (!text.isEmpty()) {
            TextView t = label(text, 24, INK, true);
            t.setTextIsSelectable(true);
            page.addView(t);
            space(page, 24);
        }
        if (audio != null) {
            TextView play = button("Play audio", true, () -> {});
            play.setOnClickListener(v -> {
                if (playButton != null) {
                    stopSound();
                    return;
                }
                try {
                    voice.play(audio, () -> {
                        play.setText("Play audio");
                        playButton = null;
                    });
                    playButton = play;
                    play.setText("Stop");
                } catch (Exception ex) {
                    say("Recording unavailable.");
                }
            });
            page.addView(play, MATCH_PARENT, WRAP_CONTENT);
            space(page, 12);
        }
        if (!text.isEmpty())
            secondary("Use as prompt", () -> answer(text));
        page.addView(textButton("Delete note",
            () -> confirm("Delete this note" + (audio == null ? "" : " and audio") + "?", () -> {
                stopSound();
                db.remove(id);
                if (audio != null)
                    voice.delete(audio);
                back.run();
            })));
    }
    void confirm(String msg, Runnable yes) {
        new AlertDialog.Builder(this)
            .setTitle(msg)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove", (d, i) -> yes.run())
            .show();
    }
    void options() {
        header("Settings", this::home);
        title("Still");
        body("A quiet place to write, record, and ask questions.");
        hint("Offline preview 0.1. Notes and audio are stored here until deleted. Uninstalling "
             + "Still removes them. There is no cloud sync, transcription, or live AI.");
        secondary("Prompts and shortcuts", this::examples);
        line(page);
        space(page, 22);
        body("Optional home screen");
        hint("Select Still as Home only on a test phone. It has no app drawer or dialer. You can "
             + "return here with ••• to restore your previous launcher.");
        secondary("Android Home settings", () -> {
            try {
                startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
            } catch (ActivityNotFoundException e) {
                androidSettings();
            }
        });
        secondary("Android settings", this::androidSettings);
    }
    void androidSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (ActivityNotFoundException e) {
            say("Use the system settings menu.");
        }
    }
}
