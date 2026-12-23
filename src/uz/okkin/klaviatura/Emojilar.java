package uz.okkin.klaviatura;

/** Smayliklar toifalari. 0-toifa - oxirgi ishlatilganlar (bo'sh, dastur to'ldiradi). */
final class Emojilar {
    /** Qidiruv: "so'zlar | smayliklar". So'z boshidan yozilsa topiladi (özbekça va inglizça). */
    static final String[] KALIT = {
            "kul kulgi kulmoq xursand quvnoq smile happy laugh | 😀 😃 😄 😁 😆 😅 😂 🤣 😊 🙂",
            "yiğla yiğlamoq xafa ğamgin qayğu cry sad | 😢 😭 😞 😔 😟 🥺 😿 💔",
            "jahl jahldor ğazab aççiq angry | 😠 😡 🤬 👿 💢",
            "sevgi sevaman yurak muhabbat love heart | ❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💕 💖 💗 💘 💝 😍 🥰 😘",
            "öpiş öp kiss | 😘 😗 😚 😙 💋",
            "hayron ajablan voy surprise wow | 😮 😯 😲 😳 🤯 😱",
            "qöl like zör yaxşi ok yes | 👍 👌 ✌️ 🤞 👏 🙌",
            "yomon yöq dislike no | 👎 🙅 ❌ 🚫",
            "rahmat duo iltimos thanks pray | 🙏 🤲",
            "salom xayr wave hello | 👋 🤝",
            "kuç sport muskul strong | 💪 🏋️ 🤸 ⚽ 🏀",
            "olov issiq zör fire hot | 🔥 🥵 ☀️",
            "sovuq qor qiş cold snow winter | 🥶 ❄️ ☃️ ⛄",
            "bayram tabrik tuğilgan kun party birthday | 🎉 🎊 🎂 🎁 🎈 🥳",
            "gul gullar flower | 🌹 🌷 🌸 🌺 🌻 🌼 💐",
            "quyoş havo ob-havo sun weather | ☀️ 🌤 ⛅ ☁️ 🌧 ⛈ 🌈",
            "oy kecha tun yulduz moon night star | 🌙 🌛 ⭐ 🌟 ✨ 🌃",
            "yuldiz star | ⭐ 🌟 ✨ 💫",
            "mushuk cat | 🐱 😺 😸 😻 🐈",
            "it kuçuk dog | 🐶 🐕 🐩",
            "hayvon animal | 🐶 🐱 🐭 🐰 🦊 🐻 🐼 🐯 🦁 🐮 🐷 🐸 🐵 🐔",
            "ovqat taom yegulik food eat | 🍽 🍕 🍔 🍟 🌭 🍗 🍖 🍛 🍜 🥗",
            "non bread | 🍞 🥖 🫓",
            "osh palov plov rice | 🍛 🍚",
            "çoy kofe içimlik tea coffee drink | ☕ 🍵 🧃 🥤",
            "meva olma uzum tarvuz fruit | 🍎 🍏 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑",
            "şirinlik tort konfet sweet cake | 🍰 🎂 🧁 🍫 🍬 🍭 🍩 🍪",
            "maşina avtomobil yöl car | 🚗 🚕 🚙 🚌 🚓 🚑 🚒 🏎",
            "samolyot uçoq sayohat plane travel | ✈️ 🛫 🛬 🧳 🌍",
            "uy oila home house family | 🏠 🏡 👪 👨‍👩‍👧‍👦",
            "masjid namoz islom mosque | 🕌 🕋 📿 🤲",
            "pul dollar som money | 💰 💵 💸 💳 🤑",
            "telefon qōng'iroq phone call | 📱 ☎️ 📞",
            "kompyuter iş computer work | 💻 🖥 ⌨️ 🖱",
            "kitob öqiş maktab book school | 📚 📖 ✏️ 🎒 🏫",
            "musiqa qöşiq music song | 🎵 🎶 🎤 🎧 🎸 🎹",
            "uyqu uxla charçoq sleep tired | 😴 💤 🥱 🛌",
            "kasal dori sick | 🤒 🤕 🤧 😷 💊",
            "kelişdik tayyor ok done check | ✅ ✔️ 👌 💯",
            "savol nima question | ❓ ❔ 🤔",
            "fikr ōyla think | 🤔 💭 🧐",
            "sir jim secret quiet | 🤫 🤐 🙊",
            "uyalaman uyat shy | 😊 🙈 ☺️",
            "aqlli zör ko'zoynak cool | 😎 🤓 🧠",
            "bola bolalar baby kid | 👶 🧒 👦 👧",
            "erkak ayol odam man woman | 👨 👩 🧑 👴 👵",
            "bayroq özbekiston uzbekistan flag | 🇺🇿 🏳️ 🏁 🚩",
            "vaqt soat time clock | ⏰ ⌚ ⏳ 🕐",
            "ogohlantiriş diqqat warning | ⚠️ ❗ ‼️ 🚨",
            "omad baxt luck | 🍀 🤞 🌈",
            "kuldirgi masxara clown funny | 🤪 😜 😝 🤡",
            "ölim qörqinçli skull scary | 💀 👻 😨 😰",
            "qōl yoziş write | ✍️ 📝 🖊",
            "sovğa gift | 🎁 🎀",
    };

