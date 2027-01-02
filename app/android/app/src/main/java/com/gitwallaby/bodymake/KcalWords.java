package com.gitwallaby.bodymake;

import android.content.Context;
import android.text.Layout;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 食事記録の小窓の候補(食品・成分・単位)。打った文字をどこかに含むものを出す(ひらがな・カタカナ、全角・半角、大文字・小文字は区別しない。空白で区切った言葉は全部含むもの)。
 * 打った文字で始まるものが先。何も打っていなければ、はじめの並び。多くても MAX 個まで。
 * 1行は名前を全部(3行まで折り返す。それより長いときだけ『…』が出て、押すと全文)。選ぶと欄に入るのは、通称か、括弧の中を外した短い名前。
 */
final class KcalWords extends BaseAdapter implements Filterable {
    private static final int MAX = 40;
    private static final int LINES = 3;
    private static final String OPEN = "(\\uff08\\[\\uff3b<\\uff1c\\u3008\\u300a\\u3010\\u3014\\u300c\\u300e";
    private static final String SHUT = ")\\uff09\\]\\uff3d>\\uff1e\\u3009\\u300b\\u3011\\u3015\\u300d\\u300f";
    private static final Pattern IN = Pattern.compile("[" + OPEN + "][^" + OPEN + SHUT + "]*[" + SHUT + "]");

    /** 候補の1つ: name = 正式な名前(記録に入る)、nick = 通称(無ければ空) */
    static final class Word {
        final String name;
        final String nick;

        Word(String name, String nick) {
            this.name = name;
            this.nick = nick;
        }

        /** 欄に入る名前 */
        String label() {
            return nick.isEmpty() ? brief(name) : nick;
        }

        @Override
        public String toString() {
            return label();
        }
    }

    private final Context context;
    private final Word[] all;
    private final String[] keys;
    private final Set<String> open = new HashSet<>(); // 『…』を押して、全文を出しているもの
    private List<Word> shown;

    private final Filter filter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence s) {
            List<Word> a = find(s == null ? "" : s.toString());
            FilterResults r = new FilterResults();
            r.values = a;
            r.count = a.size();
            return r;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence s, FilterResults r) {
            show(r.values == null ? new ArrayList<>() : (List<Word>) r.values);
        }
    };

    KcalWords(Context context, Word[] all) {
        this.context = context;
        this.all = all;
        keys = new String[all.length];
        for (int i = 0; i < all.length; i++) keys[i] = key(all[i].nick.isEmpty() ? all[i].name : all[i].nick + " " + all[i].name);
        shown = find("");
    }

    /** 括弧の中を外した短い名前。何も残らなければ、もとのまま(ページの FoodName.short と同じ) */
    static String brief(String name) {
        String s = name;
        String a;
        do {
            a = s;
            s = IN.matcher(s).replaceAll(" ");
        } while (!s.equals(a));
        s = s.replaceAll("[\\s\\u3000]+", " ").trim();
        return s.isEmpty() ? name : s;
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

    List<Word> find(String s) {
        String q = key(s);
        if (q.isEmpty()) return new ArrayList<>(Arrays.asList(all).subList(0, Math.min(MAX, all.length)));
        String[] words = q.split("\\s+");
        List<Word> head = new ArrayList<>();
        List<Word> rest = new ArrayList<>();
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

    private void show(List<Word> a) {
        shown = a;
        if (a.isEmpty()) notifyDataSetInvalidated();
        else notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return shown.size();
    }

    @Override
    public Word getItem(int i) {
        return shown.get(i);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public View getView(int i, View old, ViewGroup parent) {
        View v = old == null ? LayoutInflater.from(context).inflate(R.layout.row_word, parent, false) : old;
        Word w = shown.get(i);
        TextView t = v.findViewById(R.id.word_name);
        View more = v.findViewById(R.id.word_more);
        t.setText(w.nick.isEmpty() || w.nick.equals(w.name) ? w.name : w.nick + "\n" + w.name);
        t.setMaxLines(open.contains(w.name) ? Integer.MAX_VALUE : LINES);
        more.setVisibility(View.GONE);
        more.setOnClickListener(x -> {
            open.add(w.name);
            t.setMaxLines(Integer.MAX_VALUE);
            more.setVisibility(View.GONE);
        });
        t.post(() -> {
            Layout l = t.getLayout();
            if (l != null && l.getLineCount() > 0 && shown.contains(w) && !open.contains(w.name) && l.getEllipsisCount(l.getLineCount() - 1) > 0) more.setVisibility(View.VISIBLE);
        });
        return v;
    }

    @Override
    public Filter getFilter() {
        return filter;
    }
}
