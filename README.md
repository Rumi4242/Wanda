# Crimson Hex – Chaos-Magie für Minecraft (Fabric 1.21.1)

Rote Chaos-Magie mit eigenen Arm-Animationen und Partikel-Effekten.

## Kräfte

| Taste | Kraft | Was passiert |
|---|---|---|
| **Z** | Chaos-Flug an/aus | Du kannst fliegen (auch im Überleben). Arme breiten sich aus, rote Lichter kreisen um deine Hände, rote Spur hinter dir. Beim Ausschalten schwebst du sanft runter. |
| **R** (halten) | Chaos-Strahl | Beide Hände zeigen nach vorn, ein spiralförmiger roter Energiestrahl (32 Blöcke) macht Dauerschaden und schiebt Gegner weg. |
| **G** | Telekinese | 1× drücken: Mob, Item oder Block anheben (er schwebt vor dir in roten Energieringen). Nochmal drücken: werfen – Aufprall macht Schaden. |
| **H** | Schutzschild | Arme kreuzen sich, eine rotierende rote Lichtkugel umgibt dich 10 s: 60 % weniger Schaden, Pfeile prallen ab. |
| **X** | Hex-Welle | Arme werden zur Seite gerissen, eine rote Schockwelle breitet sich 8 Blöcke aus, schleudert alles weg. |

Alle Tasten kannst du unter *Optionen → Steuerung → Crimson Hex* ändern. V ist bewusst frei gelassen, weil Simple Voice Chat V für Push-to-Talk nutzt.

**Voraussetzung:** Ein **Chaos-Amulett** im Inventar (Kreativ-Tab „Kampf“, oder craften):

```
   Kette
Redstone-Block  Enderauge  Redstone-Block
Goldbarren  Redstone-Block  Goldbarren
```

Andere Spieler sehen deine Animationen und Hand-Lichter, wenn sie die Mod auch haben. Auf einem Server muss die Mod auf Server **und** Client installiert sein.

---

## 1. Die .jar bauen (einmalig)

1. **Java 21 installieren:** https://adoptium.net → „Temurin 21 (LTS)“ für Windows herunterladen und installieren (Haken bei „Set JAVA_HOME“ setzen).
2. Das Repository herunterladen (*Code → Download ZIP*) und entpacken, z. B. auf den Desktop.
3. Im Ordner oben in die Adressleiste `cmd` tippen und Enter drücken.
4. Eingeben:
   ```
   gradlew build
   ```
   Beim ersten Mal lädt das ein paar Minuten lang Minecraft und Fabric herunter.
5. Fertig: Die Mod liegt in `build\libs\crimson-hex-1.0.0.jar` (die Datei **ohne** `-sources`).

Unter Windows geht auch einfach ein Doppelklick auf `BAUEN.bat`.
Falls ein Fehler kommt: den roten Text kopieren und als **Issue** auf GitHub melden.

**Ohne Java zu installieren:** Auf GitHub läuft bei jedem Push automatisch der Build (Reiter **Actions** → *Artifacts* → `crimson-hex-mod`).

## 2. Installieren und testen

1. Fabric Loader für 1.21.1 installieren: https://fabricmc.net/use/installer/
2. In deinen `mods`-Ordner kopieren:
   - `crimson-hex-1.0.0.jar`
   - **Fabric API** für 1.21.1 (von Modrinth: https://modrinth.com/mod/fabric-api)
3. Minecraft mit dem Fabric-Profil starten.

Schnelltest im Kreativmodus: Amulett aus dem Kampf-Tab nehmen, **Z** drücken, doppelt Leertaste → fliegen.

## 3. Auf Modrinth hochladen

1. Konto auf https://modrinth.com erstellen → **Create a project** → Typ *Mod*.
2. Name z. B. „Crimson Hex“, Lizenz MIT, als Icon `src/main/resources/assets/crimsonhex/icon.png`.
3. **Versions → Create version:** die `.jar` hochladen, Loader *Fabric*, Spielversion *1.21.1*, Abhängigkeit *Fabric API (required)*.
4. Umgebung: Client **und** Server „required“.
5. Beschreibung, Screenshots oder ein kurzes Video der Effekte hinzufügen, dann zur Prüfung einreichen.

**Wichtig:** Nenn die Mod auf Modrinth nicht „Wanda“ oder „Scarlet Witch“ und benutz keine Marvel-Bilder. Das sind geschützte Namen von Marvel/Disney – Modrinth kann die Mod deswegen ablehnen oder löschen. Ein eigener Name wie „Crimson Hex“ ist auf der sicheren Seite.

---

## Werte anpassen

Schaden, Reichweite und Abklingzeiten stehen oben in
`src/main/java/dev/crimsonhex/power/PowerManager.java` (Abschnitt „Balance“). Ändern, `gradlew build`, neue .jar kopieren.

---

## Mitmachen
Ideen, Bugs oder neue Kräfte? Gerne ein **Issue** oder einen **Pull Request** aufmachen.

## Lizenz
[MIT](LICENSE) © 2026 Mert Özkemik

*Eigenständiges Fan-Projekt, nicht verbunden mit Marvel, Disney, Mojang oder Microsoft.*
