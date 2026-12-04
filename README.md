# 🗓️ E-Planning · App & PDF Exporter

<p align="center">
  <strong>Il planning più vicino a te. Sul telefono, nel browser, su carta.</strong><br>
  Due progetti complementari per consultare i turni e trasformare il planning in un PDF leggibile.
</p>

<p align="center">
  <img alt="Due progetti: Android e Web" src="https://img.shields.io/badge/Due%20progetti-Android%20%2B%20Web-3643BA">
  <img alt="App per Android 8 e successivi" src="https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&amp;logoColor=white">
  <img alt="Export PDF disponibile in entrambi i progetti" src="https://img.shields.io/badge/Planning-to%20PDF-ED6475">
  <img alt="Backend web su Google Apps Script" src="https://img.shields.io/badge/Web-Google%20Apps%20Script-34A853?logo=googleappsscript&amp;logoColor=white">
</p>

![Illustrazione dei due progetti: app Android per consultare il planning ed exporter web per generare PDF. Nessun dato personale reale.](assets/presentation.svg)

<p align="center"><sub>Illustrazione delle funzionalità · non uno screenshot · dati dimostrativi.</sub></p>

<p align="center">
  <a href="app-android/README.md"><strong>📱 Scopri l’app Android</strong></a>
  · <a href="web-exporter/README.md"><strong>🌐 Scopri il progetto web</strong></a>
  · <a href="https://github.com/giovaganzerli/decathlon-eplanning/releases/latest">⬇️ Release Android</a>
</p>

---

## ✨ Due modi di semplificare la giornata

Un turno da controllare, una squadra da coordinare, un planning da stampare.
Questo repository raccoglie due strumenti indipendenti tra loro, pensati per
rendere queste attività più semplici, nel rispetto dei dati e dei permessi dei portali.

### 📱 E-PLANNING · Android

**Il tuo planning, sempre con te.**

Un’app per **E-Planning ed Effiplan** che riunisce consultazione personale,
planning di squadra e strumenti per organizzare la giornata.

- 🗓️ **Settimana e mese**: turni, attività e riepiloghi sullo smartphone.
- 👥 **Squadre e colleghi**: popolazioni autorizzate e filtri per collaboratore.
- 🔄 **Ricerca cambi**: proposte in base ai turni e alle abilitazioni configurate.
- 📆 **Google Calendar**: sincronizzazione su conferma e promemoria facoltativi.
- 📄 **PDF vettoriali**: apri, condividi o salva il planning di squadre e negozio.
- ⏱️ **Timbratura**: su tua richiesta, quando autorizzata dal portale.

