package uz.okkin.klaviatura;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;

import java.io.File;

/**
 * Klaviatura ko'rinishi: tayyor mavzular, foydalanuvchi ranglari, shrift, tugma shakli va fon rasmi.
 * Hammasi Sozlamalar'da saqlanadi; KlaviaturaView.mavzu() shu yerdan o'qiydi.
 */
final class Dizayn {
    private Dizayn() { }

    // ---------------- tayyor mavzular ----------------
    // {nom, ko'rinadigan nom, fon, harf, funk, enter, matn, aksent, tun(1/0)}
    static final String[] MAVZU_KOD = {"avto", "qorongi", "yorug", "kok", "qora", "binafsha", "ormon", "pushti",
            "qum", "okean", "neon", "uzbek"};
    static final String[] MAVZU_NOM = {"Telefonga moslaşsin", "Qorong'i", "Yorug'", "Tungi kōk", "Qop-qora (AMOLED)",
            "Binafşa", "Ōrmon", "Puşti", "Qum", "Okean", "Neon", "Özbekiston"};
    private static final int[][] MAVZU_RANG = {
            null, // avto - qorongi/yorug'
            {0xFF1F2023, 0xFF3C3D41, 0xFF4A5563, 0xFF8AB4F8, 0xFFE8EAED, 0xFF8AB4F8, 1},
            {0xFFE8EAED, 0xFFFFFFFF, 0xFFC9D2DE, 0xFF1A73E8, 0xFF202124, 0xFF1A73E8, 0},
            {0xFF0E1A2B, 0xFF1D2F48, 0xFF2A4467, 0xFF2F6FD0, 0xFFEAF2FF, 0xFF64B5F6, 1},
            {0xFF000000, 0xFF1B1B1D, 0xFF2B2C30, 0xFF8AB4F8, 0xFFF1F1F1, 0xFF8AB4F8, 1},
            {0xFF1E1530, 0xFF35264F, 0xFF4B3670, 0xFFB388FF, 0xFFF3EDFF, 0xFFB388FF, 1},
            {0xFF0F2018, 0xFF1E3A2C, 0xFF2C5240, 0xFF4CAF50, 0xFFE8F5E9, 0xFF81C784, 1},
            {0xFFFCE4EC, 0xFFFFFFFF, 0xFFF8BBD0, 0xFFE91E63, 0xFF4A1530, 0xFFD81B60, 0},
            {0xFFEFE6D8, 0xFFFFFBF4, 0xFFDDCDB4, 0xFF8D6E4F, 0xFF3E2F20, 0xFF8D6E4F, 0},
            {0xFF06283D, 0xFF0B3F5F, 0xFF125A7F, 0xFF1ABC9C, 0xFFE0F7FA, 0xFF4DD0E1, 1},
            {0xFF0A0A0F, 0xFF15151F, 0xFF20202E, 0xFFFF2BD6, 0xFF39FF14, 0xFFFF2BD6, 1},
            {0xFFF4F7FB, 0xFFFFFFFF, 0xFFD6E4F5, 0xFF1EB53A, 0xFF0099B5, 0xFF0099B5, 0},
    };

    /** Mavzu galereyasida ko'rsatish uchun: [fon, harf, matn, aksent]. */
    static int[] namuna(int i, boolean tunMi) {
        int[] r = MAVZU_RANG[i == 0 ? (tunMi ? 1 : 2) : i];
        return new int[]{r[0], r[1], r[4], r[5]};
    }

    // ---------------- shriftlar ----------------
    static final String[] SHRIFT_KOD = {"", "nunito", "montserrat", "comfortaa", "rubik", "playfair", "caveat", "mono"};
    static final String[] SHRIFT_NOM = {"Standart", "Yumaloq (Nunito)", "Zamonaviy (Montserrat)", "Yumşoq (Comfortaa)",
            "Qalin (Rubik)", "Klassik (Playfair)", "Qōlyozma (Caveat)", "Kod (Mono)"};
    private static final Typeface[] keshT = new Typeface[SHRIFT_KOD.length];

    static Typeface shrift(Context c, String kod) {
        for (int i = 1; i < SHRIFT_KOD.length; i++) {
            if (SHRIFT_KOD[i].equals(kod)) {
                if (keshT[i] == null) {
                    try { keshT[i] = Typeface.createFromAsset(c.getAssets(), "shriftlar/" + kod + ".ttf"); }
                    catch (Exception e) { keshT[i] = Typeface.DEFAULT; }
                }
                return keshT[i];
            }
        }
        return Typeface.DEFAULT;
    }

    // ---------------- sozlama kalitlari ----------------
    static final String FON = "d_fon", HARF = "d_harf", FUNK = "d_funk", MATN = "d_matn", AKSENT = "d_aksent",
            SHRIFT = "d_shrift", OLCHAM = "d_olcham", BURCHAK = "d_burchak", ORALIQ = "d_oraliq",
            SOYA = "d_soya", RASM = "d_rasm", SHAFFOF = "d_shaffof", QALIN = "d_qalin";

    static SharedPreferences sp(Context c) { return Sozlamalar.sp(c); }

    static File rasmFayl(Context c) { return new File(c.getFilesDir(), "klaviatura_fon.jpg"); }

    private static Bitmap rasmKesh;
    private static long rasmVaqt = -1;

