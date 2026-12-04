# 🌐 E-Planning PDF Exporter

<p align="center">
  <strong>Dal portale al PDF, con un segnalibro.</strong><br>
  Scegli il giorno, seleziona le squadre e apri un planning pronto da stampare o condividere.
</p>

<p align="center">
  <img alt="Si usa dal browser" src="https://img.shields.io/badge/Browser-nessuna%20app%20da%20installare-2463EB?logo=googlechrome&amp;logoColor=white">
  <img alt="Backend Google Apps Script" src="https://img.shields.io/badge/Google-Apps%20Script-34A853?logo=googleappsscript&amp;logoColor=white">
  <img alt="PDF A4 orizzontale o verticale" src="https://img.shields.io/badge/PDF-A4%20orizzontale%20%2F%20verticale-ED6475">
  <img alt="Portale supportato: E-Planning" src="https://img.shields.io/badge/Portale-E--Planning-3643BA">
</p>

![Illustrazione del percorso dal pulsante PLANNING to PDF a un planning PDF colorato. Dati dimostrativi.](assets/presentation.svg)

<p align="center"><sub>Illustrazione del flusso · non uno screenshot · nessun dato personale reale.</sub></p>

<p align="center">
  <a href="docs/GUIDA_TECNICA.md"><strong>🛠️ Configura il servizio</strong></a>
  · <a href="src/Index.html">🎨 Homepage</a>
  · <a href="https://github.com/giovaganzerli/decathlon-eplanning/tree/main/app-android">📱 Scopri l’app Android</a>
</p>

---

## ✨ Il planning esce dal portale

Una squadra da stampare? L’intero negozio da consultare durante la giornata?
**E-Planning PDF Exporter** trasforma il planning giornaliero in un documento
ordinato, colorato e leggibile, senza installare l’app Android.

Il punto di partenza è **PLANNING to PDF**: un pulsante da aggiungere alla barra
dei preferiti e usare dopo il login su E-Planning.

| | Pensato per… |
|---|---|
| 🖱️ **Un avvio semplice** | Aprire la pagina export dal portale con un segnalibro. |
| 🗓️ **Il giorno che ti serve** | Scegliere la data, secondo la disponibilità restituita dalle API. |
| 👥 **Una squadra o tutto il negozio** | Selezionare più squadre oppure l’intero negozio, preselezionato all’apertura. |
| ↔️ **Due orientamenti** | Usare A4 orizzontale, predefinito, oppure verticale con impaginazione dedicata. |
| 🎨 **Un planning leggibile** | Mantenere i colori dei turni, tutte le ore e testi completi su una sola linea. |
| 🖨️ **Un PDF subito aperto** | Visualizzare il documento in una nuova scheda e salvarlo o stamparlo dal lettore del browser. |

## 🚀 Come si usa

### 1 · Aggiungi il segnalibro
Apri la homepage del servizio già configurato e **trascina “PLANNING to PDF” nella barra dei preferiti**.
Non serve copiare nulla.

Preferisci farlo manualmente? Clicca il pulsante: un popup conferma
**“Codice copiato nella clipboard!”** e ti guida nella creazione del segnalibro.
Il codice non viene mai mostrato nella pagina o nel popup.

### 2 · Accedi a E-Planning
Apri il portale, effettua il login e clicca il segnalibro salvato.
Si apre la pagina export su Google Apps Script.

### 3 · Scegli e apri il PDF
Seleziona **data**, **squadre/negozio** e **orientamento**, poi premi **ESPORTA PDF**.
Il documento si apre in una nuova scheda.

> 💡 **Consenti i popup** per il portale e per la pagina export, se il browser li blocca.
> Al termine, premi **Termina sessione**.

## 📄 Piccoli dettagli, un documento migliore

