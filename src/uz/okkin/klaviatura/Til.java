package uz.okkin.klaviatura;

import android.content.Context;
import java.util.HashMap;
import java.util.Locale;

/**
 * Ilova tili: telefon tiliga qarab özbekça / русский / English (yoki sozlamada qo'lda tanlanadi).
 * Matnlar kodda özbekça yoziladi, Til.t("...") ularni joriy tilga o'giradi (lug'at pastda).
 * Bu fayl vositalar orqali yasalmaydi - qo'lda to'ldiriladi.
 */
final class Til {
    static final String KALIT = "ilova_tili"; // "" - telefon tili, "uz", "ru", "en"
    static final String[] KODLAR = {"", "uz", "ru", "en"};
    static final String[] NOMLAR = {"Avto (telefon tili)", "Özbekça", "Русский", "English"};

    private static int joriy = -1; // 0 uz, 1 ru, 2 en; -1 - hali o'qilmagan
    private static HashMap<String, String[]> lugat;

    private Til() { }

    static String tanlangan(Context c) { return Sozlamalar.sp(c).getString(KALIT, ""); }

    static void ornat(Context c) { joriy = kod(tanlangan(c)); }

    static void tanla(Context c, String k) {
        Sozlamalar.s(c, KALIT, k); // "ozgardi" ham yangilanadi - klaviatura qayta chiziladi
        joriy = kod(k);
    }

    private static int kod(String k) {
        if (k == null || k.isEmpty()) k = Locale.getDefault().getLanguage();
        if ("uz".equals(k)) return 0;
        // MDH tillari - ruscha interfeys qulayroq
        if ("ru".equals(k) || "kk".equals(k) || "ky".equals(k) || "tg".equals(k) || "be".equals(k)
                || "uk".equals(k) || "tk".equals(k) || "az".equals(k) || "hy".equals(k) || "ka".equals(k)) return 1;
        return 2;
    }

    static int joriy() {
        if (joriy < 0) joriy = kod("");
        return joriy;
    }

    static String t(String s) {
        int j = joriy();
        if (j == 0 || s == null) return s;
        if (lugat == null) {
            HashMap<String, String[]> m = new HashMap<>();
            for (String[] q : JADVAL) m.put(q[0], q);
            lugat = m;
        }
        String[] q = lugat.get(s);
        return q == null ? s : q[j];
    }

    static String[] t(String[] a) {
        String[] r = new String[a.length];
        for (int i = 0; i < a.length; i++) r[i] = t(a[i]);
        return r;
    }

