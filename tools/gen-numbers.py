#!/usr/bin/env python3
"""Single source of the numbered-command defaults (n 1, n 2 ...).

Writes:
  app/src/main/assets/guest/numbers-default.tsv   (what the app and nibras-num read)
  the "number table" blocks in README.md and docs/guide/{en,az,tr,ru,ar}.md
Run:  python3 tools/gen-numbers.py        (add --check to fail when files are out of date)
Column order in the TSV: number, flags, key, en, az, tr, ru, ar, command   (flags: c = ask before running, - = none)
"""
import os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANGS = ["en", "az", "tr", "ru", "ar"]

# group, number, flags, key, command, en, az, tr, ru, ar
D = []
def g(name_en, name_az, name_tr, name_ru, name_ar, rows):
    D.append(((name_en, name_az, name_tr, name_ru, name_ar), rows))

g("Packages", "Paketlər", "Paketler", "Пакеты", "الحزم", [
 (1, "-", "update", "pkg update && pkg upgrade", "Update all packages", "Bütün paketləri yenilə", "Tüm paketleri güncelle", "Обновить все пакеты", "تحديث كل الحزم"),
 (2, "-", "install", "pkg install {?}", "Install a package", "Paket quraşdır", "Paket kur", "Установить пакет", "تثبيت حزمة"),
 (3, "-", "search", "pkg search {?}", "Search for a package", "Paket axtar", "Paket ara", "Найти пакет", "بحث عن حزمة"),
 (4, "c", "uninstall", "pkg uninstall {?}", "Remove a package", "Paketi sil", "Paketi kaldır", "Удалить пакет", "إزالة حزمة"),
 (5, "-", "installed", "pkg list-installed", "List installed packages", "Quraşdırılmış paketlər", "Kurulu paketler", "Установленные пакеты", "الحزم المثبتة"),
])
g("Files and folders", "Fayllar və qovluqlar", "Dosyalar ve klasörler", "Файлы и папки", "الملفات والمجلدات", [
 (6, "-", "ls", "ls -la", "List files (with details)", "Faylları göstər (ətraflı)", "Dosyaları listele (ayrıntılı)", "Список файлов (подробно)", "عرض الملفات (بالتفصيل)"),
 (7, "-", "pwd", "pwd", "Show the current folder", "Hazırkı qovluğu göstər", "Geçerli klasörü göster", "Показать текущую папку", "إظهار المجلد الحالي"),
 (8, "-", "cd", "cd {?|~}", "Go to a folder (empty = home)", "Qovluğa keç (boş = ev)", "Klasöre git (boş = ev)", "Перейти в папку (пусто = домой)", "الانتقال إلى مجلد (فارغ = الرئيسي)"),
 (9, "-", "mkdir", "mkdir -p {?}", "Create a folder", "Qovluq yarat", "Klasör oluştur", "Создать папку", "إنشاء مجلد"),
 (10, "-", "touch", "touch {?}", "Create an empty file", "Boş fayl yarat", "Boş dosya oluştur", "Создать пустой файл", "إنشاء ملف فارغ"),
 (11, "-", "cp", "cp -r {?From} {?To}", "Copy a file or folder", "Fayl/qovluq kopyala", "Dosya/klasör kopyala", "Копировать файл или папку", "نسخ ملف أو مجلد"),
 (12, "-", "mv", "mv {?From} {?To}", "Move or rename", "Köçür və ya adını dəyiş", "Taşı veya yeniden adlandır", "Переместить или переименовать", "نقل أو إعادة تسمية"),
 (13, "c", "rm", "rm -ri {?}", "Delete a file or folder", "Fayl/qovluq sil", "Dosya/klasör sil", "Удалить файл или папку", "حذف ملف أو مجلد"),
 (14, "-", "cat", "cat {?}", "Show a file", "Faylı göstər", "Dosyayı göster", "Показать файл", "عرض ملف"),
 (15, "-", "edit", "edit {?}", "Edit in the Nibras editor", "Nibras redaktorunda aç", "Nibras düzenleyicide aç", "Открыть в редакторе Nibras", "فتح في محرر Nibras"),
 (16, "-", "nano", "nibras-need nano && nano {?}", "Edit with nano", "nano ilə redaktə et", "nano ile düzenle", "Редактировать в nano", "تحرير بـ nano"),
 (17, "-", "find", "find . -iname {?}", "Find files by name (e.g. *.txt)", "Ada görə fayl tap (məs. *.txt)", "Ada göre dosya bul (örn. *.txt)", "Найти файлы по имени (напр. *.txt)", "البحث عن ملفات بالاسم (مثل *.txt)"),
 (18, "-", "grep", "grep -rn {?} .", "Search text inside files", "Fayllarda mətn axtar", "Dosyaların içinde metin ara", "Найти текст в файлах", "بحث عن نص داخل الملفات"),
 (19, "-", "du", "du -sh ./* 2>/dev/null | sort -h | tail -20", "Biggest items here", "Ən böyük fayl və qovluqlar", "En büyük dosya ve klasörler", "Самые большие элементы", "أكبر العناصر هنا"),
 (20, "-", "df", "df -h", "Free disk space", "Boş yaddaş", "Boş depolama", "Свободное место", "المساحة الفارغة"),
])
g("System", "Sistem", "Sistem", "Система", "النظام", [
 (21, "-", "clear", "clear", "Clear the screen", "Ekranı təmizlə", "Ekranı temizle", "Очистить экран", "مسح الشاشة"),
 (22, "-", "ps", "ps", "Running processes", "İşləyən proseslər", "Çalışan işlemler", "Запущенные процессы", "العمليات الجارية"),
 (23, "-", "top", "top", "Live process monitor", "Canlı proses monitoru", "Canlı işlem izleyici", "Монитор процессов", "مراقب العمليات المباشر"),
 (24, "-", "free", "free -m", "Memory use", "Yaddaş istifadəsi", "Bellek kullanımı", "Использование памяти", "استخدام الذاكرة"),
 (25, "-", "uname", "uname -a", "System information", "Sistem məlumatı", "Sistem bilgisi", "Информация о системе", "معلومات النظام"),
 (26, "-", "date", "date", "Date and time", "Tarix və saat", "Tarih ve saat", "Дата и время", "التاريخ والوقت"),
 (27, "-", "hist", "hist", "Command history", "Əmr tarixçəsi", "Komut geçmişi", "История команд", "سجل الأوامر"),
 (28, "-", "info", "nibras-info", "Phone information", "Telefon məlumatı", "Telefon bilgisi", "Информация о телефоне", "معلومات الهاتف"),
 (29, "-", "battery", "nibras-battery-status", "Battery status", "Batareya vəziyyəti", "Pil durumu", "Состояние батареи", "حالة البطارية"),
 (30, "-", "storage", "nibras-setup-storage", "Allow phone storage (/sdcard)", "Telefon yaddaşına icazə (/sdcard)", "Telefon depolamasına izin (/sdcard)", "Доступ к памяти телефона (/sdcard)", "السماح بذاكرة الهاتف (/sdcard)"),
])
g("Network and SSH", "Şəbəkə və SSH", "Ağ ve SSH", "Сеть и SSH", "الشبكة وSSH", [
 (31, "-", "ping", "ping -c 4 {?}", "Ping a host", "Hostu ping et", "Ana bilgisayara ping at", "Пинг хоста", "إرسال ping إلى مضيف"),
 (32, "-", "curl", "curl -sI {?}", "Check a web address", "Veb ünvanı yoxla", "Web adresini kontrol et", "Проверить веб-адрес", "فحص عنوان ويب"),
 (33, "-", "ip", "ip addr", "Network addresses", "Şəbəkə ünvanları", "Ağ adresleri", "Сетевые адреса", "عناوين الشبكة"),
 (34, "-", "wifi", "nibras-wifi-connectioninfo", "Wi-Fi details", "Wi-Fi məlumatı", "Wi-Fi bilgisi", "Данные Wi-Fi", "تفاصيل Wi-Fi"),
 (35, "-", "hosts", "hosts", "Saved SSH hosts (app screen)", "Saxlanmış SSH hostları", "Kayıtlı SSH sunucuları", "Сохранённые SSH-хосты", "مضيفات SSH المحفوظة"),
 (36, "-", "ssh", "nibras-need ssh && ssh {?user@host}", "Connect with SSH", "SSH ilə qoşul", "SSH ile bağlan", "Подключиться по SSH", "الاتصال عبر SSH"),
 (37, "-", "sftp", "nibras-need sftp && sftp {?user@host}", "Open SFTP", "SFTP aç", "SFTP aç", "Открыть SFTP", "فتح SFTP"),
 (38, "-", "sshd", "nibras-sshd", "Start the SSH server", "SSH serveri işə sal", "SSH sunucusunu başlat", "Запустить SSH-сервер", "تشغيل خادم SSH"),
 (39, "-", "download", "download {?URL}", "Download a link or video", "Link və ya video yüklə", "Bağlantı veya video indir", "Скачать ссылку или видео", "تنزيل رابط أو فيديو"),
])
g("Git", "Git", "Git", "Git", "Git", [
 (40, "-", "gstatus", "git status", "Git status", "Git vəziyyəti", "Git durumu", "Статус Git", "حالة Git"),
 (41, "-", "gpull", "git pull", "Git pull", "Git pull (yenilə)", "Git pull (güncelle)", "Git pull (обновить)", "Git pull (تحديث)"),
 (42, "-", "gclone", "clone {?}", "Clone a repository", "Repozitoriyanı klonla", "Depoyu klonla", "Клонировать репозиторий", "استنساخ مستودع"),
 (43, "-", "glog", "git log --oneline -15", "Last 15 commits", "Son 15 commit", "Son 15 commit", "Последние 15 коммитов", "آخر 15 commit"),
 (44, "-", "gdiff", "git diff", "Show changes", "Dəyişiklikləri göstər", "Değişiklikleri göster", "Показать изменения", "عرض التغييرات"),
 (45, "-", "gcommit", "git add -A && git commit -m {?}", "Commit all changes", "Hamısını commit et", "Tümünü commit et", "Закоммитить всё", "عمل commit لكل التغييرات"),
 (46, "c", "gpush", "git push", "Git push (upload)", "Git push (göndər)", "Git push (gönder)", "Git push (отправить)", "Git push (رفع)"),
])
g("Code", "Kod", "Kod", "Код", "البرمجة", [
 (47, "-", "python", "nibras-need python3 && python3", "Python prompt", "Python konsolu", "Python konsolu", "Консоль Python", "وحدة Python"),
 (48, "-", "node", "nibras-need node && node", "Node.js prompt", "Node.js konsolu", "Node.js konsolu", "Консоль Node.js", "وحدة Node.js"),
 (49, "-", "run", "run {?}", "Run a code file (30+ languages)", "Kod faylını işə sal (30+ dil)", "Kod dosyasını çalıştır (30+ dil)", "Запустить файл с кодом (30+ языков)", "تشغيل ملف برمجي (30+ لغة)"),
])
g("Nibras", "Nibras", "Nibras", "Nibras", "Nibras", [
 (50, "-", "menu", "nibras", "Menu of all Nibras tools", "Bütün Nibras alətlərinin menyusu", "Tüm Nibras araçlarının menüsü", "Меню всех инструментов Nibras", "قائمة كل أدوات Nibras"),
 (51, "-", "files", "files", "File manager (app screen)", "Fayl meneceri", "Dosya yöneticisi", "Файловый менеджер", "مدير الملفات"),
 (52, "-", "learn", "learn", "Interactive lessons", "İnteraktiv dərslər", "Etkileşimli dersler", "Интерактивные уроки", "دروس تفاعلية"),
 (53, "-", "customize", "customize", "Look and feel menu", "Görünüş menyusu", "Görünüm menüsü", "Меню оформления", "قائمة المظهر"),
 (54, "-", "lang", "lang", "Change the language", "Dili dəyiş", "Dili değiştir", "Сменить язык", "تغيير اللغة"),
 (55, "-", "backup", "backup drive", "Encrypted backup to Drive", "Şifrəli ehtiyat nüsxə (Drive)", "Şifreli yedek (Drive)", "Зашифрованная копия (Drive)", "نسخ احتياطي مشفّر (Drive)"),
 (56, "-", "packs", "install", "All installable packs", "Quraşdırıla bilən paketlər", "Kurulabilir paketler", "Все доступные наборы", "كل الحزم القابلة للتثبيت"),
 (57, "-", "help", "help", "Help: command list", "Kömək: əmr siyahısı", "Yardım: komut listesi", "Справка: список команд", "مساعدة: قائمة الأوامر"),
 (58, "c", "exit", "exit", "Close this session", "Bu sessiyanı bağla", "Bu oturumu kapat", "Закрыть эту сессию", "إغلاق هذه الجلسة"),
])

