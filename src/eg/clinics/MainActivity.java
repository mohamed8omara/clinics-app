package eg.clinics;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends Activity {

    static final int TEAL = 0xFF0F6E63;
    static final int TEAL_L = 0xFFE0F2EF;
    static final int GREY = 0xFFBDBDBD;
    static final int INK = 0xFF1F2A2A;

    JSONArray hospitals;
    JSONArray days;
    JSONArray notes;
    JSONArray uncertain;
    LinearLayout content;
    EditText search;
    TextView tabList, tabToday;
    int mode = 0; // 0 list, 1 today
    String openHospital = null;

    String[] dayShort = {"س", "ح", "ن", "ث", "ر", "خ", "ج"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            InputStream is = getAssets().open("clinics.json");
            byte[] buf = new byte[is.available()];
            is.read(buf);
            is.close();
            JSONObject root = new JSONObject(new String(buf, "UTF-8"));
            hospitals = root.getJSONArray("hospitals");
            days = root.getJSONArray("days");
            notes = root.optJSONArray("notes");
            uncertain = root.optJSONArray("uncertain_pages");
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تحميل البيانات", Toast.LENGTH_LONG).show();
            hospitals = new JSONArray();
            days = new JSONArray();
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF4F6F6);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = new TextView(this);
        title.setText("عيادات المستشفيات");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(16), 0, dp(6));
        title.setBackgroundColor(TEAL);
        root.addView(title, lp(-1, -2));

        TextView sub = new TextView(this);
        sub.setText("جداول عيادات المستشفيات العسكرية");
        sub.setTextColor(0xFFB8D9D4);
        sub.setTextSize(12);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, dp(12));
        sub.setBackgroundColor(TEAL);
        root.addView(sub, lp(-1, -2));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabList = tab("المستشفيات");
        tabToday = tab("عيادات اليوم");
        tabs.addView(tabList, lp(0, dp(44), 1));
        tabs.addView(tabToday, lp(0, dp(44), 1));
        root.addView(tabs, lp(-1, -2));

        search = new EditText(this);
        search.setHint("ابحث عن عيادة أو مستشفى");
        search.setTextSize(15);
        search.setSingleLine(true);
        search.setBackgroundColor(Color.WHITE);
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams sp = lp(-1, -2);
        sp.setMargins(dp(10), dp(10), dp(10), dp(6));
        root.addView(search, sp);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { rerender(); }
        });

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), 0, dp(8), dp(24));
        sv.addView(content, lp(-1, -2));
        root.addView(sv, lp(-1, 0, 1));

        setContentView(root);
        tabList.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mode = 0; openHospital = null; rerender(); }
        });
        tabToday.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mode = 1; openHospital = null; rerender(); }
        });
        rerender();
    }

    // ---------- helpers ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        return p;
    }

    TextView tab(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    View card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setCornerRadius(dp(10));
        c.setBackground(g);
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        return c;
    }

    TextView tv(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    void addCard(View v, int top) {
        LinearLayout.LayoutParams p = lp(-1, -2);
        p.setMargins(0, dp(top), 0, 0);
        content.addView(v, p);
    }

    int todayIndex() {
        int d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        if (d == Calendar.SATURDAY) return 0;
        if (d == Calendar.SUNDAY) return 1;
        if (d == Calendar.MONDAY) return 2;
        if (d == Calendar.TUESDAY) return 3;
        if (d == Calendar.WEDNESDAY) return 4;
        if (d == Calendar.THURSDAY) return 5;
        return 6;
    }

    static boolean hasDay(JSONArray arr, int idx) {
        if (arr == null) return false;
        for (int i = 0; i < arr.length(); i++) if (arr.optInt(i, -1) == idx) return true;
        return false;
    }

    // ---------- rendering ----------
    void rerender() {
        String q = search == null ? "" : search.getText().toString().trim();
        tabList.setTextColor(mode == 0 ? TEAL : 0xFF777777);
        tabToday.setTextColor(mode == 1 ? TEAL : 0xFF777777);
        tabList.setBackgroundColor(mode == 0 ? TEAL_L : Color.WHITE);
        tabToday.setBackgroundColor(mode == 1 ? TEAL_L : Color.WHITE);
        content.removeAllViews();
        if (openHospital != null) { renderHospital(openHospital); return; }
        if (mode == 1) { renderToday(); return; }
        renderList(q);
    }

    void renderIncomplete() {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            if (h != null && h.optBoolean("inc", false)) {
                if (n > 0) sb.append(" • ");
                sb.append(h.optString("n"));
                n++;
            }
        }
        if (n == 0) return;
        View c = card();
        ((LinearLayout) c).addView(tv("ناقصة بيانات (" + n + ")", 14, 0xFFB26A00, true));
        ((LinearLayout) c).addView(tv(sb.toString(), 12, 0xFF6B7B7B, false));
        ((LinearLayout) c).addView(tv("الجداول الأصلية لهذه المنشآت غير مقروءة بدرجة كافية، فالأيام تُركت فاضية لحد ما توصل صور أوضح.", 11, 0xFF8A9A9A, false));
        addCard(c, 8);
    }

    void renderList(String q) {
        if (q.isEmpty()) renderIncomplete();
        int shown = 0;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            if (h == null) continue;
            String name = h.optString("n");
            JSONArray cs = h.optJSONArray("c");
            List<Integer> hits = new ArrayList<Integer>();
            boolean nameHit = name.contains(q);
            if (cs != null) {
                for (int j = 0; j < cs.length(); j++) {
                    JSONArray c = cs.optJSONArray(j);
                    if (c == null) continue;
                    if (nameHit || q.isEmpty() || c.optString(0).contains(q)) hits.add(j);
                }
            }
            if (hits.isEmpty()) continue;
            shown++;
            final String hn = name;
            View card = card();
            TextView t = tv(name, 16, INK, true);
            cardClick(card, hn);
            ((LinearLayout) card).addView(t, lp(-1, -2));
            String meta = (cs == null ? 0 : cs.length()) + " عيادة";
            TextView m = tv(meta, 12, 0xFF6B7B7B, false);
            ((LinearLayout) card).addView(m, lp(-1, -2));
            if (!q.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < hits.size() && k < 8; k++) {
                    JSONArray c = cs.optJSONArray(hits.get(k));
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append(c.optString(0));
                }
                ((LinearLayout) card).addView(tv(sb.toString(), 13, TEAL, false), lp(-1, -2));
            }
            addCard(card, 8);
        }
        if (shown == 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("لا نتائج مطابقة", 15, 0xFF6B7B7B, false));
            addCard(c, 8);
        }
        addNotes();
    }

    void cardClick(View v, final String hn) {
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { openHospital = hn; search.setText(""); rerender(); }
        });
    }

    void renderToday() {
        int idx = todayIndex();
        String dn = days.optString(idx, "");
        View head = card();
        ((LinearLayout) head).addView(tv("عيادات يوم " + dn, 17, TEAL, true));
        ((LinearLayout) head).addView(tv("اضغط على المستشفى لعرض كل عياداته", 12, 0xFF6B7B7B, false));
        addCard(head, 8);

        int total = 0;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            if (h == null) continue;
            JSONArray cs = h.optJSONArray("c");
            if (cs == null) continue;
            List<String> open = new ArrayList<String>();
            for (int j = 0; j < cs.length(); j++) {
                JSONArray c = cs.optJSONArray(j);
                if (c != null && hasDay(c.optJSONArray(1), idx)) open.add(c.optString(0));
            }
            if (open.isEmpty()) continue;
            total += open.size();
            final String hn = h.optString("n");
            View card = card();
            cardClick(card, hn);
            ((LinearLayout) card).addView(tv(hn, 16, INK, true));
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < open.size(); k++) {
                if (k > 0) sb.append(" • ");
                sb.append(open.get(k));
            }
            ((LinearLayout) card).addView(tv(sb.toString(), 13, TEAL, false));
            addCard(card, 8);
        }
        if (total == 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("لا توجد عيادات مسجلة في هذا اليوم", 15, 0xFF6B7B7B, false));
            addCard(c, 8);
        }
    }

    void renderHospital(String name) {
        JSONObject h = null;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject o = hospitals.optJSONObject(i);
            if (o != null && o.optString("n").equals(name)) { h = o; break; }
        }
        if (h == null) { openHospital = null; rerender(); return; }

        View back = card();
        TextView b = tv("‹ رجوع لكل المستشفيات", 14, TEAL, true);
        ((LinearLayout) back).addView(b);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openHospital = null; rerender(); }
        });
        addCard(back, 8);

        View head = card();
        ((LinearLayout) head).addView(tv(name, 18, INK, true));
        String note = h.optString("note", "");
        if (note.length() > 0) ((LinearLayout) head).addView(tv(note, 12, 0xFF6B7B7B, false));
        if (h.optBoolean("inc", false)) ((LinearLayout) head).addView(tv("بيانات الأيام ناقصة - محتاجة صورة أوضح للجدول", 12, 0xFFB26A00, true));
        if ("user".equals(h.optString("src", ""))) ((LinearLayout) head).addView(tv("البيانات مؤكدة من المستخدم، مش من الصورة", 12, 0xFF1B7F3B, true));
        final JSONArray pages = h.optJSONArray("p");
        if (pages != null && pages.length() > 0) {
            StringBuilder sb = new StringBuilder("صورة الجدول الأصلي: ");
            for (int i = 0; i < pages.length(); i++) {
                if (i > 0) sb.append(" • ");
                sb.append("ص").append(pages.optInt(i));
            }
            ((LinearLayout) head).addView(tv(sb.toString(), 12, TEAL, false));
            TextView btn = tv("عرض صورة الجدول", 14, Color.WHITE, true);
            btn.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setColor(TEAL);
            g.setCornerRadius(dp(8));
            btn.setBackground(g);
            btn.setPadding(dp(10), dp(10), dp(10), dp(10));
            LinearLayout.LayoutParams bp = lp(-1, -2);
            bp.setMargins(0, dp(10), 0, 0);
            ((LinearLayout) head).addView(btn, bp);
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showImage(pages.optInt(0)); }
            });
        }
        addCard(head, 8);

        JSONArray cs = h.optJSONArray("c");
        if (cs == null) return;
        int noDays = 0;
        for (int j = 0; j < cs.length(); j++) {
            JSONArray c = cs.optJSONArray(j);
            if (c == null) continue;
            JSONArray dd = c.optJSONArray(1);
            if (dd != null && dd.length() > 0) clinicRow(c);
            else noDays++;
        }
        if (noDays > 0) {
            View hd = card();
            ((LinearLayout) hd).addView(tv("بدون مواعيد (" + noDays + ")", 13, 0xFFB26A00, true));
            ((LinearLayout) hd).addView(tv("عيادات مذكورة في الجدول من غير أيام محددة، فمسيبة من غير أيام.", 11, 0xFF8A9A9A, false));
            addCard(hd, 10);
            for (int j = 0; j < cs.length(); j++) {
                JSONArray c = cs.optJSONArray(j);
                if (c == null) continue;
                JSONArray dd = c.optJSONArray(1);
                if (dd == null || dd.length() == 0) clinicRow(c);
            }
        }
    }

    void clinicRow(JSONArray c) {
        View row = card();
        LinearLayout inner = (LinearLayout) row;
        inner.addView(tv(c.optString(0), 15, INK, true));
        String cn = c.optString(2, "");
        if (cn.length() > 0) inner.addView(tv(cn, 11, 0xFF8A9A9A, false));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        JSONArray d = c.optJSONArray(1);
        for (int k = 0; k < days.length(); k++) {
            boolean on = hasDay(d, k);
            TextView chip = tv(days.optString(k, ""), 8, on ? Color.WHITE : 0xFF9AA5A5, true);
            chip.setSingleLine(true);
            chip.setIncludeFontPadding(false);
            chip.setGravity(Gravity.CENTER);
            GradientDrawable cg = new GradientDrawable();
            cg.setColor(on ? TEAL : 0xFFECEFEF);
            cg.setCornerRadius(dp(6));
            chip.setBackground(cg);
            LinearLayout.LayoutParams cp = lp(0, dp(26), 1);
            cp.setMargins(dp(1), dp(8), dp(1), 0);
            chips.addView(chip, cp);
        }
        inner.addView(chips, lp(-1, -2));
        addCard(row, 6);
    }

    void showImage(int page) {
        Dialog dg = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Color.WHITE);
        TextView t = tv("صفحة " + page + " من الجدول الأصلي", 15, TEAL, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(12), 0, dp(12));
        box.addView(t, lp(-1, -2));
        ImageView iv = new ImageView(this);
        try {
            InputStream is = getAssets().open("pages/p" + page + ".jpg");
            Bitmap bm = BitmapFactory.decodeStream(is);
            is.close();
            iv.setImageBitmap(bm);
            iv.setAdjustViewBounds(true);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        } catch (Exception e) {
            t.setText("الصورة غير متاحة");
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(iv, lp(-1, -2));
        box.addView(sv, lp(-1, 0, 1));
        TextView close = tv("إغلاق", 14, Color.WHITE, true);
        close.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(TEAL);
        close.setBackground(g);
        close.setPadding(0, dp(12), 0, dp(12));
        box.addView(close, lp(-1, -2));
        dg.setContentView(box);
        dg.setOnShowListener(null);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dg.dismiss(); }
        });
        dg.show();
        dg.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    void addNotes() {
        if (notes == null) return;
        for (int i = 0; i < notes.length(); i++) {
            JSONObject n = notes.optJSONObject(i);
            if (n == null) continue;
            View c = card();
            ((LinearLayout) c).addView(tv(n.optString("t"), 14, TEAL, true));
            ((LinearLayout) c).addView(tv(n.optString("b"), 12, 0xFF6B7B7B, false));
            addCard(c, 8);
        }
        if (uncertain != null && uncertain.length() > 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("صفحات مش متأكد منها", 14, 0xFFB26A00, true));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < uncertain.length(); i++) {
                if (i > 0) sb.append(" ، ");
                sb.append("ص").append(uncertain.optInt(i));
            }
            ((LinearLayout) c).addView(tv(sb.toString(), 12, 0xFF6B7B7B, false));
            ((LinearLayout) c).addView(tv("الخلايا غير الواضحة في هذه الصفحات تُركت فارغة ولم تُخمَّن.", 11, 0xFF8A9A9A, false));
            addCard(c, 8);
        }
    }
}
