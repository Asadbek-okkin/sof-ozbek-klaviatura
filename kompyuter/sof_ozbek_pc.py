"""Sof Özbek — kompyuter yordamçisi (Windows).

Istalgan dasturda (VS Code, Word, Telegram, brauzer...) matnni belgilab tez tugmani bosasiz:
  Ctrl+Shift+Space  -> menyu: ✍️ Xatosiz, 🎩 Rasmiy, 😊 Muloyim, ✂️ Qisqa, 🌟 Çiroyli, 🇷🇺 RU, 🇬🇧 EN, 🔤 Yangi alifbo
  Ctrl+Shift+F      -> darhol xatolarni tuzatadi
Natija belgilangan matn örniga qöyiladi (bufer oldingi holiga qaytariladi).

Ixtiyoriy (sozlamada, boşlanğiçda ÖÇIQ - fizik klaviatura inglizça): ö ş ç ğ ni tez yoziş
  o' -> ö, g' -> ğ, s' -> ş, c' -> ç  (apostrofdan keyin), yoki Ctrl+Alt+o/s/c/g.

Server: https://inok.uz/claude-pc/klaviatura/ai  (hozircha faqat admin Telegram'iga ulangan qurilma).
Yangilanish: GitHub relizidagi "pc" tegi (SofOzbekPC.exe) - özi tekşiradi va yangilaydi.
"""
import ctypes
import ctypes.wintypes
import json
import os
import queue
import subprocess
import sys
import threading
import time
import tkinter as tk
import urllib.error
import urllib.request
import uuid
import webbrowser

import keyboard
import pystray
import win32clipboard
import win32con
from PIL import Image, ImageDraw, ImageFont

VERSIYA = "1.2.2"
ILOVA = "Sof Özbek PC"
SERVER = "https://inok.uz/claude-pc/klaviatura"
RELIZ = "https://api.github.com/repos/Asadbek-okkin/sof-ozbek-klaviatura/releases/tags/pc"
SERVER_RELIZ = "https://inok.uz/claude-pc/reliz/sof-ozbek-pc"
BOT = "SofOzbekTarjimaBot"
PAPKA = os.path.join(os.environ.get("APPDATA", os.path.expanduser("~")), "SofOzbekPC")
SOZ_FAYL = os.path.join(PAPKA, "sozlamalar.json")
os.makedirs(PAPKA, exist_ok=True)

AMALLAR = [("xatosiz", "✍️  Xatosiz qiliş"), ("rasmiy", "🎩  Rasmiy"), ("muomala", "😊  Muloyim"),
           ("qisqa", "✂️  Qisqa"), ("chiroyli", "🌟  Çiroyli"), ("ru", "🇷🇺  Rusçaga"), ("en", "🇬🇧  Inglizçaga"),
           ("ogir", "🔤  Yangi alifboga ögiriş")]


# ------------------------------------------------------------------ sozlamalar
def soz_oqi():
    s = {"q": None, "harflar": False, "avto_ishga": True, "tugma": "ctrl+shift+space", "tez": "ctrl+shift+f", "til": "avto"}
    try:
        with open(SOZ_FAYL, encoding="utf-8") as f:
            s.update(json.load(f))
    except Exception:
        pass
    if not s["q"]:
        s["q"] = "pc-" + uuid.uuid4().hex[:24]
    return s


SOZ = soz_oqi()


def soz_yoz():
    with open(SOZ_FAYL, "w", encoding="utf-8") as f:
        json.dump(SOZ, f, ensure_ascii=False, indent=1)


soz_yoz()


# ------------------------------------------------------------------ eski yozuv -> yangi alifbo (telefondagi Ogir.java bilan bir xil)
TUTUQLAR = "'ʻʼ‘’`´"
KIRILL = {"а": "a", "б": "b", "в": "v", "г": "g", "ғ": "ğ", "д": "d", "ё": "yo", "ж": "j", "з": "z", "и": "i", "й": "y",
          "к": "k", "қ": "q", "л": "l", "м": "m", "н": "n", "о": "o", "ў": "ö", "п": "p", "р": "r", "с": "s", "т": "t",
          "у": "u", "ф": "f", "х": "x", "ҳ": "h", "ч": "ç", "ш": "ş", "щ": "şç", "ъ": "ʼ", "ь": "", "э": "e", "ю": "yu",
          "я": "ya", "ы": "i"}
