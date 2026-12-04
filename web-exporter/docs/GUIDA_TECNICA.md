# E-Planning PDF Exporter · Guida tecnica e deployment

Questa guida conserva le istruzioni per configurazione, deployment e test.
Per la presentazione del progetto, consulta il [README](../README.md).

Sotto-progetto web autonomo nella cartella `web-exporter/` del progetto
`decathlon-eplanning`. Non dipende dalla build Android né dalle precedenti cartelle temporanee.

## Struttura

```text
web-exporter/
├── src/                 # File da importare in Apps Script, incluso il manifest
├── tests/               # Test server, browser e apertura dal portale
│   └── generated/       # Fixture e anteprime locali (ignorate da Git)
├── scripts/             # Rigenerazione libreria e creazione pacchetto
├── assets/              # Illustrazione SVG per la presentazione
├── docs/                # Guida tecnica e deployment
├── dist/                # Sorgenti e guida pronti da importare (ignorati da Git)
├── README.md
└── THIRD_PARTY_LICENSE.txt
```

Il pacchetto conserva `src/`: nell'editor Apps Script importa i singoli file
contenuti in quella cartella, senza creare sottocartelle nell'editor.

## Sviluppo locale

Dalla root di `decathlon-eplanning`:

```sh
node web-exporter/tests/test-server.mjs
node web-exporter/tests/test-pdf.mjs
node web-exporter/tests/test-browser.mjs
```

Il primo comando verifica server e crittografia con servizi Apps Script simulati.
Il secondo verifica il layout PDF con dati sintetici senza browser. Il terzo richiede Node 22+ e Chrome con debugging remoto su `127.0.0.1:9337` e verifica
interfaccia, PDF e cifratura usando soltanto dati sintetici.
`tests/test-live-handoff.mjs` richiede anche una scheda E-Planning aperta e verifica
l'apertura della pagina Google reale, sempre con credenziali fittizie.

`python3 web-exporter/scripts/prepare-resources.py` rigenera soltanto la libreria
vendorizzata `src/Forge.gs` e la licenza dal pacchetto npm fissato e verificato.
`src/Pdf.html` è un sorgente mantenuto direttamente.

`python3 web-exporter/scripts/package.py` aggiorna direttamente `web-exporter/dist/src/`,
la guida e la licenza in `dist/`, senza creare ZIP né includere test o fixture.

Anteprime e fixture in `tests/generated/` e file in `dist/` sono generati
locali ignorati da Git. Anche configurazioni `.clasp.json` e file di chiavi `.pem`/`.key` sono
ignorati. Lo spostamento dei file non pubblica né aggiorna il deployment online.

## Cosa cambia

La pagina **E-Planning PDF Exporter** usa una vista compatta: data e orientamento affiancati su desktop, squadre su due colonne in un pannello ridotto con scroll interno e informazioni sulla privacy espandibili. Sui telefoni i campi si impilano, mantenendo affiancate le due opzioni di orientamento.

Il PDF mostra tutte le ore e orario/attività completi, sempre sovrapposti alle bande nei colori originali e su una sola linea per persona. Le etichette possono uscire dalla banda: vengono spostate orizzontalmente quanto serve per non sovrapporsi; se la larghezza totale non basta, il carattere viene ridotto senza troncare i testi. Le bande mantengono le posizioni orarie originali. Il testo è nero sul fondo chiaro e bianco o nero sulle bande secondo il contrasto. Le squadre senza persone con turni non vengono esportate. Questo progetto web supporta E-Planning; le modifiche qui descritte non cambiano il renderer Android.

