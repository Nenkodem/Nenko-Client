# Nenko Client (Fabric, Minecraft 1.21.11)

Funkcje: HUD (FPS, CPS, XYZ, ping), Keystrokes, Zoom (C), Fullbright, menu (Right Shift).

## Budowanie
Wymagane: JDK 21+ oraz Gradle (albo wrapper z Fabric Example Mod).

    gradle wrapper        # jednorazowo, jesli nie masz gradlew
    ./gradlew build       # na Windows: gradlew.bat build

Gotowy plik: `build/libs/nenko-client-1.0.0.jar`.
Wrzuc go do folderu `mods` razem z Fabric Loaderem i Fabric API dla 1.21.11.
Podczas pracy: `./gradlew runClient`.

## Licencja

Wszelkie prawa zastrzezone (patrz `LICENSE` w katalogu glownym repozytorium). Kopiowanie, modyfikowanie i rozpowszechnianie bez zgody autora jest zabronione. Czcionka Poppins dziala na licencji SIL OFL 1.1.
