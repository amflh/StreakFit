StreakFit
Minimalistyczna aplikacja Android w stylu Nothing OS.
Co zawiera wersja 1.0
czarny interfejs AMOLED (#000000), białe elementy i czerwony akcent;
dodawanie treningów i nawyków;
indywidualny harmonogram dni tygodnia dla każdej aktywności;
ręczne zaliczanie i cofanie zaliczenia;
osobne passy dla każdej aktywności, z pomijaniem dni odpoczynku;
historia zaliczeń i proste statystyki;
lokalny zapis danych na urządzeniu.
Budowanie APK bez komputera
Otwórz repozytorium GitHub na telefonie.
Wejdź w Add file → Upload files.
Rozpakuj ten ZIP i wgraj zawartość folderu StreakFit do głównego katalogu repozytorium (nie wgrywaj samego folderu jako podfolderu).
Zatwierdź Commit changes na gałęzi main.
Otwórz zakładkę Actions. Workflow „Build StreakFit APK” powinien uruchomić się automatycznie.
Po zakończeniu otwórz zakończony workflow i pobierz artefakt StreakFit-debug. W ZIP-ie będzie app-debug.apk.
Ważne
To pierwsza działająca wersja bazowa. Nie zawiera jeszcze synchronizacji z Health Connect ani powiadomień przypominających. Dane aktywności są zapisywane lokalnie na urządzeniu i nie synchronizują się między urządzeniami.