ROWS = [r for _, rows in D for r in rows]
assert [r[0] for r in ROWS] == list(range(1, len(ROWS) + 1)), "numbers must be 1..N in order"
for r in ROWS:
    assert len(r) == 9 and all("\t" not in str(x) for x in r), r

def tsv():
    out = ["# Nibras numbered commands: default table (generated by tools/gen-numbers.py, do not edit)\n"]
    for n, fl, key, cmd, *labels in ROWS:
        out.append("\t".join([str(n), fl, key] + labels + [cmd]) + "\n")
    return "".join(out)

TITLES = {
 "en": ("Number", "Command", "What it does", "Packages"),
 "az": ("Nömrə", "Əmr", "Nə edir", ""),
 "tr": ("Numara", "Komut", "Ne yapar", ""),
 "ru": ("Номер", "Команда", "Что делает", ""),
 "ar": ("الرقم", "الأمر", "ماذا يفعل", ""),
}

def esc(s):
    return s.replace("|", "\\|")

def table(lang):
    li = LANGS.index(lang)
    h = TITLES[lang]
    out = []
    for names, rows in D:
        out.append(f"**{names[li]}**\n\n")
        out.append(f"| {h[0]} | {h[1]} | {h[2]} |\n| ---: | --- | --- |\n")
        for r in rows:
            n, fl, key, cmd = r[:4]
            label = r[4 + li]
            mark = " ⚠️" if fl == "c" else ""
            out.append(f"| **{n}** | `{esc(cmd)}` | {label}{mark} |\n")
        out.append("\n")
    return "".join(out)

