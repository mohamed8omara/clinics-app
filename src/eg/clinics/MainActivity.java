package eg.clinics;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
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
import android.view.WindowInsets;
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

    static int TEAL, TEAL_L, GREY, INK, GREEN, BORDER;
    static int BG, CARD, TEXT2, TEXT3, CHIP_OFF, BADGE_BG, BADGE_TX, CELL_ON, CHIP_ON_TX, HEADER_FROM, HEADER_TO, STRIPE;
    boolean dark;
    String themeMode = "system";
    static String latestTag = null, latestApkUrl = null, latestNotes = null;
    static boolean updateChecked = false;
    int dlPercent = -1;
    String dlError = null;
    String dlSavedTo = null;
    boolean manualCheck = false;
    boolean dlRunning = false, checking = false, installing = false;
    long lastTap = 0;
    String restoredQuery = null;
    static String installStatus = null;
    static java.io.File installSrc = null;
    String pendingInstall = null;

    JSONArray hospitals;
    JSONArray days;
    JSONArray notes;
    JSONArray uncertain;
    LinearLayout content;
    EditText search;
    TextView tabList, tabToday, tabTable;
    View ind1, ind2, ind3;
    int tableSel = 0;
    int mode = 0; // 0 list, 1 today
    String openHospital = null;

    String[] dayShort = {"س", "ح", "ن", "ث", "ر", "خ", "ج"};

    static int[] palette(boolean dk) {
        if (dk) {
            return new int[]{0xFF1F2937, 0xFF273244, 0xFF34425A, 0xFFF3F4F6, 0xFFB9C1CF, 0xFF8B95A7,
                    0xFFA3E635, 0xFF33415C, 0xFFA3E635, 0xFF33415C, 0xFF2C3A26, 0xFFA3E635, 0xFF2A3A22,
                    0xFF1F2937, 0xFF1B2A16, 0xFF4D7C0F, 0xFFA3E635};
        }
        return new int[]{0xFFF4F6F8, 0xFFFFFFFF, 0xFFE3E7EC, 0xFF1F2937, 0xFF4B5563, 0xFF8B95A7,
                0xFF4D7C0F, 0xFFEDF2E4, 0xFF4D7C0F, 0xFFEEF1F4, 0xFFE3EDD3, 0xFF3F6212, 0xFFF1F6E8,
                0xFFFFFFFF, 0xFF3F6212, 0xFF4D7C0F, 0xFF4D7C0F};
    }

    void applyTheme() {
        int[] p = palette(dark);
        BG = p[0]; CARD = p[1]; BORDER = p[2]; INK = p[3]; TEXT2 = p[4]; TEXT3 = p[5];
        TEAL = p[6]; TEAL_L = p[7]; GREEN = p[8]; CHIP_OFF = p[9]; BADGE_BG = p[10]; BADGE_TX = p[11]; CELL_ON = p[12];
        CHIP_ON_TX = p[13]; HEADER_FROM = p[14]; HEADER_TO = p[15]; STRIPE = p[16];
        GREY = BORDER;
        try {
            getWindow().setStatusBarColor(HEADER_FROM);
            getWindow().setNavigationBarColor(BG);
            int fl = getWindow().getDecorView().getSystemUiVisibility();
            fl = dark ? (fl & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (fl | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            getWindow().getDecorView().setSystemUiVisibility(fl);
        } catch (Throwable t) { }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) {
            mode = b.getInt("mode", 0);
            openHospital = b.getString("openHospital");
            tableSel = b.getInt("tableSel", 0);
            String q0 = b.getString("q", null);
            if (q0 != null && q0.length() > 0) restoredQuery = q0;
        }
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        themeMode = prefs.getString("theme", "system");
        if (themeMode == null) themeMode = "system";
        if (!themeMode.equals("light") && !themeMode.equals("dark") && !themeMode.equals("system")) themeMode = "system";
        boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = themeMode.equals("dark") || (themeMode.equals("system") && sysDark);
        applyTheme();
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
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        // أندرويد 15+ (targetSdk 35) بيرسم من تحت شريط الحالة، فبندفع المحتوى جوّه المنطقة الآمنة
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets.consumeSystemWindowInsets();
            }
        });

        LinearLayout hdrWrap = new LinearLayout(this);
        hdrWrap.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{HEADER_FROM, HEADER_TO});
        hdrWrap.setBackground(hg);
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(dp(10), dp(18), dp(10), 0);
        hdr.addView(new View(this), lp(dp(52), dp(46)));
        TextView title = new TextView(this);
        title.setText("عيادات المستشفيات");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        hdr.addView(title, lp(0, -2, 1));
        TextView gear = tv("\u2699", 22, 0xFFE5E7EB, false);
        gear.setGravity(Gravity.CENTER);
        hdr.addView(gear, lp(dp(52), dp(46)));
        gear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mode = 3; openHospital = null; rerender(); }
        });
        hdrWrap.addView(hdr, lp(-1, -2));

        TextView sub = new TextView(this);
        sub.setText("جداول عيادات المستشفيات العسكرية");
        sub.setTextColor(0xFFD7E4C4);
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(18));
        hdrWrap.addView(sub, lp(-1, -2));
        root.addView(hdrWrap, lp(-1, -2));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tabs.setBackgroundColor(CARD);
        tabList = tab("المستشفيات");
        tabToday = tab("عيادات اليوم");
        tabTable = tab("الجدول");
        ind1 = new View(this);
        ind2 = new View(this);
        ind3 = new View(this);
        tabs.addView(tabCol(tabList, ind1), lp(0, dp(50), 1));
        tabs.addView(tabCol(tabToday, ind2), lp(0, dp(50), 1));
        tabs.addView(tabCol(tabTable, ind3), lp(0, dp(50), 1));
        root.addView(tabs, lp(-1, -2));

        search = new EditText(this);
        search.setHint("ابحث عن عيادة أو مستشفى");
        search.setTextSize(15);
        search.setSingleLine(true);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(CHIP_OFF);
        sg.setCornerRadius(dp(M3_RADIUS_SEARCH));
        search.setBackground(sg);
        search.setPadding(dp(18), dp(14), dp(18), dp(14));
        search.setHintTextColor(TEXT2);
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
        if (restoredQuery != null) {
            String q0 = restoredQuery;
            restoredQuery = null;
            search.setText(q0);
            search.setSelection(q0.length());
        }
        rerender();
        maybeDailyUpdateCheck();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        try {
            out.putInt("mode", mode);
            out.putString("openHospital", openHospital);
            out.putInt("tableSel", tableSel);
            if (search != null) out.putString("q", search.getText().toString());
        } catch (Throwable t) { }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (pendingInstall != null && android.os.Build.VERSION.SDK_INT >= 26 && getPackageManager().canRequestPackageInstalls()) {
                String path = pendingInstall;
                pendingInstall = null;
                installApk(new java.io.File(path));
            } else if (mode == 3 && installStatus != null) {
                rerender();
            }
        } catch (Throwable t) { }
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

    View tabCol(TextView t, View ind) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(t, lp(-1, 0, 1));
        LinearLayout.LayoutParams ip = lp(-1, dp(3));
        ip.setMargins(dp(20), 0, dp(20), dp(1));
        col.addView(ind, ip);
        return col;
    }

    void tabStyle(TextView t, View ind, boolean active) {
        t.setTextColor(active ? TEAL : TEXT3);
        t.setTypeface(null, Typeface.BOLD);
        ind.setBackground(active ? m3Bg(GREEN, 2) : null);
    }

    TextView badge(String s) {
        TextView b = new TextView(this);
        b.setText(s);
        b.setTextSize(11);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(BADGE_TX);
        GradientDrawable g = new GradientDrawable();
        g.setColor(BADGE_BG);
        g.setCornerRadius(dp(50));
        b.setBackground(g);
        b.setPadding(dp(13), dp(5), dp(13), dp(5));
        return b;
    }

    View card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        c.setBackground(new CardDrawable(dp(M3_RADIUS_CARD), CARD, BORDER, STRIPE, dp(4)));
        c.setElevation(dp(1));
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
        p.setMargins(0, dp(top + 4), 0, 0);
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

    static String norm(String s) {
        if (s == null) return "";
        s = s.replace('\u0623', '\u0627').replace('\u0625', '\u0627').replace('\u0622', '\u0627')
             .replace('\u0649', '\u064A').replace('\u0629', '\u0647')
             .replace('\u0624', '\u0648').replace('\u0626', '\u064A');
        s = s.replaceAll("[\\u064B-\\u0652\\u0670\\u0640]", "");
        s = s.replaceAll("\\s+", " ").trim();
        return s.toLowerCase(java.util.Locale.ROOT);
    }

    static boolean hasDay(JSONArray arr, int idx) {
        if (arr == null) return false;
        for (int i = 0; i < arr.length(); i++) {
            Object o = arr.opt(i);
            if (o instanceof JSONArray) {
                if (((JSONArray) o).optInt(0, -1) == idx) return true;
            } else if (arr.optInt(i, -1) == idx) return true;
        }
        return false;
    }

    static JSONArray dayEntry(JSONArray arr, int idx) {
        if (arr == null) return null;
        for (int i = 0; i < arr.length(); i++) {
            Object o = arr.opt(i);
            if (o instanceof JSONArray) {
                if (((JSONArray) o).optInt(0, -1) == idx) return (JSONArray) o;
            } else if (arr.optInt(i, -1) == idx) {
                JSONArray e = new JSONArray();
                e.put(idx);
                return e;
            }
        }
        return null;
    }

    static String doctorsOf(JSONArray c) {
        JSONArray d = c == null ? null : c.optJSONArray(1);
        if (d == null) return "";
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < d.length(); i++) {
            Object o = d.opt(i);
            if (!(o instanceof JSONArray)) continue;
            String doc = ((JSONArray) o).optString(1, "");
            if (doc.length() == 0) continue;
            String[] parts = doc.split("\\+");
            for (int k = 0; k < parts.length; k++) {
                String one = parts[k].trim();
                if (one.length() > 0) set.add(one);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String one : set) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(one);
        }
        return sb.toString();
    }

    static String doctorsOn(JSONArray c, int dayIdx) {
        JSONArray e = dayEntry(c == null ? null : c.optJSONArray(1), dayIdx);
        return e == null ? "" : e.optString(1, "");
    }

    void showDayInfo(String clinic, int dayIdx, JSONArray entry) {
        String dn = (days != null && dayIdx >= 0 && dayIdx < days.length()) ? days.optString(dayIdx, "") : "";
        StringBuilder m = new StringBuilder();
        m.append(dn.length() > 0 ? dn : "اليوم " + (dayIdx + 1));
        String doc = entry == null ? "" : entry.optString(1, "");
        String time = entry == null ? "" : entry.optString(2, "");
        String cmt = entry == null ? "" : entry.optString(3, "");
        m.append("\n");
        if (doc.length() > 0) {
            String[] parts = doc.split("\\+");
            for (int i = 0; i < parts.length; i++) {
                String one = parts[i].trim();
                if (one.length() > 0) m.append("\n").append(one);
            }
        } else {
            m.append("\n").append("الطبيب مش مسجل في الجدول — راجع صورة الجدول الأصلي.");
        }
        if (time.length() > 0) m.append("\n\n").append("الوقت: ").append(time);
        if (cmt.length() > 0) m.append("\n").append(cmt);
        m3Dialog(clinic, m.toString(), "تمام", null, null, null);
    }

    // ---------- rendering ----------
    void rerender() {
        if (content == null) return;
        if (tableSel < 0 || tableSel >= hospitals.length()) tableSel = 0;
        String q = search == null ? "" : search.getText().toString().trim();
        tabStyle(tabList, ind1, mode == 0);
        tabStyle(tabToday, ind2, mode == 1);
        tabStyle(tabTable, ind3, mode == 2);
        content.removeAllViews();
        if (openHospital != null) { renderHospital(openHospital); return; }
        if (mode == 1) { renderToday(); return; }
        if (mode == 2) { renderTable(); return; }
        if (mode == 3) { renderSettings(); return; }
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
        ((LinearLayout) c).addView(tv(sb.toString(), 12, TEXT2, false));
        ((LinearLayout) c).addView(tv("الجداول الأصلية لهذه المنشآت غير مقروءة بدرجة كافية، فالأيام تُركت فاضية لحد ما توصل صور أوضح.", 11, TEXT3, false));
        addCard(c, 8);
    }

    void renderList(String q) {
        if (hospitals.length() == 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("تعذر تحميل البيانات", 15, TEXT2, false));
            ((LinearLayout) c).addView(tv("اقفل التطبيق وافتحه تاني. لو المشكلة فضلت، بلّغ عنها من الإعدادات.", 12, TEXT3, false));
            addCard(c, 8);
            return;
        }
        final String nq = norm(q);
        if (nq.isEmpty()) {
            View info = card();
            ((LinearLayout) info).addView(tv("الأرقام متجمعة من مواقع المستشفيات ودليل وزارة الدفاع. الرقم اللي عليه «غير مؤكد» محتاج تأكيد بالتليفون قبل الاعتماد عليه.", 11, TEXT3, false));
            addCard(info, 8);
            renderIncomplete();
        }
        int shown = 0;
        for (int i = 0; i < hospitals.length(); i++) {
            JSONObject h = hospitals.optJSONObject(i);
            if (h == null) continue;
            String name = h.optString("n");
            JSONArray cs = h.optJSONArray("c");
            List<Integer> hits = new ArrayList<Integer>();
            boolean nameHit = nq.isEmpty() || norm(name).contains(nq);
            if (cs != null) {
                for (int j = 0; j < cs.length(); j++) {
                    JSONArray c = cs.optJSONArray(j);
                    if (c == null) continue;
                    if (nameHit || norm(c.optString(0)).contains(nq) || norm(doctorsOf(c)).contains(nq)) hits.add(j);
                }
            }
            if (hits.isEmpty()) continue;
            shown++;
            final String hn = name;
            View card = card();
            TextView t = tv(name, 16, INK, true);
            cardClick(card, hn);
            ((LinearLayout) card).addView(t, lp(-1, -2));
            String altL = h.optString("alt", "");
            if (altL.length() > 0) ((LinearLayout) card).addView(tv(altL, 11, TEXT3, false), lp(-1, -2));
            String meta = (cs == null ? 0 : cs.length()) + " عيادة";
            TextView m = tv(meta, 12, TEXT2, false);
            ((LinearLayout) card).addView(m, lp(-1, -2));
            if ("user".equals(h.optString("src", ""))) {
                LinearLayout.LayoutParams bpr = new LinearLayout.LayoutParams(-2, -2);
                bpr.setMargins(0, dp(8), 0, 0);
                ((LinearLayout) card).addView(badge("مؤكدة من المستخدم"), bpr);
            }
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
            ((LinearLayout) c).addView(tv("لا نتائج مطابقة", 15, TEXT2, false));
            addCard(c, 8);
        }
        addNotes();
    }

    boolean tapOk() {
        long now = System.currentTimeMillis();
        if (now - lastTap < 350) return false;
        lastTap = now;
        return true;
    }

    TextView warnBadge(String s) {
        TextView b = new TextView(this);
        b.setText(s);
        b.setTextSize(11);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(dark ? 0xFFFBBF24 : 0xFF92400E);
        GradientDrawable g = new GradientDrawable();
        g.setColor(dark ? 0xFF3B3416 : 0xFFFEF3C7);
        g.setCornerRadius(dp(50));
        b.setBackground(g);
        b.setPadding(dp(13), dp(5), dp(13), dp(5));
        return b;
    }

    void dial(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9+]", "");
        if (digits.length() == 0) {
            Toast.makeText(this, "الرقم غير صالح", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + digits)));
        } catch (Throwable t) {
            Toast.makeText(this, "مفيش تطبيق تليفون على الجهاز", Toast.LENGTH_SHORT).show();
        }
    }

    void addBookingCard(JSONObject bk) {
        View v = card();
        LinearLayout in = (LinearLayout) v;
        String t = bk.optString("t", "الحجز المسبق");
        in.addView(tv(t, 15, TEAL, true));
        String start = bk.optString("start", "");
        if (start.length() > 0) {
            LinearLayout.LayoutParams sp = lp(-1, -2);
            sp.setMargins(0, dp(8), 0, 0);
            in.addView(tv("بدء الحجز: " + start, 14, INK, true), sp);
        }
        String days = bk.optString("days", "");
        if (days.length() > 0) in.addView(tv(days, 12, TEXT2, false));
        String hours = bk.optString("hours", "");
        if (hours.length() > 0) in.addView(tv(hours, 13, TEAL, true));
        JSONArray items = bk.optJSONArray("items");
        if (items != null && items.length() > 0) {
            LinearLayout.LayoutParams hp = lp(-1, -2);
            hp.setMargins(0, dp(10), 0, 0);
            in.addView(tv("جهّز البيانات دي قبل الاتصال", 13, TEXT2, true), hp);
            for (int i = 0; i < items.length(); i++) {
                String it = items.optString(i, "");
                if (it.length() == 0) continue;
                in.addView(tv("— " + it, 12, TEXT2, false));
            }
        }
        String firstT = bk.optString("firstT", "");
        String first = bk.optString("first", "");
        if (first.length() > 0) {
            LinearLayout.LayoutParams fp2 = lp(-1, -2);
            fp2.setMargins(0, dp(10), 0, 0);
            in.addView(tv(firstT.length() > 0 ? firstT : "أول مرة (تسجيل)", 13, TEXT2, true), fp2);
            in.addView(tv(first, 12, TEXT2, false));
        }
        String nt = bk.optString("note", "");
        if (nt.length() > 0) {
            LinearLayout.LayoutParams np = lp(-1, -2);
            np.setMargins(0, dp(10), 0, 0);
            in.addView(tv(nt, 12, 0xFFB45309, true), np);
        }
        addCard(v, 8);
    }

    void addPhoneBlock(LinearLayout parent, JSONArray ph) {
        parent.addView(tv("أرقام التواصل والحجز", 13, TEXT2, true), lp(-1, -2));
        if (ph == null || ph.length() == 0) {
            parent.addView(tv("الرقم غير متاح", 13, TEXT3, false), lp(-1, -2));
            return;
        }
        for (int i = 0; i < ph.length(); i++) {
            JSONArray e = ph.optJSONArray(i);
            if (e == null) continue;
            final String num = e.optString(0, "");
            if (num.length() == 0) continue;
            String kind = e.optString(1, "");
            String lbl = e.optString(2, "");
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(0, dp(9), 0, dp(9));
            TextView ic = tv("\u260E", 16, TEAL, false);
            ic.setPadding(0, 0, dp(8), 0);
            line.addView(ic, lp(-2, -2));
            TextView numT = tv(num, 16, TEAL, true);
            numT.setTextDirection(View.TEXT_DIRECTION_LTR);
            line.addView(numT, lp(-2, -2));
            if (lbl.length() > 0) {
                TextView lb = tv(lbl, 11, TEXT3, false);
                LinearLayout.LayoutParams lbp = lp(0, -2, 1);
                lbp.setMargins(dp(8), 0, 0, 0);
                line.addView(lb, lbp);
            } else {
                line.addView(new View(this), lp(0, 1, 1));
            }
            if ("third".equals(kind)) {
                LinearLayout.LayoutParams wp = lp(-2, -2);
                wp.setMargins(dp(6), 0, 0, 0);
                line.addView(warnBadge("غير مؤكد"), wp);
            } else if ("sheet".equals(kind)) {
                LinearLayout.LayoutParams sp3 = lp(-2, -2);
                sp3.setMargins(dp(6), 0, 0, 0);
                line.addView(badge("من جدول المستشفى"), sp3);
            }
            line.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (!tapOk()) return; dial(num); }
            });
            parent.addView(line, lp(-1, -2));
            if (i < ph.length() - 1) {
                View sep = new View(this);
                sep.setBackgroundColor(BORDER);
                LinearLayout.LayoutParams sp4 = lp(-1, dp(1));
                sp4.setMargins(dp(24), 0, 0, 0);
                parent.addView(sep, sp4);
            }
        }
    }

    void cardClick(View v, final String hn) {
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                if (!tapOk()) return;
                if (hn.equals(openHospital)) return;
                openHospital = hn;
                if (search != null && search.getText().length() > 0) search.setText("");
                rerender();
            }
        });
    }

    void renderToday() {
        if (days == null || days.length() == 0) {
            View c = card();
            ((LinearLayout) c).addView(tv("أيام الأسبوع مش متاحة في البيانات", 15, TEXT2, false));
            addCard(c, 8);
            return;
        }
        int idx = todayIndex();
        String dn = days.optString(idx, "");
        View head = card();
        ((LinearLayout) head).addView(tv("عيادات يوم " + dn, 17, TEAL, true));
        ((LinearLayout) head).addView(tv("اضغط على المستشفى لعرض كل عياداته", 12, TEXT2, false));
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
            ((LinearLayout) c).addView(tv("لا توجد عيادات مسجلة في هذا اليوم", 15, TEXT2, false));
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
            public void onClick(View v) { if (!tapOk()) return; openHospital = null; rerender(); }
        });
        addCard(back, 8);

        View head = card();
        ((LinearLayout) head).addView(tv(name, 18, TEAL, true));
        String alt = h.optString("alt", "");
        if (alt.length() > 0) {
            TextView av = tv(alt, 11, TEXT3, false);
            av.setPadding(0, dp(2), 0, 0);
            ((LinearLayout) head).addView(av, lp(-1, -2));
        }
        String note = h.optString("note", "");
        if (note.length() > 0) ((LinearLayout) head).addView(tv(note, 12, TEXT2, false));
        if (h.optBoolean("inc", false)) ((LinearLayout) head).addView(tv("بيانات الأيام ناقصة - محتاجة صورة أوضح للجدول", 12, 0xFFB45309, true));
        if ("user".equals(h.optString("src", ""))) {
            LinearLayout.LayoutParams bpr2 = new LinearLayout.LayoutParams(-2, -2);
            bpr2.setMargins(0, dp(10), 0, 0);
            ((LinearLayout) head).addView(badge("البيانات مؤكدة من المستخدم، مش من الصورة"), bpr2);
        }
        LinearLayout phBox = new LinearLayout(this);
        phBox.setOrientation(LinearLayout.VERTICAL);
        phBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        phBox.setPadding(0, dp(14), 0, 0);
        addPhoneBlock(phBox, h.optJSONArray("ph"));
        ((LinearLayout) head).addView(phBox, lp(-1, -2));

        final JSONArray pages = h.optJSONArray("p");
        if (pages != null && pages.length() > 0) {
            StringBuilder sb = new StringBuilder("صورة الجدول الأصلي: ");
            for (int i = 0; i < pages.length(); i++) {
                if (i > 0) sb.append(" • ");
                sb.append("ص").append(pages.optInt(i));
            }
            ((LinearLayout) head).addView(tv(sb.toString(), 12, TEAL, false));
            TextView btn = tv("عرض صورة الجدول", 14, CHIP_ON_TX, true);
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

        JSONObject bk = h.optJSONObject("book");
        if (bk != null) addBookingCard(bk);

        JSONArray cs = h.optJSONArray("c");
        if (cs == null || cs.length() == 0) {
            View em = card();
            ((LinearLayout) em).addView(tv("مفيش عيادات مسجلة للمنشأة دي", 13, TEXT2, false));
            addCard(em, 8);
            return;
        }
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
            ((LinearLayout) hd).addView(tv("عيادات مذكورة في الجدول من غير أيام محددة، فمسيبة من غير أيام.", 11, TEXT3, false));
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
        if (cn.length() > 0) inner.addView(tv(cn, 11, TEXT3, false));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        JSONArray d = c.optJSONArray(1);
        for (int k = 0; k < days.length(); k++) {
            boolean on = hasDay(d, k);
            TextView chip = tv(days.optString(k, ""), 9, on ? CHIP_ON_TX : TEXT3, true);
            chip.setSingleLine(true);
            chip.setIncludeFontPadding(false);
            chip.setGravity(Gravity.CENTER);
            GradientDrawable cg = new GradientDrawable();
            cg.setColor(on ? GREEN : CHIP_OFF);
            cg.setCornerRadius(dp(20));
            chip.setBackground(cg);
            if (on) {
                final String cn0 = c.optString(0);
                final JSONArray dayArr0 = c.optJSONArray(1);
                final int dk = k;
                chip.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (!tapOk()) return;
                        showDayInfo(cn0, dk, dayEntry(dayArr0, dk));
                    }
                });
            }
            LinearLayout.LayoutParams cp = lp(0, dp(28), 1);
            cp.setMargins(dp(1), dp(8), dp(1), 0);
            chips.addView(chip, cp);
        }
        inner.addView(chips, lp(-1, -2));
        addCard(row, 6);
    }

    void showImage(int page) {
        Dialog dg = new Dialog(this);
        dg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(m3Bg(CARD, M3_RADIUS_DLG));
        box.setPadding(dp(6), dp(6), dp(6), dp(6));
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
        TextView close = tv("إغلاق", 14, CHIP_ON_TX, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(m3Bg(TEAL, M3_RADIUS_BTN));
        close.setPadding(0, dp(12), 0, dp(12));
        LinearLayout.LayoutParams clp = lp(-1, -2);
        clp.setMargins(dp(10), dp(8), dp(10), dp(10));
        box.addView(close, clp);
        dg.setContentView(box);
        dg.setOnShowListener(null);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dg.dismiss(); }
        });
        dg.show();
        android.view.Window dw = dg.getWindow();
        if (dw != null) {
            dw.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            dw.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f), (int) (getResources().getDisplayMetrics().heightPixels * 0.88f));
        }
    }


    // ---------- Material 3 components ----------
    static final int M3_RADIUS_DLG = 28, M3_RADIUS_CARD = 12, M3_RADIUS_BTN = 20, M3_RADIUS_SEARCH = 28;

    GradientDrawable m3Bg(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    TextView m3TextButton(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(14);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(TEAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        t.setBackground(m3Bg(TEAL_L, M3_RADIUS_BTN));
        return t;
    }

    Dialog m3Dialog(String title, String msg, String posLabel, final Runnable pos, String negLabel, final Runnable neg) {
        Dialog d = new Dialog(this);
        if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return d;
        try {
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            box.setBackground(m3Bg(CARD, M3_RADIUS_DLG));
            box.setPadding(dp(24), dp(24), dp(24), dp(14));
            if (title != null && title.length() > 0) {
                TextView t = tv(title, 20, INK, true);
                box.addView(t, lp(-1, -2));
            }
            if (msg != null && msg.length() > 0) {
                TextView m = tv(msg, 14, TEXT2, false);
                m.setPadding(0, dp(14), 0, dp(4));
                m.setLineSpacing(dp(4), 1f);
                box.addView(m, lp(-1, -2));
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(18), 0, 0);
            View spacer = new View(this);
            row.addView(spacer, lp(0, dp(1), 1));
            if (negLabel != null) {
                TextView nb = m3TextButton(negLabel);
                nb.setTextColor(TEXT2);
                nb.setBackground(m3Bg(CHIP_OFF, M3_RADIUS_BTN));
                nb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { d.dismiss(); if (neg != null) neg.run(); }
                });
                LinearLayout.LayoutParams np = lp(-2, -2);
                np.setMargins(dp(8), 0, 0, 0);
                row.addView(nb, np);
            }
            if (posLabel != null) {
                TextView pb = m3TextButton(posLabel);
                pb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { d.dismiss(); if (pos != null) pos.run(); }
                });
                row.addView(pb, lp(-2, -2));
            }
            box.addView(row, lp(-1, -2));
            d.setContentView(box);
            d.show();
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
                w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        } catch (Throwable t) {
            Toast.makeText(this, "تعذر فتح الرسالة", Toast.LENGTH_SHORT).show();
        }
        return d;
    }

    Dialog m3Sheet(String title, String[] items, final android.content.DialogInterface.OnClickListener onClick) {
        Dialog d = new Dialog(this);
        if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return d;
        try {
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            box.setBackground(m3Bg(CARD, M3_RADIUS_DLG));
            box.setPadding(0, dp(8), 0, dp(10));
            TextView t = tv(title, 18, INK, true);
            t.setPadding(dp(24), dp(18), dp(24), dp(10));
            box.addView(t, lp(-1, -2));
            for (int i = 0; i < items.length; i++) {
                final int which = i;
                TextView it = tv(items[i], 15, INK, false);
                it.setGravity(Gravity.CENTER_VERTICAL);
                it.setPadding(dp(24), dp(16), dp(24), dp(16));
                it.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { d.dismiss(); if (onClick != null) onClick.onClick(null, which); }
                });
                box.addView(it, lp(-1, -2));
                View sep = new View(this);
                sep.setBackgroundColor(BORDER);
                LinearLayout.LayoutParams sp2 = lp(-1, dp(1));
                sp2.setMargins(dp(16), 0, dp(16), 0);
                box.addView(sep, sp2);
            }
            TextView cancel = m3TextButton("إلغاء");
            cancel.setTextColor(TEXT2);
            cancel.setBackground(m3Bg(CHIP_OFF, M3_RADIUS_BTN));
            cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            LinearLayout.LayoutParams cp3 = lp(-2, -2);
            cp3.setMargins(0, dp(12), dp(20), 0);
            cp3.gravity = Gravity.END;
            box.addView(cancel, cp3);
            d.setContentView(box);
            d.show();
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
                w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        } catch (Throwable t) { }
        return d;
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
        t.setTextColor(CHIP_ON_TX);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(TEAL);
        g.setCornerRadius(dp(M3_RADIUS_BTN));
        t.setBackground(g);
        t.setPadding(dp(20), dp(10), dp(20), dp(10));
        return t;
    }

    void addPill(LinearLayout row, TextView b) {
        b.setTextSize(13);
        LinearLayout.LayoutParams p = lp(0, dp(42), 1);
        p.setMargins(dp(4), 0, dp(4), 0);
        row.addView(b, p);
    }

    LinearLayout tableRow(JSONArray c, boolean header) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView first = new TextView(this);
        first.setText(header ? "العيادة" : c.optString(0));
        first.setTextSize(header ? 11 : 12);
        first.setTypeface(null, Typeface.BOLD);
        first.setTextColor(header ? TEXT2 : INK);
        first.setPadding(dp(6), dp(8), dp(6), dp(8));
        if (header) first.setBackgroundColor(CHIP_OFF);
        r.addView(first, lp(dp(140), -2));
        for (int k = 0; k < days.length(); k++) {
            boolean on = !header && hasDay(c.optJSONArray(1), k);
            TextView cell = new TextView(this);
            cell.setText(header ? days.optString(k, "") : (on ? "✓" : "–"));
            cell.setTextSize(header ? 9 : 12);
            cell.setGravity(Gravity.CENTER);
            cell.setTypeface(null, Typeface.BOLD);
            cell.setTextColor(header ? TEXT2 : (on ? BADGE_TX : TEXT3));
            cell.setPadding(0, dp(8), 0, dp(8));
            if (header) cell.setBackgroundColor(CHIP_OFF);
            else if (on) cell.setBackgroundColor(CELL_ON);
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
        TextView t2 = tv("جداول العيادات في المستشفيات العسكرية", 13, TEXT2, false);
        t2.setGravity(Gravity.CENTER);
        t2.setPadding(0, dp(2), 0, dp(10));
        hl.addView(t2, lp(-1, -2));
        TextView bd = tv(totalClinics() + " عيادة في " + hospitals.length() + " منشأة", 12, BADGE_TX, true);
        bd.setGravity(Gravity.CENTER);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(BADGE_BG);
        bgd.setCornerRadius(dp(8));
        bd.setBackground(bgd);
        bd.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        hl.addView(bd, bp);
        addCard(head, 8);

        View sel = card();
        LinearLayout sl = (LinearLayout) sel;
        sl.addView(tv("اختر المستشفى", 12, TEXT3, false), lp(-1, -2));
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

        View btnCard = card();
        LinearLayout bl = (LinearLayout) btnCard;
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView sh = pill("مشاركة");
        TextView pr = pill("طباعة");
        TextView im = pill("الصورة");
        addPill(btns, sh);
        addPill(btns, pr);
        addPill(btns, im);
        bl.addView(btns, lp(-1, -2));
        addCard(btnCard, 8);
        sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!tapOk()) return; shareTable(); } });
        pr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!tapOk()) return; printTable(); } });
        im.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            JSONObject hh = hospitals.optJSONObject(tableSel);
            JSONArray pg = hh == null ? null : hh.optJSONArray("p");
            if (!tapOk()) return;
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
            ((LinearLayout) nc).addView(tv(note, 12, TEXT2, false));
            addCard(nc, 8);
        }
    }

    void contactCard() {
        View c = card();
        LinearLayout cl = (LinearLayout) c;
        cl.addView(tv("الإبلاغ عن مشكلة أو تعديل", 15, INK, true), lp(-1, -2));
        cl.addView(tv("لو لقيت معلومة غلط أو عيادة ناقصة، بلّغ.", 12, TEXT2, false), lp(-1, -2));
        addLink(cl, "إيميل", "mohamed8omara@gmail.com", "mailto:mohamed8omara@gmail.com");
        addLink(cl, "فيسبوك", "facebook.com/mohamed8omara", "https://www.facebook.com/mohamed8omara");
        addLink(cl, "واتساب", "wa.me/mohamed8omara", "https://wa.me/mohamed8omara");
        addLink(cl, "تليجرام", "t.me/JustOmara", "https://t.me/JustOmara");
        TextView btn = pill("بلّغ عن مشكلة");
        LinearLayout.LayoutParams bp = lp(-1, dp(44));
        bp.setMargins(0, dp(12), 0, 0);
        cl.addView(btn, bp);
        btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!tapOk()) return; reportDialog(); } });
        addCard(c, 8);
    }

    void addLink(LinearLayout parent, String label, String shown, final String url) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(tv(label, 13, TEXT2, true), lp(dp(72), -2));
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
        m3Sheet("بلّغ عن مشكلة", items, new android.content.DialogInterface.OnClickListener() {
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
        });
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
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    void shareTable() {
        try {
            if (tableText().trim().length() == 0) { Toast.makeText(this, "مفيش بيانات للمشاركة", Toast.LENGTH_SHORT).show(); return; }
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

    WebView printWv = null;

    @Override
    protected void onDestroy() {
        try {
            if (printWv != null) { printWv.destroy(); printWv = null; }
        } catch (Throwable t) { }
        super.onDestroy();
    }

    void printTable() {
        try {
            if (tableHtml().length() < 60) { Toast.makeText(this, "مفيش بيانات للطباعة", Toast.LENGTH_SHORT).show(); return; }
            final WebView wv = new WebView(this);
            printWv = wv;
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

    static final String[][] CHANGELOG = {
        {"2.0.4", "تصحيح علاج طبيعي (الأربعاء للفريق الطبي) وجراحة (الاثنين والأربعاء والخميس) في عيادات مدينة المستقبل."},
        {"2.0.3", "«عيادات مدينة المستقبل» بدل «العيادة الخارجية المجمعة مستوى (أ)»، وأسماء الأطباء اتضافت لكل يوم (بتظهر في بوب أب اليوم بس)، وتصحيح أيام عظام وجلدية وجراحة من الصورة."},
        {"2.0.2", "مستشفى دمنهور العسكري (21 عيادة، جدول من ٢٠٢٦/١٠/٢٥) — الكومنتات بتظهر في بوب أب اليوم بس."},
        {"2.0.1", "مستشفى كفر الشيخ العسكري (19 عيادة بجدول سبتمبر ٢٠٢٦)، وكل يوم بقى معاه اسم الطبيب والوقت، والضغط على أي يوم بيفتح تفاصيله، والبحث بقى بيشمل أسماء الأطباء."},
        {"2.0.0", "قسم الأرقام بقى «أرقام التواصل والحجز» — أغلب أرقام دليل وزارة الدفاع سنترالات تواصل مش خطوط حجز مباشرة."},
        {"1.9.9", "أرقام حجز العيادات لكل منشأة مع زرار اتصال (بيفتح الـdialer)، ومصدر كل رقم: متحقق أو «غير مؤكد» أو «من جدول المستشفى»، والمنشآت اللي مفيش لها رقم مكتوب عليها «الرقم غير متاح»."},
        {"1.9.8", "تنضيف أخطاء: حفظ الحالة عند لف الشاشة، بحث عربي متسامح (أ/ا، ة/ه، ى/ي، التشكيل)، منع الضغط المزدوج، رسائل خطأ واضحة بدل الفشل الصامت، وإصلاح تباين زرار صورة الجدول في الوضع الغامق."},
        {"1.9.7", "تصميم Material 3: ديالوجات موحّدة بشكل M3 بدل ستايل أندرويد القديم، كروت وأزرار وتبويبات وشريط بحث على نظام M3، ورقم الإصدار في الإعدادات بقى ديناميك من التطبيق."},
        {"1.9.6", "إصلاح التثبيت: التحديث بقى بيتثبت بـPackageInstaller، ولو محتاج إذن التثبيت بيطلبه ويكمّل لوحده، وأي خطأ بيظهر في الإعدادات بدل ما يتخفى."},
        {"1.9.5", "رسالة «متوفر تحديث» أول ما تفتح التطبيق (فحص مرة كل يوم) برقم الإصدار والتغييرات، والملف بيتحفظ في Downloads ويتأكد من التوقيع قبل التثبيت."},
        {"1.9.4", "targetSdk 35 و compileSdk 35 + توقيع v1/v2/v3 (إصلاح حظر Play Protect)."},
        {"1.9.3", "مستشفى كارما ١ (١٣ عيادة) وأيقونة جديدة تقويم + نبض على كحلي."},
        {"1.9.2", "أيقونة الهلال الأحمر (اتشالت بعد كده)."},
        {"1.7", "إعدادات جديدة: ثيمات ليل ونهار وحسب النظام، تحديث النسخة من GitHub مع التحقق من التوقيع، سجل التحديث، ونقل قسم الإبلاغ عن المشاكل للإعدادات."},
        {"1.6.1", "تصحيح اسم «كارما ٢» إلى «بالعاصمة»."},
        {"1.6", "قسم الإبلاغ عن مشكلة أو تعديل، وزرار صورة الجدول الأصلي في تاب الجدول."},
        {"1.5", "تصميم جديد + تاب ثالث «الجدول» بمشاركة وطباعة."},
        {"1.4.1", "أسماء الأيام بخط 9sp."},
        {"1.4", "أسماء الأيام كاملة في صف واحد."},
        {"1.3", "كارما ٢ والهايكستب من كلام المستخدم."},
        {"1.2", "السويس ومصطفى كامل والشرقية من المستخدم، وحذف العيادات من غير أيام."},
        {"1.1", "قايمة «ناقصة بيانات»."},
        {"1.0", "أول إصدار: 23 منشأة و389 سطر عيادة."}
    };

    String curVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "0"; }
    }

    String verCode() {
        try { return String.valueOf(getPackageManager().getPackageInfo(getPackageName(), 0).versionCode); }
        catch (Throwable t) { return ""; }
    }

    static int[] vnum(String v) {
        v = v == null ? "" : v.replaceAll("[^0-9.]", "");
        String[] p = v.split("\\.");
        int[] r = new int[3];
        for (int i = 0; i < 3 && i < p.length; i++) {
            try { r[i] = Integer.parseInt(p[i]); } catch (Exception e) { r[i] = 0; }
        }
        return r;
    }

    boolean hasUpdate() {
        if (latestTag == null) return false;
        int[] a = vnum(latestTag), b = vnum(curVersion());
        for (int i = 0; i < 3; i++) {
            if (a[i] > b[i]) return true;
            if (a[i] < b[i]) return false;
        }
        return false;
    }

    void renderSettings() {
        View head = card();
        LinearLayout hl = (LinearLayout) head;
        LinearLayout back = new LinearLayout(this);
        back.setOrientation(LinearLayout.HORIZONTAL);
        back.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        back.addView(tv("‹ رجوع", 14, TEAL, true), lp(-2, -2));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (!tapOk()) return; mode = 0; rerender(); }
        });
        hl.addView(back, lp(-1, -2));
        hl.addView(tv("الإعدادات", 20, INK, true), lp(-1, -2));
        hl.addView(tv("الإصدار " + curVersion() + " (" + verCode() + ")", 12, TEXT2, false), lp(-1, -2));

        View tc = card();
        LinearLayout tl = (LinearLayout) tc;
        tl.addView(tv("الثيم", 15, INK, true), lp(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String[][] opts = {{"light", "فاتح"}, {"dark", "داكن"}, {"system", "حسب النظام"}};
        for (int i = 0; i < opts.length; i++) {
            final String key = opts[i][0];
            boolean sel = themeMode.equals(key);
            TextView o = new TextView(this);
            o.setText(opts[i][1]);
            o.setTextSize(13);
            o.setTypeface(null, Typeface.BOLD);
            o.setGravity(Gravity.CENTER);
            o.setTextColor(sel ? CHIP_ON_TX : TEXT3);
            GradientDrawable og = new GradientDrawable();
            og.setColor(sel ? TEAL : CHIP_OFF);
            og.setCornerRadius(dp(8));
            o.setBackground(og);
            LinearLayout.LayoutParams op = lp(0, dp(40), 1);
            op.setMargins(dp(3), dp(10), dp(3), 0);
            row.addView(o, op);
            o.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    themeMode = key;
                    getSharedPreferences("settings", MODE_PRIVATE).edit().putString("theme", key).apply();
                    boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                    dark = key.equals("dark") || (key.equals("system") && sysDark);
                    recreate();
                }
            });
        }
        tl.addView(row, lp(-1, -2));
        addCard(tc, 8);

        View uc = card();
        LinearLayout ul = (LinearLayout) uc;
        ul.addView(tv("تحديث النسخة", 15, INK, true), lp(-1, -2));
        ul.addView(tv("الإصدار الحالي: " + curVersion() + " (" + verCode() + ")", 12, TEXT2, false), lp(-1, -2));
        if (hasUpdate()) {
            RingView ring = new RingView(this);
            ring.pct = dlPercent < 0 ? 0 : dlPercent;
            LinearLayout.LayoutParams rp = lp(dp(120), dp(120));
            rp.gravity = Gravity.CENTER_HORIZONTAL;
            rp.setMargins(0, dp(12), 0, dp(6));
            ul.addView(ring, rp);
            TextView st = tv("إصدار جديد متاح: " + latestTag, 13, BADGE_TX, true);
            st.setGravity(Gravity.CENTER);
            ul.addView(st, lp(-1, -2));
            if (dlSavedTo != null) ul.addView(tv("اتحفظ الملف في " + dlSavedTo, 11, TEXT2, false), lp(-1, -2));
            if (installStatus != null) {
                TextView ins = tv(installStatus, 12, installStatus.startsWith("التثبيت فشل") || installStatus.startsWith("خطأ") || installStatus.startsWith("مقدرتش") ? 0xFFDC2626 : TEAL, false);
                ins.setPadding(0, dp(6), 0, 0);
                ul.addView(ins, lp(-1, -2));
            }
            if (dlError != null) {
                TextView er = tv(dlError, 12, 0xFFDC2626, false);
                er.setGravity(Gravity.CENTER);
                ul.addView(er, lp(-1, -2));
            }
            TextView dl = pill(dlPercent >= 0 && dlPercent < 100 ? "جاري التنزيل… " + dlPercent + "%" : "تنزيل وتثبيت");
            LinearLayout.LayoutParams dp2 = lp(-1, dp(44));
            dp2.setMargins(0, dp(10), 0, 0);
            ul.addView(dl, dp2);
            dl.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (dlPercent < 0 && !dlRunning) downloadAndInstall(); }
            });
        } else {
            TextView st = tv(updateChecked ? (latestTag == null ? "تعذر الفحص" : "أنت على أحدث إصدار") : "بيفحص…", 12, TEXT2, false);
            ul.addView(st, lp(-1, -2));
            TextView chk = pill("فحص التحديثات");
            LinearLayout.LayoutParams cp2 = lp(-1, dp(44));
            cp2.setMargins(0, dp(10), 0, 0);
            ul.addView(chk, cp2);
            chk.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (checking) return; updateChecked = false; latestTag = null; manualCheck = true; rerender(); checkUpdate(false); }
            });
        }
        addCard(uc, 8);

        View lc = card();
        LinearLayout ll = (LinearLayout) lc;
        ll.addView(tv("سجل التحديث", 15, INK, true), lp(-1, -2));
        for (int i = 0; i < CHANGELOG.length; i++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.VERTICAL);
            line.setPadding(0, dp(10), 0, dp(2));
            line.addView(tv("الإصدار " + CHANGELOG[i][0], 13, TEAL, true), lp(-1, -2));
            line.addView(tv(CHANGELOG[i][1], 12, TEXT2, false), lp(-1, -2));
            ll.addView(line, lp(-1, -2));
        }
        addCard(lc, 8);

        contactCard();
    }

    static class CardDrawable extends android.graphics.drawable.Drawable {
        float r, stripeW;
        int fill, border, stripe;
        CardDrawable(float radius, int fill, int border, int stripe, float stripeW) {
            this.r = radius; this.fill = fill; this.border = border; this.stripe = stripe; this.stripeW = stripeW;
        }
        public void draw(Canvas cv) {
            Rect b = getBounds();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(fill);
            cv.drawRoundRect(new RectF(b), r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2);
            p.setColor(border);
            cv.drawRoundRect(new RectF(b.left + 1, b.top + 1, b.right - 1, b.bottom - 1), r, r, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(stripe);
            float top = b.top + r * 0.45f;
            float bot = b.bottom - r * 0.45f;
            if (bot > top) {
                cv.drawRoundRect(new RectF(b.left + 1, top, b.left + 1 + stripeW, bot), stripeW / 2f, stripeW / 2f, p);
            }
        }
        public void setAlpha(int a) { }
        public void setColorFilter(android.graphics.ColorFilter cf) { }
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    class RingView extends View {
        int pct = 0;
        RingView(android.content.Context c) { super(c); }
        protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float r = Math.min(w, h) / 2f - dp(7);
            Paint bgp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgp.setStyle(Paint.Style.STROKE);
            bgp.setStrokeWidth(dp(8));
            bgp.setColor(CHIP_OFF);
            cv.drawCircle(w / 2f, h / 2f, r, bgp);
            Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
            fg.setStyle(Paint.Style.STROKE);
            fg.setStrokeWidth(dp(8));
            fg.setColor(GREEN);
            fg.setStrokeCap(Paint.Cap.ROUND);
            RectF box = new RectF(w / 2f - r, h / 2f - r, w / 2f + r, h / 2f + r);
            cv.drawArc(box, -90, 360f * Math.max(0, Math.min(100, pct)) / 100f, false, fg);
            Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
            tx.setColor(INK);
            tx.setTextSize(dp(16));
            tx.setTextAlign(Paint.Align.CENTER);
            tx.setFakeBoldText(true);
            cv.drawText(pct + "%", w / 2f, h / 2f + dp(6), tx);
        }
    }

    void maybeDailyUpdateCheck() {
        try {
            SharedPreferences p = getSharedPreferences("settings", MODE_PRIVATE);
            String today = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date());
            if (today.equals(p.getString("updateCheckDay", ""))) return;
            p.edit().putString("updateCheckDay", today).apply();
            checkUpdate(true);
        } catch (Throwable t) { }
    }

    String plainNotes(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        String[] lines = raw.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.length() == 0) continue;
            if (l.startsWith("#") || l.startsWith("|") || l.startsWith(">")) continue;
            while (l.startsWith("- ") || l.startsWith("* ")) l = l.substring(2);
            l = l.replace("**", "").replace("`", "");
            if (l.length() == 0) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append("• ").append(l);
            if (sb.length() > 700) break;
        }
        String out = sb.toString();
        if (out.length() > 700) {
            int cut = 700;
            if (Character.isHighSurrogate(out.charAt(cut - 1))) cut--;
            out = out.substring(0, cut) + "…";
        }
        return out;
    }

    void maybeShowUpdateDialog(final boolean manual) {
        try {
            if (!hasUpdate()) {
                if (manual) Toast.makeText(this, "أنت على أحدث إصدار", Toast.LENGTH_SHORT).show();
                return;
            }
            SharedPreferences p = getSharedPreferences("settings", MODE_PRIVATE);
            if (!manual && latestTag != null && latestTag.equals(p.getString("dismissedVersion", ""))) return;
            showUpdateDialog();
        } catch (Throwable t) { }
    }

    void showUpdateDialog() {
        StringBuilder m = new StringBuilder();
        m.append("الإصدار الجديد: ").append(latestTag).append("\n");
        m.append("الإصدار الحالي: ").append(curVersion()).append(" (").append(verCode()).append(")\n");
        String notes = plainNotes(latestNotes);
        if (notes.length() > 0) m.append("\n").append(notes);
        m3Dialog("متوفر تحديث جديد", m.toString(), "تحديث", new Runnable() {
            public void run() {
                if (mode != 3) { mode = 3; rerender(); }
                downloadAndInstall();
            }
        }, "لاحقاً", new Runnable() {
            public void run() {
                if (latestTag != null) {
                    getSharedPreferences("settings", MODE_PRIVATE).edit().putString("dismissedVersion", latestTag).apply();
                }
            }
        });
    }

    static void copyFile(java.io.File src, java.io.OutputStream os) throws Exception {
        java.io.FileInputStream fi = new java.io.FileInputStream(src);
        byte[] buf = new byte[8192];
        int n;
        while ((n = fi.read(buf)) > 0) os.write(buf, 0, n);
        fi.close();
    }

    String saveToDownloads(java.io.File src) {
        try {
            String ver = latestTag == null ? curVersion() : latestTag.replace("v", "");
            String name = "clinics-" + ver + ".apk";
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.content.ContentValues cv = new android.content.ContentValues();
                cv.put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive");
                cv.put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS);
                cv.put(android.provider.MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) return null;
                java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                copyFile(src, os);
                os.close();
                android.content.ContentValues done = new android.content.ContentValues();
                done.put(android.provider.MediaStore.Downloads.IS_PENDING, 0);
                getContentResolver().update(uri, done, null, null);
                return "Downloads/" + name;
            }
            java.io.File dir = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) return null;
            if (!dir.exists()) dir.mkdirs();
            java.io.File dst = new java.io.File(dir, name);
            java.io.FileOutputStream fo = new java.io.FileOutputStream(dst);
            copyFile(src, fo);
            fo.close();
            return dst.getAbsolutePath();
        } catch (Throwable t) {
            return null;
        }
    }

    void checkUpdate(final boolean silent) {
        if (checking) return;
        checking = true;
        new Thread(new Runnable() {
            public void run() {
                java.net.HttpURLConnection c = null;
                java.io.InputStream in = null;
                try {
                    java.net.URL u = new java.net.URL("https://api.github.com/repos/mohamed8omara/clinics-app/releases/latest");
                    c = (java.net.HttpURLConnection) u.openConnection();
                    c.setRequestProperty("Accept", "application/vnd.github+json");
                    c.setConnectTimeout(10000);
                    c.setReadTimeout(10000);
                    int code = c.getResponseCode();
                    if (code != 200) throw new java.io.IOException("HTTP " + code);
                    in = c.getInputStream();
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                    JSONObject o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
                    String tag = o.optString("tag_name", "");
                    String apk = null;
                    JSONArray as = o.optJSONArray("assets");
                    for (int i = 0; as != null && i < as.length(); i++) {
                        JSONObject a = as.optJSONObject(i);
                        if (a != null && a.optString("name", "").endsWith(".apk")) {
                            apk = a.optString("browser_download_url", "");
                            break;
                        }
                    }
                    if (tag.length() == 0) throw new java.io.IOException("رد غير مفهوم من GitHub");
                    if (!tag.equals(latestTag)) {
                        latestTag = tag;
                        dlError = null;
                        dlSavedTo = null;
                        installStatus = null;
                        dlPercent = -1;
                    }
                    latestTag = tag;
                    latestApkUrl = apk;
                    latestNotes = o.optString("body", "");
                    updateChecked = true;
                    runOnUiThread(new Runnable() { public void run() { checking = false; rerender(); boolean m = manualCheck; manualCheck = false; maybeShowUpdateDialog(m); } });
                } catch (final Throwable t) {
                    updateChecked = true;
                    final boolean online = isOnline();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            checking = false;
                            if (!silent) Toast.makeText(MainActivity.this, online ? "تعذر فحص التحديثات، جرب تاني بعد شوية" : "مفيش اتصال بالنت", Toast.LENGTH_SHORT).show();
                            rerender();
                        }
                    });
                } finally {
                    try { if (in != null) in.close(); } catch (Throwable t) { }
                    try { if (c != null) c.disconnect(); } catch (Throwable t) { }
                }
            }
        }).start();
    }

    boolean isOnline() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            android.net.NetworkInfo ni = cm == null ? null : cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Throwable t) {
            return true;
        }
    }

    boolean sameSignature(String path) {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                android.content.pm.PackageInfo c28 = pm.getPackageInfo(getPackageName(), android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                android.content.pm.PackageInfo n28 = pm.getPackageArchiveInfo(path, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                if (n28 == null || n28.signingInfo == null || c28.signingInfo == null) return false;
                android.content.pm.Signature[] sa = c28.signingInfo.getApkContentsSigners();
                android.content.pm.Signature[] sb = n28.signingInfo.getApkContentsSigners();
                if (sa == null || sb == null || sa.length == 0 || sb.length == 0) return false;
                return java.util.Arrays.equals(sa[0].toByteArray(), sb[0].toByteArray());
            }
            android.content.pm.PackageInfo cur = pm.getPackageInfo(getPackageName(), android.content.pm.PackageManager.GET_SIGNATURES);
            android.content.pm.PackageInfo nw = pm.getPackageArchiveInfo(path, android.content.pm.PackageManager.GET_SIGNATURES);
            if (nw == null || nw.signatures == null || cur.signatures == null) return false;
            return java.util.Arrays.equals(cur.signatures[0].toByteArray(), nw.signatures[0].toByteArray());
        } catch (Throwable t) { return false; }
    }

    void downloadAndInstall() {
        if (latestApkUrl == null) { Toast.makeText(this, "مفيش ملف تحديث — اعمل فحص تحديثات الأول", Toast.LENGTH_SHORT).show(); return; }
        if (dlRunning) return;
        dlRunning = true;
        dlPercent = 0;
        dlError = null;
        rerender();
        new Thread(new Runnable() {
            public void run() {
                try {
                    java.net.URL u = new java.net.URL(latestApkUrl);
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) u.openConnection();
                    c.setInstanceFollowRedirects(true);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.connect();
                    int total = c.getContentLength();
                    final java.io.File out = new java.io.File(getCacheDir(), "update.apk");
                    java.io.InputStream in = c.getInputStream();
                    java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
                    byte[] buf = new byte[8192];
                    int n;
                    long got = 0;
                    int last = -1;
                    while ((n = in.read(buf)) > 0) {
                        fo.write(buf, 0, n);
                        got += n;
                        if (total > 0) {
                            final int pc = (int) (got * 100 / total);
                            if (pc != last) {
                                last = pc;
                                dlPercent = pc;
                                runOnUiThread(new Runnable() { public void run() { if (mode == 3) rerender(); } });
                            }
                        }
                    }
                    fo.close();
                    in.close();
                    if (!sameSignature(out.getAbsolutePath())) {
                        dlPercent = -1;
                        dlError = "توقيع الملف مش مطابق لتوقيع التطبيق — التنزيل اترفض";
                        runOnUiThread(new Runnable() { public void run() { rerender(); } });
                        return;
                    }
                    dlSavedTo = saveToDownloads(out);
                    dlPercent = 100;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            rerender();
                            installApk(out);
                        }
                    });
                } catch (final Throwable t) {
                    dlRunning = false;
                    dlPercent = -1;
                    final boolean online = isOnline();
                    dlError = online ? ("التنزيل فشل (" + t.getClass().getSimpleName() + ") — جرب تاني") : "مفيش اتصال بالنت";
                    runOnUiThread(new Runnable() { public void run() { rerender(); } });
                }
            }
        }).start();
    }

    void installApk(java.io.File f) {
        if (installing) return;
        installing = true;
        dlRunning = false;
        installStatus = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                pendingInstall = f.getAbsolutePath();
                installStatus = "مستني إذن تثبيت التطبيقات";
                rerender();
                m3Dialog("محتاج إذن التثبيت",
                        "عشان التطبيق يثبّت التحديث، لازم تسمح له بـ«تثبيت تطبيقات غير معروفة». هيفتحلك شاشة الإذن دلوقتي، وبعد ما تسمح وترجع التطبيق هيكمّل التثبيت لوحده.",
                        "افتح الإذن", new Runnable() {
                            public void run() {
                                try {
                                    Intent s2 = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
                                    s2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(s2);
                                } catch (Throwable t) {
                                    installStatus = "مقدرتش أفتح شاشة الإذن: " + t.getClass().getSimpleName();
                                    rerender();
                                }
                            }
                        }, "إلغاء", new Runnable() {
                            public void run() { pendingInstall = null; }
                        });
                installing = false;
                return;
            }
            // المسار الأساسي: PackageInstaller session (مش محتاج URI ولا صلاحيات ملفات)
            try {
                android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller();
                android.content.pm.PackageInstaller.SessionParams sp =
                        new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                int sid = pi.createSession(sp);
                android.content.pm.PackageInstaller.Session ses = pi.openSession(sid);
                java.io.OutputStream os;
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    os = ses.openWrite("base.apk", 0, f.length());
                } else {
                    java.lang.reflect.Method m = android.content.pm.PackageInstaller.Session.class.getMethod("openWrite", String.class);
                    os = (java.io.OutputStream) m.invoke(ses, "base.apk");
                }
                copyFile(f, os);
                ses.fsync(os);
                os.close();
                Intent res = new Intent(this, InstallReceiver.class);
                res.setAction(InstallReceiver.ACTION_RESULT);
                int pflags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
                if (android.os.Build.VERSION.SDK_INT >= 31) pflags |= android.app.PendingIntent.FLAG_MUTABLE;
                android.app.PendingIntent cb = android.app.PendingIntent.getBroadcast(this, sid, res, pflags);
                ses.commit(cb.getIntentSender());
                ses.close();
                installStatus = "جاري التثبيت…";
                installing = false;
                rerender();
                return;
            } catch (Throwable t1) {
                installStatus = "PackageInstaller فشل: " + t1.getClass().getSimpleName() + " — بجرب طريقة تانية";
                installing = false;
            }
            // مسار بديل: فتح المثبّت بالـintent على ملف داخل مجلد التطبيق
            try {
                java.io.File dir = getExternalFilesDir("updates");
                if (dir == null) dir = getFilesDir();
                if (!dir.exists()) dir.mkdirs();
                java.io.File dst = new java.io.File(dir, "update.apk");
                java.io.FileOutputStream fo = new java.io.FileOutputStream(dst);
                copyFile(f, fo);
                fo.close();
                installSrc = dst;
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(Uri.parse("content://eg.clinics.apk/update.apk"), "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                installStatus = "فتحت المثبّت بالطريقة التانية";
                rerender();
            } catch (Throwable t2) {
                installing = false;
                installStatus = "التثبيت فشل: " + t2.getClass().getSimpleName() + ": " + t2.getMessage();
                rerender();
                Toast.makeText(this, "مقدرتش أفتح المثبّت: " + t2.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
            }
        } catch (Throwable t) {
            installing = false;
            installStatus = "خطأ غير متوقع: " + t.getClass().getSimpleName();
            rerender();
        }
    }

    void addNotes() {
        if (notes == null) return;
        for (int i = 0; i < notes.length(); i++) {
            JSONObject n = notes.optJSONObject(i);
            if (n == null) continue;
            View c = card();
            ((LinearLayout) c).addView(tv(n.optString("t"), 14, TEAL, true));
            ((LinearLayout) c).addView(tv(n.optString("b"), 12, TEXT2, false));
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
            ((LinearLayout) c).addView(tv(sb.toString(), 12, TEXT2, false));
            ((LinearLayout) c).addView(tv("الخلايا غير الواضحة في هذه الصفحات تُركت فارغة ولم تُخمَّن.", 11, TEXT3, false));
            addCard(c, 8);
        }
    }
}
