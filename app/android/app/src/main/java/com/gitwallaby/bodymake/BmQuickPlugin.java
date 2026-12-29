package com.gitwallaby.bodymake;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;

/**
 * 通知・ウィジェットから入れたカロリーをページに渡す部品。
 * take() → { items: [{ id, k, at }] }(まだ消さない) / done({ ids }) = 記録し終えた分を消す / plan({ items: [{ id, h, m, wd, title, body }] }) = 入力欄つきの通知の予約。
 * アプリが動いている間に数字が入ったら "quick" の知らせを出す。
 */
@CapacitorPlugin(name = "BmQuick")
public class BmQuickPlugin extends Plugin {
    private final Runnable tell = () -> notifyListeners("quick", new JSObject());

    @Override
    public void load() {
        QuickKcal.changed = tell;
    }

    @Override
    protected void handleOnDestroy() {
        if (QuickKcal.changed == tell) QuickKcal.changed = null;
        super.handleOnDestroy();
    }

    @PluginMethod
    public void take(PluginCall call) {
        JSObject o = new JSObject();
        o.put("items", QuickKcal.list(getContext()));
        call.resolve(o);
    }

    @PluginMethod
    public void done(PluginCall call) {
        JSArray a = call.getArray("ids");
        List<String> ids = new ArrayList<>();
        if (a != null) for (int i = 0; i < a.length(); i++) ids.add(a.optString(i));
        QuickKcal.drop(getContext(), ids);
        call.resolve();
    }

    @PluginMethod
    public void plan(PluginCall call) {
        JSArray a = call.getArray("items");
        KcalNote.plan(getContext(), a == null ? new JSONArray() : a);
        call.resolve();
    }
}
