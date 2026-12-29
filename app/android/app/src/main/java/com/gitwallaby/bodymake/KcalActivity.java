package com.gitwallaby.bodymake;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

/** ウィジェット『食事記録』の小さな窓。カロリーの数字を1つ入れて『記録』を押すと閉じる(アプリ本体は開かない)。 */
public class KcalActivity extends Activity {
    private EditText num;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_kcal);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        num = findViewById(R.id.kcal_num);
        num.requestFocus();
        num.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            save();
            return true;
        });
        findViewById(R.id.kcal_save).setOnClickListener(v -> save());
        findViewById(R.id.kcal_close).setOnClickListener(v -> finish());
    }

    private void save() {
        if (isFinishing()) return; // 2回押しても1回だけ
        int k = QuickKcal.parse(num.getText());
        if (k <= 0 || !QuickKcal.add(this, k)) {
            num.setError(getString(R.string.kcal_bad));
            return;
        }
        Toast.makeText(getApplicationContext(), getString(R.string.kcal_done, k), Toast.LENGTH_SHORT).show();
        finish();
    }
}
