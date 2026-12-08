# Schemaöverföring TimeEdit → Canvas

Prototyp för Examinationsuppgift 4 i D0031N (grupp 10). Kursansvarig hämtar en kurs schema från TimeEdit, kompletterar plats och beskrivning och godkänner. Därefter skapas händelserna i Canvas-kalendern via Canvas REST-API.

## Krav

- Java 21
- Maven (ingår i IntelliJ)
- En personlig Canvas-token: Canvas → Konto → Inställningar → Ny åtkomsttoken

## Köra lokalt

1. Öppna projektmappen i IntelliJ (File → Open → välj mappen med `pom.xml`).
2. Sätt miljövariabeln `CANVAS_TOKEN` i IntelliJ: Run → Edit Configurations → Environment variables → `CANVAS_TOKEN=din-token`.
3. Starta `SchemaoverforingApplication`.
4. Öppna http://localhost:8080

Token får aldrig skrivas i `application.properties` eller checkas in i Git.

## Struktur och ansvar

| Paket | Innehåll | Ansvar |
| --- | --- | --- |
| `model` | `Kalenderhandelse` – gemensamt dataobjekt | Alla (ändras efter beslut i gruppen) |
| `timeedit` | Hämtning och omvandling av TimeEdit-schema | Person A |
| `canvas` | Anrop mot Canvas API | Person B |
| `web` + `templates/` | Gränssnittet | Person C |
| `sync` | Flödet mellan delarna och kopplingstabellen | Person D |

Ett riktigt exempel på TimeEdits JSON finns i `src/test/resources/timeedit/exempel-D0023E.json`.

## Arbetssätt i Git

- `main` tar bara emot pull requests.
- En branch per uppgift, t.ex. `timeedit-hamtning`.
- Någon annan granskar varje pull request innan den slås ihop med "Squash and merge".
