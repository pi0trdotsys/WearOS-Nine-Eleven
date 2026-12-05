<p align="center">
  <img alt="Trzy warianty tarczy oraz tryb always-on" src="docs/readme_banner.png" width="100%">
</p>

# Nine Eleven (WearOS-Nine-Eleven)

**Wear OS watch face with a 24 h seven-segment clock (Watch Face Format) · Tarcza Wear OS z 24-godzinnym zegarem 7-segmentowym (Watch Face Format)**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![CI](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/pi0trdotsys/WearOS-Nine-Eleven)](LICENSE)
<img alt="Watch Face Format" src="https://img.shields.io/badge/Watch%20Face%20Format-v2-8e929a?style=flat-square&labelColor=08090f">
<img alt="Wear OS" src="https://img.shields.io/badge/Wear%20OS-5%2B-fb6d27?style=flat-square&labelColor=08090f">
<img alt="Device" src="https://img.shields.io/badge/Galaxy%20Watch-Ultra-4fd1ff?style=flat-square&labelColor=08090f">

<p align="center"><sub>Trzy sylwetki × trzy z ośmiu akcentów, plus tryb always-on po prawej — renderowane bezpośrednio z <code>tools/gen_art.py</code>, więc obrazek zgadza się piksel w piksel z tym, co faktycznie rysuje tarcza.</sub></p>

Tarcza dla **Samsung Galaxy Watch Ultra** (Wear OS 5+ / One UI 6 Watch+), w
**Watch Face Format v2** — deklaratywny XML, zero kodu, mały pakiet, niskie
zużycie baterii.

