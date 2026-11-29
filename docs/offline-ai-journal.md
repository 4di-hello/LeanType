# Test-Tagebuch: Offline-KI und Spracheingabe in LeanType+

Rohmaterial für die PR-Texte an LeanType (je Stufe ein Abschnitt „Wie wir getestet haben“), für einen
Erfahrungsbericht auf GitHub und für einen Reddit-Beitrag. Chronologisch, mit allen Messungen, auch den
Fehlschlägen. Keine persönlichen Daten.

## Kernerkenntnisse

1. **Ein dauerhafter Thread-Pool verdoppelt das Tempo.** Ohne eigenen Pool startet llama.cpp für jede
   Rechnung, also für jedes einzelne Token, neue Threads und beendet sie wieder. Mit einem Pool, der so lange
   lebt wie das geladene Modell und nur die 4 schnellsten Kerne nutzt: **15,8 statt 8,7 Tokens/s, 10,0 statt
   19,4 s** für den Testtext, schneller als PocketPal und Offline LLM. Zuerst hielten wir die Kernwahl für die
   Ursache; gewonnen hat aber der Pool. (Die Kernanzeige „… von 4,5,6,7“ ließ eine Weile glauben, Android
   gebe der Tastatur nur die großen Kerne. Tatsächlich las sie die Kerne eines Threads, den ggml schon auf
   den Pool festgelegt hatte; behoben in KI-Plugin 1.2.5, siehe Spracheingabe 29.11.) Dazu passt: Mehr Threads als schnelle Kerne bremsen (4 Threads gut
   doppelt so schnell wie 8), weil bei jedem Token alle auf den langsamsten warten
2. **Messen statt zählen.** Handgestoppte Zeiten lagen bis zu einem Drittel daneben. Erst die eingebaute
   Leistungsanzeige (Tokens, Sekunden, Lesezeit, Gesamtzeit) machte Vergleiche belastbar und deckte zwei
   Fehler auf (weiterrechnende abgebrochene Anfragen, Threads auf langsamen Kernen)
3. **Kaputte Modelldateien sehen aus wie Engine-Fehler.** Gemmas „Müll“ kam von einer gespeicherten Webseite
   und einem abgebrochenen Download, nicht von llama.cpp
4. **Gemma 4 E2B QAT Q4_0** korrigiert den Testtext fehlerfrei (11/11) und ist das schnellste getestete Modell

## Testaufbau

- **Handy:** Xiaomi 15T Pro, Dimensity 9400+ (1× Cortex-X925, 3× Cortex-X4, 4× Cortex-A720)
- **Testtext:** ein deutscher Absatz (rund 100 Wörter) mit **11 eingebauten Fehlern**: „meinen Bruder“,
  fehlende Kommas vor „weil“, „als“, „die“, „als“, „wolten“, „schönes“, „ankammen“, „eingepakt“, „zuhause“
  (erlaubt, „zu Hause“ zählt auch), „dass“ statt „das“, „Seid“ statt „Seit“
- **Anweisung:** „Korrigiere Rechtschreibung, Grammatik, Kommas und falsch verwendete Wörter im folgenden
  deutschen Text. Ändere sonst nichts. Gib nur den korrigierten Text aus.“
- **Bewertung:** Anzahl der korrigierten Fehler, und ob sonst etwas geändert wurde
- **Vergleichs-Apps** mit denselben Modelldateien:
  - **Offline LLM** (zeigt Tokens/s)
  - **PocketPal AI** (zeigt ms/Token, Tokens/s und die Zeit bis zum ersten Token „TTFT“; viele
    Einstellungen: Threads, Flash Attention, Memory-Map, Weight Repacking, KV-Cache-Typ)
- **Zeitmessung:** anfangs von Hand mit der Stoppuhr, ab Stufe 2 mit der eingebauten Leistungsanzeige.
  **Wichtig:** Die Stoppuhr-Werte vom 26./27.11. waren deutlich zu niedrig (13 s gezählt, 20,9 s gemessen).
  Erst eine Profi-Stoppuhr (24 s) passte zur Anzeige (24,4 s). Für den Vergleich zählen nur Werte aus der
  Anzeige.

## Ausgangslage (26.11.)

