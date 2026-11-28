# Nibras Terminal — İstifadə qaydası (Azərbaycanca)

[← README-yə qayıt](../../README.md) · [Bütün dillər](../../README.md#-guides-in-your-language)

> Telefon tətbiqi ilə veb terminal eyni proqram deyil. Kamera, mikrofon, SMS, kontakt və zəng jurnalı yalnız telefondadır və hər dəfə ayrıca bəli istəyir. Veb onları işlədə bilməz. Siyahı: [Əmrlər](../COMMANDS.md).


## 1. Nibras Terminal nədir?

Nibras Terminal Android telefonlar üçün tam Linux terminalıdır. Tətbiq açılan kimi birbaşa əsl terminal gəlir, Alpine Linux hazır işləyir, Debian, Ubuntu, Arch, Fedora və Kali isə lazım olanda əlavə edilir. Tətbiqin içində dil serveri dəstəkli kod redaktoru, fayl meneceri, SSH müştərisi, APK yığmaq və dəyişdirmək üçün alətlər, media alətləri və yalnız Nibras-da olan çoxlu əmr var. Ağır alətlər yalnız siz istəyəndə yükləndiyi üçün tətbiqin özü kiçik qalır.

## 2. Quraşdırma və ilk açılış

1. APK-nı birbaşa buradan yükləyin: https://github.com/nibrascode/nibras-terminal/releases/latest/download/nibras-terminal.apk
Kamera, mikrofon, SMS, kontakt və yer yalnız həmin əmri işlədəndə soruşulur, tətbiq açılarkən yox.
Avtomatik yeniləmə (Obtainium): https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/nibrascode/nibras-terminal
2. Faylı açın və Android soruşanda "Naməlum tətbiqləri quraşdırmaq" icazəsini verin.
3. İlk açılışda Nibras Terminal dil seçimi ekranını göstərir. Bütün dillər öz adları ilə yazılıb, telefonunuzun dili isə artıq seçilmiş olur. Telefonunuzun dili siyahıda yoxdursa, ingilis dili istifadə olunur.
4. Daxili Alpine Linux mühiti avtomatik hazırlanır və terminal açılır.

Dili istənilən vaxt `lang` əmri ilə və ya Ayarlarda dəyişə bilərsiniz.

## 3. Əsaslar

- Sessiyalar, mühitlər, alətlər və ayarlar olan menyunu açmaq üçün ekranın sol kənarından sürüşdürün və ya əlavə düymələr sırasındakı `☰` düyməsinə toxunun.
- Sessiyanın adını dəyişmək və ya onu bağlamaq üçün üzərinə uzun basın. Mühiti (Alpine, Debian, Ubuntu və ya Android shell) seçmək üçün "Yeni sessiya" düyməsinə uzun basın.
- Əlavə düymələr sırasında `ESC`, `TAB`, `CTRL`, `ALT`, ox düymələri və başqaları var. `CTRL` və `ALT` növbəti düyməyə qədər basılı qalır.
- Səsi azaltma düyməsi `CTRL`, səsi artırma düyməsi isə əlavə düymə rolunu oynayır.
- Bütün Nibras alətlərinin menyusunu açmaq üçün `nibras`, qısa əmr siyahısı üçün isə `help` yazın.

```sh
nibras
help
```

## 4. `install` ilə alət quraşdırmaq

Alətlər APK-nın içində saxlanılmır. Bütün paketləri qısa izahla görmək üçün `install`, birini əlavə etmək üçün isə `install <ad>` yazın. Nibras paketi olmayan proqramlar `pkg install <ad>` ilə quraşdırılır.

```sh
install
install python
install video
install dev
pkg install htop
```

## 5. Linux mühitləri (distributivlər)

Alpine Linux tətbiqin içindədir. Digər distributivlər istəyə görə yüklənir və hər biri ayrıca mühit kimi işləyir.

```sh
install debian
install ubuntu
install arch
install fedora
install kali
proot-distro list
```

## 6. Proqramlaşdırma dilləri və `run`

`run` əmri faylı uzantısından tanıyır, lazım olan aləti ilk dəfə özü quraşdırır və faylı işə salır. Python, JavaScript, TypeScript, Java, Kotlin, C, C++, Go, Rust, PHP, Ruby, Perl, Lua, Dart, R, Julia, Haskell, Elixir, Zig, Nim, Bash, PowerShell və başqa dillər dəstəklənir. Qovluq verəndə layihənin növünü (Cargo, Go modulları, npm, Gradle, CMake, Makefile və s.) özü müəyyən edir.

```sh
run hello.py
run main.c
run app.ts
run .
install typescript
install zig
```

## 7. Kod redaktoru və LSP

Faylı `edit <fayl>` əmri ilə və ya fayl menecerindən açın. Redaktor 25-dən çox dilin sintaksisini rəngləyir, açar sözləri və şablonları tamamlayır, kodu formatlayır, Markdown, HTML və Android layout önizləməsini göstərir, faylı isə ▶ düyməsi ilə işə salır.

Ağıllı tamamlama, xətaların altından xətt çəkilməsi, izahlar və tərifə keçid üçün dil serverini bir dəfə quraşdırın. Server işləyəndə status sətrində 🧠 görünür.

```sh
edit main.py
install lsp-python
install lsp-java
install lsp-kotlin
install lsp-all
```

Sözün izahını görmək üçün redaktorda onun üzərinə uzun basın. ⋯ menyusunda "Problemlər", "Kursordakı məlumat" və "Tərifə keç" bəndləri var.

## 8. Fayl meneceri

Fayl menecerini yan menyudan və ya `files` əmri ilə açın. Burada faylları kopyalamaq, köçürmək, adını dəyişmək, silmək, sıxmaq, arxivdən çıxarmaq, paylaşmaq və açmaq olar. `nibras-setup-storage` əmrini işlətdikdən sonra telefon yaddaşına da girişiniz olur.

```sh
files
nibras-setup-storage
```

## 9. SSH

Yan menyudakı SSH ekranı hostlarınızı, açarlarınızı, port yönləndirmələrini və jump hostları saxlayır. Mosh, Telnet və SFTP dəstəklənir. Telefonda SSH serveri də işə salmaq olar.

```sh
ssh user@example.com
nibras-sshd
```

Hostlar `ssh config` faylı kimi ixrac və idxal olunur, ona görə onları bulud hesabı olmadan bir cihazdan digərinə köçürə bilərsiniz.

## 10. APK alətləri və resurs redaktoru

`nibras-apk` Android tətbiqlərini telefonda yığır, açır, dəyişdirir və imzalayır.

```sh
nibras-apk wizard
nibras-apk new MyApp com.example.myapp --template kotlin
nibras-apk run MyApp
nibras-apk decompile app.apk
nibras-apk res app.apk
nibras-apk merge app.apks
nibras-apk install-split app.xapk
nibras-apk apps
nibras-apk extract com.example.app
nibras-apk test MyApp
nibras-apk lint MyApp
nibras-apk analyze app.apk
nibras-apk assets icon.png MyApp
nibras-apk perms MyApp +CAMERA
nibras-apk db com.example.myapp
nibras-apk crash com.example.myapp
nibras-apk studio MyApp
nibras-apk activity Details MyApp
nibras-apk screen list items MyApp
nibras-apk dep androidx.recyclerview:recyclerview:1.4.0 MyApp
```

Vizual resurs redaktoru (`nibras-apk res`) hər dil üçün mətnləri cədvəldə dəyişməyə, rəngləri redaktə etməyə, ikon və şəkilləri qalereyadan əvəz etməyə, tətbiqin adını, paket adını və versiyasını dəyişməyə imkan verir. Sonra bir toxunuşla tətbiq yenidən yığılır, imzalanır və quraşdırılır. `nibras-apk studio` layihə ekranıdır: fayllar, layout önbaxışı, qur və yeni activity. Axtarış, istifadə, TODO və quruluş redaktoru həmin sətirdə açır. Xətalar son Gradle xətasını açır. Qurmaq bu telefona qurur. İçəridə emulyator yoxdur. `perms` layihədə icazəni açır və ya bağlayır. `db` və `crash` başqa tətbiqi yalnız o, sənin debug quruluşun olanda və simsiz debugging qoşulanda oxuyur. Başqalarının lisenziya yoxlamasını və ya qorumasını sındıran funksiyalar qəsdən əlavə edilməyib.

## 11. Video, audio, yükləmələr və sənədlər

```sh
video merge a.mp4 b.mp4
video cut in.mp4 00:01:00 00:02:30
video compress in.mp4
audio convert in.wav out.mp3
image resize photo.jpg 50%
pdf merge a.pdf b.pdf
download https://example.com/video
media
```

`download` əmri linkdən video, musiqi və faylları yükləyir. Zəhmət olmasa, yalnız saxlamaq hüququnuz olan məzmunu yükləyin. `media` əmri eyni işlər üçün vizual ekran açır.

## 12. Fərdiləşdirmə və rəngli yazılar

```sh
color bold red "Salam"
color rainbow "Nibras Terminal"
echo "Hazırdır" | color green
banner Nibras rainbow
theme dracula
theme custom #1e1e2e #cdd6f4
font jetbrains-mono
font size 16
cursor bar blink on
wallpaper ~/storage/dcim/photo.jpg
prompt powerline
keys dev
customize
```

`theme list`, `prompt list`, `font list` və `color list` bütün seçimləri göstərir. `customize` bütün ayarları bir menyuda açır, `reset-look` isə hər şeyi standart vəziyyətə qaytarır. Ayarlar `~/.nibras/` qovluğunda saxlanılır.

## 13. Dil əmrləri

Terminal bir neçə dildə təbii ifadələri başa düşür, böyük və kiçik hərflər fərq etmir.

```sh
lang
lang az
az dili yukle
türkçe yükle
تحميل العربية
install lang-fr
lang auto
```

Ərəb, fars və urdu dillərində ekran sağdan sola düzülür. Terminalın içində ərəb mətnini birləşmiş hərflərlə göstərmək üçün `rtl` əmrindən istifadə edin, məsələn: `cat note.txt | rtl`.

### Öz dilinizdə əmrlər

Nibras əmrlərini Azərbaycan dilində də yaza bilərsiniz. İngiliscə adlar həmişə işləyir, `ls`, `git` və `cd` kimi standart Linux əmrlərinin adı isə dəyişmir. Əmrlər diakritik işarələrlə və onlarsız işləyir, məsələn `kömək` və `komek`.

| Azərbaycanca | İngiliscə |
|---|---|
| `kömək` | `help` |
| `qur python` | `install python` |
| `sil` | `remove` |
| `yenilə` | `update` |
| `işlət hello.py` | `run hello.py` |
| `mövzu dracula` | `theme dracula` |
| `rəng red Salam` | `color red Salam` |
| `başlıq` | `banner` |
| `promt` | `prompt` |
| `fərdiləşdir` | `customize` |
| `skriptlər` | `scripts` |
| `uzaqdan` | `remote` |
| `ehtiyat` | `backup` |
| `bərpa` | `restore` |
| `öyrən` | `learn` |
| `düzəlt` | `fix` |
| `soruş` | `ask` |
| `izah` | `explain` |
| `namaz` | `prayer` |
| `səs` | `audio` |
| `endir` | `download` |
| `fayllar` | `files` |
| `redaktə` | `edit` |
| `menyu` | `menu` |
<!-- native-commands -->

## 14. Yalnız Nibras-da olan imkanlar

- `ask`, `explain` və `fix` əmrlərlə və xətalarla işləməyə kömək edir.
- `recipes` və `learn` hazır həllər və Linux dərsləri təqdim edir.
- `vault` şəxsi faylları şifrəli saxlayır, `trash` isə silməni təhlükəsiz edir.
- `quran`, `hadith` və xatırlatmalı `prayer` daxildir.
- `llm` telefonda internetsiz süni zəka söhbəti işlədir.
- `webterm` bu terminalı Wi-Fi üzərindən kompüterin brauzerində açır.
- Ekranı bölmək, üzən pəncərə və Linux masaüstü (XFCE) tətbiqin içində işləyir.
- `scripts` skript mağazasını açır. Orada hazır skriptlərə baxmaq, onları oxumaq, quraşdırmaq və işə salmaq olar.
- `remote` bu terminalı eyni Wi-Fi-dakı kompüterin brauzerində açır. Birdəfəlik link QR kod kimi də göstərilir.
- `backup drive` hostları və ayarları öz parolunuzla şifrələyib Google Drive-a və ya istənilən qovluğa saxlayır. `restore drive` onları geri qaytarır.
- `learn` interaktiv dərsləri başladır: əsl əmrləri yazırsınız və onlar avtomatik yoxlanılır.
- Ana ekran vidjetləri sevdiyiniz əmrləri bir toxunuşla işə salır, serverlərin vəziyyətini və namaz vaxtlarını göstərir.

<!-- NUMBERS:BEGIN -->
### 🔢 Nömrəli əmrlər: `n 5`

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

#### İlkin nömrələr

**Paketlər**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **1** | `pkg update && pkg upgrade` | Bütün paketləri yenilə |
| **2** | `pkg install {?}` | Paket quraşdır |
| **3** | `pkg search {?}` | Paket axtar |
| **4** | `pkg uninstall {?}` | Paketi sil ⚠️ |
| **5** | `pkg list-installed` | Quraşdırılmış paketlər |

**Fayllar və qovluqlar**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **6** | `ls -la` | Faylları göstər (ətraflı) |
| **7** | `pwd` | Hazırkı qovluğu göstər |
| **8** | `cd {?\|~}` | Qovluğa keç (boş = ev) |
| **9** | `mkdir -p {?}` | Qovluq yarat |
| **10** | `touch {?}` | Boş fayl yarat |
| **11** | `cp -r {?From} {?To}` | Fayl/qovluq kopyala |
| **12** | `mv {?From} {?To}` | Köçür və ya adını dəyiş |
| **13** | `rm -ri {?}` | Fayl/qovluq sil ⚠️ |
| **14** | `cat {?}` | Faylı göstər |
| **15** | `edit {?}` | Nibras redaktorunda aç |
| **16** | `nibras-need nano && nano {?}` | nano ilə redaktə et |
| **17** | `find . -iname {?}` | Ada görə fayl tap (məs. *.txt) |
| **18** | `grep -rn {?} .` | Fayllarda mətn axtar |
| **19** | `du -sh ./* 2>/dev/null \| sort -h \| tail -20` | Ən böyük fayl və qovluqlar |
| **20** | `df -h` | Boş yaddaş |

**Sistem**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **21** | `clear` | Ekranı təmizlə |
| **22** | `ps` | İşləyən proseslər |
| **23** | `top` | Canlı proses monitoru |
| **24** | `free -m` | Yaddaş istifadəsi |
| **25** | `uname -a` | Sistem məlumatı |
| **26** | `date` | Tarix və saat |
| **27** | `hist` | Əmr tarixçəsi |
| **28** | `nibras-info` | Telefon məlumatı |
| **29** | `nibras-battery-status` | Batareya vəziyyəti |
| **30** | `nibras-setup-storage` | Telefon yaddaşına icazə (/sdcard) |

**Şəbəkə və SSH**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **31** | `ping -c 4 {?}` | Hostu ping et |
| **32** | `curl -sI {?}` | Veb ünvanı yoxla |
| **33** | `ip addr` | Şəbəkə ünvanları |
| **34** | `nibras-wifi-connectioninfo` | Wi-Fi məlumatı |
| **35** | `hosts` | Saxlanmış SSH hostları |
| **36** | `nibras-need ssh && ssh {?user@host}` | SSH ilə qoşul |
| **37** | `nibras-need sftp && sftp {?user@host}` | SFTP aç |
| **38** | `nibras-sshd` | SSH serveri işə sal |
| **39** | `download {?URL}` | Link və ya video yüklə |

**Git**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **40** | `git status` | Git vəziyyəti |
| **41** | `git pull` | Git pull (yenilə) |
| **42** | `clone {?}` | Repozitoriyanı klonla |
| **43** | `git log --oneline -15` | Son 15 commit |
| **44** | `git diff` | Dəyişiklikləri göstər |
| **45** | `git add -A && git commit -m {?}` | Hamısını commit et |
| **46** | `git push` | Git push (göndər) ⚠️ |

**Kod**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **47** | `nibras-need python3 && python3` | Python konsolu |
| **48** | `nibras-need node && node` | Node.js konsolu |
| **49** | `run {?}` | Kod faylını işə sal (30+ dil) |

**Nibras**

| Nömrə | Əmr | Nə edir |
| ---: | --- | --- |
| **50** | `nibras` | Bütün Nibras alətlərinin menyusu |
| **51** | `files` | Fayl meneceri |
| **52** | `learn` | İnteraktiv dərslər |
| **53** | `customize` | Görünüş menyusu |
| **54** | `lang` | Dili dəyiş |
| **55** | `backup drive` | Şifrəli ehtiyat nüsxə (Drive) |
| **56** | `install` | Quraşdırıla bilən paketlər |
| **57** | `help` | Kömək: əmr siyahısı |
| **58** | `exit` | Bu sessiyanı bağla ⚠️ |

<!-- NUMBERS:END -->

## 15. İcazələr

Nibras Terminal icazəni yalnız əmrə lazım olanda istəyir. Kamera, mikrofon, məkan, kontaktlar və SMS əmrləri ilk istifadədə icazə soruşur. Yığdığınız APK fayllarını quraşdırmaq üçün "Naməlum tətbiqləri quraşdırmaq" icazəsi lazımdır. Namaz xatırlatmaları üçün "Zəngli saatlar və xatırlatmalar" icazəsi lazımdır. Bildirişlərə giriş, "Sistem ayarlarını dəyişmək" və simsiz sazlama ilə cütləşdirmə (`nibras-adb pair`) könüllüdür və yalnız onları tələb edən əmrlər tərəfindən istifadə olunur. Root olmadan Windows fayl paylaşımı 445 əvəzinə 4445 portundan istifadə edir, `sshfs` kimi FUSE tələb edən alətlər isə işləmir.

## 16. Problemlərin həlli

- Əmr tapılmırsa, onu yenə də yazın: Nibras lazım olan paketi təklif edəcək.
- Quraşdırma yarımçıq qalarsa, eyni `install` əmrini yenidən işlədin; yükləmə davam etdirilir və yoxlanılır.
- Ayar fayllarında etdiyiniz dəyişiklikləri tətbiq etmək üçün `nibras-reload-settings` yazın.
- Tətbiq gözlənilmədən bağlanarsa, xəta hesabatı `crash.txt` faylında saxlanılır və növbəti açılışda onu göstərib paylaşmaq təklif olunur. GitHub-da problem bildirəndə bu faylı əlavə edin.

## 17. Tez-tez verilən suallar

**Nibras Terminal pulsuzdurmu?** Bəli. O, açıq mənbəlidir.

**Root lazımdırmı?** Xeyr. Hər şey root olmadan işləyir; yuxarıda yazıldığı kimi, yalnız bir neçə sistem səviyyəli iş məhduddur.

**Tətbiq niyə bu qədər kiçikdir?** İçində yalnız Alpine Linux və tərcümələr var. Qalan hər şey lazım olanda `install` ilə yüklənir.

**32-bit telefonlarda işləyirmi?** Bəli. Bir APK həm arm64, həm də arm32 cihazları dəstəkləyir.

## 18. 1.0.4 əlavələri

`nibras-man` hər birini öz dilində izah edir. Qısa siyahı: `nibras-update` (release imzasını yoxlayır), `nibras-apk diff`, `nibras-allow`, `nibras-guest`, `nibras-secret`, `record`, layihədə `.nibras/keys`, `nibras-job`, `nibras-peer`, `nibras-qr-run`, `nibras-mirror`, `nibras-setup`, `nibras-import-termux`, `nibras-phrase`, `nibras-ports`. Git parolu telefondan soruşur və terminala yazmır. Saytın ilk ekranı dəyişməyib.

## 19. 1.0.5 qısa əmrlər

`use`, `here`, `jump`, `hist`, `check`, `health` yazın. Tam siyahı: `nibras-work help`. `test`, `env`, `sync`, `zip` və `fmt` sistem əmri qalır. `font` görünüşü dəyişir; ttf faylı üçün `nibras-work font fayl.ttf`. `jump`, `goto`, `clone`, `dotenv`, `again` və `palette` cari qabığı dəyişdiyi üçün funksiyadır. `incognito` o sessiyanı bərpa etmir və tarixçəyə yazmır. `snip` yalnız icazə siyahısındakı sətri, təsdiqdən sonra işlədir. `sayit` və `scan` yalnız tanınan cümləni işlədir. Layihə düyməsi və içində `; | &` və ya `$` olan çoxsətirli yapışdırma əvvəl soruşur. Saytın ilk ekranı dəyişməyib.
