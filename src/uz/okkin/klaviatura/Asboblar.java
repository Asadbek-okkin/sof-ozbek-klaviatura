package uz.okkin.klaviatura;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

/**
 * Klaviatura tepasidagi satr (Gboard'dagidek):
 *  - bo'sh paytda asboblar: bufer, tahrir, o'girish, mavzu, sozlamalar, mikrofon;
 *  - yozayotganda 3 ta so'z taklifi + mikrofon;
 *  - qisqa xabar (masalan "Gapiring...").
 */
final class Asboblar extends View {

    interface Tinglovchi {
        void asbob(int qaysi);
        void taklifTanlandi(String soz);
        void ovozToxtat();
        void ovozBekor(); // ✕ Bekor yoki chapga surish - yozilgan ovoz yuborilmaydi (Telegram'dagidek)
        void tilTanlandi(int i); // 🎤 bosib turilganda chiqqan tillardan biri
        void qidiruvEmoji(String e); // 🔍 qidiruv natijasidan smaylik
        void qidiruvYop();
    }

    static final int BUFER = 0, TAHRIR = 1, OGIR = 2, MAVZU = 3, SOZLAMA = 4, OVOZ = 5, YANGI = 6, TARJIMA = 7, BOT = 8, AI = 9;
    // 🌐 tarjima alohida tugma emas - 🎤 bilan birlashtirildi (foydalanuvchi talabi):
    // 🎤 bosilsa - gapirish, bosib turilsa - til tanlash satri chiqadi
    // ✨ AI hozircha faqat admin klaviaturasida (server ruxsat bersa) - Asadbek, 23.12
    private static final int[] ODDIY = {BOT, BUFER, OGIR, MAVZU, SOZLAMA};
    private static final int[] YANGI_BILAN = {YANGI, BOT, BUFER, OGIR, MAVZU, SOZLAMA};
    private static final int[] AI_ODDIY = {AI, BOT, BUFER, OGIR, MAVZU, SOZLAMA};
    private static final int[] AI_YANGI = {YANGI, AI, BOT, BUFER, OGIR, MAVZU, SOZLAMA};
    private boolean aiBor, yangiBor;

    void aiKorinsin(boolean bor) { aiBor = bor; tartibTanla(); }

    private void tartibTanla() {
        int[] t = yangiBor ? (aiBor ? AI_YANGI : YANGI_BILAN) : (aiBor ? AI_ODDIY : ODDIY);
        if (t != TARTIB) { TARTIB = t; invalidate(); }
    }

    /** 🌐 Ovozli tarjima rejimi yorlig'i: null - o'chiq, aks holda "UZ⇄RU", "→RU", "→EN", "→UZ". */
    private String tarjima;

    void tarjima(String yorliq) {
        tarjima = yorliq;
        invalidate();
    }
    private int[] TARTIB = ODDIY;

    /** Yangi versiya bo'lsa - chapda yashil "yangilash" tugmasi paydo bo'ladi. */
    void yangiVersiya(boolean bor) {
        yangiBor = bor;
        tartibTanla();
    }

    private static final int R_ASBOB = 0, R_TAKLIF = 1, R_XABAR = 2, R_TIL = 3, R_QIDIRUV = 4;
    private String sorov = "";
    private List<String> natija = new java.util.ArrayList<>();

    /** 🔍 smaylik qidiruvi satri: chapda yozilgan so'z, o'ngda topilgan smayliklar, oxirida ✕. */
    void qidiruv(String s, List<String> topildi) {
        sorov = s;
        natija = topildi;
        rejim = R_QIDIRUV;
        invalidate();
    }

    boolean qidiruvdami() { return rejim == R_QIDIRUV; }

    private float sorovEn() { return getWidth() * 0.34f; }

    private float bekorEn() { return 88 * d; }
    private float surish = 0, bosX = 0; // chapga surib bekor qilish
    private String[] tillar = new String[0];
    private int tilJoriy = 0;
    private boolean uzunBosildi;
    private final Runnable mikUzun = new Runnable() {
        @Override public void run() {
            if (bosilgan != 99) return;
            uzunBosildi = true;
            bosilgan = -1;
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            t.asbob(TARJIMA);
        }
    };

    /** 🎤 bosib turilganda: tillar satri (masalan "🎤 Özbekça", "UZ⇄RU", "→RU" ...). */
    void tilTanlov(String[] yorliqlar, int joriy) {
        tillar = yorliqlar;
        tilJoriy = joriy;
        rejim = R_TIL;
        invalidate();
    }

