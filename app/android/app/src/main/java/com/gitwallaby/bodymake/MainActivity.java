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
        registerPlugin(BmOpenPlugin.class); // ウィジェットと近道から、決まった画面を開く
        registerPlugin(BmKeyPlugin.class); // Garmin の個人用キーの置き場
        registerPlugin(BmQuickPlugin.class); // 通知・ウィジェットから入れた食事と、計画の進み・リマインド
        super.onCreate(savedInstanceState);
        // 開いた直後の時計や電池の表示は明るい色。ページが開いたら、画面の色(暗い・明るい)に合わせてページ側が変える(Theme)
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT));
    }
}
