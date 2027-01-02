package com.gitwallaby.bodymake;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 食事記録の小さな窓(ウィジェット『食事記録』と、食事の通知を押したとき)。1行 = 食品・成分・数値・単位 の4つ。欠けている欄があってもよい。
 * 下のボタン: 『食品を追加』= 空の行を1つ増やす / 『成分を追加』= 食品の欄が無い行を増やす(すぐ上の食品と同じ食品の分) / 『送信』= 全部の行を入れて閉じる(アプリ本体は開かない。何か入れるまで押せない) / 『閉じる』。
 * 食品だけの行は、その食品の単位量の数字を、次に開いたページが入れる。食品が空の行は、栄養素だけの記録になる。
 * 候補から食品を選ぶと、欄には短い名前(通称か、括弧の中を外した名前)が入り、正式な名前は下に小さく出る。記録に入るのは正式な名前(欄を打ち直したら、打ったとおり)。
 * 候補(QuickKcal.choices)= ページから受け取ったもの + まだページに渡していない行の言葉。候補に無い言葉もそのまま打てて、次から候補に出る。
 */
public class KcalActivity extends Activity {
    private static final String ROWS = "rows";
    private static final String FULL = "f"; // 選んだ食品の正式な名前(窓の中だけ)
    private static final String SUB = "s"; // 『成分を追加』で増えた行の印(窓の中だけ)
    private LinearLayout box;
    private ScrollView scroll;
    private KcalWords.Word[] foods;
    private KcalWords.Word[] nuts;
    private KcalWords.Word[] units;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_kcal);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        box = findViewById(R.id.kcal_rows);
        scroll = findViewById(R.id.kcal_scroll);
        foods = QuickKcal.foods(this);
        nuts = QuickKcal.words(this, QuickKcal.NUTS, R.array.kcal_nuts);
        units = QuickKcal.words(this, QuickKcal.UNITS, R.array.kcal_units);
        JSONArray old = new JSONArray();
        if (state != null) {
            try {
                old = new JSONArray(state.getString(ROWS, "[]"));
            } catch (JSONException e) {
                old = new JSONArray();
            }
        }
        for (int i = 0; i < old.length(); i++) if (old.optJSONObject(i) != null) row(old.optJSONObject(i));
        if (box.getChildCount() == 0) row(new JSONObject());
        findViewById(R.id.kcal_add).setOnClickListener(v -> more(false));
        findViewById(R.id.kcal_more).setOnClickListener(v -> more(true));
        findViewById(R.id.kcal_send).setOnClickListener(v -> send());
        findViewById(R.id.kcal_close).setOnClickListener(v -> finish());
        last().findViewById(sub(last()) ? R.id.kcal_nut : R.id.kcal_food).requestFocus();
        paint();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        JSONArray a = new JSONArray();
        for (int i = 0; i < box.getChildCount(); i++) a.put(read(box.getChildAt(i), true));
        out.putString(ROWS, a.toString());
    }

    private View last() {
        return box.getChildAt(box.getChildCount() - 1);
    }

    /** 『成分を追加』で増えた行(食品の欄が無い)か */
    private static boolean sub(View r) {
        return r.findViewById(R.id.kcal_food).getVisibility() != View.VISIBLE;
    }

    /** 1行足す。中身は x から */
    private void row(JSONObject x) {
        View r = getLayoutInflater().inflate(R.layout.row_kcal, box, false);
        if (x.optBoolean(SUB)) r.findViewById(R.id.kcal_food).setVisibility(View.INVISIBLE); // 場所は残して、上の行と欄の位置をそろえる
        TextWatcher w = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void afterTextChanged(Editable s) {
                paint();
            }
        };
        fill(r, R.id.kcal_food, x.optString("t"), w);
        fill(r, R.id.kcal_nut, x.optString("c"), w);
        fill(r, R.id.kcal_num, x.optString("n"), w);
        fill(r, R.id.kcal_unit, x.optString("u"), w);
        AutoCompleteTextView food = r.findViewById(R.id.kcal_food);
        full(r, x.optString(FULL));
        food.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void afterTextChanged(Editable s) {
                full(r, ""); // 打ち直したら、選んだ食品ではなくなる(選んだときは、このあとに入れ直す)
            }
        });
        food.setOnItemClickListener((parent, v, i, id) -> {
            full(r, ((KcalWords.Word) parent.getItemAtPosition(i)).name);
            paint();
        });
        suggest(food, foods, false);
        suggest(r.findViewById(R.id.kcal_nut), nuts, true);
        AutoCompleteTextView unit = r.findViewById(R.id.kcal_unit);
        suggest(unit, units, true);
        unit.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            send();
            return true;
        });
        box.addView(r);
    }

    /* 選んだ食品の正式な名前を覚える(空 = 打ったまま)。欄の名前と違うときだけ、下に出す */
    private static void full(View r, String name) {
        TextView t = r.findViewById(R.id.kcal_full);
        t.setText(name);
        t.setVisibility(name.isEmpty() || name.equals(text(r, R.id.kcal_food)) ? View.GONE : View.VISIBLE);
    }

    /* 行ごとに同じ番号の欄が並ぶので、画面を作り直すときの中身は自分で戻す */
    private static void fill(View r, int id, String s, TextWatcher w) {
        EditText e = r.findViewById(id);
        e.setSaveEnabled(false);
        e.setText(s);
        e.addTextChangedListener(w);
    }

    /* 候補。打つと絞り込む。欄を押すと全部出す。auto = 空の欄に来ただけでも出す(食品は、開いてすぐ下が隠れないように、押すか打つまで出さない) */
    private void suggest(AutoCompleteTextView v, KcalWords.Word[] list, boolean auto) {
        v.setAdapter(new KcalWords(this, list));
        v.setThreshold(1);
        v.setOnFocusChangeListener((x, on) -> {
            if (auto && on && v.length() == 0 && !isFinishing()) v.post(() -> open(v));
        });
        v.setOnClickListener(x -> open(v));
    }

    private void open(AutoCompleteTextView v) {
        if (isFinishing() || !v.hasFocus() || v.getWindowToken() == null) return;
        ((KcalWords) v.getAdapter()).reset();
        if (v.getAdapter().getCount() > 0) v.showDropDown();
    }

    private static String text(View r, int id) {
        return ((TextView) r.findViewById(id)).getText().toString().trim();
    }

    private static JSONObject read(View r, boolean keep) {
        JSONObject x = new JSONObject();
        try {
            String name = text(r, R.id.kcal_full);
            x.put("t", sub(r) ? "" : keep || name.isEmpty() ? text(r, R.id.kcal_food) : name).put("n", text(r, R.id.kcal_num)).put("c", text(r, R.id.kcal_nut));
            if (!text(r, R.id.kcal_unit).isEmpty()) x.put("u", text(r, R.id.kcal_unit));
            if (keep && sub(r)) x.put(SUB, true);
            if (keep) x.put(FULL, name);
        } catch (JSONException e) {
            // 文字だけなので起きない
        }
        return x;
    }

    /** 送る行。『成分を追加』の行には、すぐ上の食品の名前を付ける。何も入っていない行は除く */
    private JSONArray rows() {
        JSONArray a = new JSONArray();
        String food = "";
        for (int i = 0; i < box.getChildCount(); i++) {
            View r = box.getChildAt(i);
            JSONObject x = read(r, false);
            if (!sub(r)) food = x.optString("t");
            boolean bare = x.optString("n").isEmpty() && x.optString("c").isEmpty();
            if (bare && (sub(r) || food.isEmpty())) continue;
            if (x.optString("n").isEmpty()) x.remove("u");
            try {
                a.put(x.put("t", food));
            } catch (JSONException e) {
                // 文字だけなので起きない
            }
        }
        return a;
    }

    private void more(boolean nut) {
        JSONObject x = new JSONObject();
        try {
            x.put(SUB, nut);
        } catch (JSONException e) {
            // 起きない
        }
        row(x);
        last().findViewById(nut ? R.id.kcal_nut : R.id.kcal_food).requestFocus();
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        paint();
    }

    private void paint() {
        findViewById(R.id.kcal_send).setEnabled(rows().length() > 0);
    }

    private void send() {
        if (isFinishing()) return; // 2回押しても1回だけ
        JSONArray a = rows();
        if (a.length() == 0) return;
        boolean ok;
        try {
            ok = QuickKcal.add(this, new JSONObject().put(ROWS, a));
        } catch (JSONException e) {
            ok = false;
        }
        Toast.makeText(getApplicationContext(), getString(ok ? R.string.kcal_done : R.string.kcal_bad), Toast.LENGTH_SHORT).show();
        if (ok) finish();
    }
}
