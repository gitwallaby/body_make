package com.gitwallaby.bodymake;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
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
 * 食事記録の小さな窓(ウィジェット『食事記録』と、食事の通知を押したとき)。1行 = 食品・数値・単位・成分 の4つ。どれか1つ入れると『追加』『送信』が出る。
 * 『追加』= 同じ形の行を1行まるごと増やす(食品は前の行の名前が入り、そのまま打てば変わる)。『送信』= 全部の行を入れて閉じる(アプリ本体は開かない)。欠けている欄があってもよい。
 * 単位と成分の候補は、アプリの選択肢(QuickKcal.choices)。候補に無い言葉もそのまま打てる。
 */
public class KcalActivity extends Activity {
    private static final String ROWS = "rows";
    private LinearLayout box;
    private ScrollView scroll;
    private String[] units;
    private String[] nuts;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_kcal);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        box = findViewById(R.id.kcal_rows);
        scroll = findViewById(R.id.kcal_scroll);
        units = QuickKcal.choices(this, QuickKcal.UNITS, R.array.kcal_units);
        nuts = QuickKcal.choices(this, QuickKcal.NUTS, R.array.kcal_nuts);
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
        findViewById(R.id.kcal_add).setOnClickListener(v -> more());
        findViewById(R.id.kcal_send).setOnClickListener(v -> send());
        findViewById(R.id.kcal_close).setOnClickListener(v -> finish());
        last().findViewById(R.id.kcal_food).requestFocus();
        paint();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        JSONArray a = new JSONArray();
        for (int i = 0; i < box.getChildCount(); i++) a.put(read(box.getChildAt(i)));
        out.putString(ROWS, a.toString());
    }

    private View last() {
        return box.getChildAt(box.getChildCount() - 1);
    }

    /** 1行足す。中身は x から */
    private void row(JSONObject x) {
        View r = getLayoutInflater().inflate(R.layout.row_kcal, box, false);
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
        fill(r, R.id.kcal_num, x.optString("n"), w);
        fill(r, R.id.kcal_unit, x.optString("u"), w);
        fill(r, R.id.kcal_nut, x.optString("c"), w);
        suggest(r.findViewById(R.id.kcal_unit), units);
        AutoCompleteTextView nut = r.findViewById(R.id.kcal_nut);
        suggest(nut, nuts);
        nut.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            send();
            return true;
        });
        box.addView(r);
    }

    /* 行ごとに同じ番号の欄が並ぶので、画面を作り直すときの中身は自分で戻す */
    private static void fill(View r, int id, String s, TextWatcher w) {
        EditText e = r.findViewById(id);
        e.setSaveEnabled(false);
        e.setText(s);
        e.addTextChangedListener(w);
    }

    /* 候補は、欄が空なら全部出す */
    private void suggest(AutoCompleteTextView v, String[] list) {
        v.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, list));
        v.setThreshold(1);
        v.setOnFocusChangeListener((x, on) -> {
            if (on && v.length() == 0 && !isFinishing()) v.post(() -> open(v));
        });
        v.setOnClickListener(x -> open(v));
    }

    private void open(AutoCompleteTextView v) {
        if (!isFinishing() && v.hasFocus() && v.getWindowToken() != null) v.showDropDown();
    }

    private static String text(View r, int id) {
        return ((TextView) r.findViewById(id)).getText().toString().trim();
    }

    private static JSONObject read(View r) {
        JSONObject x = new JSONObject();
        try {
            x.put("t", text(r, R.id.kcal_food)).put("n", text(r, R.id.kcal_num)).put("c", text(r, R.id.kcal_nut));
            if (!text(r, R.id.kcal_unit).isEmpty()) x.put("u", text(r, R.id.kcal_unit));
        } catch (JSONException e) {
            // 文字だけなので起きない
        }
        return x;
    }

    /** 送る行。何も入っていない行と、ほかの行と同じ食品の名前だけの行は除く */
    private JSONArray rows() {
        JSONArray a = new JSONArray();
        for (int i = 0; i < box.getChildCount(); i++) {
            JSONObject x = read(box.getChildAt(i));
            boolean bare = x.optString("n").isEmpty() && x.optString("c").isEmpty();
            if (bare && (x.optString("t").isEmpty() || same(x.optString("t"), i))) continue;
            if (x.optString("n").isEmpty()) x.remove("u");
            a.put(x);
        }
        return a;
    }

    /* 同じ食品が、数値か成分のある行か、前の行にあるか */
    private boolean same(String t, int me) {
        for (int i = 0; i < box.getChildCount(); i++) {
            View r = box.getChildAt(i);
            if (i == me || !t.equals(text(r, R.id.kcal_food))) continue;
            if (i < me || text(r, R.id.kcal_num).length() + text(r, R.id.kcal_nut).length() > 0) return true;
        }
        return false;
    }

    private void more() {
        JSONObject x = new JSONObject();
        try {
            x.put("t", text(last(), R.id.kcal_food));
        } catch (JSONException e) {
            // 文字だけなので起きない
        }
        row(x);
        EditText food = last().findViewById(R.id.kcal_food);
        food.requestFocus();
        food.selectAll();
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        paint();
    }

    private void paint() {
        int show = rows().length() > 0 ? View.VISIBLE : View.INVISIBLE;
        findViewById(R.id.kcal_add).setVisibility(show);
        findViewById(R.id.kcal_send).setVisibility(show);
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
