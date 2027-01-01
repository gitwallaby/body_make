package com.gitwallaby.bodymake;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 食事記録の小窓の候補(食品・成分・単位)。打った文字をどこかに含むものを出す(ひらがな・カタカナ、全角・半角、大文字・小文字は区別しない。空白で区切った言葉は全部含むもの)。
 * 打った文字で始まるものが先。何も打っていなければ、はじめの並び。多くても MAX 個まで。
 */
final class KcalWords extends BaseAdapter implements Filterable {
    private static final int MAX = 40;
    private final Context context;
    private final String[] all;
    private final String[] keys;
    private List<String> shown;

    private final Filter filter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence s) {
            List<String> a = find(s == null ? "" : s.toString());
            FilterResults r = new FilterResults();
            r.values = a;
            r.count = a.size();
            return r;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence s, FilterResults r) {
            show(r.values == null ? new ArrayList<>() : (List<String>) r.values);
        }
    };

    KcalWords(Context context, String[] all) {
        this.context = context;
        this.all = all;
        keys = new String[all.length];
        for (int i = 0; i < all.length; i++) keys[i] = key(all[i]);
        shown = find("");
    }

    /** 比べるための形 */
    static String key(String s) {
        StringBuilder b = new StringBuilder(Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT));
        for (int i = 0; i < b.length(); i++) {
            char c = b.charAt(i);
            if (c >= 'ァ' && c <= 'ヶ') b.setCharAt(i, (char) (c - 0x60));
        }
        return b.toString().trim();
    }

    List<String> find(String s) {
        String q = key(s);
        if (q.isEmpty()) return new ArrayList<>(Arrays.asList(all).subList(0, Math.min(MAX, all.length)));
        String[] words = q.split("\\s+");
        List<String> head = new ArrayList<>();
        List<String> rest = new ArrayList<>();
        for (int i = 0; i < all.length && head.size() < MAX; i++) {
            boolean ok = true;
            for (String w : words) ok = ok && keys[i].contains(w);
            if (ok) (keys[i].startsWith(words[0]) ? head : rest).add(all[i]);
        }
        head.addAll(rest);
        return new ArrayList<>(head.subList(0, Math.min(MAX, head.size())));
    }

    /** 候補を、はじめの並びに戻す */
    void reset() {
        show(find(""));
    }

    private void show(List<String> a) {
        shown = a;
        if (a.isEmpty()) notifyDataSetInvalidated();
        else notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return shown.size();
    }

    @Override
    public String getItem(int i) {
        return shown.get(i);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public View getView(int i, View old, ViewGroup parent) {
        View v = old == null ? LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false) : old;
        ((TextView) v).setText(shown.get(i));
        return v;
    }

    @Override
    public Filter getFilter() {
        return filter;
    }
}