UNLI = set("аеёиоуўэюяАЕЁИОУЎЭЮЯ")


def kirilldan(s):
    out = []
    for i, ch in enumerate(s):
        k = ch.lower()
        katta = ch != k
        old = s[i - 1] if i else " "
        boshi = not old.isalpha()
        if k == "е":
            r = "ye" if (boshi or old in UNLI or old in "ъьЪЬ") else "e"
        elif k == "ц":
            r = "s" if boshi else "ts"
        elif k in KIRILL:
            r = KIRILL[k]
            if k == "ъ":
                katta = False
        else:
            r, katta = ch, False
        if katta and r:
            keyingi = s[i + 1] if i + 1 < len(s) else " "
            r = r.upper() if (len(r) == 1 or keyingi.isupper()) else r[0].upper() + r[1:]
        out.append(r)
    return "".join(out)


def eski_lotindan(s):
    b, n, i = [], len(s), 0
    while i < n:
        c = s[i]
        k = s[i + 1] if i + 1 < n else ""
        k2 = s[i + 2] if i + 2 < n else ""
        if k and k in TUTUQLAR and ((c in "oO" and k2.isalpha()) or c in "gG"):
            b.append({"o": "ö", "O": "Ö", "g": "ğ", "G": "Ğ"}[c]); i += 2; continue
        if c in "sS" and k in "hH" and k:
            b.append("ş" if c == "s" else "Ş"); i += 2; continue
        if c in "cC" and k in "hH" and k:
            b.append("ç" if c == "c" else "Ç"); i += 2; continue
        if c in TUTUQLAR:
            old = i > 0 and s[i - 1].isalpha()
            b.append("ʼ" if old and k.isalpha() else c); i += 1; continue
        b.append(c); i += 1
    return "".join(b)


def yangiga(s):
    if any("\u0400" <= ch <= "\u04ff" for ch in s):
        s = kirilldan(s)
    return eski_lotindan(s)


# ------------------------------------------------------------------ bufer (clipboard)
def bufer_ol():
    for _ in range(10):
        try:
            win32clipboard.OpenClipboard()
            try:
                if win32clipboard.IsClipboardFormatAvailable(win32con.CF_UNICODETEXT):
                    return win32clipboard.GetClipboardData(win32con.CF_UNICODETEXT)
                return None
            finally:
                win32clipboard.CloseClipboard()
        except Exception:
            time.sleep(0.05)
    return None


def bufer_qoy(matn):
    for _ in range(10):
        try:
            win32clipboard.OpenClipboard()
            try:
                win32clipboard.EmptyClipboard()
                if matn is not None:
                    win32clipboard.SetClipboardData(win32con.CF_UNICODETEXT, matn)
                return
            finally:
                win32clipboard.CloseClipboard()
        except Exception:
            time.sleep(0.05)


def bufer_raqami():
    return ctypes.windll.user32.GetClipboardSequenceNumber()


def ctrl_bos(harf):
    """Ctrl+<harf> ni Windows'ning o'zi orqali bosadi (virtual-key) - barcha dasturlar tushunadi."""
    u = ctypes.windll.user32
    vk = ord(harf.upper())
    u.keybd_event(0x11, 0, 0, 0)          # Ctrl bosildi
    u.keybd_event(vk, 0, 0, 0)
    time.sleep(0.02)
    u.keybd_event(vk, 0, 2, 0)            # qo'yib yuborildi
    u.keybd_event(0x11, 0, 2, 0)


# (virtual kod, skan-kod, extended) - chap va o'ng alohida: "shift" deb qo'yib yuborilsa o'ngi bosilgancha qolardi
_MOD_TUGMALAR = ((0xA2, 0x1D, 0), (0xA3, 0x1D, 1), (0xA0, 0x2A, 0), (0xA1, 0x36, 1),
                 (0xA4, 0x38, 0), (0xA5, 0x38, 1), (0x5B, 0x5B, 1), (0x5C, 0x5C, 1))


def _bosilganmi(vk):
    return bool(ctypes.windll.user32.GetAsyncKeyState(vk) & 0x8000)