**[Esplora l’app →](app-android/README.md)** ·
[Scarica una Release](https://github.com/giovaganzerli/decathlon-eplanning/releases/latest) ·
[Novità](app-android/RELEASE_NOTES.md)

### 🌐 E-Planning PDF Exporter

**Dal portale al PDF, con un segnalibro.**

Un servizio web dedicato a **E-Planning**: non richiede l’app Android,
ma un deployment Google Apps Script configurato e un segnalibro nel browser.

- 🔖 **PLANNING to PDF**: trascina il pulsante nei preferiti e avvialo dopo il login.
- 🖱️ **Installazione guidata**: al clic, copia del codice e istruzioni in un popup.
- 👥 **Una squadra o tutto il negozio**: scegli cosa esportare e per quale giorno.
- ↔️ **Orizzontale o verticale**: due impaginazioni A4 dedicate.
- 🎨 **Colori e testi completi**: etichette su una sola linea, senza sovrapposizioni.
- 🖨️ **Apri, stampa, salva**: il documento si apre nel lettore PDF del browser.

**[Esplora l’exporter web →](web-exporter/README.md)** ·
[Configurazione e deployment](web-exporter/docs/GUIDA_TECNICA.md)

## 🧭 Quale fa per te?

| | 📱 App Android | 🌐 PDF Exporter web |
|---|---|---|
| **Portali** | E-Planning ed Effiplan | E-Planning |
| **Uso principale** | Consultare e organizzare la giornata | Esportare il planning giornaliero |
| **Settimana, mese e ricerca cambi** | ✅ | — |
| **Google Calendar** | ✅ Facoltativo | — |
| **Timbratura** | ✅ Se autorizzata | — |
| **Export squadre e negozio** | ✅ | ✅ |
| **Formato PDF** | Vettoriale, A4 orizzontale | Rasterizzato a 300 dpi, A4 orizzontale o verticale |
| **Da installare** | APK Android | Segnalibro nel browser; servizio Apps Script da configurare |
| **Dipende dall’altro progetto?** | No | No |

> 💡 **Puoi usarli anche insieme.** L’app accompagna la consultazione quotidiana;
> il web permette di generare un PDF direttamente dal browser.

## 📄 Stessa cura per il planning

Entrambi gli export puntano alla leggibilità:

**Una colonna a tutta larghezza · Una riga per persona · Tutte le ore · Colori del portale**

I testi rimangono completi: si spostano orizzontalmente per evitare sovrapposizioni
e il carattere si riduce solo quando serve.
Le squadre selezionate iniziano su pagine dedicate; l’intero negozio viene impaginato
in sequenza, cambiando foglio tra le righe. Le squadre senza persone pianificate sono escluse.

## 🚀 Da dove cominciare

| Il tuo obiettivo | Il prossimo passo |
|---|---|
| **Usare l’app sul telefono** | [Scarica l’APK dalle Releases](https://github.com/giovaganzerli/decathlon-eplanning/releases/latest), scegli il portale e completa il login. |
| **Usare l’export dal browser** | [Leggi la guida rapida web](web-exporter/README.md#-come-si-usa) e aggiungi il segnalibro dalla homepage del servizio già configurato. |
| **Configurare il servizio web** | Segui la [guida Apps Script](web-exporter/docs/GUIDA_TECNICA.md). |
| **Compilare o modificare l’app** | Parti dalla [guida tecnica Android](app-android/docs/GUIDA_TECNICA.md). |

## 🛠️ Un repository, due progetti separati

```text
decathlon-eplanning/
├── app-android/       📱 App, Gradle, test e script di rilascio
│   ├── README.md      Presentazione Android
│   ├── assets/        Illustrazione del progetto
│   └── docs/          Guida tecnica e funzionale
├── web-exporter/      🌐 Apps Script, interfaccia web e bookmarklet
│   ├── README.md      Presentazione web
│   ├── src/           Sorgenti da importare in Apps Script
│   ├── assets/        Illustrazione del progetto
│   └── docs/          Configurazione e deployment
├── assets/            🎨 Immagini della presentazione generale
├── .github/           ⚙️ Workflow GitHub Actions
└── AGENTS.md          Regole di lavoro del repository
```

### 📦 Distribuzione

- **Android**: i push su `main` attivano il [workflow di Release](.github/workflows/publish.yml).
  Distribuisci le build firmate delle Releases; gli APK locali rimangono esclusivamente in
  `app-android/app/build/outputs/apk/debug/`.
- **Web**: `python3 web-exporter/scripts/package.py` aggiorna `web-exporter/dist/`
  con file e cartelle direttamente utilizzabili, **senza ZIP**.
  Il deployment Apps Script si aggiorna separatamente: preparare `dist/` non pubblica il sito.
- **Compatibilità Android**: nome del repository e progetto web non modificano
  `applicationId`, firma, account o preferenze dell’app.

## 🔐 Dati personali, attenzione reale

> [!IMPORTANT]
> **Progetto indipendente, non un’applicazione ufficiale Decathlon.**
> Usa gli strumenti soltanto con le autorizzazioni necessarie e nel rispetto delle policy aziendali.
> Planning e PDF contengono dati personali: condividili esclusivamente con destinatari autorizzati.

La versione web elabora token e dati anche su **Google Apps Script**:
la cifratura del passaggio non sostituisce le autorizzazioni aziendali.
Le proposte di cambio dell’app non modificano automaticamente i turni e richiedono
le verifiche e le approvazioni previste.

Credenziali, origini operative e chiavi di firma **non devono essere pubblicate nel repository**.
Configurazione locale e GitHub Secrets restano separati dal codice.

---

<p align="center">
  <strong>Un planning più chiaro. Nel formato che ti serve.</strong><br>
  <a href="app-android/README.md">📱 Android</a> ·
  <a href="web-exporter/README.md">🌐 Web Exporter</a>
</p>
