# StreakFit 2.0

Aplikacja Android do budowania regularności w treningach i codziennych aktywnościach.

## Co nowego w wersji 2.0

- Pięć ekranów na dolnym pasku: Dzisiaj, Wszystkie, Dodaj, Mój panel i Ustawienia.
- Ekran Dzisiaj z zaliczaniem aktywności przez przesunięcie kafelka w prawo.
- Zielony wygląd zaliczonego kafelka.
- Przytrzymanie kafelka pokazuje czerwone potwierdzenie usunięcia bezpośrednio na nim.
- Wyraźny licznik serii przy każdej aktywności.
- Pełnoekranowy ekran dodawania aktywności z wyborem dni tygodnia.
- Panel profilu z własnymi danymi i statystykami: najdłuższa seria, obecna seria i liczba zaliczeń.
- Motyw czarny, biały albo zgodny z ustawieniami systemu.
- Przełącznik widoczności zaliczonych aktywności na ekranie Dzisiaj.
- Nowa ikona aplikacji.

## Dane i prywatność

Aktywności, historia zaliczeń, ustawienia i dane profilu są zapisywane lokalnie na urządzeniu w SharedPreferences. Aktualizacja zachowuje dotychczasowe aktywności i ich historię.

## Budowanie APK

1. Otwórz repozytorium na GitHubie.
2. Przejdź do zakładki **Actions**.
3. Otwórz najnowszy zakończony workflow **Build StreakFit APK**.
4. Pobierz artefakt APK z sekcji **Artifacts** i zainstaluj go na telefonie.

Projekt używa Kotlin, Jetpack Compose i Gradle 8.9.
