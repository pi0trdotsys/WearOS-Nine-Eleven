# Energy score

[🇬🇧 English](energy-score.md) · 🇵🇱 Polski

Część projektu [Nine Eleven](../README.pl.md). Ta strona wyjaśnia, dlaczego tarcza sama nie pokaże wyniku Energy score z Samsung Health, co robią dwie aplikacje pomocnicze i co zostało sprawdzone.

## Dlaczego nie ma gotowego źródła

Watch Face Format nie ma systemowego źródła danych dla Energy score. Dostępne źródła zdrowotne to dokładnie `STEP_COUNT`, `STEP_GOAL`, `STEP_PERCENT`, `HEART_RATE` i `HEART_RATE_Z` (plik `xsd/2/common/attributes/sourceType.xsd` w [google/watchface](https://github.com/google/watchface)). Wynik mógłby pochodzić tylko z **komplikacji** udostępnianej przez Samsung Health.

Sprawdzone na Galaxy Watch Ultra poleceniem `dumpsys package com.samsung.android.wear.shealth`: Samsung Health rejestruje komplikacje kroków, SpO2, snu, stresu, tętna, ćwiczeń i innych danych, **ale nie Energy score**. Żaden inny pakiet na zegarku też go nie udostępnia. To nie jest błąd tarczy: takiego dostawcy nie ma w tym oprogramowaniu.

Pole ENERGIA przyjmuje `SHORT_TEXT`, `RANGED_VALUE`, `GOAL_PROGRESS` i `EMPTY`. Jeśli Samsung Health kiedyś doda dostawcę, zadziała bez zmian. Do tego czasu pole pokazuje `--`, chyba że zainstalujesz aplikację pomocniczą.

## Aplikacje pomocnicze

- **`energy-bridge-watch`** (zegarek). `EnergyScoreComplicationService` rejestruje dostawcę typu `RANGED_VALUE` (0–100). Typ liczbowy ma znaczenie: 16-segmentowy pasek liczy wypełnienie tylko z liczb, więc przy zwykłym tekście byłby pusty. `EnergyScoreDataListenerService` nasłuchuje w Wear OS Data Layer pod adresem `/nine-eleven/energy-score`, zapisuje wartość w `EnergyScoreStore` i prosi system o odświeżenie pola.
- **Wpisywanie ręczne.** `EnergyScoreEntryActivity` w tej samej aplikacji ustawia wartość bezpośrednio na zegarku: obrotowym bezelem, koronką albo przyciskami − i +. Otwiera się z listy aplikacji albo po dotknięciu pola ENERGIA.
- **`energy-bridge-companion`** (telefon). Jeden przycisk odczytuje wynik z Samsung Health i wysyła go do zegarka na dwa sposoby: `DataClient.putDataItem()` i `MessageClient.sendMessage()`.

Pole `energy` w `watchface.xml` wskazuje tego dostawcę w `DefaultProviderPolicy`. Na testowanym zegarku automatyczny wybór **nie zadziałał**, więc trzeba raz wybrać *Energy score* w edytorze. Sam zapis jest zgodny ze specyfikacją Watch Face Format.

## Co działa, a co nie

Sprawdzone 18 sierpnia 2026 na zegarku Galaxy Watch Ultra i telefonie Xiaomi/POCO:

| Krok | Wynik |
|---|---|
| Dostawcę widać w edytorze tarczy i można go wybrać | działa |
| Telefon: `putDataItem()` kończy się powodzeniem, z właściwym węzłem i ścieżką | działa, potwierdzone w logu (`putDataItem succeeded: wear://<id>/nine-eleven/energy-score`) |
| Zegarek: `EnergyScoreDataListenerService.onDataChanged()` zapisuje wartość | **nie dociera**: plik `shared_prefs/energy_score.xml` nigdy nie powstaje na zegarku |

Po drodze naprawione zostały trzy prawdziwe błędy:

1. Manifest `energy-bridge-watch` miał filtr `<data android:pathPrefix="...">` przy akcji `BIND_LISTENER`. Intencja, która łączy się z usługą, nigdy nie niesie tego adresu, więc filtr całkowicie blokował usługę. Ścieżki trzeba sprawdzać w kodzie, w `onDataChanged`.
2. Telefon wysyłał na `/energy_score`, a zegarek czekał na `/nine-eleven/energy-score`.
3. Aplikacji na telefonie nie było widać: czarny tekst na czarnym tle, odziedziczony z `Theme.DeviceDefault` w MIUI. Wcześniejsze dotknięcia nie trafiały w przycisk, bo nikt go nie widział.

Dane nadal nie docierały do zegarka. Każda próba kończyła się tak samo: telefon zgłaszał sukces, a zegarek nic nie widział.

| Próba | Wynik |
|---|---|
| Zainstalowanie *Wear OS by Google* obok Galaxy Wearable | zegarek jest widoczny (`getConnectedNodes()` zwraca „Galaxy Watch Ultra”), **bez zmiany w dostarczaniu** |
| `MessageClient.sendMessage()` jako druga droga obok `DataClient.putDataItem()` | telefon zgłasza sukces do właściwego węzła, **bez zmiany w dostarczaniu** |
| Sprawdzenie na zegarku przez `run-as` | `shared_prefs/energy_score.xml` nigdy nie powstaje, więc usługa nie jest wywoływana, choć proces aplikacji działa i nie jest zamrożony |

Dwa osobne mechanizmy Google zawiodły tak samo mimo potwierdzonego sukcesu na telefonie. Wskazuje to na ograniczenie zamkniętego mostu Samsunga (usługa `StDataLayerListener` widoczna w logach zegarka obsługuje tylko własne ścieżki Samsunga), a nie na coś, co obejdzie kolejne API.

## Odczyt wyniku na zegarku

To też nie jest możliwe. `EnergyScoreType` istnieje tylko w **Samsung Health Data SDK**, które [działa na telefonie](https://developer.samsung.com/health/data/guide/introduction.html). **Health Services**, osobne API na zegarek, daje bieżące dane z czujników, na przykład tętno albo kroki w czasie treningu, bez dziennego wyniku. Health Connect od Google nie synchronizuje Energy score: są w nim kroki, sen i tętno, ale nie własne wyniki Samsunga.

## Odczyt wyniku na telefonie

`SamsungEnergyScoreReader.kt` czyta `EnergyScoreType` przez Samsung Health Data SDK (`com.samsung.android.sdk.health.data`). Gdy nie dostanie wartości, `MainActivity.java` wysyła stałą `85` jako wartość testową, a pasek statusu zawsze mówi, czy liczba jest prawdziwa.

SDK nie jest zależnością Mavena. Samsung udostępnia je jako plik `.aar` osobom z kontem Samsung Developer i nie pozwala go rozpowszechniać, więc nie ma go w tym repozytorium. Skąd go wziąć, gdzie umieścić i jak włączyć tryb deweloperski w Samsung Health: [energy-bridge-companion/libs/README.md](../energy-bridge-companion/libs/README.md) (po angielsku).

Bez tego pliku `:energy-bridge-companion:compileDebugKotlin` kończy się błędem „Unresolved reference”. Tak ma być. Kod został skompilowany z tymczasowymi zamiennikami o takich samych sygnaturach. Niepewna pozostaje jedna linia, dokładna nazwa pola z wynikiem w `HealthDataPoint`, i jest oznaczona komentarzem w kodzie.

Nawet prawdziwy odczyt na telefonie **nie dotrze do zegarka**, bo opisany wyżej problem jest w przesyłaniu, a nie w źródle liczby.

Plik APK na telefon dołączony do wydania 1.0.2 zbudowano bez SDK, więc zawsze wysyła wartość testową.

## Budowanie i instalacja

Najpierw umieść plik `.aar` w `energy-bridge-companion/libs/` albo zbuduj tylko aplikację na zegarek.

```bash
./gradlew :energy-bridge-watch:assembleDebug :energy-bridge-companion:assembleDebug
adb -s <zegarek> install -r energy-bridge-watch/build/outputs/apk/debug/energy-bridge-watch-debug.apk
adb -s <telefon> install -r energy-bridge-companion/build/outputs/apk/debug/energy-bridge-companion-debug.apk
```

Telefon łączy się z `adb` tak samo jak zegarek: *Opcje programisty* → *Debugowanie bezprzewodowe* → *Sparuj nowe urządzenie* → `adb pair`, potem `adb connect` z portem z głównego ekranu tej opcji.