- Altes Plugin von LeanBitLab: llamacpp-kotlin mit älterer llama.cpp-Version
- Qwen3-4B Q4_0: 10/11, rund 18 s (Stoppuhr)
- Gemma 4 lieferte nur Müll (Steuerzeichen wie `<unused…>`) → Verdacht: alte llama.cpp kennt Gemma 4 nicht

## Stufe 1: neues Plugin auf aktueller llama.cpp (26.–27.11.)

Gebaut:
- llama.cpp b12782 als Git-Submodul, eigene schlanke JNI-Schicht statt llamacpp-kotlin
- CPU-Backend wählt zur Laufzeit die beste Variante für den Prozessor (armv8.0 bis armv9.2, mit KleidiAI-
  Kernen für quantisierte Modelle)
- Chatformat aus der Modelldatei (Jinja-Vorlage) statt fest eingebautem ChatML → funktioniert für Gemma,
  Qwen, Llama usw.; Steuerzeichen werden nur in der Vorlage erkannt, nie im Text des Nutzers
- Modell wird über den Dateideskriptor der gewählten Datei geladen (kein Kopieren, kein Dateipfad nötig)
- Texte gehen als UTF-8-Bytes über JNI und landen nie im Log, nur Zahlen (Tokens, ms)
- Schutz: Antwortet ein Modell nur mit Steuerzeichen, kommt eine Fehlermeldung statt Müll im Text
- Bau und Signatur in GitHub Actions; LeanType+ vertraut zusätzlich Plugins mit seinem eigenen Schlüssel

Stolpersteine:
1. Plugin als App installiert → „Konflikt“. Richtig: in LeanType+ über „Aus Datei laden“ laden
2. „Plugin not loaded: unknown signing key“ → LeanType+ kannte den eigenen Schlüssel noch nicht
3. Laden über `/proc/self/fd/…` scheiterte („failed to load model“) → Laden direkt über den Dateideskriptor,
   die echte Fehlermeldung von llama.cpp wird jetzt durchgereicht
4. **Gemma 4 lieferte weiter Müll.** Ursache war nicht die Engine: Die erste „Modelldatei“ war eine
   gespeicherte Webseite (`.mht`, über einen „blob“-Link heruntergeladen), die zweite ein abgebrochener
   Download („(1)“ im Namen). Mit sauberen Dateien (Download-Links mit `/resolve/main/`) lief Gemma 4 sofort.
   Lehre: Dateigröße prüfen, nur `/resolve/`-Links nutzen
5. „Denken anzeigen“ heißt nur: Gedanken eines denkenden Modells mit einfügen. Es schaltet den Denkmodus
   nicht ein. Die Tastatur sendet deshalb `enable_thinking = false`, unabhängig von „Denken anzeigen“

### Modelle (Stufe 1, Zeit per Stoppuhr, deshalb vermutlich zu niedrig)

| Modell | Datei | Zeit | Ergebnis |
|---|---|---|---|
| Qwen3-4B | Q4_0 | 16 s / 15 s (altes Plugin: 18 s) | 10/11 |
| Gemma 4 E4B | Q4_K_M | 14 s | 11/11 |
| Gemma 4 E4B | QAT Q4_0 (Google) | 13 s | 11/11 |
| **Gemma 4 E2B** | **QAT Q4_0 (google/gemma-4-E2B-it-qat-q4_0-gguf)** | **9 s** | **11/11** |

→ Empfehlung: **Gemma 4 E2B QAT Q4_0** als Standard, E4B QAT als Reserve

## Messreihen in den Vergleichs-Apps (27.11.)

### Offline LLM, Gemma 4 E2B QAT

| Einstellung | Tokens/s |
|---|---|
| 4 Threads, Memory-Map aus | 9,2 / 10,3 (rund 10 s) |
| Memory-Map an | 6,7 |
| 8 Threads | 6,0 |
| 5 Threads | 5,6 |

→ **4 Threads sind am schnellsten:** nur die 4 großen Kerne rechnen. Ab dem 5. Thread kommt ein mittlerer
Kern dazu, alle warten bei jedem Token auf den langsamsten.

### PocketPal AI

Einstellungen: Flash Attention aus, Weight Repacking an, Kontext 12288, Batch 512.