    static Bitmap rasm(Context c) {
        if (!sp(c).getBoolean(RASM, false)) return null;
        File f = rasmFayl(c);
        if (!f.exists()) return null;
        if (rasmKesh == null || rasmVaqt != f.lastModified()) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inPreferredConfig = Bitmap.Config.RGB_565;
                rasmKesh = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                rasmVaqt = f.lastModified();
            } catch (Throwable t) {
                rasmKesh = null;
            }
        }
        return rasmKesh;
    }

    /** Mavzu tanlanganda foydalanuvchi ranglari tozalanadi. */
    static void mavzuQoy(Context c, String kod) {
        sp(c).edit().putString(Sozlamalar.MAVZU, kod).remove(FON).remove(HARF).remove(FUNK).remove(MATN)
                .remove(AKSENT).putLong("ozgardi", System.currentTimeMillis()).apply();
    }

    /**
     * Hamma ranglarni hisoblaydi va KlaviaturaView'ning statik maydonlariga yozadi.
     * @return ko'rinish o'zgargan bo'lsa true
     */
    static boolean qoy(Context c) {
        SharedPreferences s = sp(c);
        String kod = Sozlamalar.mavzu(c);
        int mi = 0;
        for (int i = 0; i < MAVZU_KOD.length; i++) if (MAVZU_KOD[i].equals(kod)) mi = i;
        if (mi == 0) {
            int m = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            mi = m == android.content.res.Configuration.UI_MODE_NIGHT_NO ? 2 : 1;
        }
        int[] r = MAVZU_RANG[mi];
        int fon = s.getInt(FON, r[0]), harf = s.getInt(HARF, r[1]), funk = s.getInt(FUNK, r[2]),
                matn = s.getInt(MATN, r[4]), aksent = s.getInt(AKSENT, r[5]);
        int enter = s.contains(AKSENT) ? aksent : r[3];
        boolean tun = yorqinlik(fon) < 0.5f;

        KlaviaturaView.tun = tun;
        KlaviaturaView.FON = fon;
        KlaviaturaView.HARF = harf;
        KlaviaturaView.FUNK = funk;
        KlaviaturaView.ENTER = enter;
        KlaviaturaView.ENTER_MATN = yorqinlik(enter) > 0.6f ? 0xFF111111 : 0xFFFFFFFF;
        KlaviaturaView.MATN = matn;
        KlaviaturaView.AKSENT = aksent;
        KlaviaturaView.HINT = (matn & 0x00FFFFFF) | 0x99000000;
        KlaviaturaView.BOSILGAN = aralash(harf, matn, 0.22f);
        KlaviaturaView.KORINISH_FON = tun ? aralash(funk, matn, 0.15f) : 0xFFFFFFFF;
        KlaviaturaView.KORINISH_MATN = matn;
        KlaviaturaView.ALT_FON = tun ? aralash(funk, fon, 0.2f) : aralash(harf, fon, 0.1f);
        KlaviaturaView.ALT_TANLOV_MATN = yorqinlik(aksent) > 0.6f ? 0xFF111111 : 0xFFFFFFFF;

        String sh = s.getString(SHRIFT, "");
        KlaviaturaView.SHRIFT = shrift(c, sh);
        KlaviaturaView.SHRIFT_QALIN = Typeface.create(KlaviaturaView.SHRIFT, Typeface.BOLD);
        KlaviaturaView.QALIN = s.getBoolean(QALIN, false);
        KlaviaturaView.OLCHAM = s.getInt(OLCHAM, 100) / 100f * ("caveat".equals(sh) ? 1.2f : 1f);
        KlaviaturaView.BURCHAK = s.getInt(BURCHAK, 8);
        KlaviaturaView.ORALIQ = s.getInt(ORALIQ, 3);
        KlaviaturaView.SOYA = s.getBoolean(SOYA, true);
        Bitmap b = rasm(c);
        KlaviaturaView.FON_RASM = b;
        int shaffof = s.getInt(SHAFFOF, 75);
        KlaviaturaView.TUGMA_ALFA = b == null ? 255 : Math.max(40, Math.min(255, shaffof * 255 / 100));
        KlaviaturaView.USTFON = b == null ? fon : Color.TRANSPARENT;

        String imzo = kod + mi + fon + harf + funk + matn + aksent + sh + KlaviaturaView.OLCHAM + KlaviaturaView.BURCHAK
                + KlaviaturaView.ORALIQ + KlaviaturaView.SOYA + KlaviaturaView.QALIN + shaffof + (b == null ? 0 : rasmVaqt);
        boolean o = !imzo.equals(oxirgiImzo);
        oxirgiImzo = imzo;
        return o;
    }

    private static String oxirgiImzo = "";

    static float yorqinlik(int c) {
        return (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f;
    }

    static int aralash(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    static int alfa(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }

    /** Rang tanlash palitrasi. */
    static final int[] PALITRA = {
            0xFFFFFFFF, 0xFFF1F3F4, 0xFFDADCE0, 0xFF9AA0A6, 0xFF5F6368, 0xFF3C4043, 0xFF202124, 0xFF000000,
            0xFFFFCDD2, 0xFFEF5350, 0xFFC62828, 0xFFF8BBD0, 0xFFEC407A, 0xFFAD1457, 0xFFE1BEE7, 0xFF8E24AA,
            0xFFD1C4E9, 0xFF5E35B1, 0xFF311B92, 0xFFBBDEFB, 0xFF1E88E5, 0xFF0D47A1, 0xFF0A1A30, 0xFFB2EBF2,
            0xFF00ACC1, 0xFF006064, 0xFFC8E6C9, 0xFF43A047, 0xFF1B5E20, 0xFF0F2018, 0xFFFFF9C4, 0xFFFDD835,
            0xFFFFE0B2, 0xFFFB8C00, 0xFFE65100, 0xFFD7CCC8, 0xFF8D6E63, 0xFF4E342E, 0xFF39FF14, 0xFFFF2BD6,
    };
}
