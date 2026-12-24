# Wygląd i grafika

[🇬🇧 English](design.md) · 🇵🇱 Polski

Część projektu [Nine Eleven](../README.pl.md). Jak ułożona jest tarcza, skąd biorą się kolory i obrazy oraz jak sprawdzić zmianę.

## Skąd ten wygląd

Projekt odwzorowuje komponent `WatchFace.tsx` z repozytorium [WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups): prawie czarne tło, jeden kolor akcentu, cienkie linie podziału i małe, szeroko rozstawione wersaliki. Jedyna zamierzona różnica to godzina, zapisana siedmiosegmentowym fontem DSEG7 zamiast Saira Condensed.

## Układ

Przestrzeń projektu ma 480×480, czyli tyle, ile ekran Galaxy Watch Ultra. Współrzędne są takie same jak w `WatchFace.tsx`.

```
 y  58..138   energy score (dotknij, aby wpisać)
 y 148..244   samochód
 y 252        linia
 y 258..320   KROKI (pasek celu) | TEMP | BATERIA (ikona w stylu iPhone'a)
 y 340..432   godzina, 24 h
```

## Źródła danych

| Element | Źródło w Watch Face Format |
|---|---|
| Godzina | `[HOUR_0_23_Z]` : `[MINUTE_Z]` |
| Pierścień minut z ruchomym łukiem | `<Arc>` z `Transform` na `[MINUTE]` i `[SECOND]` |
| Znacznik sekund | `[SECOND] * 6` stopni, ukryty w trybie always-on |
| Kroki i pasek celu | `[STEP_COUNT]`, `[STEP_GOAL]` |
| Temperatura | pole komplikacji, domyślnie Samsung Weather |
| Bateria | `[BATTERY_PERCENT]` |
| Energy score | pole komplikacji, zob. [energy-score.pl.md](energy-score.pl.md) |
| Samochody | `ListConfiguration` |
| Kolory | `ColorConfiguration` |

**Temperatura** celowo jest polem komplikacji. Aplikacja Samsung Weather (`com.samsung.android.watch.weather`) udostępnia `WeatherComplicationService` (`SHORT_TEXT` i `LONG_TEXT`) oraz osobnych dostawców temperatury odczuwalnej, UV i opadów. Wcześniejsza wersja czytała `[WEATHER.TEMPERATURE]` bezpośrednio. Zależało to od uprawnienia lokalizacji aplikacji Pogoda, a w edytorze nie było niczego do wyboru.

## Kolory

Każda opcja koloru ma **dwa** wpisy w `colors`. W ośmiu zwykłych motywach oba są takie same, więc każdy gradient sam zamienia się w jednolity kolor. *Zachód* to jedyny motyw z dwoma różnymi odcieniami (od Ember do Magenta).

Watch Face Format v2 sam rysuje gradienty (`LinearGradient` i `SweepGradient` wewnątrz `Stroke` albo `Fill`), więc żaden motyw nie potrzebuje dodatkowych obrazów. Gradient obejmuje:

- pierścień minut, jako jeden `SweepGradient` wokół całej tarczy; znacznik sekund tylko się po nim przesuwa,
- pasek Energy score i pasek celu kroków,
- samochód: ten sam biały PNG działa jak maska (`renderMode="MASK"`) nad prostokątem z gradientem.

**Ikona baterii** nie zależy od motywu. Zawsze pokazuje poziom naładowania: miętowa od 50%, bursztynowa od 15 do 49%, czerwona poniżej 15%.

## Tryb always-on

Czarne tło, samochód jako kontur w kolorze akcentu z prostymi kółkami zamiast kół, godzina nad przygaszonym `88:88`, mały odczyt baterii pod godziną i tylko główne znaczniki pierścienia. Zmierzone zużycie pamięci: 2,6 MB.

## Samochody

Trzy sylwetki nawiązują do znanych nadwozi: Porsche 911 GT3, Mercedes G-Wagon i Tesla Cybertruck. Kontury zostały odrysowane ze szkiców referencyjnych, które są w [`tmp/`](../tmp), i zapisane jako punkty w [tools/cars.py](../tools/cars.py). Nie mają loga, emblematu ani nazwy żadnego producenta. Nazwy modeli tylko opisują kształt i widać je wyłącznie w edytorze tarczy, obok miniatury, nigdy na samej tarczy.

Każde auto to jedna płaska biała sylwetka, cienka linia detalu (na przykład okno albo słupek drzwi) i koła rysowane przez kod: obręcz, osiem szprych i piasta. Jeden komplet białych obrazów wystarcza na wszystkie motywy, bo kolor pochodzi z prostokąta narysowanego pod spodem (zob. [Kolory](#kolory)).

## Generowanie grafiki

Wszystkie obrazy na tarczy rysują skrypty w Pythonie (NumPy i Pillow):

```bash
python3 tools/gen_art.py             # wszystkie obrazy tarczy i podgląd
python3 tools/gen_companion_icon.py  # ikona aplikacji na telefon
```

- **[tools/cars.py](../tools/cars.py)** zawiera profile samochodów. Auto to `top_spec` (dach, maska, przód i tył, od jednego koła do drugiego), `sill` (wysokość dolnej krawędzi) i promień każdego koła. `body()` domyka kontur i wycina nadkole przy każdym kole, więc opona zawsze jest na swoim miejscu.
- **[tools/gen_art.py](../tools/gen_art.py)** rysuje obrazy w czterokrotnym powiększeniu i zmniejsza je (Lanczos): pierścień ze znacznikami 00, 15, 30 i 45, tło z poświatą, maskę 16-segmentowego paska i podgląd. Paleta została pobrana z makiety w przeglądarce, bo Watch Face Format przyjmuje tylko kolory hex, a makieta używa oklch.
- **[tools/gen_companion_icon.py](../tools/gen_companion_icon.py)** rysuje ikonę aplikacji na telefon: łuk z gradientem, kropkę jak znacznik sekund i trzy kostki jak pasek energii.

### Przesuwanie elementów

Położenia to stałe w `tools/gen_art.py`, w przestrzeni 480×480. Muszą zgadzać się z `watchface.xml`:

```python
CAR_BOX = (80, 148, 320, 96)    # x, y, szerokość, wysokość
ENERGY_LABEL_Y = 58
ENERGY_VALUE_Y = 74
ENERGY_BAR_Y = 126
DIVIDER_Y = 252
METRIC_LABEL_Y = 258
METRIC_VALUE_Y = 274
STEPS_BAR_Y = 314
TIME_TOP = 340
```

Potem uruchom `python3 tools/gen_art.py` i `./gradlew :watchface:assembleDebug`.

## Sprawdzanie zmian

Oba narzędzia pochodzą z [google/watchface](https://github.com/google/watchface). Pliki `.jar` umieść w `tools/wff/`, gdzie git je pomija.

```bash
# czy XML jest zgodny ze schematem Watch Face Format v2
java -jar tools/wff/wff-validator.jar 2 watchface/src/main/res/raw/watchface.xml

# zużycie pamięci w obu trybach
java -jar tools/wff/memory-footprint.jar --watch-face watchface/build/outputs/apk/debug/watchface-debug.apk --ambient-limit-mb 10 --active-limit-mb 100
```

Ostatnie wyniki: schemat **PASS**, pamięć **PASS** (2,2 MB w zwykłym trybie, 2,6 MB w trybie always-on). Tarcza była też sprawdzona na zegarku Galaxy Watch Ultra (SM-L705F, Android 16, One UI 8 Watch) w obu trybach.