| Modell | Threads | Memory-Map | Tokens/s | bis zum ersten Token |
|---|---|---|---|---|
| E2B | 8 | aus | 11,9 | 3,4 s |
| E4B | 8 | aus | 3,05 | 2,4 s |
| E4B | 8 | an | 4,16 | 8,4 s |
| E4B | 4 | an | 6,0 (1. Lauf nach dem Laden) | 15,9 s |
| E4B | 4 | an | **9,5** (2. Lauf) | 6,3 s |

Erkenntnisse:
- 4 Threads auch hier mehr als doppelt so schnell wie 8 (E4B: 9,5 statt 3–4 Tokens/s)
- Mit Memory-Map dauert der erste Lauf nach dem Laden viel länger (das Modell wird erst beim Rechnen
  stückweise eingelesen) → „Modell geladen halten“ lohnt sich, und das Plugin lädt jetzt komplett
- Alle Läufe beider Modelle: 11/11

## Stufe 2: Einstellungen und Leistungsanzeige (27.–28.11.)

Gebaut (Tastatur):
- „Rechenkerne“: Automatisch (die schnellen Kerne, höchstens 4) oder 2 (spart Akku)
- „Kontextgröße“: 4096 (Standard), 2048, 1024
- „Denkmodus“ als eigener Schalter (getrennt von „Denken anzeigen“), mit mehr Tokens für die Antwort
- „Leistungsanzeige“ (Standard aus): nach jeder Antwort Tokens, Sekunden, Tokens/s, Zeit zum Lesen des
  Textes und Gesamtzeit seit dem Tastendruck, dazu die Ladezeit, wenn neu geladen wurde
- „Modell geladen halten“ erklärt, was es bewirkt (Entladen nach 10 Minuten, 2–5 GB Speicher)

Gebaut (Plugin 1.1.1 / 1.2.0):
- Modell wird komplett gelesen, Memory-Map nur noch als Ausweichweg (Gegentest zu PocketPal)
- Denkmodus: llama.cpp trennt Gedanken und Antwort nach dem Chatformat des Modells (Gemma-4-Gedankenkanal,
  Qwen3-`<think>`); eingefügt wird nur die Antwort, die Gedanken nur mit „Denken anzeigen“. Gehen beim
  Denken die Tokens aus, kommt eine klare Fehlermeldung statt halber Gedanken im Text
- `cancelGeneration()`: Abbrechen stoppt die Berechnung wirklich

Funde mit der Leistungsanzeige:
1. **Stoppuhr vs. Anzeige:** 13 s gezählt, 20,9 s angezeigt. Nachmessung mit Profi-Stoppuhr: 24 s,
   Anzeige 24,4 s. Die Anzeige stimmt, die frühen Handmessungen waren zu niedrig
2. **Abgebrochene Anfragen rechneten weiter.** Nach rund 3 s erschien die Anzeige einer *früheren*
   Anfrage (22,5 s, 9,3 Tokens/s): Abbrechen (X oder Tastatur zu) hatte nur das Ergebnis verworfen, das
   Plugin rechnete im Hintergrund weiter, die neue Anfrage wartete darauf. Behoben: Die Tastatur ruft
   `cancelGeneration()` im Plugin auf; abgebrochene Anfragen zeigen keine Anzeige mehr
3. Werte E2B QAT (Plugin, noch mit Hintergrund-Überlappung): 139 Tokens, 9,3 Tokens/s, Text gelesen in
   3,7 s. PocketPal: 11,9 Tokens/s. Offene Frage: Bekommt die Tastatur als Hintergrundprozess die
   schnellsten Kerne?

4. **Plugin 1.2.0, ohne Überlappung (28.11.), E2B QAT:** 139 Tokens in 16,0 s (8,7 Tokens/s), Text gelesen in
   3,3 s, gesamt 19,4 s seit der Taste; Profi-Stoppuhr bestätigt. 11/11
5. Abstand zu PocketPal (11,9 Tokens/s) bleibt. Verdacht: Die Threads landen nicht nur auf den schnellen Kernen,
   oder Android gibt der Tastatur andere Kerne als der App im Vordergrund. Plugin 1.2.1 legt die Threads auf die
   schnellsten Kerne (nach Höchsttakt) und zeigt in der Anzeige, welche Kerne rechnen und welche erlaubt sind