Wygląd przeniesiony 1:1 z zaakceptowanych makiet TypeScript ([WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups), komponent `WatchFace.tsx`, "future tech
minimalism"): prawie czarne tło, jeden akcent w kolorze ember,
włosowe linie podziału, drobne, szeroko rozstawione wersaliki. Jedyne
odstępstwo od makiety — na wyraźną prośbę — to godzina w foncie
siedmiosegmentowym (DSEG7) zamiast proporcjonalnego Saira Condensed z makiety.

## Funkcje

| Element | Źródło |
| --- | --- |
| Godzina, 24 h, siedmiosegmentowo | `[HOUR_0_23_Z]` : `[MINUTE_Z]` |
| Pierścień minutowy + żywy łuk postępu | `<Arc>` + `Transform` na `[MINUTE]`/`[SECOND]` |
| Kroki | `[STEP_COUNT]` |
| Temperatura | konfigurowalna komplikacja (Samsung Weather) |
| Bateria (zawsze w akcencie, czerwona < 15%) | `[BATTERY_PERCENT]` |
| **Energy score** | slot komplikacji — patrz niżej |
| 3 sylwetki samochodów | `ListConfiguration` |
| 8 kolorów akcentu + 1 gradient | `ColorConfiguration` |

- Tryb always-on (AOD)
- Opcjonalne moduły `energy-bridge-watch` / `energy-bridge-companion` budujące własnego dostawcę komplikacji Energy score (stan transportu opisany niżej)

## Technologie

- Watch Face Format v2 (deklaratywny XML), Wear OS 5+, `minSdk 34` / `targetSdk 36` dla modułów po stronie zegarka
- Wielomodułowy projekt Gradle (Kotlin DSL): `watchface`, `energy-bridge-watch` (Java), `energy-bridge-companion` (Kotlin/Java, telefon, `minSdk 29`)
- Samsung Health Data SDK (aplikacja towarzysząca na telefonie, plik `.aar` nie jest w repo)
- Narzędzia w Pythonie (`tools/gen_art.py`, `tools/cars.py`, `tools/gen_companion_icon.py`) do proceduralnego generowania grafiki
- Fonty: Saira Condensed, IBM Plex Mono, DSEG7 Classic (SIL OFL 1.1)

## Jak zacząć

Budowanie i instalacja tarczy (szczegóły w sekcji [Budowanie i instalacja](#budowanie-i-instalacja)):

```bash
./gradlew :watchface:assembleDebug
adb connect <IP-zegarka>:<port>
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

Gotowe pliki APK są dołączone do [najnowszego wydania](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest).

## Status projektu

Aktywny

## Licencja

MIT — zob. [LICENSE](LICENSE). Dołączone fonty mają licencję SIL OFL 1.1, zob. `licenses/`.

---

## Samochody

Trzy sylwetki zainspirowane rozpoznawalnymi nadwoziami: **Porsche 911 GT3**,
**Mercedes G-Wagon**, **Tesla Cybertruck**.

Nazwy modeli są **opisowe i widoczne wyłącznie w edytorze tarczy** (lista
wyboru, obok miniatury-podglądu sylwetki), nigdy na samej tarczy — dokładnie
tak, jak traktuje je kontrakt `CarSpec.name` w makiecie. Żadna grafika nie
zawiera loga, emblematu ani
napisu producenta — to własne ilustracje zbudowane z proporcji charakterystycznych
dla danego stylu nadwozia (rozstaw osi, wysokość linii dachu, zwisy,
wysokość jazdy), nie kalka zdjęcia czy cudzej grafiki.

Każde auto to jedna płaska biała sylwetka + cienka linia detalu (np. rowek
szyby, linia boczna, słupek drzwi) + koła rysowane programowo
(obręcz, 8 szprych, piasta) — jeden komplet obrazków barwiony `tintColor`
obsługuje wszystkie 8 motywów kolorystycznych.

---

## Energy score — istotne zastrzeżenie

Watch Face Format **nie ma** systemowego źródła danych dla Energy score
Samsung Health. Dostępne źródła zdrowotne to dokładnie `STEP_COUNT`,
`STEP_GOAL`, `STEP_PERCENT`, `HEART_RATE`, `HEART_RATE_Z`
(`tools/wff/xsd/2/common/attributes/sourceType.xsd`). Energy score da się
pokazać wyłącznie przez **komplikację** wystawianą przez Samsung Health.

Sprawdzone bezpośrednio na Galaxy Watch Ultra (`dumpsys package
com.samsung.android.wear.shealth`): Samsung Health rejestruje komplikacje dla
kroków, SpO2, snu, stresu, tętna, ćwiczeń itd. — **ale nie dla Energy score**.
Żaden pakiet w systemie nie wystawia takiego dostawcy. To nie jest błąd w tej
tarczy — provider fizycznie nie istnieje na tym oprogramowaniu.

Slot `ENERGIA` obsługuje `SHORT_TEXT`, `RANGED_VALUE`, `GOAL_PROGRESS` i
`EMPTY`, więc gdy Samsung Health kiedyś zacznie go udostępniać, zadziała bez
zmian. Do tego czasu pole pokazuje `--`, o ile poniższy mostek nie jest
zainstalowany i skonfigurowany.

### `energy-bridge-watch` / `energy-bridge-companion` — własny provider

Ponieważ dostawca nie istnieje, te dwa moduły go **budują**:

* **`energy-bridge-watch`** (na zegarku) — `EnergyScoreComplicationService`
  wystawia się w systemie jako dostawca komplikacji `RANGED_VALUE` (0–100),
  nie zwykły `SHORT_TEXT` — dzięki temu 16-segmentowy pasek pod ENERGIĄ,
  który liczy wypełnienie tylko z typów liczbowych, faktycznie się zapala
  zamiast zostać puste (numer w środku pola i tak pochodzi z tego samego
  jawnie ustawionego tekstu, więc wygląda identycznie jak wcześniej).
  `EnergyScoreDataListenerService` nasłuchuje przez Wear OS Data Layer na
  ścieżce `/nine-eleven/energy-score`, zapisuje wartość w
  `EnergyScoreStore` i prosi system o odświeżenie komplikacji.
* **`energy-bridge-companion`** (na telefonie) — jeden przycisk, który
  wysyła wartość przez `Wearable.getDataClient().putDataItem(...)`.
* **wpisywanie ręczne** — `EnergyScoreEntryActivity` (w `energy-bridge-watch`)
  ustawia wartość bezpośrednio na zegarku (obrotowy bezel/korona albo −/+);
  otwiera się z szuflady aplikacji albo dotknięciem pola ENERGIA na tarczy.

Slot `energy` w `watchface.xml` ma `DefaultProviderPolicy` wskazujący na ten
provider jako domyślny — na testowanym Galaxy Watch Ultra automatyczny wybór
**nie zadziałał** (trzeba raz wskazać „Energy Score” ręcznie w edytorze;
sam kod jest poprawny i zgodny ze specyfikacją WFF).

**Stan zweryfikowany na żywo (18 sierpnia 2026, Galaxy Watch Ultra +
telefon Xiaomi/POCO):**

| Etap | Status |
| --- | --- |
| Provider widoczny i wybieralny w edytorze tarczy | ✅ potwierdzone |
| Telefon → `putDataItem()` → sukces, poprawny węzeł, poprawna ścieżka | ✅ potwierdzone logiem (`putDataItem succeeded: wear://<id>/nine-eleven/energy-score`) |
| Zegarek → `EnergyScoreDataListenerService.onDataChanged()` → zapis do `EnergyScoreStore` | ❌ **nie dociera** — plik `shared_prefs/energy_score.xml` nigdy nie powstaje na zegarku |

Po drodze naprawione zostały trzy prawdziwe błędy:

1. `energy-bridge-watch/.../AndroidManifest.xml` — filtr `<data
   android:pathPrefix="...">` na `intent-filter` z akcją `BIND_LISTENER`.
   Intencja *wiążąca* usługę nigdy nie niesie tego URI, więc taki filtr
   blokował powiązanie usługi w ogóle. Filtrowanie ścieżki należy do kodu
   (`onDataChanged`), nie do manifestu.
2. `energy-bridge-companion` wysyłał na `/energy_score`, `energy-bridge-watch`
   czekał na `/nine-eleven/energy-score` — różne ścieżki, zero szans na
   dopasowanie.
3. UI w `energy-bridge-companion` był niewidoczny (czarny tekst na czarnym
   tle, dziedziczone z `Theme.DeviceDefault` na tym MIUI) — każde
   wcześniejsze dotknięcie trafiało w pustkę, bo przycisku po prostu nie było
   widać.

Mimo tych poprawek dane **nie docierały** na zegarek — trzy niezależne próby
transportu telefon→zegarek, wszystkie z tym samym wynikiem (telefon zgłasza
sukces, zegarek nie widzi nic):

| Próba | Wynik |
| --- | --- |
| A. Zainstalowanie „Wear OS by Google” obok Galaxy Wearable | Zainstalowane, węzeł zegarka widoczny (`getConnectedNodes()` zwraca „Galaxy Watch Ultra”) — **bez zmiany w dostarczaniu** |
| B. `MessageClient.sendMessage()` jako druga, niezależna ścieżka obok `DataClient.putDataItem()` | Telefon zgłasza sukces do poprawnego węzła (`[MessageClient] sent to Galaxy Watch Ultra`) — **bez zmiany w dostarczaniu** |
| Weryfikacja bezpośrednia (`run-as` na zegarku) | `shared_prefs/energy_score.xml` nigdy nie powstaje — potwierdzone, że `EnergyScoreDataListenerService` nigdy nie zostaje wywołany, mimo że proces aplikacji żyje i nie jest zamrożony |

Dwie różne, niezależne implementacje Google (DataClient i MessageClient)
zawiodły identycznie, mimo potwierdzonego sukcesu po stronie telefonu — to
wskazuje na ograniczenie w zamkniętym moście Samsunga (widoczna w logach
zegarka usługa `StDataLayerListener`, która obsługuje wyłącznie własne,
wewnętrzne ścieżki Samsunga), a nie na coś, co da się obejść kolejnym API.

### D. Odczyt lokalnie na zegarku — sprawdzone, nie istnieje

Zbadałem, czy Energy Score da się odczytać bezpośrednio na zegarku, żeby
ominąć most telefon↔zegarek w ogóle. Źródło:
[developer.samsung.com/health/data](https://developer.samsung.com/health/data/guide/introduction.html).

**Nie da się.** `EnergyScoreType` istnieje i jest udokumentowany, ale wyłącznie
w **Samsung Health Data SDK działającym na telefonie** ("available on all
Samsung smartphones and non-Samsung Android smartphones" — ani słowa o Wear
OS). Osobne API na zegarek, **Health Services**, obsługuje tylko żywe dane z
czujników (puls, kroki w trakcie treningu) — nie ma w nim własnego,
skomponowanego wyniku dnia. To spójne z tym, że Energy Score to własny
algorytm Samsunga, nie surowy odczyt czujnika. Sprawdziłem też Health
Connect (Google) jako alternatywę — Energy Score nie jest wśród
synchronizowanych typów (kroki, sen, tętno, tak; własne wyniki Samsunga, nie).

### Prawdziwy odczyt na telefonie — podłączony, wymaga Twojego kroku

Skoro nie da się ominąć telefonu, podłączyłem prawdziwe źródło zamiast
zaślepki `85`: **`SamsungEnergyScoreReader.kt`** czyta `EnergyScoreType`
przez Samsung Health Data SDK (`com.samsung.android.sdk.health.data`) i
zastępuje starą stałą wartość w `MainActivity.java` — pasek statusu zawsze
mówi wprost, czy odczytana wartość jest prawdziwa, czy to fallback.

To wymaga jednego ręcznego kroku, którego nie mogę zrobić za Ciebie: SDK
nie jest zależnością Mavena — Samsung rozprowadza go jako plik `.aar` do
pobrania z konta Samsung Developer, nierozprowadzalny, więc nie ma go w tym
repo (`.gitignore`). Pełna instrukcja (konto, pobranie, gdzie wrzucić plik,
włączenie trybu deweloperskiego w Samsung Health) jest w
**[energy-bridge-companion/libs/README.md](energy-bridge-companion/libs/README.md)**.

Bez tego pliku `:energy-bridge-companion:compileDebugKotlin` kończy się
błędem „Unresolved reference” (sprawdzone) — to oczekiwane, nie błąd.
Weryfikowałem samą logikę (interop Kotlin/Java, budowę zapytania,
callback) kompilując ją przeciw tymczasowym atrapom o identycznych
sygnaturach — to się kompiluje czysto; niepewna pozostaje jedna linia
(dokładna nazwa akcesora do wartości wyniku w `HealthDataPoint`), oznaczona
komentarzem wprost w kodzie.

**Nawet po podłączeniu prawdziwych danych na telefonie, wciąż nie dotrą one
na zegarek** — problem opisany wyżej (A/B) jest w transporcie, nie w źródle
danych. To dwie osobne rzeczy: skąd bierze się liczba, i czy dojdzie do
zegarka.

## Temperatura

W przeciwieństwie do Energy score, dostawca **istnieje**: `com.samsung.
android.watch.weather` rejestruje komplikacje `WeatherComplicationService`
(`SHORT_TEXT`/`LONG_TEXT`) oraz osobne dla temperatury odczuwalnej, UV i
opadów. Pole `TEMP` to slot komplikacji z tymi samymi typami — dotknij go w
edytorze i wybierz dostawcę. (Wcześniejsza wersja czytała `[WEATHER.
TEMPERATURE]` na sztywno; to źle działało, bo zależało od uprawnienia
lokalizacji appki Pogoda, a przede wszystkim nie było niczego do wyboru w
edytorze — źródło zamiast slotu.)

---

## Konfiguracja na zegarku

Przytrzymaj tarczę → **Dostosuj**:

* **Kolor** — 8 płaskich akcentów (domyślnie *Ember*, `#FB6D27`, jak w
  makiecie) + **Zachód** — jedyna opcja gradientowa (Ember → Magenta).
* **Samochód** — 3 nadwozia wymienione wyżej (z miniaturą-podglądem).
* **Complication** → `TEMP` — dotknij, wybierz dostawcę (domyślnie Samsung
  Weather powinien się podpiąć sam; jeśli nie, wybierz ręcznie).
* **Complication** → `ENERGIA` — dotknij, wybierz „Energy Score” **tylko
  jeśli** zainstalowałeś `energy-bridge-watch` (patrz wyżej). Bez tego pola
  nie ma na liście nic sensownego do wyboru i zostaje `--`.

---

## Gradient (Zachód)

WFF v2 ma natywne gradienty (`LinearGradient`/`SweepGradient`, wewnątrz
`Stroke`/`Fill`) — żaden dodatkowy PNG na motyw nie jest potrzebny. Każda
opcja koloru niesie **dwa** wpisy w `colors` (dla 8 płaskich motywów to
zwykły duplikat tego samego hexa — `[CONFIGURATION.theme.0]` i `.1` są
wtedy identyczne, więc gradient sam się degeneruje do płaskiego koloru),
a *Zachód* jako jedyny ma tam dwa różne odcienie. Objęte gradientem: pierścień
minutowy (`SweepGradient` rozpięty na całej tarczy 0–360°, sekundnik
przesuwa się tylko po nim), pasek Energy Score i pasek celu kroków
(`LinearGradient` na `Fill`), sekundnik, oraz sylwetka auta — ta ostatnia
bez żadnych nowych rastrów: biały PNG samochodu (ten sam co zawsze) służy
jako `renderMode="MASK"`, przez który prześwituje gradientowy prostokąt
narysowany pod spodem.

## Bateria — sygnalizacja kolorem

Ikona baterii nie idzie za motywem — sygnalizuje **poziom naładowania**
niezależnie od wybranego koloru, żeby czytać się tak samo przy każdym z 9
motywów: **mięta ≥50%**, **bursztyn 15–49%**, **czerwień <15%** (ten sam
`<Condition>`/`<Compare>`/`<Default>`, teraz z dwoma progami zamiast
jednego).

---

## AOD

Czarne tło, auto jako kontur w kolorze akcentu (bez szprych, samo kółko na
kole), zegar nad wygaszonym polem segmentów `88:88`, drobny odczyt baterii
pod zegarem, tylko główne znaczniki pierścienia — zmierzone zużycie: 2,6 MB.

---

## Budowanie i instalacja

```bash
./gradlew :watchface:assembleDebug
```

```bash
adb connect <IP-zegarka>:<port>
```

```bash
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

APK ma ~557 kB. Na zegarku włącz wcześniej *Opcje programisty* →
*Debugowanie ADB* → *Debugowanie bezprzewodowe*. Port debugowania
bezprzewodowego zmienia się po każdym wygaszeniu ekranu — jeśli `adb connect`
nie łapie połączenia, zeskanuj urządzenie ponownie albo odczytaj port na
ekranie *Debugowanie bezprzewodowe*.

### Opcjonalnie: mostek Energy Score

Dwa dodatkowe moduły — jeden na zegarek, jeden na telefon (patrz sekcja
„Energy score” wyżej o ich obecnym, tylko częściowo zweryfikowanym stanie —
transport telefon→zegarek nie działa na testowanym sprzęcie, niezależnie od
tego skąd telefon bierze liczbę).

`energy-bridge-companion` wymaga pliku `.aar` Samsung Health Data SDK,
którego nie ma w tym repo — zobacz
**[energy-bridge-companion/libs/README.md](energy-bridge-companion/libs/README.md)**
zanim spróbujesz go zbudować, inaczej dostaniesz błąd kompilacji Kotlina
(oczekiwany, opisany tam).

```bash
./gradlew :energy-bridge-watch:assembleDebug :energy-bridge-companion:assembleDebug
```

```bash
adb -s <zegarek> install -r energy-bridge-watch/build/outputs/apk/debug/energy-bridge-watch-debug.apk
adb -s <telefon> install -r energy-bridge-companion/build/outputs/apk/debug/energy-bridge-companion-debug.apk
```

Telefon podłącza się do adb tak samo jak zegarek: *Opcje programisty* →
*Debugowanie bezprzewodowe* → *Sparuj nowe urządzenie* → `adb pair`, potem
`adb connect` na porcie z głównego ekranu tej opcji.

---

## Weryfikacja

Oba narzędzia z repo [`google/watchface`](https://github.com/google/watchface):

```bash
java -jar tools/wff/wff-validator.jar 2 watchface/src/main/res/raw/watchface.xml
```

```bash
java -jar tools/wff/memory-footprint.jar --watch-face watchface/build/outputs/apk/debug/watchface-debug.apk --ambient-limit-mb 10 --active-limit-mb 100
```

Stan: walidacja schematu **PASS**, budżet pamięci **PASS** (2,2 MB aktywny,
2,6 MB ambient), zweryfikowane na żywo na Galaxy Watch Ultra (SM-L705F, Android
16 / One UI 8 Watch) w obu trybach.

---

## Grafika

Nic nie jest zdjęciem ani obrysem cudzej grafiki — wszystko rysowane
proceduralnie:

```bash
python3 tools/gen_art.py
```

**[tools/cars.py](tools/cars.py)** — profile trzech nadwozi. Każde auto to
`top_spec` (dach/maska/nos/tył, od jednego koła do drugiego) + `sill`
(wysokość progu) + promień każdego koła. `body()` sam dobudowuje pełną,
zamkniętą sylwetkę, wcinając łuk nadkola przy każdym kole tak, by opona
zawsze siedziała we właściwym wycięciu — pierwsza wersja tego pomijała i
koła "odklejały się" od nadwozia.

**[tools/gen_art.py](tools/gen_art.py)** — rasteryzacja (4× nadpróbkowanie,
Lanczos): paleta (próbkowana z faktycznie wyrenderowanych tokenów oklch
makiety przez canvas w przeglądarce, bo WFF przyjmuje tylko hex), pierścień
minutowy ze znacznikami 00/15/30/45, tło z poświatą, 16-segmentowa maska paska
energii, podgląd.

Ilustracje są własne i **nie zawierają** logotypu, emblematu, nazwy ani
oznaczeń żadnego producenta.

**[tools/gen_companion_icon.py](tools/gen_companion_icon.py)** — ikonka
`energy-bridge-companion`: fragment własnego cyferblatu (łuk gradientowy
ember → magenta, kropka jak wskazówka sekund, trzy chipy jak pasek energii)
na tym samym prawie czarnym tle. Jedyne miejsce w projekcie, gdzie miesza się
dwa akcenty naraz — wszędzie indziej motyw ma dokładnie jeden kolor na raz.

```bash
python3 tools/gen_companion_icon.py
```

### Strojenie

```python
CAR_BOX = (80, 148, 320, 96)    # x, y, w, h w przestrzeni 480x480
ENERGY_LABEL_Y = 58
ENERGY_VALUE_Y = 74
ENERGY_BAR_Y = 126
DIVIDER_Y = 252
METRIC_LABEL_Y = 258
METRIC_VALUE_Y = 274
STEPS_BAR_Y = 314
TIME_TOP = 340
```

Po zmianie: `python3 tools/gen_art.py`, potem
`./gradlew :watchface:assembleDebug`.

---

## Układ

Przestrzeń projektowa 480×480 — natywna rozdzielczość Ultra, identyczna z
przestrzenią współrzędnych w `WatchFace.tsx`.

```
 y  58..138   energy score (dotknięcie otwiera wpisywanie ręczne)
 y 148..244   auto
 y 252        linia
 y 258..320   KROKI (pasek celu) | TEMP | BATERIA (ikona iPhone)
 y 340..432   godzina 24 h
```

## Czcionki

* [Saira Condensed](https://fonts.google.com/specimen/Saira+Condensed) — SIL OFL 1.1
* [IBM Plex Mono](https://fonts.google.com/specimen/IBM+Plex+Mono) — SIL OFL 1.1
* [DSEG7 Classic](https://github.com/keshikan/DSEG) — SIL OFL 1.1

Licencje w `licenses/`.
