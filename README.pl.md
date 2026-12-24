<div align="center">

<img src="watchface/src/main/res/drawable-nodpi/preview.png" width="128" alt="">

# Nine Eleven

**Tarcza Wear OS z dużą, segmentową godziną 24 h i sylwetką samochodu w wybranym kolorze.**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![CI](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml)
[![Wydanie](https://img.shields.io/github/v/release/pi0trdotsys/WearOS-Nine-Eleven)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest)
![Wear OS 5+](https://img.shields.io/badge/Wear%20OS-5%2B-3DDC84?logo=wearos&logoColor=white)
[![Licencja](https://img.shields.io/github/license/pi0trdotsys/WearOS-Nine-Eleven)](LICENSE)

[**Pobierz**](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest) · [Opis wyglądu](docs/design.pl.md) · [Energy score](docs/energy-score.pl.md) · [Zgłoś problem](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/issues)

</div>

Nine Eleven pokazuje godzinę, kroki, temperaturę i baterię na prawie czarnym tle, z jednym kolorem akcentu. Dzięki temu szybko się ją czyta i mało obciąża baterię. Powstała dla Samsung Galaxy Watch Ultra, w Watch Face Format v2: to tylko XML i obrazy, na zegarku nie działa żaden kod.

Wygląd pochodzi z makiet w repozytorium [WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups). Jedyna celowa zmiana to godzina, zapisana cyframi siedmiosegmentowymi.

## Zrzuty ekranu

![Tarcza z pomarańczowym Porsche, niebieską Klasą G i zielonym Cybertruckiem oraz przygaszony tryb always-on](docs/readme_banner.png)

*Trzy samochody w trzech z dziewięciu motywów kolorystycznych, a po prawej tryb always-on. Obrazy rysuje skrypt projektu ([tools/gen_art.py](tools/gen_art.py)), nie są to zdjęcia zegarka. Na zegarku ikona baterii ma też kolor zależny od poziomu naładowania.*

## Funkcje

- **Duża godzina 24 h.** Cyfry siedmiosegmentowe, które odczytasz jednym spojrzeniem.
- **Żywy pierścień minut.** Łuk wypełnia się w ciągu godziny, a mały znacznik okrąża tarczę raz na minutę.
- **Kroki z paskiem celu.** Widzisz liczbę i to, ile dziennego celu już za Tobą.
- **Temperatura z dowolnego źródła.** Domyślnie Samsung Weather. To pole komplikacji, więc możesz wybrać innego dostawcę.
- **Bateria, która ostrzega kolorem.** Miętowa od 50%, bursztynowa od 15 do 49%, czerwona poniżej 15%, tak samo w każdym motywie.
- **Trzy sylwetki samochodów.** Porsche 911 GT3, Mercedes G-Wagon i Tesla Cybertruck, bez żadnych logotypów.
- **Dziewięć motywów kolorystycznych.** Osiem jednolitych akcentów i jeden gradient, *Zachód*, od pomarańczu do magenty.
- **Tryb always-on.** Czarne tło, samochód jako kontur, przygaszone segmenty i mały odczyt baterii.
- **Pole Energy score.** Z opcjonalną aplikacją pomocniczą wpiszesz wynik z Samsung Health, dotykając pola na zegarku.

## Jak zacząć

### Instalacja

Potrzebujesz `adb` na komputerze w tej samej sieci Wi-Fi co zegarek.

1. Pobierz `nine-eleven-watchface-v<wersja>.apk` z [najnowszego wydania](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest).
2. Na zegarku włącz *Opcje programisty* → *Debugowanie ADB* → *Debugowanie bezprzewodowe* i sparuj komputer (*Sparuj nowe urządzenie*, potem `adb pair <IP-zegarka>:<port-parowania>`).
3. Połącz się i zainstaluj tarczę:

   ```bash
   adb connect <IP-zegarka>:<port>
   adb install -r nine-eleven-watchface-v<wersja>.apk
   ```

4. Przytrzymaj obecną tarczę i wybierz **Nine Eleven**.

Port debugowania bezprzewodowego zmienia się po każdym wygaszeniu ekranu. Jeśli `adb connect` nie działa, odczytaj aktualny port na ekranie *Debugowanie bezprzewodowe*.

### Aktualizacja

Zainstaluj nowszy plik APK tym samym poleceniem `adb install -r`; ustawienia zostaną. Jeśli przechodzisz między plikiem z wydania a zbudowanym samodzielnie, podpisy mogą się różnić i wtedy trzeba najpierw odinstalować starą wersję.

### Budowanie ze źródeł

Potrzebujesz JDK 21 i Android SDK (API 36).

```bash
./gradlew :watchface:assembleDebug
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

## Konfiguracja

Przytrzymaj tarczę i wybierz **Dostosuj**:

| Ustawienie | Co wybierasz |
|---|---|
| **Kolor** | *Ember* (domyślny), *Crimson*, *Bursztyn*, *Kwas*, *Lód*, *Magenta*, *Mięta*, *Biel* albo gradient *Zachód* |
| **Samochód** | jedną z trzech sylwetek, z małym podglądem |
| **Temperatura** | dostawcę danych. Samsung Weather powinien być już ustawiony; jeśli nie, wybierz go tutaj |
| **Energy score** | *Energy score* z opisanej niżej aplikacji pomocniczej; trzeba go raz wybrać ręcznie. Bez niej zostaw pole puste, będzie pokazywać `--` |

## Energy score

Samsung Health nie udostępnia wyniku Energy score tarczom, a ani Watch Face Format, ani sam zegarek nie dają innego sposobu na jego odczyt. Dlatego w repozytorium są dwie opcjonalne aplikacje pomocnicze:

- **`energy-bridge-watch`** dodaje na zegarku dostawcę *Energy score*. Dotknij pola ENERGIA, ustaw liczbę bezelem, koronką albo przyciskami − i +, a pole i jego pasek ją pokażą. Telefon nie jest do tego potrzebny.
- **`energy-bridge-companion`** to aplikacja na telefon, która odczytuje wynik z Samsung Health i wysyła go do zegarka. Na sprawdzonych urządzeniach (Galaxy Watch Ultra i telefon Xiaomi/POCO) dane **nie docierają do zegarka**, choć telefon zgłasza sukces. Plik APK dołączony do wydań jest zbudowany bez biblioteki Samsunga, więc wysyła tylko wartość testową.

Co zostało sprawdzone, jaka jest prawdopodobna przyczyna i jak zbudować obie aplikacje: [docs/energy-score.pl.md](docs/energy-score.pl.md).

## Prywatność

Tarcza nie ma własnego kodu (`android:hasCode="false"`), więc nie może niczego wysłać. Pokazuje tylko kroki, baterię i dane komplikacji, które dostaje od zegarka. Opcjonalna aplikacja na telefon odczytuje dzisiejszy Energy score z Samsung Health za Twoją zgodą i wysyła go tylko do połączonego zegarka.

## Technologie

- Watch Face Format v2 (deklaratywny XML), Wear OS 5 lub nowszy (`minSdk 34`, `targetSdk 36`)
- Gradle z Kotlin DSL i trzy moduły: `watchface`, `energy-bridge-watch` (Java), `energy-bridge-companion` (Kotlin i Java, Android 10+)
- Samsung Health Data SDK w aplikacji na telefon; Samsung nie pozwala rozpowszechniać tego pliku, więc nie ma go w repozytorium
- Python z bibliotekami NumPy i Pillow do rysowania grafiki

## Dla deweloperów

| Ścieżka | Co tam jest |
|---|---|
| `watchface/src/main/res/raw/watchface.xml` | cała tarcza |
| `tools/gen_art.py`, `tools/cars.py` | rysują tło, pierścień, samochody i podgląd |
| `tools/gen_companion_icon.py` | rysuje ikonę aplikacji na telefon |
| `energy-bridge-watch/`, `energy-bridge-companion/` | opcjonalne aplikacje Energy score |

Po zmianie grafiki uruchom `python3 tools/gen_art.py` i zbuduj tarczę ponownie. Układ, kolory, grafikę oraz sprawdzanie schematu i pamięci opisuje [docs/design.pl.md](docs/design.pl.md).

CI buduje tarczę i `energy-bridge-watch`. Pomija aplikację na telefon, bo ta wymaga pliku od Samsunga.

## Status projektu

Projekt aktywny. Sprawdzony na jednym zegarku, Galaxy Watch Ultra z Androidem 16 i One UI 8 Watch, w zwykłym trybie i w always-on. Znane ograniczenia:

- Napisy na tarczy i w jej edytorze są tylko po polsku.
- Energy score trzeba wpisywać ręcznie, bo telefon nie potrafi dostarczyć go do zegarka.
- Aplikacja pomocnicza na zegarek nie jest dołączona do wydań, więc trzeba ją zbudować samodzielnie.

## Licencja

[MIT](LICENSE). Dołączone fonty mają własną licencję SIL OFL 1.1 (teksty w [`licenses/`](licenses)): [Saira Condensed](https://fonts.google.com/specimen/Saira+Condensed), [IBM Plex Mono](https://fonts.google.com/specimen/IBM+Plex+Mono) i [DSEG7 Classic](https://github.com/keshikan/DSEG).

Nazwy samochodów tylko opisują kształt nadwozia i pojawiają się wyłącznie w edytorze, nigdy na tarczy. Sylwetki nie zawierają loga, emblematu ani nazwy żadnego producenta.