def tugmalarni_qoyib_yubor(kut=1.5):
    """Odam Ctrl/Alt/Shift ni o'zi qo'yib yuborishini kutadi; ulgurmasa - bosilib turganlarini qo'yib yuboradi."""
    oxir = time.time() + kut
    while time.time() < oxir and any(_bosilganmi(vk) for vk, _, _ in _MOD_TUGMALAR):
        time.sleep(0.01)
    for vk, sk, ext in _MOD_TUGMALAR:
        if _bosilganmi(vk):
            ctypes.windll.user32.keybd_event(vk, sk, 2 | ext, 0)


def belgilangan_matn():
    """Faol dasturdagi belgilangan matnni Ctrl+C bilan oladi. Belgilanmagan bo'lsa None."""
    eski = bufer_ol()
    tugmalarni_qoyib_yubor()
    time.sleep(0.08)
    oldin = bufer_raqami()
    ctrl_bos("c")
    for _ in range(30):
        time.sleep(0.03)
        if bufer_raqami() != oldin:
            break
    if bufer_raqami() == oldin:
        return eski, None
    return eski, bufer_ol()


def joyiga_qoy(eski_bufer, matn):
    bufer_qoy(matn)
    time.sleep(0.05)
    ctrl_bos("v")
    time.sleep(0.35)
    bufer_qoy(eski_bufer)  # foydalanuvchining buferi qaytadi


# ------------------------------------------------------------------ server
def ai(amal, matn):
    b = json.dumps({"q": SOZ["q"], "v": "pc-" + VERSIYA, "a": "Windows", "amal": amal, "matn": matn,
                    "til": SOZ.get("til", "avto")}).encode("utf-8")
    r = urllib.request.Request(SERVER + "/ai", data=b, headers={"Content-Type": "application/json"}, method="POST")
    try:
        with urllib.request.urlopen(r, timeout=45) as j:
            return json.loads(j.read().decode("utf-8")).get("matn"), None
    except urllib.error.HTTPError as e:
        if e.code == 403:
            return None, "ulanmagan"
        if e.code == 429:
            return None, "Bugungi bepul çegara tugadi"
        return None, f"Server xatosi ({e.code})"
    except Exception:
        return None, "Internet yöq yoki server javob bermadi"


# ------------------------------------------------------------------ oyna / bildirishnoma (tkinter bitta oqimda)
ROOT = None
NAVBAT = []


def ui(fn):
    NAVBAT.append(fn)


def ui_tsikl():
    global ROOT
    ROOT = tk.Tk()
    ROOT.withdraw()

    def tekshir():
        while NAVBAT:
            try:
                NAVBAT.pop(0)()
            except Exception as e:
                print("ui:", e)
        ROOT.after(40, tekshir)

    tekshir()
    ROOT.mainloop()


def xabar(matn, ms=2200, rang="#202124"):
    def f():
        w = tk.Toplevel(ROOT)
        w.overrideredirect(True)
        w.attributes("-topmost", True)
        w.configure(bg=rang)
        tk.Label(w, text=matn, fg="white", bg=rang, font=("Segoe UI", 11), padx=16, pady=10, wraplength=420,
                 justify="left").pack()
        w.update_idletasks()
        sw, sh = w.winfo_screenwidth(), w.winfo_screenheight()
        w.geometry(f"+{sw - w.winfo_width() - 24}+{sh - w.winfo_height() - 72}")
        w.after(ms, w.destroy)
    ui(f)


def menyu_korsat():
    x, y = ROOT.winfo_pointerx(), ROOT.winfo_pointery()

    def f():
        m = tk.Menu(ROOT, tearoff=0, font=("Segoe UI Emoji", 11), bg="#ffffff", activebackground="#1a73e8",
                    activeforeground="white")
        for kod, nom in AMALLAR:
            m.add_command(label=nom, command=lambda k=kod: threading.Thread(target=bajar, args=(k,), daemon=True).start())
        m.add_separator()
        m.add_command(label="✕  Bekor", command=lambda: None)
        try:
            m.tk_popup(ROOT.winfo_pointerx(), ROOT.winfo_pointery())
        finally:
            m.grab_release()
    ui(f)


ishlayapti = threading.Lock()