- Aprendo `/exec` senza parametri si vede la homepage con il grande pulsante da trascinare nei preferiti.
- La homepage **E-Planning PDF Exporter** non mostra codice né controlli di configurazione. Cliccando il pulsante, invece di trascinarlo, il codice viene copiato negli appunti e si apre un popup con conferma e istruzioni per creare manualmente il segnalibro. Il popup ricorda anche che trascinare il pulsante sulla barra dei preferiti consente l’installazione diretta senza copia/incolla. Se la copia fallisce mostra un errore, senza dichiarare una copia riuscita. Si chiude con **Ho capito**, **Esc** o cliccando sullo sfondo.
- Il preferito si avvia dopo il login su E-Planning, cifra la sessione **nel browser** e apre una nuova scheda:
  `…/exec?mode=export&token=VALORE_CIFRATO`.
- `doGet(e)` riceve il collegamento, lo decifra e apre la schermata export.
- Non si usa POST e non si usa postMessage. La CSP osservata sul portale consente questa navigazione.
- Apps Script legge le API con UrlFetchApp; il browser della pagina Google genera e apre il PDF in una nuova scheda.

**Attenzione:** rispetto alla v2 il token e i dati vengono elaborati anche dal server Google Apps Script. Usare soltanto con le autorizzazioni aziendali necessarie. La cifratura non autorizza il trasferimento di dati verso un servizio.

## 1. Aggiorna i file del progetto

Questo pacchetto non contiene chiavi private né token reali. I file da importare
si trovano in `src/`. Nell'editor Apps Script:

| Tipo di file | Nome nell'editor | Contenuto da copiare |
|---|---|---|
| Script | `Code` (o il file Script già esistente) | `Code.gs` — sostituisci tutto il vecchio codice |
| Script | `Forge` | `Forge.gs` — copia tutto, anche se molto lungo |
| HTML | `Index` | `Index.html` — sostituisci tutto il vecchio HTML |
| HTML | `Export` | `Export.html` |
| HTML | `Error` | `Error.html` |
| HTML | `Pdf` | `Pdf.html` |
| HTML | `KeySetup` | `KeySetup.html` |

Non aggiungere `.html` al nome quando l'editor chiede il nome di un nuovo file HTML. Non devono rimanere altri `doGet` del vecchio codice. `Forge.gs` è una libreria inclusa nel progetto, non uno script caricato da Internet.

In **Impostazioni progetto**, abilita la visualizzazione del manifest `appsscript.json`, quindi sostituiscine il contenuto con quello fornito. Richiede solo il permesso di effettuare richieste esterne; non chiede accesso a Gmail, Drive o Fogli.

Salva, poi **Esegui il deployment → Gestisci deployment → Modifica (matita) → Versione: Nuova versione → Esegui il deployment**.

Mantieni il deployment esistente, così l'URL resta:

```
https://script.google.com/a/macros/decathlon.com/s/AKfycbyOa8Aflc93UBlwe7uutEdJmliis_ObpSGQzXe5OayHYEvUGnGPTfbq7RTnOHDC-LZLcA/exec
```

Limita l'accesso agli utenti autorizzati del Workspace; non pubblicare l'export anonimamente. Scegli consapevolmente l'identità di esecuzione:
- **Esegui come proprietario**: letture e quote Apps Script vengono attribuite al proprietario; l'accesso ai dati E-Planning dipende comunque dal token dell'utente.
- **Esegui come utente che accede**: ogni utente deve autorizzare il permesso di richieste esterne e la disponibilità può dipendere dalle politiche del Workspace.

Il primo deployment/avvio può richiedere l'autorizzazione alle richieste esterne. Se è necessario completare il login Google o il consenso per più di due minuti, completali e poi **riavvia il preferito da E-Planning**.

Se crei invece un nuovo deployment con URL diverso, aggiorna prima `EXPORT_WEBAPP_URL_` in `Code.gs`, poi ripubblica. Non modificare la costante delle API per inviare token ad altri servizi.

## 2. Crea la proprietà privata

