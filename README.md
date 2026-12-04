# LG Inventory (Fabric 1.21.4)

Zapis i przywracanie układu ekwipunku, na podstawie BK-Inventory (MIT).

- **Ctrl+I** - zapisuje cały układ (w otwartym ekwipunku: tylko najechany slot).
- **U** - przywraca układ (bez Ctrl). Działa z zamkniętym i otwartym ekwipunkiem.

Zasady przywracania: gdy układ jest już dobry, nie robi żadnych kliknięć; gdy nic nie zapisano, też nic nie klika; klika jeden raz na tick; niczego nie wyrzuca i nie startuje z przedmiotem na kursorze.

Pobranie: **Actions** -> ostatni build -> **Artifacts** -> `lg-mod`. Wrzuć `.jar` do `mods` z Fabric API i **usuń oryginalny BK-Inventory**.
