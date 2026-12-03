# Ändringslogg

Varje version på [Releases](../../releases) har också en automatisk lista över ändringarna.

## 0.1.16
- Appen följer telefonens språk: svenska på svenska telefoner, engelska för alla andra
- Loggen och rådatan är alltid på engelska så att felrapporter ser likadana ut
- Varje version får en ändringslogg

## 0.1.14
- Batteritemperaturen visas som intervall, t.ex. 8–13 °C
- Ombordladdaren visas bara vid AC-laddning (vid DC går strömmen förbi den)
- Topp laddning/förbrukning visas bara när de inte är noll

## 0.1.12
- Rubriken syntes inte (svart text på mörk bakgrund) – rättat
- Instruktionerna gäller alla Bluetooth LE-adaptrar, med hjälptext om adaptern inte hittas

## 0.1.8
- Signerad med egen nyckel (kräver att äldre versioner avinstalleras en gång)

## 0.1.3
- Laddkabel ansluten visas rätt (verifierat på riktig EV3)
- Laddmål från batteriet och laddstationens max/aktuella spänning och ström vid DC
- Felaktiga värden för "max laddeffekt" och "beräknad laddeffekt" borttagna

## 0.1.2
- Laddstatus från laddstyrenheten (AC/DC, laddsignal, tid sedan inkoppling)
- Knappen "Dela rådata"

## 0.1.1
- Första versionen: SoC, SoH, effekt, temperaturer, cellspänningar, livstidsdata