def bajar(amal):
    if not ishlayapti.acquire(blocking=False):
        return
    try:
        time.sleep(0.15)  # menyu yopilib, fokus dasturga qaytsin
        eski, matn = belgilangan_matn()
        if not matn or not matn.strip():
            xabar("✨ Avval matnni belgilang, keyin tugmani bosing", 2500, "#b06000")
            return
        if amal == "ogir":
            yangi = yangiga(matn)
            if yangi == matn:
                xabar("✅ Matn allaqaçon yangi alifboda", 1800)
                bufer_qoy(eski)
                return
            joyiga_qoy(eski, yangi)
            xabar("✅ Yangi alifboga ögirildi", 1500, "#137333")
            return
        xabar("✨ Işlanmoqda...", 1500)
        natija, xato = ai(amal, matn)
        if xato == "ulanmagan":
            bufer_qoy(eski)
            xabar("🔗 Avval kompyuterni Telegram'ga ulang: brauzerda bot oçiladi — START ni bosing, keyin qayta urinib köring.",
                  6000, "#b06000")
            webbrowser.open(f"https://t.me/{BOT}?start=u_{SOZ['q']}")
            return
        if not natija:
            bufer_qoy(eski)
            xabar("⚠️ " + (xato or "Javob kelmadi"), 3000, "#a50e0e")
            return
        # oxiridagi qator tugashini saqlaymiz (VS Code'da butun qator belgilansa)
        if matn.endswith("\n") and not natija.endswith("\n"):
            natija += "\r\n" if matn.endswith("\r\n") else "\n"
        joyiga_qoy(eski, natija)
        xabar("✅ Tayyor", 1200, "#137333")
    finally:
        ishlayapti.release()


# ------------------------------------------------------------------ ö ş ç ğ yozish (ixtiyoriy)
HARF = {"o": "ö", "g": "ğ", "s": "ş", "c": "ç", "O": "Ö", "G": "Ğ", "S": "Ş", "C": "Ç"}
oxirgi_harf = {"h": None, "t": 0.0}
harf_ilgaklar = []
harf_tugmalar = []


def harflar_yoq(yoq):
    for h in harf_ilgaklar:
        try:
            keyboard.unhook(h)
        except Exception:
            pass
    harf_ilgaklar.clear()
    for h in harf_tugmalar:
        TEZ.uz(h)
    harf_tugmalar.clear()
    if not yoq:
        return

    def bosildi(e):
        if e.event_type != "down":
            return
        n = e.name or ""
        if len(n) == 1 and n in HARF:
            oxirgi_harf["h"], oxirgi_harf["t"] = n, time.time()
        elif n in ("'", "apostrophe") and oxirgi_harf["h"] and time.time() - oxirgi_harf["t"] < 1.2:
            h = oxirgi_harf["h"]
            oxirgi_harf["h"] = None
            # apostrof yozilib bo'lgach: harf + apostrofni o'chirib, yangi harfni yozamiz
            threading.Timer(0.02, lambda: (keyboard.send("backspace"), keyboard.send("backspace"), keyboard.write(HARF[h]))).start()
        else:
            oxirgi_harf["h"] = None

    harf_ilgaklar.append(keyboard.hook(bosildi))
    for k in "ogsc":
        try:
            harf_tugmalar.append(TEZ.ula("ctrl+alt+" + k, lambda k=k: (tugmalarni_qoyib_yubor(), keyboard.write(HARF[k]))))
        except (OSError, ValueError):
            pass  # bu birikma boshqa dasturda band


# ------------------------------------------------------------------ avtoishga tushish va yangilanish
def avto_ishga(yoq):
    import winreg
    kalit = winreg.OpenKey(winreg.HKEY_CURRENT_USER, r"Software\Microsoft\Windows\CurrentVersion\Run", 0, winreg.KEY_SET_VALUE)
    try:
        if yoq and getattr(sys, "frozen", False):
            winreg.SetValueEx(kalit, "SofOzbekPC", 0, winreg.REG_SZ, f'"{sys.executable}"')
        else:
            try:
                winreg.DeleteValue(kalit, "SofOzbekPC")
            except FileNotFoundError:
                pass
    finally:
        winreg.CloseKey(kalit)


def versiya_son(v):
    return tuple(int(x) for x in v.strip().lstrip("v").split(".") if x.isdigit())


