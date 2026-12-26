package com.gitwallaby.bodymake;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Garmin の個人用キーを、アプリの中だけに置く部品。ほかのアプリからは読めず、スマホの自動の控え(Google へのバックアップ)にも入らない場所を使う。
 * set({ value }) / get() → { value }(無ければ "") / clear()。キーは記録やログに書かない。
 */
@CapacitorPlugin(name = "BmKey")
public class BmKeyPlugin extends Plugin {
    private File file() {
        return new File(getContext().getNoBackupFilesDir(), "garmin_key");
    }

    @PluginMethod
    public void set(PluginCall call) {
        String v = call.getString("value", "");
        if (v == null || v.length() == 0) {
            call.reject("empty");
            return;
        }
        try {
            Files.write(file().toPath(), v.getBytes(StandardCharsets.UTF_8));
            call.resolve();
        } catch (IOException e) {
            call.reject("write");
        }
    }

    @PluginMethod
    public void get(PluginCall call) {
        JSObject o = new JSObject();
        try {
            File f = file();
            o.put("value", f.exists() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : "");
            call.resolve(o);
        } catch (IOException e) {
            call.reject("read");
        }
    }

    @PluginMethod
    public void clear(PluginCall call) {
        try {
            Files.deleteIfExists(file().toPath());
            call.resolve();
        } catch (IOException e) {
            call.reject("delete");
        }
    }
}