- **Una sola colonna a tutta larghezza**, in entrambi gli orientamenti.
- **Una riga per persona**, con orario e attività completi sopra le bande colorate.
- **Niente testi sovrapposti**: le etichette si spostano orizzontalmente e il carattere si riduce quando necessario.
- **Contrasto adattivo**: scritte bianche o nere secondo il colore sotto il testo.
- **Squadre selezionate su pagine dedicate**; negozio impaginato in sequenza, anche spezzando una squadra tra due fogli.
- **Nessun limite fisso di due pagine** e nessuna sezione per squadre senza persone pianificate.

La versione web genera PDF **rasterizzati a 300 dpi**: il testo non è selezionabile.
Per PDF vettoriali e supporto anche a Effiplan, scopri
[l’app Android](https://github.com/giovaganzerli/decathlon-eplanning/tree/main/app-android).

## 🪄 Una pagina semplice, il necessario a portata di mano

La pagina export è compatta: data e orientamento vicini, elenco squadre ridotto
con scroll interno e **due checkbox affiancati** per scegliere Orizzontale o Verticale.
L’orientamento rimane sempre uno solo.

Prima delle 12 viene proposto **oggi**, dalle 12 **domani**, nel fuso **Europe/Rome**.
La data resta modificabile: è il portale a stabilire quali planning sono disponibili.

## 🔐 Trasparente anche dietro le quinte

```mermaid
flowchart LR
    A["🔑 Login su E-Planning"] --> B["🔖 PLANNING to PDF"]
    B -->|"Sessione cifrata nel browser"| C["☁️ Google Apps Script"]
    C -->|"Letture API autorizzate"| D["📋 Scelta di giorno e squadre"]
    D --> E["📄 PDF generato nel browser"]
```

Il browser cifra la sessione prima del passaggio a **Google Apps Script**.
Il server Google la decifra per leggere le API E-Planning; il PDF viene poi generato nel browser.
Il collegamento iniziale è **monouso e valido per due minuti**;
la sessione export dura **al massimo 15 minuti**.

> [!IMPORTANT]
> **La cifratura non sostituisce le autorizzazioni aziendali.**
> Token e dati vengono elaborati anche su Google Apps Script: usa il servizio soltanto
> se sei autorizzato a farlo. Non condividere l’URL della sessione e distribuisci i PDF
> esclusivamente a destinatari autorizzati.

## 🧰 Per chi gestisce il progetto

Il servizio richiede un deployment Apps Script configurato: **non basta aprire i file HTML localmente**.
Il progetto web è indipendente dalla build Android e supporta attualmente **solo E-Planning**.

| Risorsa | A cosa serve |
|---|---|
| [Guida tecnica e deployment](docs/GUIDA_TECNICA.md) | Importazione in Apps Script, chiave privata, permessi, aggiornamenti e limiti. |
| [`src/`](src/) | Sorgenti da importare nell’editor Apps Script. |
| [`scripts/package.py`](https://github.com/giovaganzerli/decathlon-eplanning/blob/main/web-exporter/scripts/package.py) | Prepara `dist/` con file e cartelle direttamente utilizzabili, senza ZIP. |
| [`tests/`](https://github.com/giovaganzerli/decathlon-eplanning/tree/main/web-exporter/tests) | Test con dati sintetici per server, interfaccia e impaginazione PDF. |
| [Licenze delle dipendenze](THIRD_PARTY_LICENSE.txt) | Informazioni sulla libreria crittografica inclusa. |

```sh
# Dalla root del repository: aggiorna i file di distribuzione
python3 web-exporter/scripts/package.py
```

La generazione di `dist/` **non pubblica il sito**: il deployment si aggiorna separatamente in Apps Script.

---

### 💬 Supporto e idee

Per supporto tecnico, consigli o informazioni:
**[giovanni.ganzerli@decathlon.com](mailto:giovanni.ganzerli@decathlon.com)**.

<sub>Progetto indipendente, non un’applicazione ufficiale Decathlon.</sub>
