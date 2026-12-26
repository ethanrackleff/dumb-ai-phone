package org.stillphone.preview;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Original text and recordings stay apart from the commands that read them. */
final class Notebook extends SQLiteOpenHelper {
    Notebook(Context ctx) {
        super(ctx, "notebook.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY, ts INTEGER NOT NULL, body TEXT NOT "
                   + "NULL, audio TEXT)");
        db.execSQL("CREATE TABLE shortcuts(key TEXT PRIMARY KEY, name TEXT NOT NULL, prompt TEXT "
                   + "NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to) {
        throw new IllegalStateException("Unsupported notebook version");
    }

    void add(String text, String audio) {
        ContentValues v = new ContentValues();
        v.put("ts", System.currentTimeMillis());
        v.put("body", text);
        v.put("audio", audio);
        getWritableDatabase().insertOrThrow("notes", null, v);
    }

    Cursor notes(String query, int limit) {
        return getReadableDatabase().rawQuery(
            "SELECT id,ts,body,audio FROM notes WHERE instr(lower(body),lower(?))>0 ORDER BY id "
            + "DESC LIMIT ?",
            new String[] {query, Integer.toString(limit)});
    }

    void remove(long id) {
        getWritableDatabase().delete("notes", "id=?", new String[] {Long.toString(id)});
    }

    void create(String name, String prompt) {
        ContentValues v = new ContentValues();
        v.put("key", Prompts.normalize(name));
        v.put("name", name.trim());
        v.put("prompt", prompt);
        getWritableDatabase().insertOrThrow("shortcuts", null, v);
    }

    Cursor aliases() {
        return getReadableDatabase().rawQuery(
            "SELECT name,prompt FROM shortcuts ORDER BY key", null);
    }

    String resolve(String name) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT prompt FROM shortcuts WHERE key=?",
                 new String[] {Prompts.normalize(name)})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    void forget(String name) {
        getWritableDatabase().delete("shortcuts", "key=?", new String[] {Prompts.normalize(name)});
    }
}
