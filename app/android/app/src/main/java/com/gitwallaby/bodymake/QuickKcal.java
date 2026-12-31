package com.gitwallaby.bodymake;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * アプリを開かずに入れたものの置き場(食事の通知の入力欄・ウィジェット『食事記録』の小窓・計画の通知とウィジェット)。ページが次に開いたときに BmQuick が渡して、渡し終えた分を消す。
 * 1件 = { id, at: 入れた時刻(ミリ秒) } + 食事 { rows: [{ t: 食品, n: 数値, u: 単位(あるときだけ), c: 成分 }] } か { text: 打った1行 } / 計画 { type: "train", date, st: go(これから)・part(途中)・done(達成) }
 * 小窓の『単位』『成分』の候補も、ページから受け取って覚える(setChoices・choices)
 * 前の版が書いた { id, k, at } は、そのまま渡す(ページ側が読む)
 */
final class QuickKcal {
    private static final String PREF = "bm_quick";
    private static final String LIST = "list";
    static final String UNITS = "units";
    static final String NUTS = "nuts";
    /** 入ったことを、開いているページに知らせる口(BmQuickPlugin が入れる) */
    static volatile Runnable changed = null;

    private QuickKcal() {}

    private static SharedPreferences pref(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static synchronized JSONArray list(Context c) {
        try {
            return new JSONArray(pref(c).getString(LIST, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** 番号と時刻を付けて入れる。書けたら true */
    static boolean add(Context c, JSONObject x) {
        boolean ok;
        synchronized (QuickKcal.class) {
            JSONArray a = list(c);
            try {
                a.put(x.put("id", UUID.randomUUID().toString()).put("at", System.currentTimeMillis()));
            } catch (JSONException e) {
                return false;
            }
            ok = pref(c).edit().putString(LIST, a.toString()).commit();
        }
        Runnable r = changed;
        if (ok && r != null) r.run();
        return ok;
    }

    /** 小窓の候補(k = UNITS か NUTS)を覚える */
    static void setChoices(Context c, String k, JSONArray a) {
        pref(c).edit().putString(k, a.toString()).apply();
    }

    /** 小窓の候補。まだ受け取っていなければ、はじめの並び res */
    static String[] choices(Context c, String k, int res) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(pref(c).getString(k, "[]"));
            for (int i = 0; i < a.length(); i++) if (!a.optString(i).isEmpty()) out.add(a.optString(i));
        } catch (JSONException e) {
            out.clear();
        }
        return out.isEmpty() ? c.getResources().getStringArray(res) : out.toArray(new String[0]);
    }

    static synchronized void drop(Context c, List<String> ids) {
        JSONArray a = list(c);
        JSONArray left = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x != null && !ids.contains(x.optString("id"))) left.put(x);
        }
        pref(c).edit().putString(LIST, left.toString()).commit();
    }
}
