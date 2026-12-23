package uz.okkin.klaviatura;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Sof o'zbek (2026-yilgi yangi lotin) klaviaturasi - Gboard uslubida. */
public class Klaviatura extends InputMethodService implements KlaviaturaView.Tinglovchi,
        EmojiPanel.Tinglovchi, BuferPanel.Tinglovchi, TahrirPanel.Tinglovchi,
        Asboblar.Tinglovchi, Ovoz.Tinglovchi {

    private final Handler h = new Handler(Looper.getMainLooper());

    private Asboblar ab;
    private KlaviaturaView kv;
    private EmojiPanel ep;
    private BuferPanel bp;
    private TahrirPanel tp;
    private Lugat lugat;
    private Ovoz ovoz;
    private OvozYozuvchi yozuvchi;
    private Vibrator vib;
    private AudioManager am;

    private final List<List<Tartib.Qator>> tillar = new ArrayList<>();
    private final List<Integer> tilKodlari = new ArrayList<>();
    private int tilIndeks = 0;
    private List<Tartib.Qator> belgi1, belgi2;
    private int sahifa = 0; // 0 harflar, 1 ?123, 2 =\<

    private long oxirgiShift, oxirgiBoshliq, sozlamaVaqti = -1;
    private boolean maxfiy;           // parol, email, havola - takliflarsiz
    private boolean takliflarYoq, avtotuzatish, avtoKattaYoq, ikkiBoshliq, tovush;
    private int tebranish;
    private String tovushTuri = "standart";
    private Tovushlar tovushlar;

    // avtomatik tuzatishni qaytarish uchun
    private String tuzAsl, tuzYangi, tuzAjrat;
    private final Set<String> tuzatilmasin = new HashSet<>();

    private final Runnable xabarYop = new Runnable() {
        @Override public void run() { if (ab != null) { ab.asboblar(); takliflarniYangila(); } }
    };

    // ======================================================================
    //  Ko'rinish
    // ======================================================================

    @Override
    public void onCreate() {
        super.onCreate();
        Sinxron.xatoUshlagich(this);
        Til.ornat(this);
        lugat = Lugat.ol(this);
        Sinxron.qoshimchaniYukla(this);
        ovoz = new Ovoz(this, this);
        yozuvchi = new OvozYozuvchi(this, this);
        vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        tovushlar = new Tovushlar(this);
    }

    @Override
    public View onCreateInputView() {
        KlaviaturaView.mavzu(this);
        sozlamalarniOqi();
        boolean raqamlar = Sozlamalar.b(this, Sozlamalar.RAQAMLAR);
        tillar.clear();
        tilKodlari.clear();
        tilKodlari.add(Tartib.UZ);
        if (Sozlamalar.b(this, Sozlamalar.INGLIZCHA)) tilKodlari.add(Tartib.EN);
        if (Sozlamalar.b(this, Sozlamalar.RUSCHA)) tilKodlari.add(Tartib.RU);
        for (int til : tilKodlari) tillar.add(Tartib.harflar(til, raqamlar));
        float jami = 0;
        for (Tartib.Qator q : tillar.get(0)) jami += q.bal;
        belgi1 = Tartib.belgi1(jami / 4);
        belgi2 = Tartib.belgi2(jami / 4);
        if (tilIndeks >= tillar.size()) tilIndeks = 0;

        if (bp != null) bp.yopil();
        ab = new Asboblar(this, this);
        kv = new KlaviaturaView(this, this);
        ep = new EmojiPanel(this, this);
        bp = new BuferPanel(this, this);
        tp = new TahrirPanel(this, this);

        FrameLayout konteyner = new FrameLayout(this);
        konteyner.addView(kv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        for (View v : new View[]{ep, bp, tp}) {
            v.setVisibility(View.GONE);
            konteyner.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));
        }
        LinearLayout ildiz = new LinearLayout(this);
        ildiz.setOrientation(LinearLayout.VERTICAL);
        if (KlaviaturaView.FON_RASM != null) {
            ildiz.setBackground(new android.graphics.drawable.Drawable() {
                @Override public void draw(android.graphics.Canvas cv) {
                    KlaviaturaView.fonChiz(cv, getBounds().width(), getBounds().height());
                }
                @Override public void setAlpha(int a) { }
                @Override public void setColorFilter(android.graphics.ColorFilter f) { }
                @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
            });
        } else {
            ildiz.setBackgroundColor(KlaviaturaView.FON);
        }
        ildiz.addView(ab, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        ildiz.addView(konteyner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        sahifa = 0;
        kv.setSahifa(tillar.get(tilIndeks));
        ab.yangiVersiya(Yangilash.yangiBor(this));
        ab.aiKorinsin(Sinxron.sp(this).getBoolean("ai_ruxsat", false));
        ab.tarjima(tarjimaYorliq());
        return ildiz;
    }

    private void sozlamalarniOqi() {
        sozlamaVaqti = Sozlamalar.ozgardi(this);
        takliflarYoq = !Sozlamalar.b(this, Sozlamalar.TAKLIFLAR);
        avtotuzatish = Sozlamalar.b(this, Sozlamalar.AVTOTUZATISH);
        avtoKattaYoq = !Sozlamalar.b(this, Sozlamalar.AVTO_KATTA);
        ikkiBoshliq = Sozlamalar.b(this, Sozlamalar.IKKI_BOSHLIQ);
        tovush = Sozlamalar.b(this, Sozlamalar.TOVUSH);
        tebranish = Sozlamalar.tebranish(this);
        tovushTuri = Sozlamalar.tovushTuri(this);
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        Til.ornat(this);
        if (kv == null) return;
        if (KlaviaturaView.mavzu(this) || Sozlamalar.ozgardi(this) != sozlamaVaqti) {
            setInputView(onCreateInputView());
        }
        harflarga();
        int sinf = info.inputType & InputType.TYPE_MASK_CLASS;
        int tur = info.inputType & InputType.TYPE_MASK_VARIATION;
        maxfiy = sinf != InputType.TYPE_CLASS_TEXT
                || tur == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || tur == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || tur == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || tur == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || tur == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || tur == InputType.TYPE_TEXT_VARIATION_URI
                || (info.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0;
        if (sinf == InputType.TYPE_CLASS_NUMBER || sinf == InputType.TYPE_CLASS_PHONE
                || sinf == InputType.TYPE_CLASS_DATETIME) {
            sahifa = 1;
            kv.setSahifa(belgi1);
        }
        kv.setEnter(enterBelgisi(info));
        kv.setKatta(0);
        tuzAsl = null;
        tuzatilmasin.clear();
        avtoKatta();
        takliflarniYangila();
        yangiVersiyaniAyt();
        if (lugat.tayyormi()) Sinxron.kunlik(this);
        aiRuxsatniTekshir();
        Sinxron.salom(this);
    }

    /** Yangi versiya bo'lsa - kuniga bir marta tepada eslatadi. */
    private void yangiVersiyaniAyt() {
        Yangilash.tekshir(this, false, new Yangilash.Natija() {
            @Override public void tayyor(boolean bor) {
                if (ab != null) ab.yangiVersiya(bor);   // klaviatura tepasida yashil "yangilash" tugmasi
                if (bor) { Yangilash.oldindanYukla(Klaviatura.this); Yangilash.eslatma(Klaviatura.this); }
                if (!bor || ab == null) return;
                long oxirgi = Yangilash.sp(Klaviatura.this).getLong("aytildi", 0);
                if (System.currentTimeMillis() - oxirgi < 24 * 60 * 60 * 1000L) return;
                Yangilash.sp(Klaviatura.this).edit().putLong("aytildi", System.currentTimeMillis()).apply();
                xabar(Til.t("🆕 Yangi versiya ") + Yangilash.yangiNom(Klaviatura.this)
                        + Til.t(" — yaşil ⬇ tugmani bosing"), 5000);
            }
        });
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (kv != null) kv.faolTozala();
        if (ovoz != null && ovoz.ishlayaptimi()) ovoz.toxtat();
        if (yozuvchi != null) yozuvchi.bekor();
        if (botYozuvchi != null) botYozuvchi.bekor(); // klaviatura yopilsa mikrofon ham o'chadi
    }

    @Override
    public void onDestroy() {
        if (bp != null) bp.yopil();
        if (ovoz != null) ovoz.toxtat();
        super.onDestroy();
    }

    private static String enterBelgisi(EditorInfo ei) {
        if ((ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "↵";
        switch (ei.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEARCH: return "🔍";
            case EditorInfo.IME_ACTION_SEND: return "➤";
            case EditorInfo.IME_ACTION_GO: return "→";
            case EditorInfo.IME_ACTION_NEXT: return "⇥";
            case EditorInfo.IME_ACTION_DONE: return "✓";
            default: return "↵";
        }
    }

    @Override
    public void onUpdateSelection(int oS, int oE, int nS, int nE, int cS, int cE) {
        super.onUpdateSelection(oS, oE, nS, nE, cS, cE);
        avtoKatta();
        takliflarniYangila();
    }

    private int til() {
        return tilKodlari.isEmpty() ? Tartib.UZ : tilKodlari.get(tilIndeks);
    }

    /** Gap boshida avtomatik katta harf. */
    private void avtoKatta() {
        if (kv == null || sahifa != 0 || kv.katta() == 2) return;
        if (qidiruv != null) { kv.setKatta(0); return; }
        if (avtoKattaYoq) return;
        EditorInfo ei = getCurrentInputEditorInfo();
        InputConnection ic = getCurrentInputConnection();
        boolean kerak = ei != null && ic != null && ei.inputType != InputType.TYPE_NULL
                && ic.getCursorCapsMode(ei.inputType) != 0;
        kv.setKatta(kerak ? 1 : 0);
    }

    // ======================================================================
    //  So'z takliflari va avtomatik tuzatish
    // ======================================================================

    private static boolean sozHarfi(char c) {
        return Character.isLetter(c) || c == Ogir.TUTUQ;
    }

    /** Kursordan oldingi tugallanmagan so'z. */
    private String joriySoz() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence s = ic.getTextBeforeCursor(40, 0);
        if (s == null) return "";
        int i = s.length();
        while (i > 0 && sozHarfi(s.charAt(i - 1))) i--;
        String w = s.subSequence(i, s.length()).toString();
        while (w.startsWith(String.valueOf(Ogir.TUTUQ))) w = w.substring(1);
        return w;
    }

    private boolean takliflarKerak() {
        return !takliflarYoq && !maxfiy && til() == Tartib.UZ && sahifa == 0
                && kv != null && kv.getVisibility() == View.VISIBLE;
    }

    /** Taklifni yozilgan so'z shakliga moslash (Katta harf, HAMMASI KATTA). */
    private static String holatMos(String asl, String s) {
        if (asl.isEmpty()) return s;
        if (asl.length() > 1 && asl.equals(asl.toUpperCase(Locale.ROOT)) && !asl.equals(asl.toLowerCase(Locale.ROOT))) {
            return s.toUpperCase(Locale.ROOT);
        }
        if (Character.isUpperCase(asl.charAt(0))) {
            return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
        }
        return s;
    }

    private void takliflarniYangila() {
        if (ab == null || ab.xabarmi()) return;
        if (qidiruv != null) { ab.qidiruv(qidiruv, Emojilar.izla(qidiruv, 24)); return; }
        if (!takliflarKerak()) { ab.asboblar(); return; }
        String w = joriySoz();
        if (w.isEmpty() || !lugat.tayyormi()) { ab.asboblar(); return; }
        String kichik = w.toLowerCase(Locale.ROOT);
        String tuz = lugat.tuzat(w);
        List<String> oddiy = lugat.takliflar(w, 4);
        List<String> boshqa = new ArrayList<>();
        for (String s : oddiy) if (!s.equals(kichik) && !s.equals(tuz)) boshqa.add(s);
        List<String> chiq = new ArrayList<>();
        int asosiy;
        if (tuz != null) {
            chiq.add(w);
            chiq.add(holatMos(w, tuz));
            if (!boshqa.isEmpty()) chiq.add(holatMos(w, boshqa.get(0)));
            asosiy = 1;
        } else {
            chiq.add(w);
            for (int i = 0; i < boshqa.size() && chiq.size() < 3; i++) chiq.add(holatMos(w, boshqa.get(i)));
            // o'rtadagi eng ehtimolli taklif bo'lsin
            if (chiq.size() >= 2) { String a = chiq.get(0); chiq.set(0, chiq.get(1)); chiq.set(1, a); }
            asosiy = -1;
        }
        // «Alloh» qoidasi: takliflarda ham doim Alloh (olloh/allox emas), takrorlar olib tashlanadi
        String asosiySoz = asosiy >= 0 && asosiy < chiq.size() ? chiq.get(asosiy) : null;
        List<String> toza = new ArrayList<>();
        for (String s : chiq) {
            String t = s.equals(w) ? s : Ogir.alloh(s);
            if (!toza.contains(t)) toza.add(t);
        }
        if (asosiySoz != null) asosiy = toza.indexOf(asosiySoz.equals(w) ? w : Ogir.alloh(asosiySoz));
        String wAl = Ogir.alloh(w);
        if (!wAl.equals(w)) { // yozilayotgan so'zning o'zi "olloh"/"allox" - to'g'risi o'rtada
            toza.remove(wAl);
            toza.add(Math.min(1, toza.size()), wAl);
            while (toza.size() > 3) toza.remove(toza.size() - 1);
            asosiy = toza.indexOf(wAl);
        }
        ab.takliflar(toza, asosiy);
    }

    @Override
    public void taklifTanlandi(String soz) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String w = joriySoz();
        ic.beginBatchEdit();
        if (!w.isEmpty()) ic.deleteSurroundingText(w.length(), 0);
        ic.commitText(soz + " ", 1);
        ic.endBatchEdit();
        lugat.orgat(soz);
        tuzatilmasin.add(soz.toLowerCase(Locale.ROOT));
        tuzAsl = null;
        if (kv.katta() == 1) kv.setKatta(0);
        avtoKatta();
    }

    /** Bo'shliq yoki tinish belgisidan oldin: so'zni tuzatish va o'rganish. */
    private void sozTugadi(InputConnection ic, String ajratuvchi) {
        if (maxfiy || til() != Tartib.UZ) return;
        String w = joriySoz();
        if (w.length() < 2) return;
        String kichik = w.toLowerCase(Locale.ROOT);
        if (!tuzatilmasin.contains(kichik)) {
            // «Alloh» qoidasi - avtotuzatish o'chiq bo'lsa ham (⌫ bilan qaytarsa bo'ladi)
            String al = Ogir.alloh(w);
            if (!al.equals(w)) {
                ic.deleteSurroundingText(w.length(), 0);
                ic.commitText(al, 1);
                tuzAsl = w;
                tuzYangi = al;
                tuzAjrat = ajratuvchi;
                return;
            }
        }
        if (avtotuzatish && !tuzatilmasin.contains(kichik)) {
            String tuz = lugat.tuzat(w);
            if (tuz != null) {
                String yangi = holatMos(w, tuz);
                ic.deleteSurroundingText(w.length(), 0);
                ic.commitText(yangi, 1);
                tuzAsl = w;
                tuzYangi = yangi;
                tuzAjrat = ajratuvchi;
                return;
            }
        }
        lugat.orgat(w);
    }

    // ======================================================================
    //  KlaviaturaView
    // ======================================================================

    @Override
    public void matn(String s) {
        if (qidiruv != null) { // 🔍 smaylik qidiruvi: harflar qidiruv so'ziga yoziladi
            if (" ".equals(s) && qidiruv.isEmpty()) return;
            qidiruv = (qidiruv + s.toLowerCase(Locale.ROOT)).replaceAll("^ +", "");
            if (qidiruv.length() > 24) qidiruv = qidiruv.substring(0, 24);
            takliflarniYangila();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long hozir = System.currentTimeMillis();
        boolean ajratuvchi = s.length() == 1 && " .,!?;:".indexOf(s.charAt(0)) >= 0;
        if (" ".equals(s)) {
            // ikki marta bo'shliq -> ". "
            if (ikkiBoshliq && hozir - oxirgiBoshliq < 700) {
                CharSequence b = ic.getTextBeforeCursor(2, 0);
                if (b != null && b.length() == 2 && b.charAt(1) == ' '
                        && Character.isLetterOrDigit(b.charAt(0))) {
                    ic.deleteSurroundingText(1, 0);
                    ic.commitText(". ", 1);
                    oxirgiBoshliq = 0;
                    tuzAsl = null;
                    avtoKatta();
                    return;
                }
            }
            oxirgiBoshliq = hozir;
        } else {
            oxirgiBoshliq = 0;
        }
        tuzAsl = null;
        ic.beginBatchEdit();
        if (ajratuvchi) sozTugadi(ic, s);
        ic.commitText(s, 1);
        ic.endBatchEdit();
        if (kv.katta() == 1) kv.setKatta(0);
        avtoKatta();
    }

    @Override
    public void maxsus(int kod) {
        InputConnection ic = getCurrentInputConnection();
        if (kod != Tartib.OCHIR && kod != Tartib.SHIFT) tuzAsl = null;
        switch (kod) {
            case Tartib.SHIFT: {
                long hozir = System.currentTimeMillis();
                int k = kv.katta();
                if (k == 0) k = 1;
                else if (k == 1 && hozir - oxirgiShift < 350) k = 2;
                else k = 0;
                oxirgiShift = hozir;
                kv.setKatta(k);
                break;
            }
            case Tartib.OCHIR:
                ochir();
                break;
            case Tartib.BELGI:
                sahifa = 1;
                kv.setSahifa(belgi1);
                takliflarniYangila();
                break;
            case Tartib.BELGI2:
                sahifa = 2;
                kv.setSahifa(belgi2);
                break;
            case Tartib.HARF:
                sahifa = 0;
                kv.setSahifa(tillar.get(tilIndeks));
                avtoKatta();
                takliflarniYangila();
                break;
            case Tartib.ENTER:
                if (ic != null) enter(ic);
                break;
            case Tartib.EMOJI:
                qidiruv = null;
                panelKorsat(ep);
                ep.ochildi();
                break;
            case Tartib.TIL:
                if (tillar.size() > 1) {
                    tilIndeks = (tilIndeks + 1) % tillar.size();
                    sahifa = 0;
                    kv.setSahifa(tillar.get(tilIndeks));
                    avtoKatta();
                    takliflarniYangila();
                } else {
                    tilAlmashtir();
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void kursor(int qadam) {
        int kod = qadam < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        for (int i = 0; i < Math.abs(qadam); i++) sendDownUpKeyEvents(kod);
    }

    @Override
    public void tilTanlash() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }

    @Override
    public void tegdi(int kod) {
        if (tebranish > 0 && vib != null) {
            try {
                int ms = tebranish == 2 ? 28 : 12;
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createOneShot(ms, tebranish == 2 ? 200 : 90));
                } else {
                    vib.vibrate(ms);
                }
            } catch (Exception ignored) { }
        }
        if (tovush) {
            try { tovushlar.chal(tovushTuri, kod); } catch (Exception ignored) { }
        }
    }

    private void tilAlmashtir() {
        boolean almashdi = false;
        if (Build.VERSION.SDK_INT >= 28) almashdi = switchToNextInputMethod(false);
        if (!almashdi) tilTanlash();
    }

    private void enter(InputConnection ic) {
        EditorInfo ei = getCurrentInputEditorInfo();
        int amal = ei == null ? EditorInfo.IME_ACTION_UNSPECIFIED : ei.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean yangiQator = ei == null || (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        sozTugadi(ic, "\n");
        tuzAsl = null;
        if (!yangiQator && amal != EditorInfo.IME_ACTION_NONE && amal != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(amal);
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }
        oxirgiBoshliq = 0;
        avtoKatta();
    }

    // ======================================================================
    //  Panellar
    // ======================================================================

    private void panelKorsat(View panel) {
        int bal = kv.getHeight();
        if (bal == 0) bal = (int) (270 * getResources().getDisplayMetrics().density);
        kv.faolTozala();
        for (View v : new View[]{ep, bp, tp}) {
            if (v == panel) {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                lp.height = bal;
                v.setLayoutParams(lp);
                v.setVisibility(View.VISIBLE);
            } else {
                v.setVisibility(View.GONE);
            }
        }
        kv.setVisibility(View.INVISIBLE); // balandlik saqlansin
        ab.asboblar();
    }

    // ---------- 🔍 smaylik qidiruvi ----------
    private String qidiruv;           // null - qidiruv yo'q
    private boolean qidiruvBoshlanmoqda;

    @Override
    public void qidir() {
        qidiruvBoshlanmoqda = true;
        qidiruv = "";
        harflarga();
        takliflarniYangila();
    }

    @Override
    public void qidiruvEmoji(String e) {
        emoji(e);
    }

    @Override
    public void qidiruvYop() {
        qidiruv = null;
        panelKorsat(ep);
        ep.ochildi();
    }

    @Override
    public void emoji(String e) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(e, 1);
    }

    @Override
    public void harflarga() {
        if (qidiruvBoshlanmoqda) qidiruvBoshlanmoqda = false; else qidiruv = null;
        for (View v : new View[]{ep, bp, tp}) if (v != null) v.setVisibility(View.GONE);
        if (kv != null) {
            kv.setVisibility(View.VISIBLE);
            if (sahifa != 0) { sahifa = 0; kv.setSahifa(tillar.get(tilIndeks)); }
            avtoKatta();
            takliflarniYangila();
        }
    }

    @Override
    public void ochir() {
        if (qidiruv != null && kv != null && kv.getVisibility() == View.VISIBLE) {
            if (!qidiruv.isEmpty()) qidiruv = qidiruv.substring(0, qidiruv.length() - 1);
            takliflarniYangila();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        // avtomatik tuzatishni bekor qilish: tuzatilgan so'z o'rniga yozilgani qaytadi
        if (tuzAsl != null) {
            String kutilgan = tuzYangi + tuzAjrat;
            CharSequence oldin = ic.getTextBeforeCursor(kutilgan.length(), 0);
            if (oldin != null && oldin.toString().equals(kutilgan)) {
                ic.beginBatchEdit();
                ic.deleteSurroundingText(kutilgan.length(), 0);
                ic.commitText(tuzAsl, 1);
                ic.endBatchEdit();
                tuzatilmasin.add(tuzAsl.toLowerCase(Locale.ROOT));
                lugat.orgat(tuzAsl);
                tuzAsl = null;
                return;
            }
            tuzAsl = null;
        }
        CharSequence tanlangan = ic.getSelectedText(0);
        if (tanlangan != null && tanlangan.length() > 0) {
            ic.commitText("", 1);
            return;
        }
        CharSequence oldin = ic.getTextBeforeCursor(32, 0);
        if (oldin == null || oldin.length() == 0) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
            return;
        }
        // emoji va murakkab belgilarni butunligicha o'chirish
        String s = oldin.toString();
        BreakIterator bi = BreakIterator.getCharacterInstance();
        bi.setText(s);
        int oxir = s.length();
        int bosh = bi.preceding(oxir);
        if (bosh == BreakIterator.DONE || bosh >= oxir) bosh = oxir - 1;
        ic.deleteSurroundingText(oxir - bosh, 0);
    }

    @Override
    public void tahrir(int amal, boolean belgilash) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        int meta = belgilash ? KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON : 0;
        switch (amal) {
            case TahrirPanel.CHAP: tugma(ic, KeyEvent.KEYCODE_DPAD_LEFT, meta); break;
            case TahrirPanel.ONG: tugma(ic, KeyEvent.KEYCODE_DPAD_RIGHT, meta); break;
            case TahrirPanel.TEPA: tugma(ic, KeyEvent.KEYCODE_DPAD_UP, meta); break;
            case TahrirPanel.PAST: tugma(ic, KeyEvent.KEYCODE_DPAD_DOWN, meta); break;
            case TahrirPanel.BOSH: tugma(ic, KeyEvent.KEYCODE_MOVE_HOME, meta); break;
            case TahrirPanel.OXIR: tugma(ic, KeyEvent.KEYCODE_MOVE_END, meta); break;
            case TahrirPanel.HAMMASI: ic.performContextMenuAction(android.R.id.selectAll); break;
            case TahrirPanel.NUSXA: ic.performContextMenuAction(android.R.id.copy); break;
            case TahrirPanel.KESISH: ic.performContextMenuAction(android.R.id.cut); break;
            case TahrirPanel.QOYISH: ic.performContextMenuAction(android.R.id.paste); break;
            default: break;
        }
    }

    private static void tugma(InputConnection ic, int kod, int meta) {
        long t = SystemClock.uptimeMillis();
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, kod, 0, meta));
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, kod, 0, meta));
    }

    // ======================================================================
    //  Asboblar satri
    // ======================================================================

    private void xabar(String s, long ms) {
        h.removeCallbacks(xabarYop);
        ab.xabar(s, false);
        h.postDelayed(xabarYop, ms);
    }

    @Override
    public void asbob(int qaysi) {
        switch (qaysi) {
            case Asboblar.BUFER:
                panelKorsat(bp);
                bp.ochildi();
                break;
            case Asboblar.TAHRIR:
                panelKorsat(tp);
                break;
            case Asboblar.OGIR:
                ogir();
                break;
            case Asboblar.MAVZU: { // 🎨 - klaviatura ko'rinishini moslash oynasi (jonli ko'rinish bilan)
                Intent i = new Intent(this, KorinishOynasi.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                break;
            }
            case Asboblar.SOZLAMA: {
                Intent i = new Intent(this, Sozlash.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                break;
            }
            case Asboblar.OVOZ:
                ovozBoshla();
                break;
            case Asboblar.BOT:
                botOvoz();
                break;
            case Asboblar.AI: // ✨ AI yozuvchi: nima qilishni tanlash satri
                aiTanlov = true;
                h.removeCallbacks(xabarYop);
                if (ab != null) ab.tilTanlov(Til.t(AI_YORLIQ), -1);
                break;
            case Asboblar.TARJIMA: { // 🎤 bosib turildi - til tanlash satri
                aiTanlov = false;
                String joriy = tarjimaRejimi();
                int i = 0;
                for (int j = 0; j < TARJIMA_REJIMLARI.length; j++) if (TARJIMA_REJIMLARI[j].equals(joriy)) i = j;
                h.removeCallbacks(xabarYop);
                if (ab != null) ab.tilTanlov(Til.t(TARJIMA_TANLOV), i);
                break;
            }
            case Asboblar.YANGI: {
                // yangi versiyani yuklab o'rnatish (o'rnatish oynasini faqat ilova oynasi ocha oladi)
                xabar(Til.t("⬇ Yangi versiya yuklanmoqda..."), 2500);
                Intent i = new Intent(this, Sozlash.class);
                i.putExtra("yangila", true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
                break;
            }
            default:
                break;
        }
    }

    /** Belgilangan matnni (yoki maydondagi butun matnni) yangi alifboga o'girish. */
    private void ogir() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence tanlangan = ic.getSelectedText(0);
        if (tanlangan != null && tanlangan.length() > 0) {
            ic.commitText(Ogir.yangiga(tanlangan), 1);
            xabar(Til.t("✅ Belgilangan matn yangi alifboga ögirildi"), 1800);
            return;
        }
        ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
        if (et == null || et.text == null || et.text.length() == 0) {
            xabar(Til.t("Ögiriş uçun matn yöq. Kirill yoki eski lotinda yozilgan matnni qöying."), 2500);
            return;
        }
        String eski = et.text.toString();
        String yangi = Ogir.yangiga(eski);
        if (yangi.equals(eski)) {
            xabar(Til.t("✅ Matn allaqaçon yangi alifboda"), 1800);
            return;
        }
        int bosh = et.startOffset;
        ic.beginBatchEdit();
        ic.setSelection(bosh, bosh + eski.length());
        ic.commitText(yangi, 1);
        ic.endBatchEdit();
        xabar(Til.t("✅ Matn yangi alifboga ögirildi"), 1800);
    }

    // ======================================================================
    //  Ovozli yozish
    // ======================================================================

    private String ovozTili() {
        switch (til()) {
            case Tartib.EN: return "en-US";
            case Tartib.RU: return "ru-RU";
            default: return "uz-UZ";
        }
    }

    // 🌐 Ovozli tarjima (sinov rejimi): mikrofonga istalgan tilda gapiring - tanlangan tilda matn yoziladi
    private static final String TARJIMA_KALIT = "tarjima";
    private static final String[] TARJIMA_REJIMLARI = {"", "avto", "ru", "en", "uz"};
    private static final String[] TARJIMA_YORLIQ = {null, "UZ⇄RU", "→RU", "→EN", "→UZ"};
    private static final String[] TARJIMA_IZOH = {
            "🎤 Tarjima öçirildi - oddiy ovozli yoziş",
            "🌐 Tarjima: özbekça → rusça, rusça/inglizça → özbekça",
            "🌐 Tarjima: istalgan tilda gapiring → rusça",
            "🌐 Tarjima: istalgan tilda gapiring → inglizça",
            "🌐 Tarjima: istalgan tilda gapiring → özbekça"};

    private static final String[] TARJIMA_TANLOV = {"🎤 Özbekça", "UZ⇄RU", "→RU", "→EN", "→UZ"};

    /** ✨ ko'rinsinmi - server aytadi (hozircha faqat admin Telegram'iga ulangan klaviatura). 6 soatda bir. */
    private void aiRuxsatniTekshir() {
        final android.content.SharedPreferences sp = Sinxron.sp(this);
        if (System.currentTimeMillis() - sp.getLong("ai_tekshirildi", 0) < 6 * 3600 * 1000L) return;
        sp.edit().putLong("ai_tekshirildi", System.currentTimeMillis()).apply();
        final String q = Sinxron.qurilma(this);
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    java.net.HttpURLConnection u = (java.net.HttpURLConnection) new java.net.URL(Sinxron.MANZIL + "/ai?q=" + q).openConnection();
                    u.setConnectTimeout(8000);
                    u.setReadTimeout(10000);
                    java.io.InputStream in = u.getInputStream();
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[2048];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    u.disconnect();
                    final boolean r = new org.json.JSONObject(out.toString("UTF-8")).optBoolean("ruxsat", false);
                    sp.edit().putBoolean("ai_ruxsat", r).apply();
                    h.post(new Runnable() { @Override public void run() { if (ab != null) ab.aiKorinsin(r); } });
                } catch (Exception e) {
                    sp.edit().putLong("ai_tekshirildi", 0).apply(); // internet yo'q edi - keyingi safar
                }
            }
        }, "ai-ruxsat").start();
    }

    // ---------- ✨ AI yozuvchi va 🌐 joyida tarjima ----------
    private boolean aiTanlov;
    private static final String[] AI_KOD = {"xatosiz", "rasmiy", "muomala", "qisqa", "chiroyli", "ru", "en"};
    private static final String[] AI_YORLIQ = {"✍️ Xatosiz", "🎩 Rasmiy", "😊 Muloyim", "✂️ Qisqa", "🌟 Çiroyli", "🇷🇺 RU", "🇬🇧 EN"};

    /** Belgilangan matn (yoki maydondagi butun matn) AI bilan qayta yoziladi / tarjima qilinadi. */
    private void aiQil(final int i) {
        final InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence tanlangan = ic.getSelectedText(0);
        final boolean belgi = tanlangan != null && tanlangan.length() > 0;
        String matn;
        final int bosh;
        if (belgi) {
            matn = tanlangan.toString();
            bosh = -1;
        } else {
            ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
            if (et == null || et.text == null || et.text.toString().trim().isEmpty()) {
                xabar(Til.t("✨ Avval matn yozing yoki belgilang"), 2200);
                return;
            }
            matn = et.text.toString();
            bosh = et.startOffset;
        }
        final String asl = matn;
        h.removeCallbacks(xabarYop);
        if (ab != null) ab.xabar("✨ " + Til.t(AI_YORLIQ[i]) + "...", false);
        new Thread(new Runnable() {
            @Override public void run() {
                String natija = null, xato = null;
                int qoldi = -1;
                try {
                    org.json.JSONObject b = new org.json.JSONObject();
                    b.put("q", Sinxron.qurilma(Klaviatura.this));
                    b.put("v", Sinxron.versiya(Klaviatura.this));
                    b.put("amal", AI_KOD[i]);
                    b.put("matn", asl);
                    java.net.HttpURLConnection u = (java.net.HttpURLConnection) new java.net.URL(Sinxron.MANZIL + "/ai").openConnection();
                    u.setConnectTimeout(10000);
                    u.setReadTimeout(40000);
                    u.setDoOutput(true);
                    u.setRequestMethod("POST");
                    u.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    java.io.OutputStream o = u.getOutputStream();
                    o.write(b.toString().getBytes("UTF-8"));
                    o.close();
                    int kod = u.getResponseCode();
                    java.io.InputStream in = kod == 200 ? u.getInputStream() : u.getErrorStream();
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while (in != null && (n = in.read(buf)) > 0) out.write(buf, 0, n);
                    u.disconnect();
                    org.json.JSONObject j = new org.json.JSONObject(out.toString("UTF-8"));
                    if (kod == 200) { natija = j.optString("matn", ""); qoldi = j.optInt("qoldi", -1); }
                    else if (kod == 429) xato = Til.t("Bugungi bepul çegara tugadi (") + j.optInt("chegara", 30) + Til.t(" ta). Ertaga yana!");
                    else xato = Til.t("AI javob bermadi, qayta urinib köring");
                } catch (Exception e) {
                    xato = Til.t("Internet yöq yoki server javob bermadi");
                }
                final String nt = Ogir.alloh(natija), xt = xato;
                final int ql = qoldi;
                h.post(new Runnable() {
                    @Override public void run() {
                        if (nt == null || nt.isEmpty()) { xabar("✨ " + (xt == null ? Til.t("Bo'sh javob keldi") : xt), 3000); return; }
                        InputConnection c2 = getCurrentInputConnection();
                        if (c2 == null) return;
                        c2.beginBatchEdit();
                        if (!belgi) c2.setSelection(bosh, bosh + asl.length());
                        c2.commitText(nt, 1);
                        c2.endBatchEdit();
                        xabar("✅ " + Til.t(AI_YORLIQ[i]) + (ql >= 0 && ql <= 5 ? Til.t("  · bugun yana ") + ql + Til.t(" ta bepul") : ""), 2200);
                    }
                });
            }
        }, "ai").start();
    }

    @Override
    public void tilTanlandi(int i) {
        if (aiTanlov) { aiTanlov = false; if (i >= 0 && i < AI_KOD.length) aiQil(i); return; }
        if (i < 0 || i >= TARJIMA_REJIMLARI.length) return;
        Sozlamalar.s(this, TARJIMA_KALIT, TARJIMA_REJIMLARI[i]);
        if (ab != null) ab.tarjima(tarjimaYorliq());
        xabar(Til.t(TARJIMA_IZOH[i]) + Til.t(" — endi 🎤 ni bosing"), 2500);
    }

    // ---------- 💬 tarjima boti: istalgan dasturda gapirasiz -> tarjima shu yerga yoziladi, ovozi botga keladi ----------
    private OvozYozuvchi botYozuvchi;

    private void botOvoz() {
        if (botYozuvchi == null) {
            botYozuvchi = new OvozYozuvchi(this, new Ovoz.Tinglovchi() {
                @Override public void ovozHolat(String m) {
                    h.removeCallbacks(xabarYop);
                    if (ab != null) ab.xabar(m.replace("🎤", "💬"), true);
                }
                @Override public void ovozNatija(String json) { botNatija(json); }
                @Override public void ovozXato(String sabab) { xabar("💬 " + sabab, 2500); }
            });
            botYozuvchi.yol = "/bot-ovoz";
        }
        if (botYozuvchi.ishlayaptimi()) { botYozuvchi.toxtat(); return; }
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Intent i = new Intent(this, Ruxsat.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        h.removeCallbacks(xabarYop);
        final android.content.SharedPreferences sp = Sinxron.sp(this);
        if (sp.getBoolean("bot_ulangan", false)) { botYozishniBoshla(); return; }
        // birinchi marta: yozishdan OLDIN ulanganini tekshiramiz - ulanmagan bo'lsa gapirish behuda ketmasin
        if (ab != null) ab.xabar(Til.t("💬 Tekşirilmoqda..."), false);
        final String q = Sinxron.qurilma(this);
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ulangan = false;
                String havola = "";
                boolean xato = false;
                try {
                    java.net.HttpURLConnection u = (java.net.HttpURLConnection) new java.net.URL(Sinxron.MANZIL + "/bot-holat?q=" + q).openConnection();
                    u.setConnectTimeout(8000);
                    u.setReadTimeout(10000);
                    java.io.InputStream in = u.getInputStream();
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[2048];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    u.disconnect();
                    org.json.JSONObject j = new org.json.JSONObject(out.toString("UTF-8"));
                    ulangan = j.optBoolean("ulangan", false);
                    havola = j.optString("havola", "");
                } catch (Exception e) {
                    xato = true;
                }
                final boolean ul = ulangan, xt = xato;
                final String hv = havola;
                h.post(new Runnable() {
                    @Override public void run() {
                        if (xt) { botYozishniBoshla(); return; } // tekshirib bo'lmadi - baribir yozamiz, server aytadi
                        if (ul) { sp.edit().putBoolean("bot_ulangan", true).apply(); botYozishniBoshla(); return; }
                        botniUlash(hv);
                    }
                });
            }
        }, "bot-holat").start();
    }

    private void botYozishniBoshla() {
        String tr = tarjimaRejimi();
        if (!botYozuvchi.boshla("uz", null, tr.isEmpty() ? null : tr)) xabar(Til.t("💬 Mikrofonni oçib bölmadi"), 2500);
    }

    /** Bir marta: Telegram'da botni ochib START - keyin hech qachon so'ralmaydi. */
    private void botniUlash(String havola) {
        Sinxron.sp(this).edit().putBoolean("bot_ulangan", false).apply();
        xabar(Til.t("💬 Bir marta ulang: Telegram'da START ni bosing, keyin 💬 ni qayta bosing"), 4000);
        if (havola != null && !havola.isEmpty()) {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(havola));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(i); } catch (Exception ignored) { }
        }
    }

    private void botNatija(String json) {
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            if (o.optBoolean("ulanmagan")) { botniUlash(o.optString("havola", "")); return; }
            Sinxron.sp(this).edit().putBoolean("bot_ulangan", true).apply();
            String m = o.optString("matn", "");
            if (m.isEmpty()) { xabar(Til.t("💬 Hech narsa eşitilmadi"), 2500); return; }
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                CharSequence oldin = ic.getTextBeforeCursor(1, 0);
                boolean boshida = oldin == null || oldin.length() == 0 || Character.isWhitespace(oldin.charAt(0));
                ic.commitText((boshida ? "" : " ") + m, 1);
            }
            xabar(Til.t("📨 Tarjima yozildi, ovozli xabari botga yuborildi"), 2500);
        } catch (Exception e) {
            xabar(Til.t("💬 Tarjima qilib bölmadi"), 2500);
        }
    }

    private String tarjimaRejimi() {
        return Sozlamalar.sp(this).getString(TARJIMA_KALIT, "");
    }

    private String tarjimaYorliq() {
        String r = tarjimaRejimi();
        for (int j = 0; j < TARJIMA_REJIMLARI.length; j++) if (TARJIMA_REJIMLARI[j].equals(r)) return TARJIMA_YORLIQ[j];
        return null;
    }

    private void ovozBoshla() {
        if (yozuvchi.ishlayaptimi()) { yozuvchi.toxtat(); return; }
        if (ovoz.ishlayaptimi()) { ovoz.yetarli(); return; }
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Intent i = new Intent(this, Ruxsat.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        h.removeCallbacks(xabarYop);
        // 1) sof o'zbekcha: ovoz serverda (Gemini) matnga aylanadi; 2) ishlamasa - telefonning o'z xizmati
        Runnable zaxira = new Runnable() {
            @Override public void run() { telefonOvozi(); }
        };
        String t = til() == Tartib.EN ? "en" : til() == Tartib.RU ? "ru" : "uz";
        String tr = tarjimaRejimi();
        if (!tr.isEmpty()) { // tarjimani faqat server qiladi - telefon xizmatiga o'tilmaydi
            if (!yozuvchi.boshla(t, null, tr)) xabar(Til.t("🎤 Mikrofonni oçib bölmadi"), 2500);
            return;
        }
        if (!yozuvchi.boshla(t, zaxira, null)) telefonOvozi();
    }

    private void telefonOvozi() {
        if (!Ovoz.mavjud(this)) {
            xabar(Til.t("Ovozni tanib bölmadi: internetni tekşiring"), 3000);
            return;
        }
        ovoz.boshla(ovozTili());
    }

    private static boolean holatmi(String s) {
        return s.startsWith("🎤") || s.startsWith("🌐") || s.startsWith("⏳") || s.startsWith("💬");
    }

    private String ovozMatni(String s) {
        String tr = tarjimaRejimi();
        if (!tr.isEmpty()) { // tarjima natijasi: faqat özbekça bölsa yangi alifboga
            boolean kirill = false;
            for (int i = 0; i < s.length() && !kirill; i++) kirill = Character.UnicodeBlock.of(s.charAt(i)) == Character.UnicodeBlock.CYRILLIC;
            return Ogir.alloh(tr.equals("uz") || (tr.equals("avto") && !kirill && !s.startsWith("🎤") && !s.startsWith("⏳")) ? Ogir.yangiga(s) : s);
        }
        return Ogir.alloh(til() == Tartib.UZ ? Ogir.yangiga(s) : s);
    }

    @Override
    public void ovozHolat(String matn) {
        h.removeCallbacks(xabarYop);
        if (ab != null) ab.xabar(holatmi(matn) ? matn : ovozMatni(matn), true); // holat yozuvi (🎤/⏳) ilova tilida qoladi
    }

    @Override
    public void ovozNatija(String matn) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            String s = ovozMatni(matn);
            CharSequence oldin = ic.getTextBeforeCursor(1, 0);
            boolean boshida = oldin == null || oldin.length() == 0 || Character.isWhitespace(oldin.charAt(0));
            if (boshida && kv.katta() == 1 && !s.isEmpty()) {
                s = s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
            }
            ic.commitText((boshida ? "" : " ") + s, 1);
        }
        if (ab != null) { ab.asboblar(); takliflarniYangila(); }
    }

    @Override
    public void ovozXato(String sabab) {
        xabar("🎤 " + sabab, 2500);
    }

    @Override
    public void ovozBekor() {
        if (botYozuvchi != null) botYozuvchi.bekor();
        if (yozuvchi != null) yozuvchi.bekor();
        if (ovoz != null && ovoz.ishlayaptimi()) ovoz.toxtat();
        xabar(Til.t("🗑 Ovoz bekor qilindi"), 1500);
    }

    @Override
    public void ovozToxtat() {
        if (botYozuvchi != null && botYozuvchi.ishlayaptimi()) { botYozuvchi.toxtat(); return; } // 💬 yozilyapti
        if (yozuvchi.ishlayaptimi()) { yozuvchi.toxtat(); return; }
        ovoz.yetarli();
        h.postDelayed(new Runnable() {
            @Override public void run() {
                if (!ovoz.ishlayaptimi() && ab != null && ab.xabarmi()) { ab.asboblar(); takliflarniYangila(); }
            }
        }, 4000);
    }
}