    /** Qidiruv natijasi (takrorlanmasdan, ko'pi bilan n ta). */
    static java.util.List<String> izla(String sorov, int n) {
        java.util.LinkedHashSet<String> r = new java.util.LinkedHashSet<>();
        String q = sorov.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty()) return new java.util.ArrayList<>(r);
        for (String k : KALIT) {
            int c = k.indexOf('|');
            boolean mos = false;
            for (String w : k.substring(0, c).trim().split(" ")) if (w.startsWith(q)) { mos = true; break; }
            if (!mos) continue;
            for (String e : k.substring(c + 1).trim().split(" ")) if (!e.isEmpty()) r.add(e);
            if (r.size() >= n) break;
        }
        java.util.List<String> l = new java.util.ArrayList<>(r);
        return l.size() > n ? l.subList(0, n) : l;
    }

    static final String[] BELGI = {
            "🕘", "😀", "👍", "❤️", "🐱", "🍎", "⚽", "🚗", "💡", "🔣", "🇺🇿"
    };

    static final String[] ROYXAT = {
            "",
            // yuzlar
            "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 ☺️ 😚 😙 🥲 😋 😛 😜 🤪 😝 🤑 "
                    + "🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 "
                    + "🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 "
                    + "😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👹 👺 👻 👽 🤖 😺 😸 😹 😻 "
                    + "😼 😽 🙀 😿 😾 🙈 🙉 🙊",
            // qo'llar va odamlar
            "👋 🤚 🖐️ ✋ 🖖 👌 🤌 🤏 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 🖕 👇 ☝️ 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 "
                    + "👐 🤲 🤝 🙏 ✍️ 💅 🤳 💪 🦾 🦵 🦶 👂 👃 🧠 👀 👁️ 👅 👄 💋 👶 🧒 👦 👧 🧑 👱 👨 "
                    + "🧔 👩 🧓 👴 👵 🙍 🙎 🙅 🙆 💁 🙋 🧏 🙇 🤦 🤷 👮 💂 👷 🤴 👸 👳 👲 🧕 🤵 👰 🤰 "
                    + "🤱 👼 🎅 🤶 🦸 🦹 🧙 🧚 💆 💇 🚶 🧍 🧎 🏃 💃 🕺 👯 🧘 🛀 🛌 👭 👫 👬 💏 💑 👪",
            // yuraklar
            "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ♥️ 💌 💋 🌹 🥀 💐 🌷 🌸 "
                    + "💯 💢 💥 💫 💦 💨 🕳️ 💬 💭 💤 ✨ 🔥 ⭐ 🌟 🎉 🎊 🎁 🎈",
            // hayvonlar va tabiat
            "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐽 🐸 🐵 🐔 🐧 🐦 🐤 🐣 🦆 🦅 🦉 🦇 🐺 🐗 🐴 "
                    + "🦄 🐝 🐛 🦋 🐌 🐞 🐜 🕷️ 🦂 🐢 🐍 🦎 🐙 🦑 🦐 🦀 🐡 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐅 🐆 "
                    + "🦓 🦍 🐘 🦛 🦏 🐪 🐫 🦒 🦘 🐃 🐂 🐄 🐎 🐖 🐏 🐑 🦙 🐐 🦌 🐕 🐩 🐈 🐓 🦃 🕊️ 🐇 🐁 "
                    + "🌵 🎄 🌲 🌳 🌴 🌱 🌿 ☘️ 🍀 🍃 🍂 🍁 🍄 🌾 💐 🌷 🌹 🌺 🌸 🌼 🌻 🌞 🌝 🌚 🌙 ⭐ "
                    + "☀️ ⛅ ☁️ 🌧️ ⛈️ 🌩️ ❄️ ☃️ ⛄ 🌬️ 🌈 ☔ 💧 🌊",
            // ovqat
            "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍈 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🍆 🥑 🥦 🥬 🥒 🌶️ 🌽 🥕 🧄 🧅 "
                    + "🥔 🍠 🥐 🥯 🍞 🥖 🥨 🧀 🥚 🍳 🥞 🧇 🥓 🥩 🍗 🍖 🌭 🍔 🍟 🍕 🥪 🥙 🧆 🌮 🌯 🥗 "
                    + "🥘 🍝 🍜 🍲 🍛 🍣 🍱 🥟 🍤 🍙 🍚 🍘 🍥 🥠 🍢 🍡 🍧 🍨 🍦 🥧 🧁 🍰 🎂 🍮 🍭 🍬 "
                    + "🍫 🍿 🍩 🍪 🌰 🥜 🍯 🥛 ☕ 🍵 🧃 🥤 🧋 🍶 🍺 🍷 🥂 🧊 🍽️ 🥄 🍴",
            // sport va o'yin
            "⚽ 🏀 🏈 ⚾ 🥎 🎾 🏐 🏉 🥏 🎱 🏓 🏸 🏒 🏑 🥍 🏏 🥅 ⛳ 🏹 🎣 🥊 🥋 🎽 🛹 ⛸️ 🎿 🏂 "
                    + "🏋️ 🤼 🤸 ⛹️ 🤺 🤾 🏌️ 🏇 🧘 🏄 🏊 🤽 🚣 🧗 🚴 🚵 🏆 🥇 🥈 🥉 🏅 🎖️ 🎗️ 🎫 🎟️ "
                    + "🎪 🎭 🎨 🎬 🎤 🎧 🎼 🎹 🥁 🎷 🎺 🎸 🎻 🎲 ♟️ 🎯 🎳 🎮 🎰 🧩",
            // transport va joylar
            "🚗 🚕 🚙 🚌 🚎 🏎️ 🚓 🚑 🚒 🚐 🛻 🚚 🚛 🚜 🛵 🏍️ 🚲 🛴 🚨 🚔 🚍 🚘 🚖 🚡 🚠 🚟 🚃 "
                    + "🚋 🚝 🚄 🚅 🚈 🚂 🚆 🚇 🚊 🚉 ✈️ 🛫 🛬 💺 🚀 🛸 🚁 ⛵ 🚤 🛳️ ⛴️ 🚢 ⚓ ⛽ 🚧 🚦 "
                    + "🗺️ 🗿 🗽 🗼 🏰 🏯 🏟️ 🎡 🎢 🎠 ⛲ 🏖️ 🏝️ 🏜️ 🌋 ⛰️ 🏔️ 🗻 🏕️ 🏠 🏡 🏘️ 🏗️ 🏭 "
                    + "🏢 🏬 🏣 🏥 🏦 🏨 🏪 🏫 🏩 💒 🏛️ ⛪ 🕌 🕍 🕋 ⛩️ 🌅 🌄 🌠 🎇 🎆 🌇 🌆 🏙️ 🌃 🌌 🌉",
            // buyumlar
            "⌚ 📱 💻 ⌨️ 🖥️ 🖨️ 🖱️ 💽 💾 💿 📀 📷 📸 📹 🎥 📞 ☎️ 📺 📻 🎙️ ⏰ ⏳ ⌛ 📡 🔋 🔌 💡 "
                    + "🔦 🕯️ 🧯 💸 💵 💴 💶 💷 💰 💳 💎 ⚖️ 🔧 🔨 ⚒️ 🛠️ ⛏️ 🔩 ⚙️ 🧱 ⛓️ 🧲 🔫 💣 🔪 "
                    + "🗡️ ⚔️ 🛡️ 🔮 📿 💈 🔭 🔬 💊 💉 🩸 🧬 🌡️ 🧹 🧺 🧻 🚽 🚿 🛁 🔑 🗝️ 🚪 🛋️ 🛏️ 🧸 "
                    + "🖼️ 🛍️ 🛒 🎁 🎈 ✉️ 📩 📨 📧 📦 📫 📮 📜 📃 📄 📑 📊 📈 📉 📆 📅 🗓️ 📋 📁 📂 "
                    + "📰 📓 📔 📒 📕 📗 📘 📙 📚 📖 🔖 🔗 📎 📐 📏 📌 📍 ✂️ 🖊️ 🖋️ ✒️ 🖌️ 🖍️ 📝 ✏️ "
                    + "🔍 🔎 🔏 🔐 🔒 🔓",
            // belgilar
            "✅ ☑️ ✔️ ❌ ❎ ➕ ➖ ➗ ✖️ ♾️ ‼️ ⁉️ ❓ ❔ ❕ ❗ 〰️ ⚠️ 🚫 ⛔ 📛 🔞 📵 🚭 ♻️ 🔰 ⭕ "
                    + "🆗 🆕 🆓 🆒 🆙 🆘 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🟤 🔺 🔻 🔸 🔹 🔶 🔷 ▶️ ⏸️ ⏹️ ⏺️ ⏭️ ⏮️ "
                    + "⏩ ⏪ 🔀 🔁 🔂 ◀️ 🔼 🔽 ⬆️ ⬇️ ⬅️ ➡️ ↗️ ↘️ ↙️ ↖️ ↕️ ↔️ 🔄 🎵 🎶 💲 💱 ©️ ®️ ™️ "
                    + "🔔 🔕 📣 📢 🕐 🕑 🕒 🕓 🕔 🕕 🕖 🕗 🕘 🕙 🕚 🕛 0️⃣ 1️⃣ 2️⃣ 3️⃣ 4️⃣ 5️⃣ 6️⃣ 7️⃣ 8️⃣ 9️⃣ 🔟",
            // bayroqlar
            "🇺🇿 🇰🇿 🇰🇬 🇹🇯 🇹🇲 🇦🇫 🇹🇷 🇦🇿 🇷🇺 🇺🇦 🇧🇾 🇨🇳 🇰🇷 🇯🇵 🇮🇳 🇵🇰 🇮🇷 🇸🇦 🇦🇪 🇶🇦 🇪🇬 🇺🇸 🇬🇧 🇩🇪 🇫🇷 🇮🇹 🇪🇸 "
                    + "🇨🇦 🇧🇷 🇦🇷 🏳️ 🏴 🏁 🚩 🏳️‍🌈"
    };
}