6. **Plugin 1.2.1, Threads fest auf den schnellsten Kernen (28.11.), E2B QAT (`gemma-4-E2B_q4_0-it.gguf`):**
   139 Tokens in 8,8 s (**15,8 Tokens/s**), Text gelesen in **1,2 s**, gesamt **10,0 s** seit der Taste. 11/11.
   Gegenüber 1.2.0 (8,7 Tokens/s, 3,3 s Lesen, 19,4 s) fast doppelt so schnell, und schneller als PocketPal
   (11,9 Tokens/s) und Offline LLM (rund 10). Zuerst vermutet: Android setzte die Threads auf langsame Kerne
7. **Plugin 1.2.2 mit Flash Attention „Auto“ (28.11.):** Modell geladen in 1,0 s, 139 Tokens in 9,4 s
   (14,8 Tokens/s), Text gelesen in 2,1 s, gesamt 12,6 s. Die Kernanzeige: „Kerne 7,4,5,6 von 4,5,6,7“ (damals
   als „nur die großen Kerne erlaubt“ gedeutet; später als Anzeigefehler erkannt, siehe 29.11.). Die
   Verdopplung kam nicht von der Kernwahl,
   sondern vom eigenen, dauerhaften Thread-Pool: Ohne ihn erzeugt llama.cpp (ggml) für jede Rechnung einen
   Wegwerf-Pool, also neue Threads für jedes Token. Flash Attention brachte nichts (eher langsamer) und
   bleibt aus
9. **Stand der PRs an LeanBitLab (Plugin 1.2.4 = PR-Code mit den Review-Fixes, 28.11.), E2B QAT:** 139 Tokens
   in 7,9 s (**17,5 Tokens/s**), Text gelesen in 1,2 s, **gesamt 9,2 s** seit der Taste, 11/11. Abbrechen mit dem
   X und sofort neue Anfrage: startet ohne Wartezeit. Review-Fixes: Ausnahmen beenden nie die Tastatur, beim
   Chat-Format nur dessen Stoppwörter, Leistungszahlen direkt vom Plugin (`lastStats()`) statt aus dem
   Systemprotokoll
10. **Eingereicht (28.11.):** Plugin als LeanBitLab/LeanType-Offline-AI-Plugin#3, Tastatur als LeanBitLab/LeanType#994
11. **Spracheingabe eingereicht (29.11.):** Plugin als LeanBitLab/LeanType-Voice-Plugin#6, Tastatur als LeanBitLab/LeanType#1002;
    #3 um den Kerne-Fix ergänzt
8. Panne am Rand: Die Kern-Anzeige fehlte in der Version von 10:34, weil ein Update auf einem veralteten Stand
   von `daily` gebaut wurde (vorher nicht abgerufen). Lehre: vor jedem Branch `git fetch`

## Nebenschauplatz: KI-Tasten in Nine Mail

- **Problem:** Nine Mail klappt die Tastatur ein, sobald sich der Cursor bewegt. Die KI-Taste hat vor der
  Anfrage den Text markiert → Tastatur zu → Anfrage abgebrochen
- **PR #889 (kleine Lösung):** Cursor und Markierung erst beim Einfügen ändern. Der Reviewer fand: Ein
  angefangenes Wort wurde verdoppelt („hello wor“ → „hello Hello world.“) → Wort vorher abschließen, mit
  Test. Ein unabhängiger Review fand alte Vorschläge und falsche Großschreibung nach dem Ersetzen → behoben
- **Test 27.11. (LeanType+ 4.3.9):** Ersetzen, Markierung ersetzen und angefangenes Wort klappen.
  **„Anhängen“ mit Cursor im Text nicht:** Der Cursor sprang ans Ende, der Text kam nie an
- **Versuch 1:** Cursor bewegen und Text in einem Batch-Edit senden → Nine Mail klappt trotzdem zu
- **Versuch 2:** den ganzen Text einmal mit eingefügtem Ergebnis senden (wie „Ersetzen“, das über „Alles
  auswählen“ geht und den Cursor nicht direkt bewegt) → wurde nicht genommen: Eine Sicherheitsprüfung
  verlangte, dass Nine Mails Cursorposition zur Textlänge passt, tut sie dort nicht
- **Versuch 3:** Nur der gelesene Text entscheidet, wo das Ergebnis hingehört → **funktioniert in Nine Mail**
- **Unabhängiger Review:** Der Ganzer-Text-Weg galt für alle Apps. Dort kostet er Formatierung, Erwähnungen
  und eingebettete Bilder; bei unvollständig gelesenem Text (lange zitierte Mails) oder Apps ohne „Alles
  auswählen“ droht Textverlust oder doppelter Text. Die neuen Tests hätten auch mit dem kaputten Code bestanden