def yangilanish(qolda=False):
    """GitHub 'pc' relizida yangi SofOzbekPC.exe bo'lsa - yuklab, o'zini almashtirib qayta ishga tushadi."""
    try:
        # avval server orqali (GitHub API ofis IP'si uchun soatiga 60 so'rov bilan cheklangan), keyin to'g'ridan-to'g'ri
        d = None
        for manba in (SERVER_RELIZ, RELIZ):
            try:
                r = urllib.request.Request(manba, headers={"User-Agent": "SofOzbekPC"})
                with urllib.request.urlopen(r, timeout=20) as j:
                    d = json.loads(j.read().decode("utf-8"))
                break
            except Exception as e:
                oxirgi_xato = e
        if d is None:
            raise oxirgi_xato
        import re
        m = re.search(r"pc-v?(\d+\.\d+\.\d+)", d.get("name", "") + " " + d.get("body", ""))
        if not m or versiya_son(m.group(1)) <= versiya_son(VERSIYA):
            if qolda:
                xabar(f"✅ Eng yangi versiya örnatilgan ({VERSIYA})", 2500)
            return
        url = next((a["browser_download_url"] for a in d.get("assets", []) if a["name"] == "SofOzbekPC.exe"), None)
        if not url or not url.startswith("https://github.com/Asadbek-okkin/sof-ozbek-klaviatura/releases/download/"):
            return
        if not getattr(sys, "frozen", False):
            xabar(f"🆕 Yangi versiya bor: {m.group(1)} (exe emas, yangilanmaydi)", 3000)
            return
        xabar(f"⬇️ Yangi versiya {m.group(1)} yuklanmoqda...", 3000)
        yangi = sys.executable + ".yangi"
        with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "SofOzbekPC"}), timeout=120) as j, \
                open(yangi, "wb") as f:
            f.write(j.read())
        if os.path.getsize(yangi) < 1_000_000:
            os.remove(yangi)
            return
        # exe ishlab turgan paytda o'zini almashtira olmaydi - kichik buyruq fayli almashtirib qayta ochadi
        bat = os.path.join(PAPKA, "yangila.bat")
        with open(bat, "w", encoding="utf-8") as f:
            f.write(f'@echo off\r\nping 127.0.0.1 -n 3 >nul\r\nmove /y "{yangi}" "{sys.executable}" >nul\r\n'
                    f'start "" "{sys.executable}"\r\ndel "%~f0"\r\n')
        subprocess.Popen(["cmd", "/c", bat], creationflags=0x08000000)
        os._exit(0)
    except Exception as e:
        if qolda:
            xabar("⚠️ Yangilanişni tekşirib bölmadi: " + str(e)[:80], 3000, "#a50e0e")


def yangilanish_tsikl():
    time.sleep(20)
    while True:
        yangilanish()
        time.sleep(6 * 3600)


# ------------------------------------------------------------------ tez tugmalar (o'zgartirsa bo'ladi)
ulangan_tugmalar = []


# Tugmalar SKAN-KOD bo'yicha: Windows'da rus/boshqa klaviatura yoqilgan bo'lsa ham
# bir xil fizik tugma ishlaydi va nomi doim lotincha (US) ko'rinadi.
_US = {}
for _kod, _qator in ((2, "1234567890-="), (16, "qwertyuiop[]"), (30, "asdfghjkl;'"), (44, "zxcvbnm,./")):
    for _i, _h in enumerate(_qator):
        _US[_kod + _i] = _h
_US.update({41: "`", 43: chr(92), 57: "space", 28: "enter", 15: "tab", 14: "backspace", 1: "esc"})
for _i in range(10):
    _US[59 + _i] = f"f{_i + 1}"
_US.update({87: "f11", 88: "f12"})
_SKAN = {v: k for k, v in _US.items()}
MODLAR = ("ctrl", "shift", "alt", "windows")
_MOD_SKAN = {29: "ctrl", 42: "shift", 54: "shift", 56: "alt", 91: "windows", 92: "windows"}


def mod_nomi(e):
    if e.scan_code in _MOD_SKAN:
        return _MOD_SKAN[e.scan_code]
    n = (e.name or "").lower()
    for m in MODLAR:
        if m in n:
            return m
    if "win" in n or "cmd" in n:
        return "windows"
    return None