    private static final String[][] JADVAL = {
            {"✕ Bekor", "✕ Отмена", "✕ Cancel"},
            {"nomini yozing", "введите название", "type a name"},
            {"topilmadi", "не найдено", "not found"},
            {"Bufer — nusxalanganlar", "Буфер — скопированное", "Clipboard — copied items"},
            {"Tozalaş", "Очистить", "Clear"},
            {"Hali hech narsa nusxalanmagan.\nMatnni nusxalasangiz, shu yerda paydo böladi.", "Пока ничего не скопировано.\nСкопированный текст появится здесь.", "Nothing copied yet.\nCopied text will appear here."},
            {"Telefonga moslaşsin", "Как в телефоне", "Match phone"},
            {"Qoronği", "Тёмная", "Dark"},
            {"Yoruğ", "Светлая", "Light"},
            {"Tungi kök", "Ночная синяя", "Night blue"},
            {"Qop-qora (AMOLED)", "Чёрная (AMOLED)", "Pitch black (AMOLED)"},
            {"Binafşa", "Фиолетовая", "Purple"},
            {"Örmon", "Лесная", "Forest"},
            {"Puşti", "Розовая", "Pink"},
            {"Qum", "Песочная", "Sand"},
            {"Okean", "Океан", "Ocean"},
            {"Neon", "Неон", "Neon"},
            {"Özbekiston", "Узбекистан", "Uzbekistan"},
            {"Standart", "Стандартный", "Default"},
            {"Yumaloq (Nunito)", "Округлый (Nunito)", "Rounded (Nunito)"},
            {"Zamonaviy (Montserrat)", "Современный (Montserrat)", "Modern (Montserrat)"},
            {"Yumşoq (Comfortaa)", "Мягкий (Comfortaa)", "Soft (Comfortaa)"},
            {"Qalin (Rubik)", "Жирный (Rubik)", "Bold (Rubik)"},
            {"Klassik (Playfair)", "Классический (Playfair)", "Classic (Playfair)"},
            {"Qölyozma (Caveat)", "Рукописный (Caveat)", "Handwritten (Caveat)"},
            {"Kod (Mono)", "Код (Mono)", "Code (Mono)"},
            {"Standart (telefon)", "Стандартный (телефон)", "Default (phone)"},
            {"Yumşoq", "Мягкий", "Soft"},
            {"Mexanik klaviatura", "Механическая клавиатура", "Mechanical keyboard"},
            {"Yozuv maşinkasi", "Печатная машинка", "Typewriter"},
            {"Pufak", "Пузырь", "Bubble"},
            {"Suv tomçisi", "Капля воды", "Water drop"},
            {"Qöng'iroq", "Колокольчик", "Bell"},
            {"🆕 Yangi versiya ", "🆕 Новая версия ", "🆕 New version "},
            {" — yaşil ⬇ tugmani bosing", " — нажмите зелёную кнопку ⬇", " — tap the green ⬇ button"},
            {"⬇ Yangi versiya yuklanmoqda...", "⬇ Загружается новая версия...", "⬇ Downloading the new version..."},
            {"✅ Belgilangan matn yangi alifboga ögirildi", "✅ Выделенный текст переведён на новый алфавит", "✅ Selected text converted to the new alphabet"},
            {"Ögiriş uçun matn yöq. Kirill yoki eski lotinda yozilgan matnni qöying.", "Нет текста для перевода в новый алфавит. Вставьте текст на кириллице или старой латинице.", "No text to convert. Paste text written in Cyrillic or old Latin."},
            {"✅ Matn allaqaçon yangi alifboda", "✅ Текст уже на новом алфавите", "✅ Text is already in the new alphabet"},
            {"✅ Matn yangi alifboga ögirildi", "✅ Текст переведён на новый алфавит", "✅ Text converted to the new alphabet"},
            {"🎤 Tarjima öçirildi - oddiy ovozli yoziş", "🎤 Перевод выключен — обычный голосовой ввод", "🎤 Translation off — plain voice typing"},
            {"🌐 Tarjima: özbekça → rusça, rusça/inglizça → özbekça", "🌐 Перевод: узбекский → русский, русский/английский → узбекский", "🌐 Translate: Uzbek → Russian, Russian/English → Uzbek"},
            {"🌐 Tarjima: istalgan tilda gapiring → rusça", "🌐 Перевод: говорите на любом языке → русский", "🌐 Translate: speak any language → Russian"},
            {"🌐 Tarjima: istalgan tilda gapiring → inglizça", "🌐 Перевод: говорите на любом языке → английский", "🌐 Translate: speak any language → English"},
            {"🌐 Tarjima: istalgan tilda gapiring → özbekça", "🌐 Перевод: говорите на любом языке → узбекский", "🌐 Translate: speak any language → Uzbek"},
            {" — endi 🎤 ni bosing", " — теперь нажмите 🎤", " — now tap 🎤"},
            {"🎤 Özbekça", "🎤 Без перевода", "🎤 No translation"},
            {"✍️ Xatosiz", "✍️ Без ошибок", "✍️ Fix errors"},
            {"🎩 Rasmiy", "🎩 Официально", "🎩 Formal"},
            {"😊 Muloyim", "😊 Вежливо", "😊 Polite"},
            {"✂️ Qisqa", "✂️ Короче", "✂️ Shorter"},
            {"🌟 Çiroyli", "🌟 Красиво", "🌟 Fancy"},
            {"✨ Avval matn yozing yoki belgilang", "✨ Сначала напишите или выделите текст", "✨ Type or select text first"},
            {"Bugungi bepul çegara tugadi (", "Бесплатный лимит на сегодня исчерпан (", "Today's free limit is used up ("},
            {" ta). Ertaga yana!", "). Завтра снова!", "). Try again tomorrow!"},
            {"AI javob bermadi, qayta urinib köring", "AI не ответил, попробуйте ещё раз", "AI didn't respond, please try again"},
            {"Internet yöq yoki server javob bermadi", "Нет интернета или сервер не ответил", "No internet or the server didn't respond"},
            {"Bo'sh javob keldi", "Пустой ответ", "Empty response"},
            {"  · bugun yana ", "  · сегодня ещё ", "  · "},
            {" ta bepul", " бесплатно", " free left today"},
            {"💬 Tekşirilmoqda...", "💬 Проверка...", "💬 Checking..."},
            {"💬 Mikrofonni oçib bölmadi", "💬 Не удалось открыть микрофон", "💬 Couldn't open the microphone"},
            {"💬 Bir marta ulang: Telegram'da START ni bosing, keyin 💬 ni qayta bosing", "💬 Подключите один раз: нажмите START в Telegram, затем снова 💬", "💬 Connect once: press START in Telegram, then tap 💬 again"},
            {"💬 Hech narsa eşitilmadi", "💬 Ничего не слышно", "💬 Nothing was heard"},
            {"📨 Tarjima yozildi, ovozli xabari botga yuborildi", "📨 Перевод вставлен, голосовое отправлено в бот", "📨 Translation inserted, voice message sent to the bot"},
            {"💬 Tarjima qilib bölmadi", "💬 Не удалось перевести", "💬 Couldn't translate"},
            {"🎤 Mikrofonni oçib bölmadi", "🎤 Не удалось открыть микрофон", "🎤 Couldn't open the microphone"},
            {"Ovozni tanib bölmadi: internetni tekşiring", "Не удалось распознать голос: проверьте интернет", "Couldn't recognize voice: check your internet"},
            {"🗑 Ovoz bekor qilindi", "🗑 Запись отменена", "🗑 Recording cancelled"},
            {"🎨 Klaviatura körinişi", "🎨 Вид клавиатуры", "🎨 Keyboard look"},
            {"Boşlang'iç", "Сбросить", "Reset"},
            {"Tayyor mavzular", "Готовые темы", "Themes"},
            {"Ranglar", "Цвета", "Colors"},
            {"Klaviatura foni", "Фон клавиатуры", "Keyboard background"},
            {"Harf tugmalari", "Клавиши букв", "Letter keys"},
            {"Maxsus tugmalar (⇧ ⌫ 123)", "Служебные клавиши (⇧ ⌫ 123)", "Function keys (⇧ ⌫ 123)"},
            {"Harflar rangi", "Цвет букв", "Letter color"},
            {"Ajratilgan rang (↵ va belgilar)", "Акцентный цвет (↵ и символы)", "Accent color (↵ and symbols)"},
            {"Şrift", "Шрифт", "Font"},
            {"Qalin harflar", "Жирные буквы", "Bold letters"},
            {"Harf kattaligi", "Размер букв", "Letter size"},
            {"Tugma şakli", "Форма клавиш", "Key shape"},
            {"Burçak yumaloqligi", "Скругление углов", "Corner roundness"},
            {"Tugmalar orasidagi masofa", "Расстояние между клавишами", "Key spacing"},
            {"Tugma soyasi", "Тень клавиш", "Key shadow"},
            {"Tugmalar balandligi", "Высота клавиш", "Key height"},
            {"Kiçik", "Маленькая", "Small"},
            {"Oddiy", "Обычная", "Normal"},
            {"Katta", "Большая", "Large"},
            {"Fon rasmi", "Фоновое изображение", "Background image"},
            {"🖼 Rasm tanlaş", "🖼 Выбрать фото", "🖼 Choose photo"},
            {"Fon rasmini tanlang", "Выберите фоновое изображение", "Choose a background image"},
            {"✕ Olib taşlaş", "✕ Убрать", "✕ Remove"},
            {"Tugmalar ko'rinişi (fon rasmi bilan)", "Видимость клавиш (с фоном)", "Key opacity (with background)"},
            {"Hamma köriniş sozlamalari boşlang'iç holatga qaytsinmi?", "Сбросить все настройки вида?", "Reset all look settings?"},
            {"Ha", "Да", "Yes"},
            {"Yöq", "Нет", "No"},
            {"Rasmni oçib bölmadi", "Не удалось открыть изображение", "Couldn't open the image"},
            {"yoki rang kodi, masalan #1E88E5", "или код цвета, например #1E88E5", "or a color code, e.g. #1E88E5"},
            {"Kod bilan qöyiş", "Задать кодом", "Set by code"},
            {"Rang kodi notöğri", "Неверный код цвета", "Invalid color code"},
            {"Mavzudagi rang", "Цвет темы", "Theme color"},
            {"Bekor", "Отмена", "Cancel"},
            {"🎤 Gapiring...", "🎤 Говорите...", "🎤 Speak..."},
            {"⏳ Tanilmoqda...", "⏳ Распознаю...", "⏳ Recognizing..."},
            {"Hech narsa eşitilmadi", "Ничего не слышно", "Nothing was heard"},
            {"Internet yöq — ovozni tanib bölmadi", "Нет интернета — голос не распознан", "No internet — couldn't recognize voice"},
            {"Mikrofonga ruxsat kerak", "Нужен доступ к микрофону", "Microphone permission needed"},
            {"Ovoz xizmati band, qayta urinib köring", "Голосовой сервис занят, попробуйте ещё раз", "Voice service is busy, please try again"},
            {"Ovozni tanib bölmadi (", "Не удалось распознать голос (", "Couldn't recognize voice ("},
            {"Eşitilmoqda", "Слушаю", "Listening"},
            {"Gapiring", "Говорите", "Speak"},
            {"  · yuboriş — bosing", "  · отправить — нажмите", "  · tap to send"},
            {"⏳ Tarjima qilinmoqda...", "⏳ Перевожу...", "⏳ Translating..."},
            {"⏳ Yozilmoqda...", "⏳ Распознаю текст...", "⏳ Transcribing..."},
            {"Ovozni yozib bölmadi", "Не удалось записать голос", "Couldn't record voice"},
            {"Ruxsat berildi. Endi 🎤 ni yana bosing.", "Доступ получен. Теперь снова нажмите 🎤.", "Permission granted. Now tap 🎤 again."},
            {"Ovozli yoziş uçun mikrofonga ruxsat kerak.", "Для голосового ввода нужен доступ к микрофону.", "Voice typing needs microphone permission."},
            {"⇤ Boş", "⇤ Начало", "⇤ Start"},
            {"Oxir ⇥", "Конец ⇥", "End ⇥"},
            {"Hammasi", "Всё", "All"},
            {"Belgilaş", "Выделить", "Select"},
            {"Nusxa", "Копировать", "Copy"},
            {"Kesiş", "Вырезать", "Cut"},
            {"Qöyiş", "Вставить", "Paste"},
            {"Sof Özbek klaviatura: yangi versiya ", "Sof Özbek klaviatura: новая версия ", "Sof Özbek keyboard: new version "},
            {"Bosing - yangilaş (bir marta bosiş yetarli)", "Нажмите — обновить (достаточно одного нажатия)", "Tap to update (one tap is enough)"},
            {"Yangi versiya", "Новая версия", "New version"},
            {"Yangilanish manzili ishonçsiz — bekor qilindi", "Ненадёжный адрес обновления — отменено", "Untrusted update address — cancelled"},
            {"Bir marta ruxsat kerak", "Нужно разрешение (один раз)", "One-time permission needed"},
            {"Davom etiş", "Продолжить", "Continue"},
            {"Keyinroq", "Позже", "Later"},
            {"Yuklanmoqda...", "Загрузка...", "Downloading..."},
            {"Yuklab bölmadi. Internetni tekşirib qayta urinib köring.", "Не удалось загрузить. Проверьте интернет и попробуйте снова.", "Download failed. Check your internet and try again."},
            {"Yangi lotin alifbosi uçun • v", "Для нового узбекского латинского алфавита • v", "For the new Uzbek Latin alphabet • v"},
            {"Bosing — yuklab olinadi va örnatiladi", "Нажмите — скачается и установится", "Tap — it will download and install"},
            {"1. Klaviaturani yoqiş", "1. Включите клавиатуру", "1. Enable the keyboard"},
            {"2. Asosiy klaviatura qiliş", "2. Сделайте её основной", "2. Make it the default"},
            {"📹 Qanday işlatiladi — qisqa video (1:43)", "📹 Как пользоваться — короткое видео (1:43)", "📹 How to use — short video (1:43)"},
            {"Örnatiş, yangi harflar, söz takliflari, ovoz, ögiriş va fişkalar", "Установка, новые буквы, подсказки, голос, конвертация и фишки", "Setup, new letters, suggestions, voice, conversion and tricks"},
            {"3. Sinab köring", "3. Попробуйте", "3. Try it"},
            {"Bu yerga yozing...", "Напишите здесь...", "Type here..."},
            {"💬 Fikr yoki taklif yuboriş", "💬 Отправить отзыв или идею", "💬 Send feedback or an idea"},
            {"Nima yoqdi, nima yetişmayapti — yozing. Keyingi versiyalar şu fikrlar asosida çiqadi.", "Что понравилось, чего не хватает — напишите. Следующие версии выходят по вашим отзывам.", "What you like, what's missing — tell us. Next versions are built on this feedback."},
            {"✈️ Adminga Telegramda yoziş", "✈️ Написать админу в Telegram", "✈️ Message the admin on Telegram"},
            {"Savol, taklif yoki muammo bölsa — töğridan-töğri yozing", "Вопрос, идея или проблема — пишите напрямую", "Questions, ideas or problems — write directly"},
            {"Sozlamalar", "Настройки", "Settings"},
            {"Mavzu, ranglar, şrift, harf kattaligi, tugma şakli va fon rasmi — jonli körib turib", "Тема, цвета, шрифт, размер букв, форма клавиш и фон — с живым просмотром", "Theme, colors, font, letter size, key shape and background — with live preview"},
            {"Tebraniş", "Вибрация", "Vibration"},
            {"Yengil", "Слабая", "Light"},
            {"Kuçli", "Сильная", "Strong"},
            {"Tugma tovuşi", "Звук клавиш", "Key sound"},
            {"Tovuş turi", "Тип звука", "Sound type"},
            {"Raqamlar qatori", "Ряд цифр", "Number row"},
            {"Harflar ustida 1…0 qatori", "Ряд 1…0 над буквами", "1…0 row above the letters"},
            {"Söz takliflari", "Подсказки слов", "Word suggestions"},
            {"Yozayotganda tepada 3 ta söz", "3 слова сверху при наборе", "3 words on top while typing"},
            {"Avtomatik tuzatiş", "Автоисправление", "Autocorrect"},
            {"Böşliq bosilganda xatoni tuzatadi (⌫ — qaytariş)", "Исправляет ошибку при пробеле (⌫ — отменить)", "Fixes typos on space (⌫ — undo)"},
            {"Gap boşida katta harf", "Заглавная в начале предложения", "Auto-capitalize sentences"},
            {"Ikki marta böşliq — nuqta", "Двойной пробел — точка", "Double space — period"},
            {"🌐 bilan ötiş", "переключение через 🌐", "switch with 🌐"},
            {"Luğatni boyitişga yordam", "Помощь словарю", "Help improve the dictionary"},
            {"Örganilgan sözlarni öçiriş", "Удалить выученные слова", "Delete learned words"},
            {"Klaviatura siz yozganlardan örgangan sözlar öçirilsinmi?", "Удалить слова, которые клавиатура выучила из вашего набора?", "Delete the words the keyboard learned from your typing?"},
            {"Öçiriş", "Удалить", "Delete"},
            {"Öçirildi", "Удалено", "Deleted"},
            {"Ö  Ş  Ç  Ğ  —  yangi alifboda yozing", "Ö  Ş  Ç  Ğ  —  пишите на новом алфавите", "Ö  Ş  Ç  Ğ  —  write in the new alphabet"},
            {"Tayyor! Endi istalgan joyda yangi alifboda yozing 🎉", "Готово! Теперь пишите на новом алфавите где угодно 🎉", "Done! Now type in the new alphabet anywhere 🎉"},
            {"Sizda eng yangi versiya örnatilgan ✅", "У вас установлена последняя версия ✅", "You have the latest version ✅"},
            {"🆕 Yangi versiya: ", "🆕 Новая версия: ", "🆕 New version: "},
            {"✅ Yoqilgan", "✅ Включена", "✅ Enabled"},
            {"Bosing va ro'yxatda «Sof Özbek» ni yoqing", "Нажмите и включите «Sof Özbek» в списке", "Tap and turn on «Sof Özbek» in the list"},
            {"✅ Tanlangan — tayyor!", "✅ Выбрана — готово!", "✅ Selected — all set!"},
            {"Bosing va «Sof Özbek» ni tanlang", "Нажмите и выберите «Sof Özbek»", "Tap and choose «Sof Özbek»"},
            {"Telegram oçilmoqda...", "Открываю Telegram...", "Opening Telegram..."},
            {"Telegram topilmadi: @", "Telegram не найден: @", "Telegram not found: @"},
            {"✅ Skrinşot qöşildi (", "✅ Скриншот добавлен (", "✅ Screenshot added ("},
            {"Fikringiz...", "Ваш отзыв...", "Your feedback..."},
            {"📷 Skrinşot qöşiş", "📷 Добавить скриншот", "📷 Add screenshot"},
            {"Skrinşotni tanlang", "Выберите скриншот", "Choose a screenshot"},
            {"✈️ Yoki adminga Telegramda yozing", "✈️ Или напишите админу в Telegram", "✈️ Or message the admin on Telegram"},
            {"Fikr yoki taklif", "Отзыв или идея", "Feedback or idea"},
            {"Yuboriş", "Отправить", "Send"},
            {"Rahmat! Fikringiz yuborildi 🙏", "Спасибо! Отзыв отправлен 🙏", "Thanks! Your feedback was sent 🙏"},
            {"Yuborib bölmadi. Internetni tekşirib qayta urinib köring.", "Не удалось отправить. Проверьте интернет и попробуйте снова.", "Couldn't send. Check your internet and try again."},
            {"Ilova tili", "Язык приложения", "App language"},
            {"Avto (telefon tili)", "Авто (язык телефона)", "Auto (phone language)"},
            {"Ö Ş Ç Ğ harflari alohida tugmada, söz takliflari va tuzatiş, "
                + "ovozli yoziş, eski yozuvni yangisiga ögiriş, bufer, smayliklar. "
                + "Klaviaturada yozgan matningiz hech qayerga yuborilmaydi. Internet faqat: yangi versiyani tekşiriş, "
                + "🎤 ovozli yoziş va 🌐/💬 tarjima (ovoz tanib, tarjima qilinadi va saqlanmaydi), hamda «Luğatni boyitişga "
                + "yordam» yoqilgan bölsa — luğatda yöq alohida sözlar (gap emas) uçun işlatiladi.",
                    "Отдельные клавиши Ö Ş Ç Ğ, подсказки слов и автоисправление, голосовой ввод, перевод старой записи в новый алфавит, буфер, смайлики. Набранный вами текст никуда не отправляется. Интернет нужен только для: проверки новой версии, 🎤 голосового ввода и 🌐/💬 перевода (голос распознаётся, переводится и не сохраняется), а также при включённой «Помощи словарю» — для отдельных слов, которых нет в словаре (не предложений).",
                    "Separate Ö Ş Ç Ğ keys, word suggestions and autocorrect, voice typing, old-script to new-alphabet conversion, clipboard, emoji. What you type is never sent anywhere. Internet is used only for: checking for updates, 🎤 voice typing and 🌐/💬 translation (voice is recognized, translated and not stored), and, if «Help improve the dictionary» is on, single words missing from the dictionary (never sentences)."},
            {"Luğatda yöq, siz köp yozgan alohida sözlar anonim yuboriladi. Gap, parol va "
                        + "şaxsiy matn hech qaçon yuborilmaydi. Kamida 3 kişi yozgan söz hammaning luğatiga qöşiladi.",
                    "Отдельные слова, которых нет в словаре и которые вы часто пишете, отправляются анонимно. Предложения, пароли и личный текст не отправляются никогда. Слово, написанное минимум 3 людьми, добавляется в общий словарь.",
                    "Single words missing from the dictionary that you type often are sent anonymously. Sentences, passwords and personal text are never sent. A word typed by at least 3 people joins everyone\'s dictionary."},
            {"Maslahatlar\n"
                        + "• Tepadagi satr: 📋 bufer, o→ö eski matnni yangi alifboga ögiriş, "
                        + "🎨 mavzu, ⚙ sozlamalar, 🎤 ovozli yoziş (bosib turing — tarjima tili: UZ⇄RU, →RU, →EN, →UZ)\n"
                        + "• Avtomatik tuzatişdan keyin ⌫ bossangiz — yozganingiz qaytadi\n"
                        + "• ☺ — smayliklar; bosib tursangiz vergul va tutuq ʼ\n"
                        + "• . bosib tursangiz: , ? ! ʼ ' \" : ;\n"
                        + "• Böşliqni çapga-öngga surib — kursor yuradi\n"
                        + "• Böşliqni bosib tursangiz — boşqa klaviaturani tanlaş\n"
                        + "• Ikki marta böşliq — nuqta\n"
                        + "• ⇧ ni ikki marta tez bossangiz — doimiy katta harf\n"
                        + "• Telefon yoruğ yoki qoronği mavzusiga moslaşadi",
                    "Советы\n• Верхняя строка: 📋 буфер, o→ö перевод старого текста на новый алфавит, 🎨 тема, ⚙ настройки, 🎤 голосовой ввод (удерживайте — язык перевода: UZ⇄RU, →RU, →EN, →UZ)\n• После автоисправления нажмите ⌫ — вернётся написанное\n• ☺ — смайлики; удерживайте — запятая и знак ʼ\n• Удерживайте . : , ? ! ʼ \' \" : ;\n• Проведите по пробелу влево-вправо — курсор двигается\n• Удерживайте пробел — выбор другой клавиатуры\n• Двойной пробел — точка\n• Дважды быстро ⇧ — постоянные заглавные\n• Подстраивается под светлую или тёмную тему телефона",
                    "Tips\n• Top row: 📋 clipboard, o→ö convert old text to the new alphabet, 🎨 theme, ⚙ settings, 🎤 voice typing (hold — translation language: UZ⇄RU, →RU, →EN, →UZ)\n• Press ⌫ right after an autocorrect to get your word back\n• ☺ — emoji; hold for comma and the ʼ sign\n• Hold . for: , ? ! ʼ \' \" : ;\n• Slide along the space bar to move the cursor\n• Hold the space bar to pick another keyboard\n• Double space — period\n• Tap ⇧ twice quickly for caps lock\n• Follows the phone\'s light or dark theme"},
            {"Yangi versiyani örnatiş uçun Android ruxsat söraydi.\n\n"
                            + "Keyingi oynada «Sof Özbek klaviatura» ustidagi «Bu manbadan ruxsat berilsin» "
                            + "tugmasini yoqing, keyin ortga qayting — örnatiş özi davom etadi.",
                    "Для установки новой версии Android запросит разрешение.\n\nВ следующем окне включите «Разрешить из этого источника» для «Sof Özbek klaviatura», затем вернитесь назад — установка продолжится сама.",
                    "Android will ask for permission to install the new version.\n\nOn the next screen turn on «Allow from this source» for «Sof Özbek klaviatura», then come back — the installation will continue by itself."},
    };
}
