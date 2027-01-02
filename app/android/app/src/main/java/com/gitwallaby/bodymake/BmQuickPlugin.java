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
 * 通知・ウィジェットから入れた食事と計画の進みをページに渡す部品。
 * take() → { items: [QuickKcal の1件…] }(まだ消さない) / done({ ids }) = 記録し終えた分を消す / plan({ items: [{ id, h, m, wd, title, body }] }) = 入力欄つきの食事の通知の予約
 * train({ items: [{ id, at, date, title, body, once }], days: [{ date, title, st }] }) = トレの計画のリマインドの予約(TrainNote)。
 * lists({ foods: [食品(正式な名前)…], nicks: [その通称か空…], units: [単位…], nuts: [成分…] }) = 食事記録の小窓に出す候補。
 * アプリが動いている間に入ったら "quick" の知らせを出す。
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

    @PluginMethod
    public void lists(PluginCall call) {
        JSArray f = call.getArray("foods");
        JSArray k = call.getArray("nicks");
        JSArray u = call.getArray("units");
        JSArray n = call.getArray("nuts");
        if (f != null) QuickKcal.setChoices(getContext(), QuickKcal.FOODS, f);
        if (k != null) QuickKcal.setChoices(getContext(), QuickKcal.NICKS, k);
        if (u != null) QuickKcal.setChoices(getContext(), QuickKcal.UNITS, u);
        if (n != null) QuickKcal.setChoices(getContext(), QuickKcal.NUTS, n);
        call.resolve();
    }

    @PluginMethod
    public void train(PluginCall call) {
        JSArray a = call.getArray("items");
        JSArray d = call.getArray("days");
        TrainNote.plan(getContext(), a == null ? new JSONArray() : a, d == null ? new JSONArray() : d);
        call.resolve();
    }
}