_QOSH_VK = {"page up": 0x21, "page down": 0x22, "end": 0x23, "home": 0x24, "left": 0x25, "up": 0x26, "right": 0x27,
            "down": 0x28, "insert": 0x2D, "delete": 0x2E}
_MOD_BIT = {"alt": 1, "ctrl": 2, "shift": 4, "windows": 8}


def tugma_kodi(t):
    """'ctrl+alt+f' -> (modifikator bitlari, virtual kod)."""
    bit, vk = 0, 0
    for x in t.split("+"):
        if x in _MOD_BIT:
            bit |= _MOD_BIT[x]
        elif x in _QOSH_VK:
            vk = _QOSH_VK[x]
        elif x in _SKAN:
            vk = ctypes.windll.user32.MapVirtualKeyW(_SKAN[x], 1)
    if not vk or not bit:
        raise ValueError("notöğri tugma: " + t)
    return bit, vk


class TezTugmalar:
    """Tez tugmalar Windows'ning RegisterHotKey'i bilan.

    1.2.1 gacha keyboard.add_hotkey(suppress=True) edi: u har Shift/Ctrl bosişni uşlab turib qayta "bosardi",
    kompyuter sekinlaşganda Shift bosilgan holatda qotib qolardi. RegisterHotKey tugmalarni umuman uşlamaydi.
    """

    def __init__(self):
        self.amal, self.ish, self.raqam = {}, queue.Queue(), 0
        self.tayyor = threading.Event()
        threading.Thread(target=self._tsikl, daemon=True).start()
        self.tayyor.wait(5)

    def _tsikl(self):
        u, m = ctypes.windll.user32, ctypes.wintypes.MSG()
        self.oqim = ctypes.windll.kernel32.GetCurrentThreadId()
        u.PeekMessageW(ctypes.byref(m), None, 0, 0, 0)  # xabarlar navbatini yaratadi
        self.tayyor.set()
        while u.GetMessageW(ctypes.byref(m), None, 0, 0) > 0:
            if m.message == 0x0312:  # WM_HOTKEY
                fn = self.amal.get(m.wParam)
                if fn:
                    threading.Thread(target=fn, daemon=True).start()
            while not self.ish.empty():
                self.ish.get()()

    def _bajar(self, fn):
        # RegisterHotKey xabarlarni qaysi oqim ulagan bo'lsa o'shanga yuboradi - shuning uchun hammasi bitta oqimda
        natija, tugadi = [], threading.Event()
        self.ish.put(lambda: (natija.append(fn()), tugadi.set()))
        ctypes.windll.user32.PostThreadMessageW(self.oqim, 0x8000, 0, 0)
        return natija[0] if tugadi.wait(5) else False

    def ula(self, t, fn):
        bit, vk = tugma_kodi(t)
        self.raqam += 1
        n = self.raqam
        if not self._bajar(lambda: ctypes.windll.user32.RegisterHotKey(None, n, bit | 0x4000, vk)):
            raise OSError(chiroyli(t) + " boşqa dasturda band")
        self.amal[n] = fn
        return n

    def uz(self, n):
        self.amal.pop(n, None)
        self._bajar(lambda: ctypes.windll.user32.UnregisterHotKey(None, n))


TEZ = TezTugmalar()


def chiroyli(t):
    return "+".join(x.capitalize() if len(x) > 1 else x.upper() for x in t.split("+"))


def tugmalarni_uzish():
    for h in ulangan_tugmalar:
        TEZ.uz(h)
    ulangan_tugmalar.clear()


def tugmalarni_ulash():
    tugmalarni_uzish()
    for k, fn in (("tugma", menyu_korsat), ("tez", lambda: bajar("xatosiz"))):
        try:
            ulangan_tugmalar.append(TEZ.ula(SOZ[k], fn))
        except (OSError, ValueError) as e:
            xabar(f"⚠️ {e}. «Öz» belgisi → «Tez tugmalarni özgartiriş» dan boşqasini tanlang", 6000, "#a50e0e")


