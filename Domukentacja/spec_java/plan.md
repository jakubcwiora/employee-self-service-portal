# Pulpit pracownika z możliwością składania wniosków

## 1. Opis problemu i użytkowników

Projekt ma na celu rozwiązać problem tworzenia, wysyłania, odbierania i odpowiadania na wnioski w firmie np. produkcyjnej.

Dostępne będą podstawowe wnioski: urlopowe, skierowania, zaświadczenie pracy, itp.

Będzie możliwość tworzenia nowych wniosków w kreatorze, dla pracowników kadrowych i administratorów sytemu.

Każdy użytkownik będzie mógł złożyć wniosek, a jego droga akceptacji będzie definiowana algorytmicznie, lub hardcoded przez osobe tworzącą wniosek.

Osoby w roli zarządzającej, będą miały opcje odpowiadania na wnioski, ew. przekierowywania ich do zastępców lub wyżej na drabince.

Pulpit będzie śledził dostępnąść (czy nie jesteśmy na chorobowym , wypoczynowym itp)

Jeśli do pracownika niedostępnego trafi wniosek, zostanie on przekierowany do jego zastępcy.

Klasy użytkowników:
Admin
CEO / kierownik kadr
Zarząd
Kadry
Kierownicy działów
Pracownicy

Stack: PostgreSQL, Spring boot Java, Angular / React, Gradle.