    private final Tinglovchi t;
    private final float d, sp;
    private int rejim = R_ASBOB;
    private final String[] taklif = new String[3];
    private int asosiy = -1;
    private String xabar = "";
    private boolean ovozXabar;
    private int bosilgan = -1; // bosilgan katak

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path yol = new Path();
    private final RectF r = new RectF();

    Asboblar(Context c, Tinglovchi t) {
        super(c);
        this.t = t;
        d = c.getResources().getDisplayMetrics().density;
        sp = c.getResources().getDisplayMetrics().scaledDensity;
        tp.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        setMeasuredDimension(MeasureSpec.getSize(ws), (int) (44 * d));
    }

    void asboblar() {
        rejim = R_ASBOB;
        invalidate();
    }

    void takliflar(List<String> s, int asosiyIndeks) {
        for (int i = 0; i < 3; i++) taklif[i] = i < s.size() ? s.get(i) : null;
        asosiy = asosiyIndeks;
        rejim = R_TAKLIF;
        invalidate();
    }

    void xabar(String s, boolean ovoz) {
        xabar = s;
        ovozXabar = ovoz;
        rejim = R_XABAR;
        invalidate();
    }

    boolean xabarmi() { return rejim == R_XABAR; }

    // ---------- chizish ----------

    private float mikEn() { return 52 * d; }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(KlaviaturaView.USTFON);
        float w = getWidth(), h = getHeight();
        if (rejim == R_XABAR) {
            tp.setColor(KlaviaturaView.MATN);
            tp.setTypeface(Typeface.DEFAULT);
            float chap = ovozXabar ? bekorEn() : 0;
            float maxW = w - (ovozXabar ? mikEn() : 0) - chap - 24 * d;
            // sig'masa avval harf kichrayadi (ruscha/inglizcha matnlar uzunroq)
            float o = 15;
            tp.setTextSize(o * sp);
            while (o > 11 && tp.measureText(xabar) > maxW) { o -= 0.5f; tp.setTextSize(o * sp); }
            // holat yozuvi (🎤/🌐/⏳/✨... bilan boshlanadi) - oxiri qisqaradi, boshi ko'rinsin;
            // ovozdan chiqayotgan matn - boshi qisqaradi, oxirgi so'zlar ko'rinsin
            boolean holat = !xabar.isEmpty() && !Character.isLetterOrDigit(xabar.codePointAt(0));
            String s = TextUtils.ellipsize(xabar, tp, maxW,
                    holat ? TextUtils.TruncateAt.END : TextUtils.TruncateAt.START).toString();
            c.drawText(s, chap + (w - (ovozXabar ? mikEn() : 0) - chap) / 2, h / 2 - (tp.descent() + tp.ascent()) / 2, tp);
            if (ovozXabar) {
                // chapda "✕ Bekor" (surilsa qizarib boradi)
                r.set(4 * d + surish, 7 * d, chap - 4 * d + surish, h - 7 * d);
                p.setStyle(Paint.Style.FILL);
                p.setColor(bosilgan == 97 || surish < -20 * d ? 0xFFE53935 : KlaviaturaView.HARF);
                c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
                tp.setColor(bosilgan == 97 || surish < -20 * d ? 0xFFFFFFFF : KlaviaturaView.MATN);
                tp.setTextSize(13 * sp);
                tp.setTypeface(Typeface.DEFAULT_BOLD);
                c.drawText(Til.t("✕ Bekor"), r.centerX(), r.centerY() - (tp.descent() + tp.ascent()) / 2, tp);
                float cx = w - mikEn() / 2, cy = h / 2;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFE53935);
                c.drawCircle(cx, cy, 16 * d, p);
                stroke(0xFFFFFFFF);
                float q = 5 * d;
                p.setStyle(Paint.Style.FILL);
                r.set(cx - q, cy - q, cx + q, cy + q);
                c.drawRoundRect(r, 1.5f * d, 1.5f * d, p);
            }
            return;
        }
        if (rejim == R_QIDIRUV) {
            float sw = sorovEn();
            r.set(4 * d, 6 * d, sw - 4 * d, h - 6 * d);
            p.setStyle(Paint.Style.FILL);
            p.setColor(KlaviaturaView.HARF);
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
            tp.setTypeface(Typeface.DEFAULT);
            tp.setTextSize(14 * sp);
            tp.setColor(sorov.isEmpty() ? KlaviaturaView.HINT : KlaviaturaView.MATN);
            String s = TextUtils.ellipsize("🔍 " + (sorov.isEmpty() ? Til.t("nomini yozing") : sorov), tp, sw - 20 * d,
                    TextUtils.TruncateAt.START).toString();
            c.drawText(s, r.centerX(), r.centerY() - (tp.descent() + tp.ascent()) / 2, tp);
            float ish = w - sw - mikEn();
            int n = natija.size();
            float katak = 40 * d;
            int sigadi = (int) (ish / katak);
            tp.setTextSize(22 * sp);
            tp.setColor(0xFFFFFFFF);
            for (int i = 0; i < Math.min(n, sigadi); i++) {
                float cx = sw + katak * i + katak / 2;
                if (bosilgan == 200 + i) yumaloq(c, cx, h / 2, 18 * d);
                c.drawText(natija.get(i), cx, h / 2 - (tp.descent() + tp.ascent()) / 2, tp);
            }
            if (n == 0 && !sorov.isEmpty()) {
                tp.setTextSize(13 * sp);
                tp.setColor(KlaviaturaView.HINT);
                c.drawText(Til.t("topilmadi"), sw + ish / 2, h / 2 - (tp.descent() + tp.ascent()) / 2, tp);
            }
            // ✕ - qidiruvdan chiqish (mikrofon o'rnida)
            float mx = w - mikEn() / 2;
            if (bosilgan == 99) yumaloq(c, mx, h / 2, 18 * d);
            stroke(KlaviaturaView.MATN);
            float q = 7 * d;
            c.drawLine(mx - q, h / 2 - q, mx + q, h / 2 + q, p);
            c.drawLine(mx - q, h / 2 + q, mx + q, h / 2 - q, p);
            return;
        }
        if (rejim == R_TIL) { // til tanlash satri (butun en)
            float katak = w / Math.max(1, tillar.length);
            for (int i = 0; i < tillar.length; i++) {
                r.set(i * katak + 3 * d, 5 * d, (i + 1) * katak - 3 * d, h - 5 * d);
                p.setStyle(Paint.Style.FILL);
                p.setColor(i == tilJoriy ? 0xFF1A73E8 : (bosilgan == i ? KlaviaturaView.FUNK : KlaviaturaView.HARF));
                c.drawRoundRect(r, 9 * d, 9 * d, p);
                tp.setColor(i == tilJoriy ? 0xFFFFFFFF : KlaviaturaView.MATN);
                tp.setTypeface(Typeface.DEFAULT_BOLD);
                float o = tillar.length > 5 ? 11.5f : 14, en = katak - 8 * d;
                tp.setTextSize(o * sp);
                String y = tillar[i];
                int bo = y.indexOf(' ');
                if (tp.measureText(y) > en && bo > 0) {
                    // sig'madi: belgi tepada, so'z pastda (2 qator), kerak bo'lsa harf kichrayadi
                    String b1 = y.substring(0, bo), b2 = y.substring(bo + 1);
                    if (o > 11.5f) { o = 11.5f; tp.setTextSize(o * sp); } // 2 qator 34dp katakka sig'sin
                    while (o > 8.5f && tp.measureText(b2) > en) { o -= 0.5f; tp.setTextSize(o * sp); }
                    b2 = TextUtils.ellipsize(b2, tp, en, TextUtils.TruncateAt.END).toString();
                    c.drawText(b1, r.centerX(), r.centerY() - 2 * d - tp.descent(), tp);
                    c.drawText(b2, r.centerX(), r.centerY() + 1 * d - tp.ascent(), tp);
                } else {
                    while (o > 8.5f && tp.measureText(y) > en) { o -= 0.5f; tp.setTextSize(o * sp); }
                    String s = TextUtils.ellipsize(y, tp, en, TextUtils.TruncateAt.END).toString();
                    c.drawText(s, r.centerX(), r.centerY() - (tp.descent() + tp.ascent()) / 2, tp);
                }
            }
            return;
        }
        // mikrofon - har doim o'ngda; tarjima yoqilgan bo'lsa ostida yo'nalish (ko'k)
        float mx = w - mikEn() / 2;
        if (bosilgan == 99) yumaloq(c, mx, h / 2, 19 * d);
        if (tarjima != null) {
            mikrofon(c, mx, h / 2 - 6 * d, 15 * d);
            tp.setColor(0xFF1A73E8);
            tp.setTextSize(10 * sp);
            tp.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText(tarjima, mx, h - 5 * d, tp);
        } else {
            mikrofon(c, mx, h / 2, 20 * d);
        }

        float ishEn = w - mikEn();
        if (rejim == R_TAKLIF) {
            float katak = ishEn / 3;
            for (int i = 0; i < 3; i++) {
                if (bosilgan == i) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(KlaviaturaView.HARF);
                    r.set(i * katak + 3 * d, 5 * d, (i + 1) * katak - 3 * d, h - 5 * d);
                    c.drawRoundRect(r, 8 * d, 8 * d, p);
                }
                if (i > 0) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(KlaviaturaView.HINT & 0x55FFFFFF);
                    c.drawRect(i * katak - 0.5f * d, 12 * d, i * katak + 0.5f * d, h - 12 * d, p);
                }
                if (taklif[i] == null) continue;
                tp.setColor(KlaviaturaView.MATN);
                tp.setTextSize(16 * sp);
                tp.setTypeface(i == asosiy ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                String s = TextUtils.ellipsize(taklif[i], tp, katak - 12 * d, TextUtils.TruncateAt.END).toString();
                c.drawText(s, i * katak + katak / 2, h / 2 - (tp.descent() + tp.ascent()) / 2, tp);
            }
            return;
        }
        float katak = ishEn / TARTIB.length;
        for (int i = 0; i < TARTIB.length; i++) {
            float cx = i * katak + katak / 2, cy = h / 2;
            if (bosilgan == i) yumaloq(c, cx, cy, 19 * d);
            ikonka(c, TARTIB[i], cx, cy, 20 * d);
        }
    }

    private void yumaloq(Canvas c, float cx, float cy, float rad) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(KlaviaturaView.HARF);
        c.drawCircle(cx, cy, rad, p);
    }

    private void stroke(int rang) {
        p.setStyle(Paint.Style.STROKE);
        p.setColor(rang);
        p.setStrokeWidth(1.8f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    private void mikrofon(Canvas c, float cx, float cy, float s) {
        stroke(KlaviaturaView.MATN);
        r.set(cx - s * 0.17f, cy - s * 0.45f, cx + s * 0.17f, cy + s * 0.12f);
        c.drawRoundRect(r, s * 0.17f, s * 0.17f, p);
        r.set(cx - s * 0.32f, cy - s * 0.25f, cx + s * 0.32f, cy + s * 0.28f);
        c.drawArc(r, 10, 160, false, p);
        c.drawLine(cx, cy + s * 0.28f, cx, cy + s * 0.45f, p);
    }

    private void ikonka(Canvas c, int qaysi, float cx, float cy, float s) {
        stroke(KlaviaturaView.MATN);
        yol.reset();
        switch (qaysi) {
            case BUFER: {
                r.set(cx - s * 0.33f, cy - s * 0.38f, cx + s * 0.33f, cy + s * 0.45f);
                c.drawRoundRect(r, s * 0.08f, s * 0.08f, p);
                p.setStyle(Paint.Style.FILL);
                r.set(cx - s * 0.16f, cy - s * 0.48f, cx + s * 0.16f, cy - s * 0.3f);
                c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
                stroke(KlaviaturaView.MATN);
                c.drawLine(cx - s * 0.17f, cy - s * 0.05f, cx + s * 0.17f, cy - s * 0.05f, p);
                c.drawLine(cx - s * 0.17f, cy + s * 0.15f, cx + s * 0.17f, cy + s * 0.15f, p);
                break;
            }
            case TAHRIR: { // matn kursori va o'qlar
                c.drawLine(cx, cy - s * 0.42f, cx, cy + s * 0.42f, p);
                c.drawLine(cx - s * 0.12f, cy - s * 0.42f, cx + s * 0.12f, cy - s * 0.42f, p);
                c.drawLine(cx - s * 0.12f, cy + s * 0.42f, cx + s * 0.12f, cy + s * 0.42f, p);
                float a = s * 0.48f, b = s * 0.25f, q = s * 0.12f;
                c.drawLine(cx - a, cy, cx - b, cy, p);
                c.drawLine(cx - a, cy, cx - a + q, cy - q, p);
                c.drawLine(cx - a, cy, cx - a + q, cy + q, p);
                c.drawLine(cx + a, cy, cx + b, cy, p);
                c.drawLine(cx + a, cy, cx + a - q, cy - q, p);
                c.drawLine(cx + a, cy, cx + a - q, cy + q, p);
                break;
            }
            case OGIR: { // "Ö" va ikki o'q
                tp.setColor(KlaviaturaView.MATN);
                tp.setTextSize(s * 0.62f);
                tp.setTypeface(Typeface.DEFAULT_BOLD);
                c.drawText("ö", cx + s * 0.18f, cy + s * 0.18f, tp);
                c.drawText("o", cx - s * 0.28f, cy - s * 0.02f, tp);
                float y = cy + s * 0.36f, a = s * 0.45f, q = s * 0.1f;
                c.drawLine(cx - a, y, cx + a, y, p);
                c.drawLine(cx + a, y, cx + a - q, y - q, p);
                c.drawLine(cx + a, y, cx + a - q, y + q, p);
                break;
            }
            case MAVZU: { // palitra
                c.drawCircle(cx, cy, s * 0.42f, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - s * 0.17f, cy - s * 0.13f, s * 0.07f, p);
                c.drawCircle(cx + s * 0.05f, cy - s * 0.22f, s * 0.07f, p);
                c.drawCircle(cx + s * 0.2f, cy - s * 0.02f, s * 0.07f, p);
                c.drawCircle(cx - s * 0.08f, cy + s * 0.18f, s * 0.09f, p);
                break;
            }
            case YANGI: { // yashil doira ichida pastga o'q - "yangi versiyani örnatiş"
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF34A853);
                c.drawCircle(cx, cy, s * 0.62f, p);
                stroke(0xFFFFFFFF);
                p.setStrokeWidth(2.4f * d);
                c.drawLine(cx, cy - s * 0.32f, cx, cy + s * 0.22f, p);
                c.drawLine(cx, cy + s * 0.24f, cx - s * 0.2f, cy + s * 0.04f, p);
                c.drawLine(cx, cy + s * 0.24f, cx + s * 0.2f, cy + s * 0.04f, p);
                c.drawLine(cx - s * 0.26f, cy + s * 0.38f, cx + s * 0.26f, cy + s * 0.38f, p);
                p.setStrokeWidth(1.8f * d);
                break;
            }
            case TARJIMA: { // 🌐 globus; yoqilgan bo'lsa ostida rejim yorlig'i (ko'k)
                boolean yoniq = tarjima != null;
                if (yoniq) stroke(0xFF1A73E8);
                float rr = s * (yoniq ? 0.3f : 0.42f), gy = yoniq ? cy - s * 0.16f : cy;
                c.drawCircle(cx, gy, rr, p);
                c.drawLine(cx - rr, gy, cx + rr, gy, p);
                r.set(cx - rr * 0.45f, gy - rr, cx + rr * 0.45f, gy + rr);
                c.drawOval(r, p);
                if (yoniq) {
                    tp.setColor(0xFF1A73E8);
                    tp.setTextSize(s * 0.42f);
                    tp.setTypeface(Typeface.DEFAULT_BOLD);
                    c.drawText(tarjima, cx, cy + s * 0.55f, tp);
                }
                break;
            }
            case AI: { // ✨ to'rt qirrali yulduzcha + kichik yulduzcha - "AI yozuvchi"
                yol.reset();
                float R = s * 0.42f, r0 = s * 0.12f, x0 = cx - s * 0.08f, y0 = cy + s * 0.06f;
                yol.moveTo(x0, y0 - R);
                yol.quadTo(x0 + r0, y0 - r0, x0 + R, y0);
                yol.quadTo(x0 + r0, y0 + r0, x0, y0 + R);
                yol.quadTo(x0 - r0, y0 + r0, x0 - R, y0);
                yol.quadTo(x0 - r0, y0 - r0, x0, y0 - R);
                yol.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(KlaviaturaView.AKSENT);
                c.drawPath(yol, p);
                float x1 = cx + s * 0.36f, y1 = cy - s * 0.34f, R1 = s * 0.16f, r1 = s * 0.05f;
                yol.reset();
                yol.moveTo(x1, y1 - R1);
                yol.quadTo(x1 + r1, y1 - r1, x1 + R1, y1);
                yol.quadTo(x1 + r1, y1 + r1, x1, y1 + R1);
                yol.quadTo(x1 - r1, y1 + r1, x1 - R1, y1);
                yol.quadTo(x1 - r1, y1 - r1, x1, y1 - R1);
                yol.close();
                c.drawPath(yol, p);
                stroke(KlaviaturaView.MATN);
                break;
            }
            case BOT: { // 💬 gap pufakchasi ichida ovoz to'lqinlari - "ovozli tarjima botga"
                r.set(cx - s * 0.5f, cy - s * 0.4f, cx + s * 0.5f, cy + s * 0.28f);
                c.drawRoundRect(r, s * 0.2f, s * 0.2f, p);
                yol.reset();
                yol.moveTo(cx - s * 0.22f, cy + s * 0.28f);
                yol.lineTo(cx - s * 0.32f, cy + s * 0.5f);
                yol.lineTo(cx - s * 0.02f, cy + s * 0.28f);
                c.drawPath(yol, p);
                float[] bal = {0.08f, 0.18f, 0.26f, 0.18f, 0.08f};
                for (int i = 0; i < 5; i++) {
                    float x = cx + (i - 2) * s * 0.17f, yy = cy - s * 0.06f;
                    c.drawLine(x, yy - s * bal[i], x, yy + s * bal[i], p);
                }
                break;
            }
            case SOZLAMA: { // tishli g'ildirak
                c.drawCircle(cx, cy, s * 0.28f, p);
                c.drawCircle(cx, cy, s * 0.1f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    float x1 = cx + (float) Math.cos(a) * s * 0.28f, y1 = cy + (float) Math.sin(a) * s * 0.28f;
                    float x2 = cx + (float) Math.cos(a) * s * 0.44f, y2 = cy + (float) Math.sin(a) * s * 0.44f;
                    p.setStrokeWidth(3.2f * d);
                    c.drawLine(x1, y1, x2, y2, p);
                }
                p.setStrokeWidth(1.8f * d);
                break;
            }
            default:
                break;
        }
    }

    // ---------- teginish ----------

    private int katak(float x) {
        float w = getWidth();
        // yozish paytida: chapdagi "✕ Bekor" - bekor; qolgan joyni bosish - to'xtatib yuborish
        if (rejim == R_XABAR) return !ovozXabar ? -1 : x < bekorEn() ? 97 : 98;
        if (rejim == R_TIL) return (int) Math.min(tillar.length - 1, x / (w / Math.max(1, tillar.length)));
        if (rejim == R_QIDIRUV) {
            if (x > w - mikEn()) return 99;
            float sw = sorovEn();
            if (x < sw) return -1;
            int i = (int) ((x - sw) / (40 * d));
            return i < natija.size() ? 200 + i : -1;
        }
        if (x > w - mikEn()) return 99;
        float ishEn = w - mikEn();
        if (rejim == R_TAKLIF) return (int) Math.min(2, x / (ishEn / 3));
        return (int) Math.min(TARTIB.length - 1, x / (ishEn / TARTIB.length));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (rejim == R_XABAR && ovozXabar && bosilgan >= 97) { // Telegram'dagidek chapga surib bekor qilish
                    surish = Math.min(0, e.getX() - bosX);
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_DOWN:
                bosilgan = katak(e.getX());
                bosX = e.getX();
                surish = 0;
                uzunBosildi = false;
                if (bosilgan == 99 && rejim != R_QIDIRUV) postDelayed(mikUzun, 450);
                invalidate();
                return true;
            case MotionEvent.ACTION_UP: {
                removeCallbacks(mikUzun);
                int k = katak(e.getX());
                int b = bosilgan;
                bosilgan = -1;
                invalidate();
                if (uzunBosildi) { uzunBosildi = false; return true; }
                // chapga surildi (Telegram'dagidek) - qayerda qo'yib yuborilganidan qat'i nazar bekor
                if (rejim == R_XABAR && ovozXabar && b >= 97 && surish < -60 * d) { surish = 0; t.ovozBekor(); return true; }
                if (rejim == R_XABAR && ovozXabar && b == 97) { surish = 0; t.ovozBekor(); return true; }
                if (rejim == R_XABAR && ovozXabar && b == 98) { surish = 0; t.ovozToxtat(); return true; }
                surish = 0;
                if (k != b) return true;
                if (rejim == R_TIL) { if (k >= 0) t.tilTanlandi(k); return true; }
                if (rejim == R_QIDIRUV) {
                    if (k == 99) t.qidiruvYop();
                    else if (k >= 200 && k - 200 < natija.size()) t.qidiruvEmoji(natija.get(k - 200));
                    return true;
                }
                if (k == 98) { t.ovozToxtat(); return true; }
                if (k == 99) { t.asbob(OVOZ); return true; }
                if (rejim == R_TAKLIF) {
                    if (k >= 0 && taklif[k] != null) t.taklifTanlandi(taklif[k]);
                } else if (rejim == R_ASBOB && k >= 0) {
                    t.asbob(TARTIB[k]);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(mikUzun);
                bosilgan = -1;
                invalidate();
                return true;
            default:
                return true;
        }
    }
}