def tugma_yozib_ol():
    """Birikmani skan-kod bo'yicha yozib oladi. Ctrl/Alt/Win shart (Shift+harf - oddiy katta harf).
    Natija: 'ctrl+shift+f' (lotincha, US nomlar) yoki None."""
    bosilgan, modlar, asosiy = set(), set(), None
    while True:
        e = keyboard.read_event(suppress=False)
        if e.event_type == "down":
            bosilgan.add(e.scan_code)
            m = mod_nomi(e)
            if m:
                modlar.add(m)
            elif asosiy is None:
                asosiy = _US.get(e.scan_code) or (e.name or "").lower()
        else:
            bosilgan.discard(e.scan_code)
            if not bosilgan and (asosiy or modlar):
                break
    if not asosiy or not asosiy.isascii() or not (modlar & {"ctrl", "alt", "windows"}):
        return None
    return "+".join([m for m in MODLAR if m in modlar] + [asosiy])


def tugma_oynasi():
    """Tez tugmalarni o'zgartirish oynasi: «O'zgartirish» bosilgach yangi tugmalar birikmasini bosasiz."""
    def f():
        w = tk.Toplevel(ROOT)
        w.title(f"{ILOVA} — tez tugmalar")
        w.attributes("-topmost", True)
        w.resizable(False, False)
        w.configure(bg="white", padx=18, pady=14)
        tk.Label(w, text="Tez tugmalar", font=("Segoe UI", 14, "bold"), bg="white").grid(row=0, column=0, columnspan=3, sticky="w")
        tk.Label(w, text="«Özgartiriş» ni bosing, keyin yangi birikmani bosing (masalan Ctrl+Alt+K).",
                 font=("Segoe UI", 9), fg="#5f6368", bg="white").grid(row=1, column=0, columnspan=3, sticky="w", pady=(0, 10))
        qatorlar = [("tugma", "Menyu (hamma amallar)"), ("tez", "Darhol xatolarni tuzatiş")]
        yorliq = {}
        for i, (k, nom) in enumerate(qatorlar):
            tk.Label(w, text=nom, font=("Segoe UI", 11), bg="white").grid(row=2 + i, column=0, sticky="w", pady=4)
            yorliq[k] = tk.Label(w, text=chiroyli(SOZ[k]), font=("Segoe UI", 11, "bold"), fg="#1a73e8", bg="white", width=18)
            yorliq[k].grid(row=2 + i, column=1, padx=8)

            def ozgar(k=k):
                yorliq[k].config(text="… bosing", fg="#b06000")
                w.update()

                def kut():
                    tugmalarni_uzish()  # yozib olish paytida eski tugmalar ishlamasin
                    yangi = tugma_yozib_ol()
                    boshqasi = SOZ["tez" if k == "tugma" else "tugma"]
                    if yangi is None:
                        ui(lambda: yorliq[k].config(text="Ctrl, Alt yoki Win + tugma", fg="#a50e0e"))
                    elif yangi == boshqasi:
                        ui(lambda: yorliq[k].config(text="Boşqa amalda band", fg="#a50e0e"))
                    elif yangi in ("ctrl+c", "ctrl+v", "ctrl+x", "ctrl+z", "ctrl+a", "ctrl+s", "alt+f4", "alt+tab"):
                        ui(lambda: yorliq[k].config(text="Bu tizim tugmasi", fg="#a50e0e"))
                    else:
                        SOZ[k] = yangi
                        soz_yoz()
                        ui(lambda: yorliq[k].config(text=chiroyli(yangi), fg="#137333"))
                    tugmalarni_ulash()
                threading.Thread(target=kut, daemon=True).start()

            tk.Button(w, text="Özgartiriş", command=ozgar, font=("Segoe UI", 10)).grid(row=2 + i, column=2)

        def boshlangich():
            SOZ["tugma"], SOZ["tez"] = "ctrl+shift+space", "ctrl+shift+f"
            soz_yoz()
            tugmalarni_ulash()
            for k in yorliq:
                yorliq[k].config(text=chiroyli(SOZ[k]), fg="#1a73e8")

        tk.Button(w, text="Boşlang'iç", command=boshlangich, font=("Segoe UI", 10)).grid(row=5, column=0, sticky="w", pady=(12, 0))
        tk.Button(w, text="Yopiş", command=w.destroy, font=("Segoe UI", 10)).grid(row=5, column=2, sticky="e", pady=(12, 0))
        w.update_idletasks()
        w.geometry(f"+{(w.winfo_screenwidth() - w.winfo_width()) // 2}+{(w.winfo_screenheight() - w.winfo_height()) // 3}")
        w.focus_force()
    ui(f)


