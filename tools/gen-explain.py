#!/usr/bin/env python3
"""Offline `explain` data (no internet needed). Writes app/src/main/assets/guest/explain.tsv and explain-flags.tsv.
explain.tsv:       command, en, az, tr, ru, ar, examples (separated by " ;; ")
explain-flags.tsv: command, flag, meaning (English)
Run: python3 tools/gen-explain.py [--check]
"""
import os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# command: (en, az, tr, ru, ar, [examples])
C = [
("ls", "List files and folders", "Faylları və qovluqları göstərir", "Dosya ve klasörleri listeler", "Показывает файлы и папки", "يعرض الملفات والمجلدات", ["ls -la", "ls -lh ~/storage"]),
("cd", "Change the current folder", "Hazırkı qovluğu dəyişir", "Geçerli klasörü değiştirir", "Меняет текущую папку", "يغيّر المجلد الحالي", ["cd ~", "cd ..", "cd -"]),
("pwd", "Print the current folder", "Hazırkı qovluğu göstərir", "Geçerli klasörü yazdırır", "Показывает текущую папку", "يطبع المجلد الحالي", ["pwd"]),
("mkdir", "Create folders", "Qovluq yaradır", "Klasör oluşturur", "Создаёт папки", "ينشئ مجلدات", ["mkdir -p a/b/c"]),
("rmdir", "Remove empty folders", "Boş qovluğu silir", "Boş klasörü siler", "Удаляет пустые папки", "يحذف المجلدات الفارغة", ["rmdir old"]),
("rm", "Delete files (and folders with -r). There is no recycle bin: use trash for safe delete", "Faylları silir (-r ilə qovluqları da). Zibil qutusu yoxdur: təhlükəsiz silmək üçün trash", "Dosyaları siler (-r ile klasörleri de). Çöp kutusu yok: güvenli silme için trash", "Удаляет файлы (с -r и папки). Корзины нет: для безопасного удаления trash", "يحذف الملفات (والمجلدات مع ‎-r). لا توجد سلة محذوفات: استخدم trash للحذف الآمن", ["rm file.txt", "rm -ri old/", "trash file.txt"]),
("cp", "Copy files and folders", "Fayl və qovluqları kopyalayır", "Dosya ve klasörleri kopyalar", "Копирует файлы и папки", "ينسخ الملفات والمجلدات", ["cp a.txt b.txt", "cp -r src/ backup/"]),
("mv", "Move or rename files", "Faylları köçürür və ya adını dəyişir", "Dosyaları taşır veya yeniden adlandırır", "Перемещает или переименовывает", "ينقل الملفات أو يعيد تسميتها", ["mv old.txt new.txt", "mv *.jpg photos/"]),
("touch", "Create an empty file or update its time", "Boş fayl yaradır və ya vaxtını yeniləyir", "Boş dosya oluşturur veya zamanını günceller", "Создаёт пустой файл или обновляет время", "ينشئ ملفاً فارغاً أو يحدّث وقته", ["touch notes.md"]),
("cat", "Print files", "Faylın içini göstərir", "Dosyanın içeriğini yazdırır", "Выводит содержимое файлов", "يعرض محتوى الملفات", ["cat file.txt", "cat a b > ab"]),
("less", "Read a long file page by page (q quits)", "Uzun faylı səhifə-səhifə oxuyur (q çıxır)", "Uzun dosyayı sayfa sayfa okur (q çıkar)", "Постраничный просмотр (q выход)", "قراءة ملف طويل صفحة صفحة (q للخروج)", ["less log.txt"]),
("head", "Show the first lines", "İlk sətirləri göstərir", "İlk satırları gösterir", "Показывает первые строки", "يعرض الأسطر الأولى", ["head -n 20 file"]),
("tail", "Show the last lines", "Son sətirləri göstərir", "Son satırları gösterir", "Показывает последние строки", "يعرض الأسطر الأخيرة", ["tail -n 50 log", "tail -f log"]),
("grep", "Search text in files", "Fayllarda mətn axtarır", "Dosyalarda metin arar", "Ищет текст в файлах", "يبحث عن نص في الملفات", ["grep -rn TODO .", "grep -i error log"]),
("find", "Find files by name, size or time", "Ad, ölçü və ya vaxta görə fayl tapır", "Ada, boyuta veya zamana göre dosya bulur", "Ищет файлы по имени, размеру, времени", "يبحث عن الملفات بالاسم أو الحجم أو الوقت", ["find . -name '*.py'", "find . -size +100M"]),
("chmod", "Change file permissions", "Fayl icazələrini dəyişir", "Dosya izinlerini değiştirir", "Меняет права доступа", "يغيّر صلاحيات الملف", ["chmod +x run.sh", "chmod 644 file"]),
("chown", "Change file owner", "Faylın sahibini dəyişir", "Dosya sahibini değiştirir", "Меняет владельца файла", "يغيّر مالك الملف", ["chown user:group file"]),
("ln", "Create links", "Keçid (link) yaradır", "Bağlantı oluşturur", "Создаёт ссылки", "ينشئ روابط", ["ln -s target name"]),
("du", "Show disk space used by files and folders", "Fayl və qovluqların tutduğu yeri göstərir", "Dosya ve klasörlerin kapladığı alanı gösterir", "Показывает занятое место", "يعرض المساحة المستخدمة", ["du -sh *"]),
("df", "Show free space on disks", "Disklərdə boş yeri göstərir", "Disklerdeki boş alanı gösterir", "Показывает свободное место", "يعرض المساحة الفارغة", ["df -h"]),
("tar", "Pack or unpack .tar / .tar.gz archives", ".tar / .tar.gz arxivlərini yığır və ya açır", ".tar / .tar.gz arşivlerini oluşturur veya açar", "Упаковывает/распаковывает .tar/.tar.gz", "يضغط أو يفك أرشيفات ‎.tar/.tar.gz", ["tar -czf out.tar.gz folder/", "tar -xzf file.tar.gz"]),
("zip", "Create .zip archives", ".zip arxivi yaradır", ".zip arşivi oluşturur", "Создаёт .zip архивы", "ينشئ أرشيفات ‎.zip", ["zip -r site.zip site/"]),
("unzip", "Extract .zip archives", ".zip arxivini açır", ".zip arşivini açar", "Распаковывает .zip", "يفك أرشيفات ‎.zip", ["unzip file.zip -d out/"]),
("echo", "Print text", "Mətn yazdırır", "Metin yazdırır", "Выводит текст", "يطبع نصاً", ["echo hello", "echo $HOME"]),
("printf", "Print formatted text", "Formatlı mətn yazdırır", "Biçimli metin yazdırır", "Форматированный вывод", "يطبع نصاً منسقاً", ["printf '%s\\n' a b"]),
("sort", "Sort lines", "Sətirləri sıralayır", "Satırları sıralar", "Сортирует строки", "يرتب الأسطر", ["sort -n numbers.txt"]),
("uniq", "Remove repeated lines (after sort)", "Təkrarlanan sətirləri çıxarır (sort-dan sonra)", "Tekrarlanan satırları kaldırır (sort sonrası)", "Убирает повторы (после sort)", "يحذف الأسطر المكررة (بعد sort)", ["sort a | uniq -c"]),
("wc", "Count lines, words and bytes", "Sətir, söz və baytları sayır", "Satır, kelime ve bayt sayar", "Считает строки, слова, байты", "يعد الأسطر والكلمات والبايتات", ["wc -l file"]),
("sed", "Edit text in a stream (replace, delete lines)", "Mətni axında dəyişir (əvəz, sətir silmə)", "Akıştaki metni düzenler (değiştir, satır sil)", "Потоковый редактор (замена, удаление строк)", "تعديل النص في تدفق (استبدال، حذف أسطر)", ["sed 's/old/new/g' file", "sed -i '1d' file"]),
("awk", "Process columns of text", "Mətnin sütunlarını emal edir", "Metin sütunlarını işler", "Обрабатывает столбцы текста", "يعالج أعمدة النص", ["awk '{print $1}' file"]),
("cut", "Cut columns from lines", "Sətirlərdən sütun kəsir", "Satırlardan sütun keser", "Вырезает столбцы", "يقتطع أعمدة من الأسطر", ["cut -d: -f1 /etc/passwd"]),
("tr", "Translate or delete characters", "Simvolları dəyişir və ya silir", "Karakterleri çevirir veya siler", "Заменяет или удаляет символы", "يحوّل أو يحذف الأحرف", ["tr a-z A-Z"]),
("xargs", "Build commands from input lines", "Girişdən əmr qurur", "Girdiden komut oluşturur", "Строит команды из ввода", "يبني أوامر من أسطر الإدخال", ["find . -name '*.tmp' | xargs rm"]),
("tee", "Write output to a file and the screen", "Nəticəni həm fayla, həm ekrana yazır", "Çıktıyı hem dosyaya hem ekrana yazar", "Пишет вывод в файл и на экран", "يكتب المخرجات في ملف وعلى الشاشة", ["make 2>&1 | tee build.log"]),
("diff", "Compare files line by line", "Faylları sətir-sətir müqayisə edir", "Dosyaları satır satır karşılaştırır", "Сравнивает файлы построчно", "يقارن الملفات سطراً بسطر", ["diff -u old new"]),
("ps", "List running processes", "İşləyən prosesləri göstərir", "Çalışan işlemleri listeler", "Список процессов", "يعرض العمليات الجارية", ["ps aux"]),
("top", "Live view of processes (q quits)", "Proseslərin canlı görünüşü (q çıxır)", "İşlemlerin canlı görünümü (q çıkar)", "Процессы в реальном времени (q выход)", "عرض مباشر للعمليات (q للخروج)", ["top"]),
("htop", "Colorful process viewer (q quits)", "Rəngli proses monitoru (q çıxır)", "Renkli işlem izleyici (q çıkar)", "Цветной монитор процессов", "عارض عمليات ملوّن", ["htop"]),
("kill", "Send a signal to a process (stop it)", "Prosesə siqnal göndərir (dayandırır)", "İşleme sinyal gönderir (durdurur)", "Посылает сигнал процессу", "يرسل إشارة إلى عملية (يوقفها)", ["kill 1234", "kill -9 1234"]),
("pkill", "Stop processes by name", "Prosesləri adına görə dayandırır", "İşlemleri adıyla durdurur", "Завершает процессы по имени", "يوقف العمليات بالاسم", ["pkill python"]),
("free", "Show memory use", "Yaddaş istifadəsini göstərir", "Bellek kullanımını gösterir", "Показывает память", "يعرض استخدام الذاكرة", ["free -m"]),
("uname", "Show system information", "Sistem məlumatını göstərir", "Sistem bilgisini gösterir", "Информация о системе", "يعرض معلومات النظام", ["uname -a"]),
("whoami", "Show the current user", "Hazırkı istifadəçini göstərir", "Geçerli kullanıcıyı gösterir", "Текущий пользователь", "يعرض المستخدم الحالي", ["whoami"]),
("date", "Show or format the date and time", "Tarix və saatı göstərir", "Tarih ve saati gösterir", "Дата и время", "يعرض التاريخ والوقت", ["date '+%Y-%m-%d'"]),
("history", "Show the command history", "Əmr tarixçəsini göstərir", "Komut geçmişini gösterir", "История команд", "يعرض سجل الأوامر", ["history | tail -20"]),
("clear", "Clear the screen", "Ekranı təmizləyir", "Ekranı temizler", "Очищает экран", "يمسح الشاشة", ["clear"]),
("which", "Show where a command is", "Əmrin harada olduğunu göstərir", "Komutun nerede olduğunu gösterir", "Где находится команда", "يعرض مكان الأمر", ["which python3"]),
("man", "Read the manual of a command", "Əmrin təlimatını oxuyur", "Komutun kılavuzunu okur", "Руководство по команде", "يقرأ دليل الأمر", ["man tar"]),
("export", "Set an environment variable for this shell and its programs", "Mühit dəyişəni təyin edir", "Ortam değişkeni ayarlar", "Задаёт переменную окружения", "يعيّن متغير بيئة", ["export PATH=$HOME/bin:$PATH"]),
("alias", "Create a short name for a command", "Əmr üçün qısa ad yaradır", "Komut için kısa ad oluşturur", "Создаёт короткое имя команды", "ينشئ اسماً مختصراً لأمر", ["alias ll='ls -la'"]),
("source", "Run a file in this shell", "Faylı bu shell-də işlədir", "Dosyayı bu kabukta çalıştırır", "Выполняет файл в текущей оболочке", "ينفذ ملفاً في هذه الصدفة", ["source ~/.bashrc"]),
("sudo", "Run as root. Not needed here: you are already root in PRoot", "Root kimi işlədir. Burada lazım deyil: PRoot-da artıq rootsunuz", "Root olarak çalıştırır. Burada gerekmez: PRoot'ta zaten rootsunuz", "Запуск от root. Здесь не нужно: в PRoot вы уже root", "تشغيل كـ root. غير لازم هنا: أنت root داخل PRoot", ["sudo apt update"]),
("pkg", "Nibras package manager (install, remove, search, update)", "Nibras paket meneceri (quraşdır, sil, axtar, yenilə)", "Nibras paket yöneticisi (kur, kaldır, ara, güncelle)", "Менеджер пакетов Nibras", "مدير حزم Nibras", ["pkg install python", "pkg search vim"]),
("apk", "Alpine package manager", "Alpine paket meneceri", "Alpine paket yöneticisi", "Менеджер пакетов Alpine", "مدير حزم Alpine", ["apk add git", "apk del git"]),
("apt", "Debian/Ubuntu package manager", "Debian/Ubuntu paket meneceri", "Debian/Ubuntu paket yöneticisi", "Менеджер пакетов Debian/Ubuntu", "مدير حزم Debian/Ubuntu", ["apt update && apt install git"]),
("ping", "Check if a host answers on the network", "Hostun şəbəkədə cavab verdiyini yoxlayır", "Ağda sunucunun yanıt verip vermediğini kontrol eder", "Проверяет доступность хоста", "يتحقق من استجابة مضيف على الشبكة", ["ping -c 4 example.com"]),
("curl", "Transfer data from or to a URL", "URL-dən məlumat alır və ya göndərir", "URL'den veri alır veya gönderir", "Передаёт данные по URL", "ينقل البيانات من أو إلى عنوان URL", ["curl -L -o file.zip URL", "curl -sI https://example.com"]),
("wget", "Download files", "Fayl yükləyir", "Dosya indirir", "Скачивает файлы", "ينزّل الملفات", ["wget URL"]),
("ssh", "Log in to another computer securely", "Başqa kompüterə təhlükəsiz qoşulur", "Başka bir bilgisayara güvenli bağlanır", "Безопасный вход на другой компьютер", "تسجيل الدخول إلى حاسوب آخر بأمان", ["ssh user@host", "ssh -p 2222 user@host"]),
("scp", "Copy files over SSH", "SSH ilə fayl kopyalayır", "SSH ile dosya kopyalar", "Копирует файлы через SSH", "ينسخ الملفات عبر SSH", ["scp file user@host:/tmp/"]),
("ssh-keygen", "Create SSH keys", "SSH açarları yaradır", "SSH anahtarları oluşturur", "Создаёт SSH-ключи", "ينشئ مفاتيح SSH", ["ssh-keygen -t ed25519"]),
("ip", "Show network addresses and routes", "Şəbəkə ünvanlarını və marşrutları göstərir", "Ağ adreslerini ve rotaları gösterir", "Сетевые адреса и маршруты", "يعرض عناوين الشبكة والمسارات", ["ip addr"]),
("git", "Version control: track changes and work with repositories", "Versiya nəzarəti: dəyişiklikləri izləyir, repozitoriyalarla işləyir", "Sürüm kontrolü: değişiklikleri izler, depolarla çalışır", "Контроль версий", "التحكم بالإصدارات: تتبع التغييرات والعمل مع المستودعات", ["git status", "git log --oneline"]),
("git clone", "Download a repository", "Repozitoriyanı yükləyir", "Depoyu indirir", "Клонирует репозиторий", "ينزّل مستودعاً", ["git clone URL"]),
("git status", "Show changed files", "Dəyişmiş faylları göstərir", "Değişen dosyaları gösterir", "Показывает изменённые файлы", "يعرض الملفات المتغيرة", ["git status -sb"]),
("git add", "Stage changes for the next commit", "Dəyişiklikləri növbəti commit üçün hazırlayır", "Değişiklikleri sonraki commit için hazırlar", "Добавляет изменения к коммиту", "يجهّز التغييرات للـ commit التالي", ["git add -A"]),
("git commit", "Save staged changes with a message", "Hazır dəyişiklikləri mesajla saxlayır", "Hazır değişiklikleri mesajla kaydeder", "Сохраняет изменения с сообщением", "يحفظ التغييرات مع رسالة", ["git commit -m 'Fix bug'"]),
("git push", "Upload commits to the remote", "Commit-ləri uzaq repozitoriyaya göndərir", "Commit'leri uzak depoya gönderir", "Отправляет коммиты", "يرفع الـ commits إلى المستودع البعيد", ["git push", "git push -u origin main"]),
("git pull", "Download and merge remote changes", "Uzaq dəyişiklikləri yükləyib birləşdirir", "Uzak değişiklikleri indirip birleştirir", "Скачивает и сливает изменения", "ينزّل التغييرات البعيدة ويدمجها", ["git pull"]),
("git log", "Show the commit history", "Commit tarixçəsini göstərir", "Commit geçmişini gösterir", "История коммитов", "يعرض سجل الـ commits", ["git log --oneline -10"]),
("git diff", "Show what changed", "Nəyin dəyişdiyini göstərir", "Neyin değiştiğini gösterir", "Показывает изменения", "يعرض ما تغيّر", ["git diff", "git diff --staged"]),
("git checkout", "Switch branches or restore files", "Branch dəyişir və ya faylları bərpa edir", "Dal değiştirir veya dosyaları geri yükler", "Переключает ветки или восстанавливает файлы", "يبدّل الفروع أو يستعيد الملفات", ["git checkout -b feature"]),
("git reset", "Move the branch back; --hard also throws away your changes", "Branch-ı geri çəkir; --hard dəyişiklikləri də silir", "Dalı geri alır; --hard değişiklikleri de siler", "Откатывает ветку; --hard удаляет изменения", "يعيد الفرع للخلف؛ ‎--hard يحذف تغييراتك أيضاً", ["git reset HEAD~1"]),
("python3", "Run Python code", "Python kodu işlədir", "Python kodu çalıştırır", "Запускает Python", "يشغّل كود Python", ["python3 app.py", "python3 -m http.server"]),
("pip", "Install Python packages", "Python paketlərini quraşdırır", "Python paketlerini kurar", "Устанавливает пакеты Python", "يثبت حزم Python", ["pip install requests"]),
("node", "Run JavaScript (Node.js)", "JavaScript işlədir (Node.js)", "JavaScript çalıştırır (Node.js)", "Запускает JavaScript", "يشغّل JavaScript ‏(Node.js)", ["node app.js"]),
("npm", "Node.js package manager", "Node.js paket meneceri", "Node.js paket yöneticisi", "Менеджер пакетов Node.js", "مدير حزم Node.js", ["npm install", "npm run build"]),
("nano", "Simple text editor (Ctrl+O save, Ctrl+X exit)", "Sadə mətn redaktoru (Ctrl+O saxla, Ctrl+X çıx)", "Basit metin düzenleyici (Ctrl+O kaydet, Ctrl+X çık)", "Простой редактор (Ctrl+O сохранить, Ctrl+X выход)", "محرر نصوص بسيط (Ctrl+O حفظ، Ctrl+X خروج)", ["nano file.txt"]),
("vim", "Powerful text editor (i insert, Esc then :wq save and quit)", "Güclü redaktor (i yazmaq, Esc sonra :wq saxla və çıx)", "Güçlü düzenleyici (i yaz, Esc sonra :wq kaydet ve çık)", "Мощный редактор (i ввод, Esc :wq выход)", "محرر قوي (i للكتابة، Esc ثم ‎:wq للحفظ والخروج)", ["vim file.txt"]),
("dd", "Copy raw data block by block. Writing to /dev/… can destroy a disk", "Xam məlumatı blok-blok kopyalayır. /dev/… yazmaq diski məhv edə bilər", "Ham veriyi blok blok kopyalar. /dev/… yazmak diski bozabilir", "Побайтовое копирование. Запись в /dev/… может уничтожить диск", "ينسخ البيانات الخام. الكتابة إلى ‎/dev/…‎ قد تتلف القرص", ["dd if=/dev/zero of=test.img bs=1M count=10"]),
("mkfs", "Format a disk (erases everything on it)", "Diski formatlayır (hər şeyi silir)", "Diski biçimlendirir (her şeyi siler)", "Форматирует диск (всё стирает)", "يهيئ قرصاً (يمسح كل ما عليه)", ["mkfs.ext4 /dev/sdX1"]),
("crontab", "Schedule repeating jobs", "Təkrarlanan işləri planlaşdırır", "Tekrarlayan işleri zamanlar", "Планирует повторяющиеся задачи", "يجدول المهام المتكررة", ["crontab -e"]),
("nohup", "Keep a program running after you leave", "Proqramı çıxandan sonra da işlədir", "Çıktıktan sonra programı çalışır tutar", "Работа программы после выхода", "يبقي البرنامج يعمل بعد خروجك", ["nohup python3 bot.py &"]),
("tmux", "Several terminals in one, sessions survive disconnects", "Bir terminalda bir neçə pəncərə, sessiya qopanda qalır", "Tek terminalde birden çok pencere, oturum kopunca da kalır", "Несколько терминалов в одном", "عدة طرفيات في واحدة وتبقى الجلسات بعد الانقطاع", ["tmux new -s work", "tmux attach -t work"]),
("n", "Nibras numbered commands: n shows the list, n 5 runs number 5", "Nibras nömrəli əmrlər: n siyahını göstərir, n 5 beşinci əmri işlədir", "Nibras numaralı komutlar: n listeyi gösterir, n 5 beşinciyi çalıştırır", "Нумерованные команды Nibras: n список, n 5 запуск", "أوامر Nibras المرقّمة: n يعرض القائمة، n 5 يشغّل الرقم 5", ["n", "n 2 vim", "n keep 70"]),
("install", "Nibras: install a pack of tools (video, python, apk, …)", "Nibras: alət paketi quraşdırır (video, python, apk, …)", "Nibras: araç paketi kurar (video, python, apk, …)", "Nibras: установка набора инструментов", "Nibras: يثبت حزمة أدوات (video، python، apk…)", ["install", "install python"]),
("run", "Nibras: run a code file in 30+ languages", "Nibras: kod faylını 30+ dildə işlədir", "Nibras: kod dosyasını 30+ dilde çalıştırır", "Nibras: запуск файла с кодом (30+ языков)", "Nibras: يشغّل ملفاً برمجياً بأكثر من 30 لغة", ["run hello.py"]),
("trash", "Nibras: delete safely (can be restored)", "Nibras: təhlükəsiz silir (bərpa etmək olar)", "Nibras: güvenli siler (geri alınabilir)", "Nibras: безопасное удаление (можно вернуть)", "Nibras: حذف آمن (يمكن الاستعادة)", ["trash file.txt", "trash list"]),
("guard", "Nibras: asks before commands that can destroy data", "Nibras: məlumatı məhv edə bilən əmrlərdən əvvəl soruşur", "Nibras: veri yok edebilecek komutlardan önce sorar", "Nibras: спрашивает перед опасными командами", "Nibras: يسأل قبل الأوامر التي قد تتلف البيانات", ["guard status", "guard off"]),
]

