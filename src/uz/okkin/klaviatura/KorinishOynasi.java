package uz.okkin.klaviatura;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * 🎨 Klaviatura ko'rinishi: tepada jonli klaviatura, pastda - mavzular, ranglar, shrift,
 * harf kattaligi, tugma shakli va fon rasmi. Har o'zgarish darhol ko'rinadi va saqlanadi.
 */
public class KorinishOynasi extends Activity {

    private static final int FON = 0xFF15171B, KARTA = 0xFF23262C, MATN = 0xFFE8EAED, KULRANG = 0xFF9AA0A6,
            KOK = 0xFF8AB4F8;
    private static final int RASM = 11;

    private KlaviaturaView kv;
    private FrameLayout korinish;
    private LinearLayout mavzular, shriftlar;
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Til.ornat(this);
        Sinxron.xatoUshlagich(this);
        getWindow().setStatusBarColor(FON);
        getWindow().setNavigationBarColor(FON);
        sp = Sozlamalar.sp(this);

        LinearLayout ildiz = new LinearLayout(this);
        ildiz.setOrientation(LinearLayout.VERTICAL);
        ildiz.setBackgroundColor(FON);

        // ---- sarlavha ----
        LinearLayout tepa = new LinearLayout(this);
        tepa.setGravity(Gravity.CENTER_VERTICAL);
        tepa.setPadding(dp(18), dp(16), dp(12), dp(10));
        tepa.addView(matn(Til.t("🎨 Klaviatura körinişi"), 20, MATN, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView qayta = matn(Til.t("Boşlang'iç"), 14, KOK, true);
        qayta.setPadding(dp(10), dp(6), dp(6), dp(6));
        qayta.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tiklash(); }
        });
        tepa.addView(qayta);
        ildiz.addView(tepa);

        // ---- jonli ko'rinish (doim tepada) ----
        korinish = new FrameLayout(this);
        KlaviaturaView.mavzu(this);
        kv = new KlaviaturaView(this, new KlaviaturaView.Tinglovchi() {
            @Override public void matn(String s) { }
            @Override public void maxsus(int kod) { }
            @Override public void kursor(int qadam) { }
            @Override public void tilTanlash() { }
            @Override public void tegdi(int kod) { }
        });
        kv.fonOzi = true;
        kv.setSahifa(Tartib.harflar(Tartib.UZ, Sozlamalar.b(this, Sozlamalar.RAQAMLAR)));
        korinish.addView(kv, new FrameLayout.LayoutParams(-1, -2));
        ildiz.addView(korinish, new LinearLayout.LayoutParams(-1, -2));

        // ---- boshqaruvlar ----
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(8), dp(16), dp(32));
        sv.addView(l);
        ildiz.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        bolim(l, Til.t("Tayyor mavzular"));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        mavzular = new LinearLayout(this);
        hs.addView(mavzular);
        l.addView(hs);
        mavzularniChiz();

        bolim(l, Til.t("Ranglar"));
        l.addView(rangQatori(Til.t("Klaviatura foni"), Dizayn.FON));
        l.addView(rangQatori(Til.t("Harf tugmalari"), Dizayn.HARF));
        l.addView(rangQatori(Til.t("Maxsus tugmalar (⇧ ⌫ 123)"), Dizayn.FUNK));
        l.addView(rangQatori(Til.t("Harflar rangi"), Dizayn.MATN));
        l.addView(rangQatori(Til.t("Ajratilgan rang (↵ va belgilar)"), Dizayn.AKSENT));

        bolim(l, Til.t("Şrift"));
        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        shriftlar = new LinearLayout(this);
        hs2.addView(shriftlar);
        l.addView(hs2);
        shriftlarniChiz();
        l.addView(kalit(Til.t("Qalin harflar"), Dizayn.QALIN, false));
        l.addView(surgich(Til.t("Harf kattaligi"), Dizayn.OLCHAM, 80, 135, 100, "%"));

        bolim(l, Til.t("Tugma şakli"));
        l.addView(surgich(Til.t("Burçak yumaloqligi"), Dizayn.BURCHAK, 0, 22, 8, ""));
        l.addView(surgich(Til.t("Tugmalar orasidagi masofa"), Dizayn.ORALIQ, 0, 8, 3, ""));
        l.addView(kalit(Til.t("Tugma soyasi"), Dizayn.SOYA, true));
        l.addView(tanlov(Til.t("Tugmalar balandligi"), new String[]{Til.t("Kiçik"), Til.t("Oddiy"), Til.t("Katta")}, Sozlamalar.BALANDLIK, 1));

        bolim(l, Til.t("Fon rasmi"));
        LinearLayout rq = new LinearLayout(this);
        TextView tanla = tugma(Til.t("🖼 Rasm tanlaş"));
        tanla.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                try { startActivityForResult(Intent.createChooser(i, Til.t("Fon rasmini tanlang")), RASM); } catch (Exception ignored) { }
            }
        });
        rq.addView(tanla, new LinearLayout.LayoutParams(0, dp(48), 1f));
        TextView ol = tugma(Til.t("✕ Olib taşlaş"));
        ol.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sp.edit().putBoolean(Dizayn.RASM, false).putLong("ozgardi", System.currentTimeMillis()).apply();
                Dizayn.rasmFayl(KorinishOynasi.this).delete();
                yangila();
            }
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        olp.leftMargin = dp(10);
        rq.addView(ol, olp);
        l.addView(rq);
        l.addView(surgich(Til.t("Tugmalar ko'rinişi (fon rasmi bilan)"), Dizayn.SHAFFOF, 20, 100, 75, "%"));

        setContentView(ildiz);
    }

    // ------------------------------------------------------------ yangilash

    private void yangila() {
        sp.edit().putLong("ozgardi", System.currentTimeMillis()).apply();
        KlaviaturaView.mavzu(this);
        kv.setSahifa(Tartib.harflar(Tartib.UZ, Sozlamalar.b(this, Sozlamalar.RAQAMLAR)));
        kv.setBackgroundColor(KlaviaturaView.USTFON);
        korinish.setBackgroundColor(KlaviaturaView.FON);
        kv.requestLayout();
        kv.invalidate();
    }

    private void tiklash() {
        new AlertDialog.Builder(this).setMessage(Til.t("Hamma köriniş sozlamalari boşlang'iç holatga qaytsinmi?"))
                .setPositiveButton(Til.t("Ha"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        SharedPreferences.Editor e = sp.edit();
                        for (String k : new String[]{Dizayn.FON, Dizayn.HARF, Dizayn.FUNK, Dizayn.MATN, Dizayn.AKSENT,
                                Dizayn.SHRIFT, Dizayn.OLCHAM, Dizayn.BURCHAK, Dizayn.ORALIQ, Dizayn.SOYA, Dizayn.RASM,
                                Dizayn.SHAFFOF, Dizayn.QALIN, Sozlamalar.MAVZU, Sozlamalar.BALANDLIK}) e.remove(k);
                        e.apply();
                        Dizayn.rasmFayl(KorinishOynasi.this).delete();
                        recreate();
                    }
                }).setNegativeButton(Til.t("Yöq"), null).show();
    }

    @Override
    protected void onActivityResult(int kod, int natija, Intent data) {
        super.onActivityResult(kod, natija, data);
        if (kod != RASM || natija != RESULT_OK || data == null || data.getData() == null) return;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(data.getData());
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int ol = 1;
            while (Math.max(o.outWidth, o.outHeight) / ol > 2400) ol *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = ol;
            in = getContentResolver().openInputStream(data.getData());
            Bitmap bm = BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (bm == null) throw new Exception();
            float k = 1280f / Math.max(bm.getWidth(), bm.getHeight());
            if (k < 1f) bm = Bitmap.createScaledBitmap(bm, (int) (bm.getWidth() * k), (int) (bm.getHeight() * k), true);
            FileOutputStream f = new FileOutputStream(Dizayn.rasmFayl(this));
            bm.compress(Bitmap.CompressFormat.JPEG, 85, f);
            f.close();
            sp.edit().putBoolean(Dizayn.RASM, true).apply();
            yangila();
        } catch (Exception e) {
            Toast.makeText(this, Til.t("Rasmni oçib bölmadi"), Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------ mavzular

    private void mavzularniChiz() {
        mavzular.removeAllViews();
        String joriy = Sozlamalar.mavzu(this);
        boolean maxsus = sp.contains(Dizayn.FON) || sp.contains(Dizayn.HARF) || sp.contains(Dizayn.MATN)
                || sp.contains(Dizayn.FUNK) || sp.contains(Dizayn.AKSENT);
        for (int i = 0; i < Dizayn.MAVZU_KOD.length; i++) {
            final String kod = Dizayn.MAVZU_KOD[i];
            final int[] r = Dizayn.namuna(i, true);
            final boolean tanlangan = kod.equals(joriy) && !maxsus;
            View n = new View(this) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas c) {
                    float w = getWidth(), h = getHeight(), dd = getResources().getDisplayMetrics().density;
                    p.setColor(r[0]);
                    c.drawRoundRect(0, 0, w, h, 12 * dd, 12 * dd, p);
                    float kw = (w - 10 * dd) / 3;
                    for (int y = 0; y < 2; y++) for (int x = 0; x < 3; x++) {
                        p.setColor(y == 1 && x == 2 ? r[3] : r[1]);
                        float l = 4 * dd + x * (kw + 1 * dd), t = 6 * dd + y * 20 * dd;
                        c.drawRoundRect(l, t, l + kw, t + 16 * dd, 4 * dd, 4 * dd, p);
                    }
                    p.setColor(r[2]);
                    p.setTextSize(11 * dd);
                    p.setTextAlign(Paint.Align.CENTER);
                    c.drawText("Öz", 4 * dd + kw / 2, 18 * dd, p);
                    if (tanlangan) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(3 * dd);
                        p.setColor(KOK);
                        c.drawRoundRect(1.5f * dd, 1.5f * dd, w - 1.5f * dd, h - 1.5f * dd, 12 * dd, 12 * dd, p);
                        p.setStyle(Paint.Style.FILL);
                    }
                }
            };
            LinearLayout q = new LinearLayout(this);
            q.setOrientation(LinearLayout.VERTICAL);
            q.setGravity(Gravity.CENTER_HORIZONTAL);
            q.addView(n, new LinearLayout.LayoutParams(dp(92), dp(56)));
            TextView t = matn(Til.t(Dizayn.MAVZU_NOM[i]), 12, tanlangan ? KOK : KULRANG, tanlangan);
            t.setGravity(Gravity.CENTER);
            t.setMaxLines(2);
            q.addView(t, new LinearLayout.LayoutParams(dp(92), -2));
            q.setPadding(0, dp(4), dp(10), dp(4));
            q.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Dizayn.mavzuQoy(KorinishOynasi.this, kod);
                    mavzularniChiz();
                    yangila();
                }
            });
            mavzular.addView(q);
        }
    }

    // ------------------------------------------------------------ ranglar

    private View rangQatori(final String nom, final String kalit) {
        LinearLayout q = new LinearLayout(this);
        q.setGravity(Gravity.CENTER_VERTICAL);
        q.setPadding(dp(4), dp(10), dp(4), dp(10));
        q.addView(matn(nom, 16, MATN, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final View namuna = new View(this);
        q.addView(namuna, new LinearLayout.LayoutParams(dp(40), dp(28)));
        final Runnable boya = new Runnable() {
            @Override public void run() {
                KlaviaturaView.mavzu(KorinishOynasi.this);
                int r;
                switch (kalit) {
                    case Dizayn.FON: r = KlaviaturaView.FON; break;
                    case Dizayn.HARF: r = KlaviaturaView.HARF; break;
                    case Dizayn.FUNK: r = KlaviaturaView.FUNK; break;
                    case Dizayn.MATN: r = KlaviaturaView.MATN; break;
                    default: r = KlaviaturaView.AKSENT; break;
                }
                GradientDrawable g = new GradientDrawable();
                g.setColor(r);
                g.setCornerRadius(dp(8));
                g.setStroke(dp(1), 0xFF5F6368);
                namuna.setBackground(g);
            }
        };
        boya.run();
        q.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { rangTanla(nom, kalit, boya); }
        });
        return q;
    }

    private void rangTanla(String nom, final String kalit, final Runnable keyin) {
        LinearLayout u = new LinearLayout(this);
        u.setOrientation(LinearLayout.VERTICAL);
        u.setPadding(dp(16), dp(8), dp(16), 0);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(8);
        final AlertDialog[] dl = new AlertDialog[1];
        for (final int r : Dizayn.PALITRA) {
            View v = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(r);
            gd.setStroke(dp(1), 0xFF888888);
            v.setBackground(gd);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(30);
            lp.height = dp(30);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            v.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    qoyRang(kalit, r, keyin);
                    if (dl[0] != null) dl[0].dismiss();
                }
            });
            g.addView(v, lp);
        }
        u.addView(g);
        final EditText hex = new EditText(this);
        hex.setHint(Til.t("yoki rang kodi, masalan #1E88E5"));
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        u.addView(hex);
        dl[0] = new AlertDialog.Builder(this).setTitle(nom).setView(u)
                .setPositiveButton(Til.t("Kod bilan qöyiş"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            String s = hex.getText().toString().trim();
                            if (!s.startsWith("#")) s = "#" + s;
                            qoyRang(kalit, Color.parseColor(s) | 0xFF000000, keyin);
                        } catch (Exception e) {
                            Toast.makeText(KorinishOynasi.this, Til.t("Rang kodi notöğri"), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton(Til.t("Mavzudagi rang"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        sp.edit().remove(kalit).apply();
                        yangila();
                        keyin.run();
                        mavzularniChiz();
                    }
                })
                .setNegativeButton(Til.t("Bekor"), null).show();
    }

    private void qoyRang(String kalit, int r, Runnable keyin) {
        sp.edit().putInt(kalit, r).apply();
        yangila();
        keyin.run();
        mavzularniChiz();
    }

    // ------------------------------------------------------------ shriftlar

    private void shriftlarniChiz() {
        shriftlar.removeAllViews();
        String joriy = sp.getString(Dizayn.SHRIFT, "");
        for (int i = 0; i < Dizayn.SHRIFT_KOD.length; i++) {
            final String kod = Dizayn.SHRIFT_KOD[i];
            boolean tanlangan = kod.equals(joriy);
            LinearLayout k = new LinearLayout(this);
            k.setOrientation(LinearLayout.VERTICAL);
            k.setGravity(Gravity.CENTER);
            k.setPadding(dp(12), dp(10), dp(12), dp(10));
            GradientDrawable g = new GradientDrawable();
            g.setColor(KARTA);
            g.setCornerRadius(dp(14));
            g.setStroke(dp(tanlangan ? 3 : 1), tanlangan ? KOK : 0xFF3C4043);
            k.setBackground(g);
            TextView a = matn("Öz Şç", 24, MATN, false);
            a.setTypeface(Dizayn.shrift(this, kod));
            a.setGravity(Gravity.CENTER);
            k.addView(a);
            TextView n = matn(Til.t(Dizayn.SHRIFT_NOM[i]), 12, tanlangan ? KOK : KULRANG, false);
            n.setGravity(Gravity.CENTER);
            k.addView(n);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(120), dp(82));
            lp.rightMargin = dp(10);
            k.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putString(Dizayn.SHRIFT, kod).apply();
                    shriftlarniChiz();
                    yangila();
                }
            });
            shriftlar.addView(k, lp);
        }
    }

    // ------------------------------------------------------------ yordamchilar

    private View surgich(String nom, final String kalit, final int min, int max, int def, final String bir) {
        LinearLayout q = new LinearLayout(this);
        q.setOrientation(LinearLayout.VERTICAL);
        q.setPadding(dp(4), dp(10), dp(4), dp(4));
        LinearLayout t = new LinearLayout(this);
        t.addView(matn(nom, 16, MATN, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView qiymat = matn("", 14, KOK, true);
        t.addView(qiymat);
        q.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(max - min);
        int joriy = sp.getInt(kalit, def);
        s.setProgress(joriy - min);
        qiymat.setText(joriy + bir);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean u) {
                qiymat.setText((p + min) + bir);
                if (u) { sp.edit().putInt(kalit, p + min).apply(); yangila(); }
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        q.addView(s);
        return q;
    }

    private View kalit(String nom, final String k, boolean def) {
        LinearLayout q = new LinearLayout(this);
        q.setGravity(Gravity.CENTER_VERTICAL);
        q.setPadding(dp(4), dp(10), 0, dp(10));
        q.addView(matn(nom, 16, MATN, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch sw = new Switch(this);
        sw.setChecked(sp.getBoolean(k, def));
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                sp.edit().putBoolean(k, v).apply();
                yangila();
            }
        });
        q.addView(sw);
        return q;
    }

    private View tanlov(final String nom, final String[] v, final String k, final int def) {
        LinearLayout q = new LinearLayout(this);
        q.setGravity(Gravity.CENTER_VERTICAL);
        q.setPadding(dp(4), dp(12), dp(4), dp(12));
        q.addView(matn(nom, 16, MATN, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView qiymat = matn(v[Math.min(sp.getInt(k, def), v.length - 1)], 15, KOK, true);
        q.addView(qiymat);
        q.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                new AlertDialog.Builder(KorinishOynasi.this).setTitle(nom)
                        .setSingleChoiceItems(v, sp.getInt(k, def), new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int i) {
                                sp.edit().putInt(k, i).apply();
                                qiymat.setText(v[i]);
                                yangila();
                                d.dismiss();
                            }
                        }).show();
            }
        });
        return q;
    }

    private void bolim(LinearLayout l, String s) {
        TextView t = matn(s, 13, KOK, true);
        t.setAllCaps(true);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(4), dp(22), 0, dp(8));
        l.addView(t);
    }

    private TextView tugma(String s) {
        TextView t = matn(s, 15, MATN, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(KARTA);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), 0xFF3C4043);
        t.setBackground(g);
        return t;
    }

    private TextView matn(String s, int size, int rang, boolean qalin) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(rang);
        if (qalin) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}