- **Entscheidung:** keine Sonderlösung für eine einzelne App. Alle drei Versuche zurückgenommen; in Nine Mail
  geht „Anhängen“ mit dem Cursor im Text nicht, mit dem Cursor am Ende schon. PR #889 bleibt bei der kleinen
  Lösung

## Spracheingabe: Messung (28.11., Leistungsanzeige)

| Diktat | Aufnahme | Stille abgewartet | Erkennung danach | Text da nach dem letzten Wort |
|---|---|---|---|---|
| kurz (1 Satz) | 3,6 s | 0,3 s | **7,4 s** | 7,7 s |
| lang (3 Sätze) | 11,4 s | 0,4 s | **8,4 s** | 8,9 s |

- Die Wartezeit ist fast nur Erkennung, das Abwarten der Stille fällt kaum ins Gewicht
- Ein Satz von 3,6 s braucht 7,4 s Erkennung, drei Sätze kaum mehr: ein fester Sockel. Passt zum Plugin, das
  immer ein volles 30-Sekunden-Fenster rechnet, egal wie kurz die Aufnahme ist
- „Schon beim Sprechen erkennen“ half hier nicht: Ohne Pause ab 0,7 s bleibt es ein einziges Stück
- Welches Modell aktiv war, zeigte die App nicht: importierte Modelle heißen im Plugin alle gleich. Erst ein
  neuer Import von Turbo klärte es (Erkennung 32,2 s statt 8,4 s): vorher lief Small

## Spracheingabe: eigenes Plugin (28.11., Fork LeanType-Voice-Plugin)

Umbau 1.0.5-plus / 1.0.6-plus:
- Rechenfenster passend zur Aufnahme (`audio_ctx`): Whisper rechnete immer 30 s Audio, auch für 3 s Sprache
- dauerhafter Thread-Pool auf den schnellsten Kernen (Patch für whisper.cpp, wie im KI-Plugin)
- whisper.cpp 1.9.2 → 1.9.6 (bringt auch den Fix für CVE-2026-110810)
- kein erkannter Text und kein Prompt mehr im Log
- 1.0.6: Wiederholt sich der Text, wird einmal mit vollem Fenster nachgerechnet

| Modell | Plugin | kurz (≈3 s) | lang (≈12 s) | Text |
|---|---|---|---|---|
| Small | Original 1.0.1 | 7,4 s | 8,4 s | „Wase“ |
| Turbo | Original 1.0.1 | – | 32,2 s | gut |
| Turbo | 1.0.5-plus | 5,8 s | 16,7 s | kurzer Satz **doppelt**, „regeln“ |
| **FUTO Multilingual-244** (Small, ACFT) | 1.0.6-plus | **3,1 s** | **6,3 s** | gut, „Wase“ |
| **FUTO Multilingual-244** | **1.0.7-plus** (Prozessorvarianten) | **1,3 s** | **5,5 s** | gut, „Wase“ |

- Normale Whisper-Modelle sind auf 30 s trainiert; mit kleinerem Fenster wiederholte Turbo einen Satz.
  FUTOs ACFT-Modelle sind genau für das kleine Fenster nachtrainiert: keine Wiederholung, gut doppelt so schnell
  wie Small vorher
- Wunsch daraus: Die Tastatur zeigt jetzt, welches Modell aktiv ist (Name der importierten Datei)
- 1.0.7-plus: Der Rechenteil wird in Varianten von ARMv8.0 bis ARMv9.2 (i8mm, SME, KleidiAI) mitgeliefert und
  passend zum Prozessor geladen, wie im KI-Plugin; vorher nur ARMv8.2. Kurzer Satz: Text **1,5 s** nach dem
  letzten Wort (Original-Plugin mit Small: 7,7 s), langer Satz 5,5 s (vorher 8,9 s)