1. Solo per il gestore: apri localmente nel browser il file `web-exporter/dist/src/KeySetup.html`. I controlli di configurazione non sono più presenti sulla homepage pubblica.
2. Premi **Genera chiave RSA**.
3. La chiave RSA 3072 bit viene generata con WebCrypto nel tuo browser. Copia il blocco completo `BEGIN PRIVATE KEY … END PRIVATE KEY`.
4. Nell'editor apri **Impostazioni progetto → Proprietà script → Aggiungi proprietà script**.
5. Nome: **`EPLANNING_PRIVATE_KEY`**.
6. Valore: incolla tutto il blocco PEM, comprese le righe iniziale/finale e gli a capo.
7. Salva la proprietà. Riapri la homepage `/exec`: ora compare il pulsante da trascinare. Per cambiare una proprietà non serve un'altra versione del deployment.
8. Cancella la chiave dalla pagina di generazione e dagli appunti. Non inviarla in chat, non metterla nei file del progetto o in un repository pubblico.

Non creare una proprietà `token`: il token di E-Planning non deve essere salvato nelle proprietà. La chiave pubblica è ricavata automaticamente da quella privata e inclusa nel bookmarklet. Chi può modificare lo script può leggere la proprietà privata: limita anche i collaboratori del progetto.

## 3. Installa e usa il nuovo preferito

1. Elimina il vecchio preferito v1/v2.
2. Trascina **PLANNING to PDF** dalla homepage nella barra dei preferiti.
   In alternativa, clicca il pulsante: dopo **Codice copiato nella clipboard!**, segui le istruzioni nel popup per aggiungere manualmente il preferito e incollare il codice nel campo URL. Il codice non viene mai mostrato nella pagina né nel popup.
3. Apri E-Planning, completa il login e avvia il preferito.
4. Se Chrome blocca la nuova scheda, consenti i popup per E-Planning e riprova.
5. Nella pagina Google scegli la data: **Tutto il negozio** è selezionato inizialmente; puoi scegliere invece una o più squadre.
6. Scegli l’orientamento **Orizzontale** (predefinito) o **Verticale** tramite i due checkbox affiancati: ne rimane sempre selezionato uno solo. Premi **ESPORTA PDF** per aprirlo in una nuova scheda. Se il browser blocca il popup, consenti i popup per la pagina export e premi nuovamente **ESPORTA PDF**. Non compaiono pulsanti aggiuntivi per aprire o scaricare il file; puoi salvarlo o stamparlo dal lettore PDF del browser.
7. Al termine usa **Termina sessione**. Il PDF già scaricato rimane sul dispositivo.

Non condividere né ricaricare il collegamento di export: è monouso. Tornare alla homepage non trasferisce una nuova sessione.

Gli aggiornamenti delle sole pagine export/PDF richiedono un nuovo deployment ma non un nuovo preferito. Se cambiano chiave, URL del deployment o codice del bookmarklet, devi reinstallare il preferito.

## Date, completezza e grafica

- Oggi prima delle 12 e domani dalle 12, fuso **Europe/Rome**, anche con ora legale e cambio mese/anno.
- La data è modificabile: nessun limite fisso di settimane; decide la risposta delle API.
- A4 orizzontale predefinito o verticale selezionabile, squadre distinte, collaboratori ordinati, intervalli e colori del portale.
- Il verticale adatta le larghezze di nomi e linea temporale, i caratteri e la paginazione all’A4 più stretto e alto, mantenendo le etichette complete su una sola linea senza sovrapposizioni.
- Tabella a una sola colonna a tutta larghezza, con bande più lunghe.
- Squadre selezionate: ogni squadra inizia su una pagina dedicata e prosegue se necessario.
- Intero negozio: squadre consecutive e cambio pagina tra le singole righe, ripetendo il titolo della squadra quando continua. Nessun limite fisso di due pagine e nessun collaboratore tagliato.
- Squadre mancanti/omonime o risposte incoerenti causano un errore, non un PDF parziale.
- Il PDF è rasterizzato a 300 dpi: testo non selezionabile, come nel bookmarklet v2; diversamente dal PDF vettoriale Android.