# command, flag, meaning
F = [
("ls","-l","long list: permissions, owner, size, date"),("ls","-a","also hidden files (names starting with .)"),("ls","-h","sizes like 1K, 20M"),("ls","-R","also inside subfolders"),("ls","-t","newest first"),("ls","-S","biggest first"),("ls","-r","reverse order"),
("rm","-r","recursive: folders and everything inside"),("rm","-R","recursive: folders and everything inside"),("rm","-f","force: no questions, ignore missing files"),("rm","-i","ask before each file"),("rm","-v","show each deleted file"),("rm","--no-preserve-root","allows deleting / (never use)"),
("cp","-r","copy folders with their contents"),("cp","-R","copy folders with their contents"),("cp","-a","archive: keep times, permissions, links"),("cp","-i","ask before overwriting"),("cp","-v","show each copied file"),("cp","-u","only newer files"),
("mv","-i","ask before overwriting"),("mv","-f","overwrite without asking"),("mv","-v","show each moved file"),("mv","-n","never overwrite"),
("mkdir","-p","create parent folders too, no error if it exists"),("mkdir","-v","show each created folder"),
("tar","-c","create an archive"),("tar","-x","extract an archive"),("tar","-t","list the archive contents"),("tar","-z","gzip (.tar.gz / .tgz)"),("tar","-j","bzip2 (.tar.bz2)"),("tar","-J","xz (.tar.xz)"),("tar","-v","show each file"),("tar","-f","the archive file name comes next"),("tar","-C","change to this folder first"),
("grep","-r","search inside folders"),("grep","-R","search inside folders, follow links"),("grep","-n","show line numbers"),("grep","-i","ignore upper/lower case"),("grep","-v","lines that do NOT match"),("grep","-l","only file names"),("grep","-c","count matching lines"),("grep","-E","extended regular expressions"),("grep","-w","whole words only"),("grep","-o","only the matching part"),
("find","-name","name matches (with * and ?)"),("find","-iname","name matches, ignoring case"),("find","-type","f = files, d = folders"),("find","-size","size, e.g. +100M"),("find","-mtime","changed N days ago (-7 = last week)"),("find","-delete","DELETE what was found"),("find","-exec","run a command on each result"),("find","-maxdepth","how deep to go"),
("chmod","-R","also everything inside folders"),("chmod","+x","make executable"),("chmod","777","everyone can read, write and run (unsafe)"),("chmod","755","owner all; others read and run"),("chmod","644","owner read/write; others read"),
("chown","-R","also everything inside folders"),
("du","-s","one total per argument"),("du","-h","human sizes"),("du","-a","also files"),("df","-h","human sizes"),("free","-m","in megabytes"),("free","-h","human sizes"),
("head","-n","number of lines"),("tail","-n","number of lines"),("tail","-f","keep following new lines"),
("ps","aux","all processes, with user and CPU/memory"),("ps","-e","all processes"),("ps","-f","full format"),
("kill","-9","force kill (SIGKILL), no cleanup"),("kill","-15","polite stop (SIGTERM, default)"),("kill","-l","list signal names"),
("sort","-n","numbers"),("sort","-r","reverse"),("sort","-u","unique"),("sort","-h","human sizes (2K, 1G)"),("sort","-k","sort by this column"),
("uniq","-c","count repeats"),("uniq","-d","only repeated lines"),
("wc","-l","lines"),("wc","-w","words"),("wc","-c","bytes"),
("sed","-i","edit the file in place"),("sed","-n","print only what is asked"),("sed","-e","the next argument is a script"),("sed","-E","extended regular expressions"),
("cut","-d","delimiter"),("cut","-f","fields (columns)"),
("curl","-L","follow redirects"),("curl","-O","save with the remote name"),("curl","-o","save to this file"),("curl","-I","headers only"),("curl","-s","silent"),("curl","-X","HTTP method (GET, POST …)"),("curl","-d","data to send (POST)"),("curl","-H","add a header"),("curl","-k","ignore TLS errors (unsafe)"),
("wget","-O","save to this file"),("wget","-c","continue a broken download"),("wget","-q","quiet"),
("ping","-c","number of pings"),("ping","-W","wait seconds for each answer"),
("ssh","-p","port"),("ssh","-i","key file"),("ssh","-L","forward a local port"),("ssh","-R","forward a remote port"),("ssh","-N","no command, only forwarding"),("ssh","-v","verbose (debug connection)"),("ssh","-J","jump through another host"),
("scp","-r","copy folders"),("scp","-P","port"),
("ssh-keygen","-t","key type (ed25519 recommended)"),("ssh-keygen","-f","key file name"),("ssh-keygen","-C","comment (e.g. e-mail)"),
("ln","-s","symbolic link (shortcut)"),("ln","-f","replace an existing link"),
("diff","-u","unified format (like git)"),("diff","-r","compare folders"),
("unzip","-d","extract into this folder"),("unzip","-l","list contents"),("zip","-r","include folders"),
("dd","if=","input file"),("dd","of=","OUTPUT file: everything there is overwritten"),("dd","bs=","block size"),("dd","count=","number of blocks"),
("uname","-a","everything"),("uname","-r","kernel version"),("uname","-m","CPU architecture"),
("git push","-f","force: overwrite the remote history (others lose commits)"),("git push","--force","overwrite the remote history (others lose commits)"),("git push","--force-with-lease","force, but only if nobody else pushed"),("git push","-u","remember this remote branch"),
("git commit","-m","the message"),("git commit","-a","also stage changed tracked files"),("git commit","--amend","change the last commit"),
("git add","-A","everything (new, changed, deleted)"),("git add","-p","choose parts interactively"),
("git reset","--hard","THROW AWAY uncommitted changes"),("git reset","--soft","keep changes staged"),
("git log","--oneline","one line per commit"),("git log","-p","with changes"),("git log","--graph","branch graph"),
("git checkout","-b","create a new branch"),("git diff","--staged","what will be committed"),("git status","-s","short format"),("git status","-b","show the branch"),("git clone","--depth","only the last N commits (faster)"),
("python3","-m","run a module (e.g. http.server, pip, venv)"),("python3","-c","run this code"),("python3","-V","version"),
("pip","-r","install from a requirements file"),("pip","-U","upgrade"),
("apt","-y","answer yes"),("apk","--no-cache","do not keep the package index"),
("export","-p","list exported variables"),
("history","-c","clear the history"),
]