- Threads (28.11., FUTO-244, 1.0.7-plus, je ein Durchgang): Das Plugin legt seine Threads auf die schnellsten
  Kerne; bei 8 Threads sind das auf einem Telefon mit 8 Kernen auch die langsamen.

  | Threads | Erkennung kurz | Erkennung lang |
  |---|---|---|
  | 8 | 3,9 s (erster Durchgang nach dem Import) | 5,8 s |
  | 6 | 2,8 s | 3,7 s |
  | **4** | **1,3 s** | **3,6 s** |

  Mit den dauerhaften Threads warten bei jedem Rechenschritt alle auf den langsamsten Kern; 4 Threads auf den
  schnellen Kernen sind hier am schnellsten. Früher (neue Threads für jeden Schritt) war 8 schneller als 6.
  Die Erkennungsfehler („Weise“, „Wareste“, „verspät umhat“) hängen nicht an den Threads, sondern am
  jeweiligen Sprechen und an der Schwäche des Small-Modells.
- Standardmodell Small (Multilingual, q5_1) mit 4 Threads (29.11.): kurzer Satz **2,0 s** (Original-Plugin 7,7 s),
  langer Text **5,1–5,6 s** (8,9 s). Einmal schrieb Small mit dem kürzeren Rechenfenster aber den Anfang doppelt,
  mit kleinen Abweichungen („Bruder“/„Bode“), obwohl nur einmal gesprochen. Der Wiederholungsschutz suchte nur
  direkt wiederholte Wortfolgen; seit 1.0.8-plus reichen dieselben 5 Wörter irgendwo im Text für einen zweiten
  Durchlauf mit vollem Fenster. Mit dem echten Fehltext geprüft: erkannt; der saubere Text: nicht erkannt.
  FUTO-ACFT-Modelle sind für kurze Fenster trainiert und hatten das nie.
- Ausreißer 29.11. (1.0.10-plus): 6 Threads brauchten 19–45 s, 4 Threads 0,7 s. Ursache: ggml legt den Thread,
  der einen Thread-Pool anlegt, auf dessen Kerne fest. Die schnellen Kerne für den nächsten Pool wurden von
  genau diesem Thread gelesen: nach einem Pool für 4 Threads bekam der für 6 nur noch die 4 Kerne, 6 Threads
  teilten sich 4 Kerne. Fix in 1.0.11-plus (Sprache) und 1.2.5 (KI): die Kerne des Prozesses lesen. Dieselbe
  Ursache steckte hinter der Anzeige „Kerne … von 4,5,6,7“ im KI-Plugin; Android gab nicht weniger Kerne frei.
  Gegenprobe mit 1.0.11-plus, aufsteigend 4 → 6 → 8 Threads: Erkennung 2,6 s (erstes Diktat nach der Installation,
  mit Laden des Modells), 1,2 s, 1,3 s.
  Langer Text (FUTO-244, 1.0.11-plus): 4 Threads **2,7 s**, 6 Threads 4,5 s, 8 Threads 8,2 s Erkennung. Je länger der
  Text, desto mehr zählt das Schreiben der Wörter, und desto deutlicher gewinnen die 4 schnellen Kerne.

## Spracheingabe (bisher)

Schon erledigt (Tastaturseite, LeanType+):
- 29.10.: „Schon beim Sprechen erkennen“ (Standard aus): Die Aufnahme wird an Sprechpausen zerlegt (0,7 s,
  Stück mindestens 4 s), jedes Stück wird schon erkannt, während man weiterspricht; der bisherige Text geht
  als Kontext mit
- 4.11.: LeanTypes anpassende Stille-Erkennung gilt auch für das Zerlegen → Pausen werden auch bei
  Umgebungslärm gefunden
- 12.11.: Zeitlimit der Erkennung abhängig von der Aufnahmelänge (mindestens 60 s statt fester 15 s, die
  längere Diktate abbrachen)
- 12.11.: Während des Diktats bekommt das Plugin wieder normale Priorität. Seit LeanType 4.3.2-beta5 dauerte
  die Erkennung etwa doppelt so lange
- An LeanType übernommen: PR #797 (Spracheingabe)

Stand des Sprach-Plugins (LeanBitLab/LeanType-Voice-Plugin), noch unverändert:
- whisper.cpp 1.9.2, eigene App
- Rechnet immer mit dem vollen 30-Sekunden-Fenster, auch bei 3 Sekunden Sprache
- 4 Threads
- Schreibt den erkannten Text ins Systemprotokoll (Datenschutz)

Nächste Hebel: Rechenfenster passend zur Aufnahmelänge (`audio_ctx`), neuere whisper.cpp,
Modellwahl, Leistungsanzeige, Text nicht mehr ins Log.
