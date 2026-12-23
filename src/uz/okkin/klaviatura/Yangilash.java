package uz.okkin.klaviatura;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.database.Cursor;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Yangi versiyani tekshirish va o'rnatish.
 * Manba: GitHub reliz (server orqali): https://inok.uz/claude-pc/reliz/sof-ozbek-klaviatura
 * Reliz nomi: "Sof Özbek klaviatura 2.1 (8)" - qavs ichida versionCode.
 * Internet FAQAT shu tekshiruv va yuklab olish uchun ishlatiladi.
 */
final class Yangilash {
    static final String MANBA = "https://inok.uz/claude-pc/reliz/sof-ozbek-klaviatura";
    static final String ZAXIRA = "https://api.github.com/repos/Asadbek-okkin/sof-ozbek-klaviatura/releases/latest";
    private static final long ORALIQ = 3 * 60 * 60 * 1000L; // 3 soatda bir

    interface Natija { void tayyor(boolean yangiBor); }

    private Yangilash() { }

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("yangilash", Context.MODE_PRIVATE);
    }

    static int joriyKod(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    static boolean yangiBor(Context c) {
        return sp(c).getInt("kod", 0) > joriyKod(c) && !sp(c).getString("url", "").isEmpty();
    }

    static String yangiNom(Context c) { return sp(c).getString("nom", ""); }

    static String yangiIzoh(Context c) { return sp(c).getString("izoh", ""); }

    /** Fon oqimida tekshiradi. majburiy=false bo'lsa 6 soatda bir martadan ko'p emas. */
    static void tekshir(final Context c, boolean majburiy, final Natija natija) {
        final Context ac = c.getApplicationContext();
        long oxirgi = sp(ac).getLong("vaqt", 0);
        if (!majburiy && System.currentTimeMillis() - oxirgi < ORALIQ) {
            if (natija != null) natija.tayyor(yangiBor(ac));
            return;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                boolean bor = false;
                try {
                    JSONObject r;
                    try {
                        r = new JSONObject(ol(MANBA));
                    } catch (Exception serverYoq) {
                        // server ishlamasa - to'g'ridan-to'g'ri GitHub
                        r = new JSONObject(ol(ZAXIRA));
                    }
                    String nom = r.optString("name", r.optString("tag_name", ""));
                    Matcher m = Pattern.compile("\\((\\d+)\\)").matcher(nom);
                    int kod = m.find() ? Integer.parseInt(m.group(1)) : 0;
                    String url = "";
                    JSONArray as = r.optJSONArray("assets");
                    for (int i = 0; as != null && i < as.length(); i++) {
                        JSONObject a = as.getJSONObject(i);
                        if (a.optString("name").endsWith(".apk")) {
                            url = a.optString("browser_download_url", a.optString("url"));
                            break;
                        }
                    }
                    sp(ac).edit().putLong("vaqt", System.currentTimeMillis()).putInt("kod", kod)
                            .putString("url", url).putString("nom", r.optString("tag_name", ""))
                            .putString("izoh", r.optString("body", "")).apply();
                    bor = yangiBor(ac);
                } catch (Exception ignored) { }
                if (natija != null) {
                    final boolean b = bor;
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                        @Override public void run() { natija.tayyor(b); }
                    });
                }
            }
        }, "yangilash").start();
    }

    private static String ol(String manzil) throws Exception {
        HttpURLConnection u = (HttpURLConnection) new URL(manzil).openConnection();
        u.setConnectTimeout(10000);
        u.setReadTimeout(15000);
        u.setRequestProperty("User-Agent", "SofOzbekKlaviatura");
        try (InputStream in = u.getInputStream()) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toString("UTF-8");
        } finally {
            u.disconnect();
        }
    }

    private static boolean ishonchli(String url) {
        return url.startsWith("https://github.com/Asadbek-okkin/sof-ozbek-klaviatura/releases/download/");
    }

    /** Yangi versiyani fonda (bildirishnomasiz) yuklab qo'yadi - keyin faqat "Örnatiş" bosiladi. */
    static void oldindanYukla(Context c) {
        try {
            Context ac = c.getApplicationContext();
            if (!yangiBor(ac)) return;
            String url = sp(ac).getString("url", "");
            if (!ishonchli(url)) return;
            int kod = sp(ac).getInt("kod", 0);
            DownloadManager dm = (DownloadManager) ac.getSystemService(Context.DOWNLOAD_SERVICE);
            if (sp(ac).getInt("yukKod", 0) == kod) {
                int h = yuklashHolati(dm, sp(ac).getLong("yukId", -1));
                if (h == DownloadManager.STATUS_SUCCESSFUL || h == DownloadManager.STATUS_RUNNING
                        || h == DownloadManager.STATUS_PENDING || h == DownloadManager.STATUS_PAUSED) return;
            }
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("Sof Özbek klaviatura " + yangiNom(ac));
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN);
            r.setDestinationInExternalFilesDir(ac, Environment.DIRECTORY_DOWNLOADS, "SofOzbekKlaviatura-" + kod + ".apk");
            long id = dm.enqueue(r);
            sp(ac).edit().putInt("yukKod", kod).putLong("yukId", id).apply();
        } catch (Exception ignored) { }
    }

    private static int yuklashHolati(DownloadManager dm, long id) {
        if (id < 0) return DownloadManager.STATUS_FAILED;
        try (Cursor cu = dm.query(new DownloadManager.Query().setFilterById(id))) {
            if (cu != null && cu.moveToFirst())
                return cu.getInt(cu.getColumnIndex(DownloadManager.COLUMN_STATUS));
        } catch (Exception ignored) { }
        return DownloadManager.STATUS_FAILED;
    }

    /** Fonda yuklab qo'yilgan yangi APK bo'lsa - uning manzili, aks holda null. */
    static Uri tayyorUri(Context c) {
        try {
            if (sp(c).getInt("yukKod", 0) != sp(c).getInt("kod", 0)) return null;
            long id = sp(c).getLong("yukId", -1);
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (yuklashHolati(dm, id) != DownloadManager.STATUS_SUCCESSFUL) return null;
            return dm.getUriForDownloadedFile(id);
        } catch (Exception e) {
            return null;
        }
    }

    private static void oAch(Context c, Uri apk) {
        Intent o = new Intent(Intent.ACTION_VIEW);
        o.setDataAndType(apk, "application/vnd.android.package-archive");
        o.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(o);
    }

    /** Yangilanmagan bo'lsa - kuniga bir marta bildirishnoma (ruxsat berilmagan bo'lsa jim). */
    static void eslatma(Context c) {
        try {
            Context ac = c.getApplicationContext();
            if (!yangiBor(ac)) return;
            if (Build.VERSION.SDK_INT >= 33
                    && ac.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return;
            long oxirgi = sp(ac).getLong("eslatildi", 0);
            if (System.currentTimeMillis() - oxirgi < 24 * 60 * 60 * 1000L) return;
            sp(ac).edit().putLong("eslatildi", System.currentTimeMillis()).apply();
            NotificationManager nm = (NotificationManager) ac.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26)
                nm.createNotificationChannel(new NotificationChannel("yangilash", Til.t("Yangi versiya"), NotificationManager.IMPORTANCE_LOW));
            Intent i = new Intent(ac, Sozlash.class);
            i.putExtra("yangila", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(ac, 15, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(ac, "yangilash") : new Notification.Builder(ac);
            b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(Til.t("Sof Özbek klaviatura: yangi versiya ") + yangiNom(ac))
                    .setContentText(Til.t("Bosing - yangilaş (bir marta bosiş yetarli)"))
                    .setContentIntent(pi).setAutoCancel(true);
            nm.notify(15, b.build());
        } catch (Exception ignored) { }
    }

    /** Yuklab oladi va o'rnatish oynasini ochadi. */
    /** Ruxsat sozlamasidan qaytildi va ruxsat berilgan bo'lsa - o'rnatishni davom ettiradi. */
    static void ruxsatdanQaytdi(Activity a) {
        if (!sp(a).getBoolean("ruxsat_kutilmoqda", false)) return;
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) return;
        sp(a).edit().remove("ruxsat_kutilmoqda").apply();
        if (yangiBor(a)) ornat(a);
    }

    static void ornat(final Activity a) {
        String url = sp(a).getString("url", "");
        if (url.isEmpty()) return;
        // himoya: yangilanish faqat rasmiy GitHub relizidan olinadi (server buzilsa ham boshqa joyga yo'naltirib bo'lmaydi);
        // Android o'zi ham APK imzosi eski ilovaniki bilan bir xilligini tekshiradi
        if (!ishonchli(url)) {
            Toast.makeText(a, Til.t("Yangilanish manzili ishonçsiz — bekor qilindi"), Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            // ruxsat berib qaytganda o'rnatish o'zi davom etadi (Sozlash.onResume -> ruxsatKutilganmi)
            new android.app.AlertDialog.Builder(a)
                    .setTitle(Til.t("Bir marta ruxsat kerak"))
                    .setMessage(Til.t("Yangi versiyani örnatiş uçun Android ruxsat söraydi.\n\n"
                            + "Keyingi oynada «Sof Özbek klaviatura» ustidagi «Bu manbadan ruxsat berilsin» "
                            + "tugmasini yoqing, keyin ortga qayting — örnatiş özi davom etadi."))
                    .setPositiveButton(Til.t("Davom etiş"), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            sp(a).edit().putBoolean("ruxsat_kutilmoqda", true).apply();
                            try {
                                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:" + a.getPackageName())));
                            } catch (Exception e) {
                                a.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
                            }
                        }
                    })
                    .setNegativeButton(Til.t("Keyinroq"), null)
                    .show();
            return;
        }
        sp(a).edit().remove("ruxsat_kutilmoqda").apply();
        Uri tayyor = tayyorUri(a);
        if (tayyor != null) { oAch(a, tayyor); return; } // fonda allaqachon yuklangan
        try {
            final DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("Sof Özbek klaviatura " + yangiNom(a));
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalFilesDir(a, Environment.DIRECTORY_DOWNLOADS,
                    "SofOzbekKlaviatura-" + System.currentTimeMillis() + ".apk");
            final long id = dm.enqueue(r);
            Toast.makeText(a, Til.t("Yuklanmoqda..."), Toast.LENGTH_SHORT).show();
            BroadcastReceiver br = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    if (i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != id) return;
                    try { c.unregisterReceiver(this); } catch (Exception ignored) { }
                    Uri apk = dm.getUriForDownloadedFile(id);
                    if (apk == null) {
                        Toast.makeText(c, Til.t("Yuklab bölmadi. Internetni tekşirib qayta urinib köring."), Toast.LENGTH_LONG).show();
                        return;
                    }
                    Intent o = new Intent(Intent.ACTION_VIEW);
                    o.setDataAndType(apk, "application/vnd.android.package-archive");
                    o.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    c.startActivity(o);
                }
            };
            IntentFilter f = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) a.getApplicationContext().registerReceiver(br, f, Context.RECEIVER_EXPORTED);
            else a.getApplicationContext().registerReceiver(br, f);
        } catch (Exception e) {
            // zaxira: brauzerda ochamiz
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        }
    }
}