BEGIN, END = "<!-- NUMBERS:BEGIN -->", "<!-- NUMBERS:END -->"

TEXT = {
"en": """### 🔢 Numbered commands: `n 5`

Every main command has a number. Type `n 5`, or just `5` and Enter, and the command for number 5 runs. `n` alone shows the list. The list is yours: you can change any number, add your own, delete, reorder, reset and share it.

```sh
n                 # show the whole list
n 2 vim           # number 2 is "pkg install ...": runs  pkg install vim
5                 # a bare number works too
n set 5 'pkg list-installed | sort'      # change what 5 does
n add -l "Short status" 'git status -sb'  # new number (next free one)
n add 100 'htop'                         # new command at number 100
n label 100 "Monitor"                    # rename it
n mv 100 1                               # move to number 1 (swaps if 1 is taken)
n del 100                                # delete
n reset 5   /   n reset                  # default for one number / for everything
n export my-numbers.json                 # save to a JSON file
n keep                                   # keep the command you just ran as a new number
n why 19                                 # explain what number 19 does, flag by flag
n import my-numbers.json                 # load (add --replace to wipe the old list first)
```

In the app: drawer → **123** opens the same list. Tap a number to run it, long press to edit, delete or move it.

- ⚠️ means the command asks "Run? [y/N]" first (delete, uninstall, push, exit).
- `{?}` in a command is a question: `pkg install {?}` asks "Install a package:" and puts your answer in. `n 2 vim` answers it for you. `{?Text|default}` sets the question and the default answer.
- Extra words after the number go to the command: `n 6 /sdcard` runs `ls -la /sdcard`.
- Labels follow the app language; a label you write stays as you wrote it.
- Your list is the file `~/.nibras/numbers.tsv` (`n path`). Only your changes are saved there, so new default commands in later versions simply appear and your changes are never overwritten.
- Number names in the terminal: plain `1`, `2`, `12` work in bash and zsh. In the Android shell use `n 12`.

""",
"az": """### 🔢 Nömrəli əmrlər: `n 5`

Hər əsas əmrin öz nömrəsi var. `n 5` yazın və ya sadəcə `5` yazıb Enter basın, 5 nömrəli əmr işləyir. Yalnız `n` yazsanız, siyahı görünür. Siyahı sizindir: istənilən nömrəni dəyişə, öz əmrinizi əlavə edə, silə, yerini dəyişə, sıfırlaya və paylaşa bilərsiniz.

```sh
n                 # bütün siyahı
n 2 vim           # 2 nömrə "pkg install ..." əmridir: pkg install vim işləyir
5                 # sadəcə nömrə də işləyir
n set 5 'pkg list-installed | sort'      # 5-in nə etdiyini dəyiş
n add -l "Qısa status" 'git status -sb'   # yeni nömrə (ilk boş nömrə)
n add 100 'htop'                         # 100 nömrəyə yeni əmr
n label 100 "Monitor"                    # adını dəyiş
n mv 100 1                               # 1-ci nömrəyə köçür (1 doludursa yerini dəyişir)
n del 100                                # sil
n reset 5   /   n reset                  # bir nömrəni / hamısını ilkin hala qaytar
n export my-numbers.json                 # JSON fayla saxla
n keep                                   # indicə işlətdiyin əmri yeni nömrə kimi saxla
n why 19                                 # 19 nömrəsinin nə etdiyini parametr-parametr izah et
n import my-numbers.json                 # yüklə (əvvəlcə köhnə siyahını silmək üçün --replace)
```

Tətbiqdə: yan menyu → **123** eyni siyahını açır. Nömrəyə toxunsanız işləyir, uzun basanda dəyişmək, silmək və ya yerini dəyişmək olur.

- ⚠️ işarəsi olan əmr əvvəlcə "Run? [y/N]" soruşur (silmək, paket çıxarmaq, push, exit).
- Əmrdəki `{?}` sualdır: `pkg install {?}` "Paket quraşdır:" soruşur və cavabınızı əmrə yazır. `n 2 vim` cavabı özü verir. `{?Mətn|ilkin}` sualı və ilkin cavabı təyin edir.
- Nömrədən sonrakı sözlər əmrə gedir: `n 6 /sdcard` əmri `ls -la /sdcard` kimi işləyir.
- Adlar tətbiq dilinə uyğun gəlir; özünüzün yazdığı ad olduğu kimi qalır.
- Siyahınız `~/.nibras/numbers.tsv` faylıdır (`n path`). Faylda yalnız sizin dəyişikliklər saxlanır, ona görə sonrakı versiyalarda yeni ilkin əmrlər sadəcə əlavə olunur və sizin dəyişikliklərin üstündən yazılmır.
- Sadəcə `1`, `2`, `12` yazmaq bash və zsh-də işləyir. Android shell-də `n 12` yazın.

""",
"tr": """### 🔢 Numaralı komutlar: `n 5`

Her ana komutun bir numarası var. `n 5` yazın ya da sadece `5` yazıp Enter'a basın, 5 numaralı komut çalışır. Sadece `n` yazarsanız liste görünür. Liste sizin: istediğiniz numarayı değiştirebilir, kendi komutunuzu ekleyebilir, silebilir, sırasını değiştirebilir, sıfırlayabilir ve paylaşabilirsiniz.

```sh
n                 # tüm liste
n 2 vim           # 2 numara "pkg install ...": pkg install vim çalışır
5                 # sadece numara da çalışır
n set 5 'pkg list-installed | sort'      # 5'in ne yaptığını değiştir
n add -l "Kısa durum" 'git status -sb'    # yeni numara (ilk boş numara)
n add 100 'htop'                         # 100 numaraya yeni komut
n label 100 "İzleyici"                   # adını değiştir
n mv 100 1                               # 1 numaraya taşı (doluysa yer değiştirir)
n del 100                                # sil
n reset 5   /   n reset                  # bir numarayı / hepsini varsayılana döndür
n export my-numbers.json                 # JSON dosyasına kaydet
n keep                                   # az önce çalıştırdığın komutu yeni numara yap
n why 19                                 # 19 numaranın ne yaptığını parametreleriyle açıkla
n import my-numbers.json                 # yükle (eski listeyi silmek için --replace)
```

Uygulamada: yan menü → **123** aynı listeyi açar. Numaraya dokunun, çalışsın; uzun basınca düzenleyin, silin ya da taşıyın.

- ⚠️ işaretli komut önce "Run? [y/N]" sorar (silme, paket kaldırma, push, exit).
- Komuttaki `{?}` bir sorudur: `pkg install {?}` "Paket kur:" diye sorar ve cevabınızı komuta yazar. `n 2 vim` cevabı kendisi verir. `{?Metin|varsayılan}` soruyu ve varsayılan cevabı belirler.
- Numaradan sonraki sözcükler komuta gider: `n 6 /sdcard` komutu `ls -la /sdcard` gibi çalışır.
- Adlar uygulama diline uyar; kendi yazdığınız ad olduğu gibi kalır.
- Listeniz `~/.nibras/numbers.tsv` dosyasıdır (`n path`). Dosyada yalnızca sizin değişiklikleriniz saklanır; bu yüzden sonraki sürümlerdeki yeni varsayılan komutlar kendiliğinden eklenir ve değişiklikleriniz asla ezilmez.
- Sadece `1`, `2`, `12` yazmak bash ve zsh'de çalışır. Android kabuğunda `n 12` yazın.

""",
"ru": """### 🔢 Нумерованные команды: `n 5`

У каждой основной команды есть номер. Введите `n 5` или просто `5` и Enter, и выполнится команда под номером 5. Просто `n` показывает список. Список ваш: можно менять любой номер, добавлять свои команды, удалять, переставлять, сбрасывать и делиться ими.

```sh
n                 # весь список
n 2 vim           # номер 2 это "pkg install ...": выполнится pkg install vim
5                 # просто номер тоже работает
n set 5 'pkg list-installed | sort'      # изменить, что делает 5
n add -l "Краткий статус" 'git status -sb'  # новый номер (первый свободный)
n add 100 'htop'                         # новая команда под номером 100
n label 100 "Монитор"                    # переименовать
n mv 100 1                               # переместить на номер 1 (если занят, поменяются местами)
n del 100                                # удалить
n reset 5   /   n reset                  # вернуть один номер / все номера по умолчанию
n export my-numbers.json                 # сохранить в JSON-файл
n keep                                   # сохранить только что выполненную команду под новым номером
n why 19                                 # объяснить, что делает номер 19, по параметрам
n import my-numbers.json                 # загрузить (--replace сначала очищает старый список)
```

В приложении: боковое меню → **123** открывает тот же список. Нажмите на номер, чтобы выполнить; долгое нажатие: изменить, удалить или переместить.

- ⚠️ значит, что команда сначала спросит "Run? [y/N]" (удаление, удаление пакета, push, exit).
- `{?}` в команде это вопрос: `pkg install {?}` спросит "Установить пакет:" и подставит ваш ответ. `n 2 vim` отвечает за вас. `{?Текст|по умолчанию}` задаёт вопрос и ответ по умолчанию.
- Слова после номера передаются команде: `n 6 /sdcard` выполнит `ls -la /sdcard`.
- Названия следуют языку приложения; название, которое вы написали сами, остаётся как есть.
- Ваш список это файл `~/.nibras/numbers.tsv` (`n path`). В нём хранятся только ваши изменения, поэтому новые команды из будущих версий просто появятся, а ваши изменения никогда не перезапишутся.
- Ввод просто `1`, `2`, `12` работает в bash и zsh. В оболочке Android используйте `n 12`.

""",
"ar": """### 🔢 الأوامر المرقّمة: `n 5`

لكل أمر أساسي رقم. اكتب `n 5` أو اكتب `5` فقط ثم Enter فيعمل الأمر رقم 5. كتابة `n` وحدها تعرض القائمة. القائمة لك: يمكنك تغيير أي رقم وإضافة أوامرك وحذفها وإعادة ترتيبها وإعادتها للأصل ومشاركتها.

```sh
n                 # القائمة كاملة
n 2 vim           # الرقم 2 هو "pkg install ...": يعمل pkg install vim
5                 # الرقم وحده يعمل أيضاً
n set 5 'pkg list-installed | sort'      # تغيير ما يفعله الرقم 5
n add -l "حالة مختصرة" 'git status -sb'   # رقم جديد (أول رقم فارغ)
n add 100 'htop'                         # أمر جديد على الرقم 100
n label 100 "المراقب"                    # تغيير الاسم
n mv 100 1                               # نقل إلى الرقم 1 (يتبادلان إن كان مشغولاً)
n del 100                                # حذف
n reset 5   /   n reset                  # إعادة رقم واحد / الكل إلى الافتراضي
n export my-numbers.json                 # حفظ في ملف JSON
n keep                                   # احفظ الأمر الذي نفذته للتو برقم جديد
n why 19                                 # اشرح ما يفعله الرقم 19 خياراً بخيار
n import my-numbers.json                 # تحميل (--replace يمسح القائمة القديمة أولاً)
```

في التطبيق: القائمة الجانبية ← **123** تفتح القائمة نفسها. المس الرقم ليعمل، واضغط مطولاً للتعديل أو الحذف أو النقل.

- ⚠️ تعني أن الأمر يسأل أولاً "Run? [y/N]" (حذف، إزالة حزمة، push، exit).
- `{?}` في الأمر سؤال: `pkg install {?}` يسأل "تثبيت حزمة:" ويضع إجابتك في الأمر. `n 2 vim` يجيب عنك. `{?النص|الافتراضي}` يحدد السؤال والإجابة الافتراضية.
- الكلمات بعد الرقم تذهب إلى الأمر: `n 6 /sdcard` يعمل كـ `ls -la /sdcard`.
- الأسماء تتبع لغة التطبيق، وما كتبته بنفسك يبقى كما هو.
- قائمتك هي الملف `~/.nibras/numbers.tsv` ‏(`n path`). يُحفظ فيه تغييراتك فقط، لذلك تظهر الأوامر الافتراضية الجديدة في الإصدارات القادمة تلقائياً ولا تُستبدل تغييراتك أبداً.
- كتابة `1` و`2` و`12` وحدها تعمل في bash وzsh. في صدفة Android اكتب `n 12`.

""",
}
HEAD = {"en": "Default numbers", "az": "İlkin nömrələr", "tr": "Varsayılan numaralar", "ru": "Номера по умолчанию", "ar": "الأرقام الافتراضية"}