## Sicurezza e limiti

- Cifratura ibrida **RSA-OAEP SHA-256 + AES-256-GCM**, nonce e chiavi AES da WebCrypto. La chiave privata è soltanto nelle proprietà Apps Script.
- Il collegamento dura **2 minuti**, con 30 secondi di tolleranza per un orologio browser avanti. Controlla l'ora del computer.
- Un nonce casuale a 256 bit viene registrato sotto lock nelle proprietà come hash e scadenza per bloccare il riutilizzo. I marcatori scaduti vengono eliminati nei successivi avvii.
- La sessione dura al massimo **15 minuti**. La cache Apps Script conserva solo il contenitore cifrato, non il token in chiaro; può eliminare una sessione anche prima. La chiusura esplicita la rimuove.
- Il token decifrato vive in memoria durante le letture API. Sono consentite solo GET verso tre percorsi fissi E-Planning; i redirect non vengono seguiti. Il negozio è ricavato dal profilo, non da parametri manipolabili dal browser.
- Nessun logging applicativo di parametri, token, sessioni o risposte API. Gli errori restituiti sono controllati e il manifest disabilita il logging automatico delle eccezioni.
- Il valore cifrato nell'URL resta comunque un collegamento sensibile: prima del primo utilizzo può essere usato da chi lo possiede. La scadenza breve e il monouso riducono il rischio, non lo eliminano.
- Dopo il caricamento l'interfaccia prova a rimuovere i parametri dall'indirizzo con `google.script.history.replace`. Questo non può eliminare copie già finite nei log Google, nella cronologia sincronizzata, nei proxy o negli strumenti di amministrazione.
- La compromissione della chiave privata permette di decifrare anche vecchi URL cifrati conservati altrove: non c'è forward secrecy. Ruota la chiave se sospetti una compromissione e reinstalla i preferiti.
- Non memorizziamo planning o PDF in Drive, Fogli o proprietà. I PDF scaricati e la loro condivisione rimangono sotto il controllo dell'utente.
- Termina sessione impedisce letture successive, ma non può annullare una richiesta server già avviata. Chiudendo soltanto la scheda, la cache scade automaticamente.

## Stato delle verifiche

Verificati con credenziali **esclusivamente sintetiche**:
- browser WebCrypto → decifratura Forge in runtime senza API Node/timer, compatibile con il codice Apps Script;
- alterazioni, scadenza, audience, URL monouso, sessioni e percorsi API fissi;
- interfaccia completa, selezione esclusiva negozio/squadre, PDF, errori e pulizia della sessione;
- generazione della chiave nel browser e lettura PKCS8 lato server;
- impaginazione a tutta larghezza, 20 collaboratori su una pagina e popolazioni grandi su pagine consecutive;
- apertura dalla vera pagina E-Planning alla pagina Apps Script attuale, con token fittizio cifrato e URL di circa 5,6 KB.

**Da verificare dopo il deployment:** l'esecuzione effettiva nel servizio Apps Script e l'accessibilità delle API E-Planning dai server Google con il tuo profilo. Le API potrebbero rifiutare l'IP/origine del server anche quando funzionano dal browser. Il sito online non è stato modificato da questi test.

Se il portale rifiuta le richieste da Google non viene tentato alcun aggiramento: compare un errore e rimane utilizzabile la versione v2, che legge le API dal browser del portale.

## Libreria e test

`Forge.gs` contiene node-forge **1.4.4**, vendorizzato con controllo SHA-512 del pacchetto npm. Vedi `THIRD_PARTY_LICENSE.txt`. Nessuna libreria viene scaricata a runtime.

I test e lo script di rigenerazione rimangono nella cartella di lavoro e non vanno importati nel progetto Apps Script. Il pacchetto di distribuzione contiene solo i file necessari, questa guida e la licenza.
