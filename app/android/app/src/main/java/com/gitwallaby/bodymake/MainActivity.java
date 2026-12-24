package com.gitwallaby.bodymake;

import android.graphics.Color;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(BmAuthPlugin.class); // Google の許可(ドライブ・カレンダー)
        super.onCreate(savedInstanceState);
        // 画面が暗いので、時計や電池の表示は明るい色にする
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT));
    }
}
