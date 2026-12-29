package com.gitwallaby.bodymake;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.Normalizer;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * アプリを開かずに入れたカロリーの置き場(通知の入力欄・ウィジェット『食事記録』の共通)。ページが次に開いたときに BmQuick が渡して、渡し終えた分を消す。
 * 1件 = { id, k: 数字, at: 入れた時刻(ミリ秒) }
 */
final class QuickKcal {
    private static final String PREF = "bm_quick";
    private static final String LIST = "list";
    private static final Pattern NUM = Pattern.compile("^(\\d{1,5})(?:\\.\\d+)?(?:kcal|キロカロリー|カロリー)?$");
    /** 入ったことを、開いているページに知らせる口(BmQuickPlugin が入れる) */
    static volatile Runnable changed = null;

    private QuickKcal() {}

    private static SharedPreferences pref(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /** 打った文字 → 数字。全角・カンマ・「kcal」付きも読む。読めなければ 0 */
    static int parse(CharSequence s) {
        if (s == null) return 0;
        String t = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(java.util.Locale.ROOT).replaceAll("[,\\s]", "");
        Matcher m = NUM.matcher(t);
        if (!m.matches()) return 0;
        int k = Integer.parseInt(m.group(1));
        return k <= 20000 ? k : 0;
    }

    static synchronized JSONArray list(Context c) {
        try {
            return new JSONArray(pref(c).getString(LIST, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** 書けたら true */
    static boolean add(Context c, int k) {
        boolean ok;
        synchronized (QuickKcal.class) {
            JSONArray a = list(c);
            try {
                a.put(new JSONObject().put("id", UUID.randomUUID().toString()).put("k", k).put("at", System.currentTimeMillis()));
            } catch (JSONException e) {
                return false;
            }
            ok = pref(c).edit().putString(LIST, a.toString()).commit();
        }
        Runnable r = changed;
        if (ok && r != null) r.run();
        return ok;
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