def tsv_main():
    out = ["# Nibras offline explain: command summaries (generated by tools/gen-explain.py, do not edit)\n"]
    for c in C:
        cmd, en, az, tr, ru, ar, ex = c
        for s in (cmd, en, az, tr, ru, ar, *ex):
            assert "\t" not in s and "\n" not in s, cmd
        out.append("\t".join([cmd, en, az, tr, ru, ar, " ;; ".join(ex)]) + "\n")
    return "".join(out)

def tsv_flags():
    names = {c[0] for c in C}
    out = ["# Nibras offline explain: flags (generated by tools/gen-explain.py, do not edit)\n"]
    seen = set()
    for cmd, fl, m in F:
        assert cmd in names, cmd
        assert (cmd, fl) not in seen, (cmd, fl); seen.add((cmd, fl))
        out.append(f"{cmd}\t{fl}\t{m}\n")
    return "".join(out)

if __name__ == "__main__":
    t = {os.path.join(ROOT, "app/src/main/assets/guest/explain.tsv"): tsv_main(),
         os.path.join(ROOT, "app/src/main/assets/guest/explain-flags.tsv"): tsv_flags()}
    bad = 0
    for p, c in t.items():
        cur = open(p, encoding="utf-8").read() if os.path.exists(p) else None
        if cur != c:
            if "--check" in sys.argv: print("out of date:", p); bad = 1
            else: open(p, "w", encoding="utf-8").write(c); print("wrote", os.path.relpath(p, ROOT))
    print(len(C), "commands,", len(F), "flags")
    sys.exit(bad)
