"""Tez tugmalar sinovi (haqiqiy sozlamaga tegmaydi): .venv/Scripts/python -X utf8 sinov_tugmalar.py"""
import ctypes, os, tempfile, time
os.environ["APPDATA"] = tempfile.mkdtemp()
import keyboard
import sof_ozbek_pc as d

u = ctypes.windll.user32
M = {vk: (vk, sk, ext) for vk, sk, ext in d._MOD_TUGMALAR}
def bos(vk, pastga=True):
    _, sk, ext = M.get(vk, (vk, u.MapVirtualKeyW(vk, 0), 0))
    u.keybd_event(vk, sk, ext | (0 if pastga else 2), 0); time.sleep(.03)
def qotgan(): return [hex(v) for v in M if d._bosilganmi(v)]

bosildi = []
try:
    n = d.TEZ.ula("ctrl+alt+f10", lambda: (time.sleep(1.2), bosildi.append(1)))  # ataylab sekin amal
    for vk in M:
        if vk in (0x5B, 0x5C): continue  # Win yolgiz bosilsa Pusk ochiladi
        for _ in range(3):
            bos(vk); bos(0x87); bos(0x87, False); bos(vk, False)  # Shift/Ctrl/Alt + F24
            time.sleep(.05); assert not qotgan(), qotgan()
    for v in (0xA2, 0xA4): bos(v)
    bos(0x79); bos(0x79, False)
    for v in (0xA4, 0xA2): bos(v, False)
    for vk in (0xA0, 0xA1) * 3:  # amal hali ishlayotganda
        bos(vk); bos(vk, False); time.sleep(.05); assert not qotgan(), qotgan()
    time.sleep(1.4); assert bosildi == [1], bosildi
    try: d.TEZ.ula("ctrl+alt+f10", print); raise SystemExit("band tugma xato bermadi")
    except OSError as e: print("band:", e)
    d.TEZ.uz(n); d.TEZ.uz(d.TEZ.ula("ctrl+alt+f10", print))
    bos(0xA1); bos(0xA3); d.tugmalarni_qoyib_yubor(.2); time.sleep(.1); assert not qotgan(), qotgan()
    assert not keyboard._listener.listening, "global tutgiç yoqilgan"
    for t in ("ctrl+alt+space", "ctrl+alt+f"):
        try: d.TEZ.uz(d.TEZ.ula(t, print)); print(t, "bo'sh")
        except OSError as e: print(e)
    print("HAMMASI O'TDI")
finally:
    for v in M:
        if d._bosilganmi(v): bos(v, False)
