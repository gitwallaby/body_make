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
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 食事記録の小さな窓(ウィジェット『食事記録』と、食事の通知を押したとき)。欄は 食品・数値・成分 の3つ。どれか1つ入れると『追加』『送信』が出る。
 * 『追加』= いまの分をためて、同じ食品の次の数値・成分を入れる。『送信』= ためた分を全部入れて閉じる(アプリ本体は開かない)。欠けている欄があってもよい。
 */
public class KcalActivity extends Activity {
    private static final String ROWS = "rows";
    private EditText food;
    private EditText num;
    private AutoCompleteTextView nut;
    private TextView list;
    private JSONArray rows = new JSONArray();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_kcal);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        food = findViewById(R.id.kcal_food);
        num = findViewById(R.id.kcal_num);
        nut = findViewById(R.id.kcal_nut);
        list = findViewById(R.id.kcal_list);
        if (state != null) {
            try {
                rows = new JSONArray(state.getString(ROWS, "[]"));
            } catch (JSONException e) {
                rows = new JSONArray();
            }
        }
        nut.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, getResources().getStringArray(R.array.kcal_nuts)));
        nut.setThreshold(1);
        nut.setOnFocusChangeListener((v, on) -> {
            if (on && nut.length() == 0 && !isFinishing()) nut.post(this::suggest);
        });
        nut.setOnClickListener(v -> suggest());
        nut.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            send();
            return true;
        });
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
        food.addTextChangedListener(w);
        num.addTextChangedListener(w);
        nut.addTextChangedListener(w);
        findViewById(R.id.kcal_add).setOnClickListener(v -> more());
        findViewById(R.id.kcal_send).setOnClickListener(v -> send());
        findViewById(R.id.kcal_close).setOnClickListener(v -> finish());
        food.requestFocus();
        paint();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(ROWS, rows.toString());
    }

    /* 成分の候補は、欄が空なら全部出す */
    private void suggest() {
        if (!isFinishing() && nut.hasFocus() && nut.getWindowToken() != null) nut.showDropDown();
    }

    private static String text(TextView v) {
        return v.getText().toString().trim();
    }

    private boolean filled() {
        return text(food).length() + text(num).length() + text(nut).length() > 0;
    }

    /** いまの3欄をためる。同じ食品の名前だけが残っているときは、ためない */
    private void keep() {
        String t = text(food);
        String n = text(num);
        String c = text(nut);
        if (n.isEmpty() && c.isEmpty()) {
            if (t.isEmpty()) return;
            for (int i = 0; i < rows.length(); i++) if (t.equals(rows.optJSONObject(i).optString("t"))) return;
        }
        try {
            rows.put(new JSONObject().put("t", t).put("n", n).put("c", c));
        } catch (JSONException e) {
            // 文字だけなので起きない
        }
    }

    private void more() {
        keep();
        num.setText("");
        nut.setText("");
        num.requestFocus();
        paint();
    }

    private void paint() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject x = rows.optJSONObject(i);
            if (s.length() > 0) s.append('\n');
            s.append((x.optString("t") + "  " + x.optString("n") + "  " + x.optString("c")).trim());
        }
        list.setText(s);
        list.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
        boolean on = filled() || rows.length() > 0;
        findViewById(R.id.kcal_add).setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        findViewById(R.id.kcal_send).setVisibility(on ? View.VISIBLE : View.INVISIBLE);
    }

    private void send() {
        if (isFinishing()) return; // 2回押しても1回だけ
        keep();
        if (rows.length() == 0) return;
        boolean ok;
        try {
            ok = QuickKcal.add(this, new JSONObject().put(ROWS, rows));
        } catch (JSONException e) {
            ok = false;
        }
        Toast.makeText(getApplicationContext(), getString(ok ? R.string.kcal_done : R.string.kcal_bad), Toast.LENGTH_SHORT).show();
        if (ok) finish();
    }
}