def block(lang, readme=False):
    text = TEXT[lang]
    if readme:
        text = text.replace("### 🔢", "## 🔢", 1)
    return f"{BEGIN}\n{text}#### {HEAD[lang]}\n\n{table(lang)}{END}\n"

def patch(path, lang, marker_after_re, level):
    s = open(path, encoding="utf-8").read()
    b = block(lang, readme=path.endswith("README.md"))
    if BEGIN in s:
        s = re.sub(re.escape(BEGIN) + r".*?" + re.escape(END) + r"\n", lambda m: b, s, flags=re.S)
    else:
        m = re.search(marker_after_re, s, flags=re.M)
        assert m, (path, marker_after_re)
        s = s[:m.start()] + b + "\n" + s[m.start():]
    return s

def targets():
    t = {}
    t[os.path.join(ROOT, "app/src/main/assets/guest/numbers-default.tsv")] = tsv()
    t[os.path.join(ROOT, "README.md")] = patch(os.path.join(ROOT, "README.md"), "en", r"^## 🎨 Colors in one line", 2)
    anchors = {"en": r"^## 14\.", "az": r"^## 14\.", "tr": None, "ru": None, "ar": None}
    for lang in ["en", "az", "tr", "ru", "ar"]:
        p = os.path.join(ROOT, f"docs/guide/{lang}.md")
        s = open(p, encoding="utf-8").read()
        # insert before the heading of section 15 (permissions), which follows the "only in Nibras" section
        m = re.search(r"^## (15|١٥)\.", s, flags=re.M)
        assert m, p
        t[p] = patch(p, lang, r"^## (15|١٥)\.", 2)
    return t

if __name__ == "__main__":
    t = targets()
    bad = 0
    for p, c in t.items():
        cur = open(p, encoding="utf-8").read() if os.path.exists(p) else None
        if cur != c:
            if "--check" in sys.argv:
                print("out of date:", os.path.relpath(p, ROOT)); bad += 1
            else:
                open(p, "w", encoding="utf-8").write(c); print("wrote", os.path.relpath(p, ROOT))
    sys.exit(1 if bad else 0)
