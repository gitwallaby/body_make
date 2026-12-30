package com.gitwallaby.bodymake;

import android.content.Intent;
import android.net.Uri;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * ウィジェットと近道(アイコンの長押し)、ほかのアプリの bodymake://breath から開いたとき、どの画面を開くかをページに渡す部品。
 * get() → { open: "mind" など。無ければ "", date: 計画の『修正』の日 }(1回読むと空になる)。アプリが開いている間に押されたときは "open" の知らせを出す。
 */
@CapacitorPlugin(name = "BmOpen")
public class BmOpenPlugin extends Plugin {
    static final String EXTRA = "open";
    static final String DATE = "date";
    private String want = "";
    private String date = "";

    @Override
    public void load() {
        take(getActivity().getIntent());
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        if (take(intent)) notifyListeners("open", new JSObject());
    }

    /* 履歴(最近使ったアプリ)から開き直したときは、前に押した分なので使わない */
    private boolean take(Intent intent) {
        if (intent == null || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return false;
        String v = intent.getStringExtra(EXTRA);
        Uri u = intent.getData();
        if (u != null && "bodymake".equals(u.getScheme())) {
            v = "breath".equals(u.getHost()) ? "breath" : "";
            intent.setData(null);   // 1回だけ使う
        }
        if (v == null || v.length() == 0) return false;
        String d = intent.getStringExtra(DATE);
        intent.removeExtra(EXTRA);
        intent.removeExtra(DATE);
        want = v;
        date = d == null ? "" : d;
        return true;
    }

    @PluginMethod
    public void get(PluginCall call) {
        JSObject o = new JSObject();
        o.put("open", want);
        o.put("date", date);
        want = "";
        date = "";
        call.resolve(o);
    }
}