TILLAR = [("avto", "Avto — matnga qarab"), ("uz-lotin", "Özbekça — oddiy lotin (o' g' sh)"), ("uz", "Özbekça — yangi alifbo (ö ğ ş)"),
          ("uz-kirill", "Özbekça — kirill"), ("ru", "Русский"), ("en", "English")]


def til_tanla(kod):
    SOZ["til"] = kod
    soz_yoz()
    xabar("✅ Tuzatiş tili: " + dict(TILLAR)[kod], 2000)


# ------------------------------------------------------------------ tray (soat yonidagi belgi)
def ikonka():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([2, 2, 62, 62], 14, fill=(26, 119, 210))
    try:
        f = ImageFont.truetype("segoeuib.ttf", 30)
    except Exception:
        f = ImageFont.load_default()
    d.text((32, 30), "Öz", font=f, fill="white", anchor="mm")
    return img


def tray():
    def harf_almash(icon, item):
        SOZ["harflar"] = not SOZ["harflar"]
        soz_yoz()
        harflar_yoq(SOZ["harflar"])
        xabar("ö ş ç ğ tez yoziş: " + ("YOQILDI — o' → ö, Ctrl+Alt+o" if SOZ["harflar"] else "öçirildi"), 2500)

    def avto_almash(icon, item):
        SOZ["avto_ishga"] = not SOZ["avto_ishga"]
        soz_yoz()
        avto_ishga(SOZ["avto_ishga"])

    def yordam(icon, item):
        xabar(f"Matnni belgilang va bosing:\n• {chiroyli(SOZ['tugma'])} — menyu (xatosiz, rasmiy, qisqa, tarjima, yangi alifbo)\n"
              f"• {chiroyli(SOZ['tez'])} — darhol xatolarni tuzatiş", 7000)

    menyu = pystray.Menu(
        pystray.MenuItem(f"{ILOVA} {VERSIYA}", None, enabled=False),
        pystray.MenuItem("Tez tugmalar (yordam)", yordam),
        pystray.MenuItem("Tez tugmalarni özgartiriş...", lambda i, it: tugma_oynasi()),
        pystray.MenuItem("Tuzatiş tili", pystray.Menu(*[
            pystray.MenuItem(nom, (lambda k: lambda i, it: til_tanla(k))(kod), checked=(lambda k: lambda i: SOZ.get("til", "avto") == k)(kod),
                             radio=True) for kod, nom in TILLAR])),
        pystray.MenuItem("ö ş ç ğ tez yoziş (o' → ö)", harf_almash, checked=lambda i: SOZ["harflar"]),
        pystray.MenuItem("Windows bilan birga işga tuşsin", avto_almash, checked=lambda i: SOZ["avto_ishga"]),
        pystray.MenuItem("Telegram'ga ulaş", lambda i, it: webbrowser.open(f"https://t.me/{BOT}?start=u_{SOZ['q']}")),
        pystray.MenuItem("Yangilanişni tekşiriş", lambda i, it: threading.Thread(target=yangilanish, args=(True,), daemon=True).start()),
        pystray.MenuItem("Çiqiş", lambda i, it: (i.stop(), os._exit(0))),
    )
    pystray.Icon("SofOzbekPC", ikonka(), ILOVA, menyu).run()


def main():
    # bitta nusxa
    global _qulf
    import socket
    _qulf = socket.socket()
    try:
        _qulf.bind(("127.0.0.1", 47388))
    except OSError:
        ctypes.windll.user32.MessageBoxW(0, "Sof Özbek PC allaqaçon işlab turibdi (soat yonidagi «Öz» belgisi).", ILOVA, 0x40)
        return
    try:
        avto_ishga(SOZ["avto_ishga"])
    except Exception:
        pass
    threading.Thread(target=ui_tsikl, daemon=True).start()
    while ROOT is None:
        time.sleep(0.05)
    tugmalarni_ulash()
    harflar_yoq(SOZ["harflar"])
    threading.Thread(target=yangilanish_tsikl, daemon=True).start()
    xabar(f"✅ {ILOVA} işlayapti. Matnni belgilab {chiroyli(SOZ['tugma'])} ni bosing.", 3500)
    tray()


if __name__ == "__main__":
    main()
