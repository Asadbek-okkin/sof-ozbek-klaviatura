"""Klaviatura shriftlari: o'zgaruvchan (variable) Google Fonts'dan statik, kichraytirilgan TTF.

Ishlatish: python shrift_yasash.py <manba_papka> <assets/shriftlar>
Faqat lotin + lotin-kengaytma + raqam/belgi qoldiriladi (Ö Ş Ç Ğ ʼ ham). Barcha shriftlar OFL litsenziyasida.
"""
import os
import sys

from fontTools.subset import Options, Subsetter
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

SHRIFTLAR = {  # fayl nomi: (manba, qalinlik)
    "nunito.ttf": ("Nunito[wght].ttf", 600),
    "montserrat.ttf": ("Montserrat[wght].ttf", 500),
    "comfortaa.ttf": ("Comfortaa[wght].ttf", 600),
    "caveat.ttf": ("Caveat[wght].ttf", 600),
    "mono.ttf": ("JetBrainsMono[wght].ttf", 500),
    "playfair.ttf": ("PlayfairDisplay[wght].ttf", 500),
    "rubik.ttf": ("Rubik[wght].ttf", 600),
}
BELGILAR = (list(range(0x20, 0x7F)) + list(range(0xA0, 0x180)) + [0x2BB, 0x2BC, 0x2018, 0x2019, 0x201C, 0x201D,
            0x2026, 0x2013, 0x2014, 0x2022, 0x20AC, 0x20BD, 0x2116])


def main():
    manba, chiqish = sys.argv[1], sys.argv[2]
    os.makedirs(chiqish, exist_ok=True)
    for nom, (fayl, w) in SHRIFTLAR.items():
        f = TTFont(os.path.join(manba, fayl))
        if "fvar" in f:
            f = instantiateVariableFont(f, {a.axisTag: (w if a.axisTag == "wght" else a.defaultValue)
                                            for a in f["fvar"].axes})
        o = Options()
        o.layout_features = ["*"]
        o.name_IDs = ["*"]
        o.notdef_outline = True
        s = Subsetter(o)
        s.populate(unicodes=BELGILAR)
        s.subset(f)
        cmap = f.getBestCmap()
        yoq = [hex(u) for u in (0xD6, 0xF6, 0x15E, 0x15F, 0xC7, 0xE7, 0x11E, 0x11F, 0x2BC) if u not in cmap]
        yol = os.path.join(chiqish, nom)
        f.save(yol)
        print(nom, os.path.getsize(yol) // 1024, "KB", "yo'q:" if yoq else "", *yoq)


if __name__ == "__main__":
    main()
