package eg.clinics;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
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

    static final int TEAL = 0xFF2563EB;
    static final int TEAL_L = 0xFFEEF2FF;
    static final int GREY = 0xFFE2E4EA;
    static final int INK = 0xFF1A1A2E;
    static final int GREEN = 0xFF10B981;
    static final int BORDER = 0xFFE2E4EA;

    JSONArray hospitals;
    JSONArray days;
    JSONArray notes;
    JSONArray uncertain;
    LinearLayout content;
    EditText search;
    TextView tabList, tabToday, tabTable;
    int tableSel = 0;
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
        root.setBackgroundColor(0xFFF6F7F9);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = new TextView(this);
        title.setText("عيادات المستشفيات");
        title.setTextColor(INK);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(22), 0, dp(2));
        root.addView(title, lp(-1, -2));

        TextView sub = new TextView(this);
        sub.setText("جداول عيادات المستشفيات العسكرية");
        sub.setTextColor(0xFF4A4A5A);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub, lp(-1, -2));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabList = tab("المستشفيات");
        tabToday = tab("عيادات اليوم");
        tabTable = tab("الجدول");
        tabs.addView(tabList, lp(0, dp(44), 1));
        tabs.addView(tabToday, lp(0, dp(44), 1));
        tabs.addView(tabTable, lp(0, dp(44), 1));
        root.addView(tabs, lp(-1, -2));

        search = new EditText(this);
        search.setHint("ابحث عن عيادة أو مستشفى");
        search.setTextSize(15);
        search.setSingleLine(true);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(Color.WHITE);
        sg.setCornerRadius(dp(12));
        sg.setStroke(dp(1), BORDER);
        search.setBackground(sg);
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
        tabTable.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mode = 2; openHospital = null; rerender(); }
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
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), BORDER);
        c.setBackground(g);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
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
        tabList.setTextColor(mode == 0 ? TEAL : 0xFF8A8A9A);
        tabToday.setTextColor(mode == 1 ? TEAL : 0xFF8A8A9A);
        tabList.setBackgroundColor(mode == 0 ? TEAL_L : Color.WHITE);
        tabToday.setBackgroundColor(mode == 1 ? TEAL_L : Color.WHITE);
        tabTable.setTextColor(mode == 2 ? TEAL : 0xFF8A8A9A);
        tabTable.setBackgroundColor(mode == 2 ? TEAL_L : Color.WHITE);
        content.removeAllViews();
        if (openHospital != null) { renderHospital(openHospital); return; }
        if (mode == 1) { renderToday(); return; }
        if (mode == 2) { renderTable(); return; }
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
        ((LinearLayout) c).addView(tv("ناقصة بيانات (" + n + ")", 14, 0xFFB45309, true));
        ((LinearLayout) c).addView(tv(sb.toString(), 12, 0xFF4A4A5A, false));
        ((LinearLayout) c).addView(tv("الجداول الأصلية لهذه المنشآت غير مقروءة بدرجة كافية، فالأيام تُركت فاضية لحد ما توصل صور أوضح.", 11, 0xFF8A8A9A, false));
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
            TextView m = tv(meta, 12, 0xFF4A4A5A, false);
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
            ((LinearLayout) c).addView(tv("لا نتائج مطابقة", 15, 0xFF4A4A5A, false));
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
        ((LinearLayout) head).addView(tv("اضغط على المستشفى لعرض كل عياداته", 12, 0xFF4A4A5A, false));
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
            ((LinearLayout) c).addView(tv("لا توجد عيادات مسجلة في هذا اليوم", 15, 0xFF4A4A5A, false));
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
        ((LinearLayout) head).addView(tv(name, 18, TEAL, true));
        String note = h.optString("note", "");
        if (note.length() > 0) ((LinearLayout) head).addView(tv(note, 12, 0xFF4A4A5A, false));
        if (h.optBoolean("inc", false)) ((LinearLayout) head).addView(tv("بيانات الأيام ناقصة - محتاجة صورة أوضح للجدول", 12, 0xFFB45309, true));
        if ("user".equals(h.optString("src", ""))) ((LinearLayout) head).addView(tv("البيانات مؤكدة من المستخدم، مش من الصورة", 12, 0xFF15803D, true));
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
            ((LinearLayout) hd).addView(tv("بدون مواعيد (" + noDays + ")", 13, 0xFFB45309, true));
            ((LinearLayout) hd).addView(tv("عيادات مذكورة في الجدول من غير أيام محددة، فمسيبة من غير أيام.", 11, 0xFF8A8A9A, false));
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
        if (cn.length() > 0) inner.addView(tv(cn, 11, 0xFF8A8A9A, false));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        JSONArray d = c.optJSONArray(1);
        for (int k = 0; k < days.length(); k++) {
            boolean on = hasDay(d, k);
            TextView chip = tv(days.optString(k, ""), 9, on ? Color.WHITE : 0xFF8A8A9A, true);
            chip.setSingleLine(true);
            chip.setIncludeFontPadding(false);
            chip.setGravity(Gravity.CENTER);
            GradientDrawable cg = new GradientDrawable();
            cg.setColor(on ? GREEN : 0xFFF0F1F5);
            cg.setCornerRadius(dp(8));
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


    int totalClinics() {
        int n = 0;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            JSONArray cs = h == null ? null : h.optJSONArray("c");
            if (cs != null) n += cs.length();
        }
        return n;
    }

    TextView pill(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(14);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(TEAL);
        g.setCornerRadius(dp(8));
        t.setBackground(g);
        return t;
    }

    LinearLayout tableRow(JSONArray c, boolean header) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView first = new TextView(this);
        first.setText(header ? "العيادة" : c.optString(0));
        first.setTextSize(header ? 11 : 12);
        first.setTypeface(null, Typeface.BOLD);
        first.setTextColor(header ? 0xFF4A4A5A : INK);
        first.setPadding(dp(6), dp(8), dp(6), dp(8));
        if (header) first.setBackgroundColor(0xFFF0F1F5);
        r.addView(first, lp(dp(140), -2));
        for (int k = 0; k < days.length(); k++) {
            boolean on = !header && hasDay(c.optJSONArray(1), k);
            TextView cell = new TextView(this);
            cell.setText(header ? days.optString(k, "") : (on ? "✓" : "–"));
            cell.setTextSize(header ? 9 : 12);
            cell.setGravity(Gravity.CENTER);
            cell.setTypeface(null, Typeface.BOLD);
            cell.setTextColor(header ? 0xFF4A4A5A : (on ? 0xFF15803D : 0xFF8A8A9A));
            cell.setPadding(0, dp(8), 0, dp(8));
            if (header) cell.setBackgroundColor(0xFFF0F1F5);
            else if (on) cell.setBackgroundColor(0xFFECFDF5);
            LinearLayout.LayoutParams cp = lp(dp(44), -2);
            cp.setMargins(dp(1), 0, dp(1), 0);
            r.addView(cell, cp);
        }
        return r;
    }

    void renderTable() {
        View head = card();
        LinearLayout hl = (LinearLayout) head;
        TextView t1 = tv("مواعيد العيادات الخارجية", 20, INK, true);
        t1.setGravity(Gravity.CENTER);
        hl.addView(t1, lp(-1, -2));
        TextView t2 = tv("جداول العيادات في المستشفيات العسكرية", 13, 0xFF4A4A5A, false);
        t2.setGravity(Gravity.CENTER);
        t2.setPadding(0, dp(2), 0, dp(10));
        hl.addView(t2, lp(-1, -2));
        TextView bd = tv(totalClinics() + " عيادة في " + hospitals.length() + " منشأة", 12, 0xFF15803D, true);
        bd.setGravity(Gravity.CENTER);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(0xFFDCFCE7);
        bgd.setCornerRadius(dp(8));
        bd.setBackground(bgd);
        bd.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        hl.addView(bd, bp);
        addCard(head, 8);

        View sel = card();
        LinearLayout sl = (LinearLayout) sel;
        sl.addView(tv("اختر المستشفى", 12, 0xFF8A8A9A, false), lp(-1, -2));
        final String[] names = new String[hospitals.length()];
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            names[i] = h == null ? "" : h.optString("n");
        }
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        if (tableSel < names.length) sp.setSelection(tableSel);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                if (pos != tableSel) { tableSel = pos; rerender(); }
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        LinearLayout.LayoutParams spp = lp(-1, -2);
        spp.setMargins(0, dp(6), 0, 0);
        sl.addView(sp, spp);
        addCard(sel, 8);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView sh = pill("مشاركة");
        TextView pr = pill("طباعة");
        btns.addView(sh, lp(0, dp(44), 1));
        LinearLayout.LayoutParams p2 = lp(0, dp(44), 1);
        p2.setMargins(dp(8), 0, 0, 0);
        btns.addView(pr, p2);
        addCard(btns, 8);
        sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { shareTable(); } });
        pr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { printTable(); } });
        TextView imgBtn = pill("صورة الجدول الأصلي");
        addCard(imgBtn, 8);
        imgBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            JSONObject hh = hospitals.optJSONObject(tableSel);
            JSONArray pg = hh == null ? null : hh.optJSONArray("p");
            if (pg != null && pg.length() > 0) showImage(pg.optInt(0));
            else Toast.makeText(MainActivity.this, "مفيش صورة للجدول", Toast.LENGTH_SHORT).show();
        } });

        JSONObject h = hospitals.optJSONObject(tableSel);
        if (h == null) return;
        LinearLayout tbl = new LinearLayout(this);
        tbl.setOrientation(LinearLayout.VERTICAL);
        tbl.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tbl.addView(tableRow(null, true), lp(-2, -2));
        JSONArray cs = h.optJSONArray("c");
        for (int j = 0; cs != null && j < cs.length(); j++) {
            JSONArray c = cs.optJSONArray(j);
            if (c == null) continue;
            tbl.addView(tableRow(c, false), lp(-2, -2));
            View line = new View(this);
            line.setBackgroundColor(BORDER);
            tbl.addView(line, lp(-1, dp(1)));
        }
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.addView(tbl);
        View wrap = card();
        ((LinearLayout) wrap).setPadding(dp(4), dp(4), dp(4), dp(4));
        ((LinearLayout) wrap).addView(hsv, lp(-1, -2));
        addCard(wrap, 8);

        String note = h.optString("note", "");
        if (note.length() > 0) {
            View nc = card();
            ((LinearLayout) nc).addView(tv(note, 12, 0xFF4A4A5A, false));
            addCard(nc, 8);
        }
        contactCard();
    }

    void contactCard() {
        View c = card();
        LinearLayout cl = (LinearLayout) c;
        cl.addView(tv("الإبلاغ عن مشكلة أو تعديل", 15, INK, true), lp(-1, -2));
        cl.addView(tv("لو لقيت معلومة غلط أو عيادة ناقصة، بلّغ.", 12, 0xFF4A4A5A, false), lp(-1, -2));
        addLink(cl, "إيميل", "mohamed8omara@gmail.com", "mailto:mohamed8omara@gmail.com");
        addLink(cl, "فيسبوك", "facebook.com/mohamed8omara", "https://www.facebook.com/mohamed8omara");
        addLink(cl, "واتساب", "wa.me/mohamed8omara", "https://wa.me/mohamed8omara");
        addLink(cl, "تليجرام", "t.me/JustOmara", "https://t.me/JustOmara");
        TextView btn = pill("بلّغ عن مشكلة");
        LinearLayout.LayoutParams bp = lp(-1, dp(44));
        bp.setMargins(0, dp(12), 0, 0);
        cl.addView(btn, bp);
        btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { reportDialog(); } });
        addCard(c, 8);
    }

    void addLink(LinearLayout parent, String label, String shown, final String url) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(tv(label, 13, 0xFF4A4A5A, true), lp(dp(72), -2));
        row.addView(tv(shown, 13, TEAL, false), lp(0, -2, 1));
        LinearLayout.LayoutParams rp = lp(-1, -2);
        rp.setMargins(0, dp(8), 0, 0);
        parent.addView(row, rp);
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openUrl(url); } });
    }

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))); }
        catch (Throwable t) { Toast.makeText(this, "مفيش تطبيق يفتح اللينك", Toast.LENGTH_SHORT).show(); }
    }

    String ver() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable t) { return ""; }
    }

    String reportBody() {
        JSONObject h = hospitals.optJSONObject(tableSel);
        String hn = h == null ? "" : h.optString("n");
        return "مشكلة/تعديل في تطبيق عيادات المستشفيات\nالإصدار: " + ver() + "\nالمستشفى: " + hn + "\n\nالوصف: ";
    }

    void copyAndToast(String body) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("report", body));
            Toast.makeText(this, "النص اتنسخ، الصقه في المحادثة", Toast.LENGTH_LONG).show();
        } catch (Throwable t) { }
    }

    void reportDialog() {
        final String body = reportBody();
        final String enc = android.net.Uri.encode(body);
        String[] items = {"إيميل", "واتساب", "تليجرام"};
        new android.app.AlertDialog.Builder(this)
            .setTitle("بلّغ عن مشكلة")
            .setItems(items, new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int which) {
                    if (which == 0) {
                        try {
                            Intent i = new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:mohamed8omara@gmail.com?subject=" + android.net.Uri.encode("تطبيق عيادات المستشفيات") + "&body=" + enc));
                            startActivity(i);
                        } catch (Throwable t) { copyAndToast(body); }
                    } else if (which == 1) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/mohamed8omara?text=" + enc)));
                        } catch (Throwable t) { copyAndToast(body); }
                    } else {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/JustOmara"))); }
                        catch (Throwable t) { }
                        copyAndToast(body);
                    }
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    String tableText() {
        JSONObject h = hospitals.optJSONObject(tableSel);
        if (h == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(h.optString("n")).append("\n\n");
        JSONArray cs = h.optJSONArray("c");
        for (int k = 0; k < days.length(); k++) {
            sb.append(days.optString(k, "")).append(": ");
            boolean any = false;
            for (int j = 0; cs != null && j < cs.length(); j++) {
                JSONArray c = cs.optJSONArray(j);
                if (c == null) continue;
                if (hasDay(c.optJSONArray(1), k)) {
                    if (any) sb.append("، ");
                    sb.append(c.optString(0));
                    any = true;
                }
            }
            if (!any) sb.append("لا يوجد");
            sb.append("\n");
        }
        return sb.toString();
    }

    String tableHtml() {
        JSONObject h = hospitals.optJSONObject(tableSel);
        if (h == null) return "<html><body></body></html>";
        StringBuilder sb = new StringBuilder();
        sb.append("<html dir=\"rtl\"><head><meta charset=\"utf-8\"><style>");
        sb.append("body{font-family:sans-serif;padding:16px;color:#1a1a2e}table{width:100%;border-collapse:collapse;font-size:12px}");
        sb.append("th,td{border:1px solid #e2e4ea;padding:6px 4px;text-align:center}th{background:#f0f1f5}");
        sb.append("td:first-child,th:first-child{text-align:right;font-weight:600}on{color:#15803d}");
        sb.append("</style></head><body><h2>").append(esc(h.optString("n"))).append("</h2><table><tr><th>العيادة</th>");
        for (int k = 0; k < days.length(); k++) sb.append("<th>").append(esc(days.optString(k, ""))).append("</th>");
        sb.append("</tr>");
        JSONArray cs = h.optJSONArray("c");
        for (int j = 0; cs != null && j < cs.length(); j++) {
            JSONArray c = cs.optJSONArray(j);
            if (c == null) continue;
            sb.append("<tr><td>").append(esc(c.optString(0))).append("</td>");
            for (int k = 0; k < days.length(); k++) {
                boolean on = hasDay(c.optJSONArray(1), k);
                sb.append("<td>").append(on ? "&#10003;" : "-").append("</td>");
            }
            sb.append("</tr>");
        }
        sb.append("</table></body></html>");
        return sb.toString();
    }

    String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    void shareTable() {
        try {
            JSONObject h = hospitals.optJSONObject(tableSel);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, h == null ? "عيادات المستشفيات" : h.optString("n"));
            i.putExtra(Intent.EXTRA_TEXT, tableText());
            startActivity(Intent.createChooser(i, "مشاركة الجدول"));
        } catch (Throwable t) {
            Toast.makeText(this, "المشاركة غير متاحة", Toast.LENGTH_SHORT).show();
        }
    }

    void printTable() {
        try {
            final WebView wv = new WebView(this);
            wv.setWebViewClient(new WebViewClient() {
                public void onPageFinished(WebView view, String url) {
                    try {
                        PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                        PrintDocumentAdapter pda = view.createPrintDocumentAdapter("clinics");
                        pm.print("عيادات المستشفيات", pda, new PrintAttributes.Builder().build());
                    } catch (Throwable t) {
                        Toast.makeText(MainActivity.this, "الطباعة غير متاحة على الجهاز", Toast.LENGTH_LONG).show();
                    }
                }
            });
            wv.loadDataWithBaseURL(null, tableHtml(), "text/html", "UTF-8", null);
        } catch (Throwable t) {
            Toast.makeText(this, "الطباعة غير متاحة على الجهاز", Toast.LENGTH_LONG).show();
        }
    }

    void addNotes() {
        if (notes == null) return;
        for (int i = 0; i < notes.length(); i++) {
            JSONObject n = notes.optJSONObject(i);
            if (n == null) continue;
            View c = card();
            ((LinearLayout) c).addView(tv(n.optString("t"), 14, TEAL, true));
            ((LinearLayout) c).addView(tv(n.optString("b"), 12, 0xFF4A4A5A, false));
            addCard(c, 8);
        }
        if (uncertain != null && uncertain.length() > 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("صفحات مش متأكد منها", 14, 0xFFB45309, true));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < uncertain.length(); i++) {
                if (i > 0) sb.append(" ، ");
                sb.append("ص").append(uncertain.optInt(i));
            }
            ((LinearLayout) c).addView(tv(sb.toString(), 12, 0xFF4A4A5A, false));
            ((LinearLayout) c).addView(tv("الخلايا غير الواضحة في هذه الصفحات تُركت فارغة ولم تُخمَّن.", 11, 0xFF8A8A9A, false));
            addCard(c, 8);
        }
    }
}
