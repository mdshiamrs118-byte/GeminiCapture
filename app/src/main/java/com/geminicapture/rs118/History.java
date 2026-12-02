package com.geminicapture.rs118;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class History extends SQLiteOpenHelper {
    private static History inst;

    private static synchronized History get(Context c) {
        if (inst == null) inst = new History(c.getApplicationContext());
        return inst;
    }

    private History(Context c) { super(c, "history.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE h(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, ch TEXT, src TEXT, via TEXT, txt TEXT)");
    }
    @Override public void onUpgrade(SQLiteDatabase d, int o, int n) { }

    static synchronized void add(Context c, String ch, String src, String via, String txt) {
        SQLiteDatabase d = get(c).getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("ts", System.currentTimeMillis());
        v.put("ch", ch); v.put("src", src); v.put("via", via); v.put("txt", txt);
        d.insert("h", null, v);
        d.execSQL("DELETE FROM h WHERE id NOT IN (SELECT id FROM h ORDER BY id DESC LIMIT " + Prefs.historyMax(c) + ")");
    }

    /** Rows: ts, channel, source, via, text (newest first). */
    static synchronized List<String[]> query(Context c, String q) {
        List<String[]> out = new ArrayList<>();
        Cursor cur = get(c).getReadableDatabase().rawQuery(
                "SELECT ts,ch,src,via,txt FROM h WHERE txt LIKE ? ORDER BY id DESC LIMIT 300",
                new String[]{"%" + q + "%"});
        while (cur.moveToNext())
            out.add(new String[]{cur.getString(0), cur.getString(1), cur.getString(2), cur.getString(3), cur.getString(4)});
        cur.close();
        return out;
    }

    static synchronized void clearAll(Context c) { get(c).getWritableDatabase().execSQL("DELETE FROM h"); }
}
