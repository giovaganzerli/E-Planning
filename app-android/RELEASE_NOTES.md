# Novità

- Progetto · repository rinominato in `decathlon-eplanning`, con Android in `app-android/` ed export web separato; riferimento degli aggiornamenti adeguato senza cambiare identità o firma dell'app.
- Export PDF · stessa grafica su E-Planning ed Effiplan: tabella a tutta larghezza, tutte le ore e testi completi su una sola linea, spostati per evitare sovrapposizioni e ridotti solo quando necessario.
- Export popolazione · squadre consecutive e cambio pagina tra le righe, senza limite fisso di due pagine; squadre senza turni escluse e singole squadre su pagine dedicate.
- Export · negozio/popolazione selezionata inizialmente; apertura del PDF con opzioni per condividerlo o salvarlo.
- Squadra · export PDF tramite icona compatta alla fine della riga dei filtri.
- Export · PDF A4 giornaliero dalla sezione Squadra, con scelta di squadre o negozio/popolazione, raggruppamento per squadra e collaboratore e condivisione nativa Android.
- Export · data proposta: oggi prima delle 12, domani dalle 12 in poi, secondo l’ora italiana; esportazione distinta dai filtri della vista.
- Squadra · filtro Collaboratori a selezione multipla, inizialmente su Tutti, con grafici e totali aggiornati su entrambi i portali.
- Cambio turno · turni selezionabili direttamente nella pagina, solo nei giorni con turni scambiabili, e pulsante “Trova un cambio!”.
- Caricamento · animazione al centro dell’area contenuti con tempo trascorso e gestione delle richieste superate.

## Planning e visualizzazione

- E‑Planning · altre squadre e Tutto il negozio letti tramite l’API della Pianificazione globale.
- E‑Planning · letture giornaliere in parallelo limitato; disponibilità verificata sul portale per ogni data, senza limiti fissi di settimane.
- E‑Planning · giorni non disponibili distinti dai giorni senza turni; riepilogo esplicito per periodi parzialmente consultabili.
- E‑Planning · turni già conclusi della settimana corrente mantenuti visibili.
- Effiplan · controlli su SUCCESS/FAILED, contenuto e completezza della paginazione, distinti dalle regole E‑Planning.
- Effiplan · numerazione settimane allineata al portale e inclusione del sabato nelle settimane domenica–sabato.
- Effiplan · voci orarie come PAV incluse nel planning e nel monte ore; richieste di assenza supportate dal portale visualizzate senza conteggio ore.
- Squadra · comandi fissi e compatti, intervallo settimanale per squadra e giornaliero per negozio/popolazione.
- Squadra · raggruppamento salvato tra riaperture e portali; giorno corrente all’apertura, etichette degli assi e titolo del giorno ancorati durante lo scroll.
- Squadra e Cambio turno · testata con numero settimana e intervallo date.

## Accesso e interfaccia

- Accesso · sessione rilevata anche su percorsi di atterraggio diversi dalla home, sul dominio autorizzato del portale.
- Testata · portale selezionato in corsivo; icona e nome dell’app riportano alla settimana corrente.
- Scelta portale · URL sotto al nome in piccolo grigio corsivo.
- Errori · messaggio nell’area contenuti con pulsante Riprova.
- Cambio turno · barra La tua squadra compatta e selezione di più turni della stessa giornata.
- Configurazione · separata per account e portale; nessuna ripetizione quando già completata e valida.
- Squadra manuale · verifica della presenza dell’utente tra i membri, senza modificare l’appartenenza sul portale.
- Effiplan · rilevamento della squadra anche quando il ruolo non consente l’accesso al dossier.
- Novità versione · mostrate dopo accesso e configurazione.

## Correzioni pubblicazione precedenti

- Effiplan · corretta la configurazione della Release per abilitarne la selezione.
- Pubblicazione · bloccate le build con configurazione di un portale mancante.

## Modifiche precedenti

- Effiplan · settimana da domenica a sabato.
- Ore · riepiloghi e calendario allineati alla settimana Effiplan.
- Cambi turno · ricerca entro la stessa settimana domenica–sabato.
- E-Planning · resta invariata la settimana lunedì–domenica.

## Correzioni accesso e squadra precedenti

- Effiplan · ripristinati nomi e collaboratori della squadra.
- Squadra · selettore popolazione visibile solo in questa sezione.
- Accesso · scelta del portale in una pagina dedicata.
- Layout · testata login e contenuti rispettano le barre Android.

## Integrazione portali precedente

- Portale · scelta iniziale tra E-Planning ed Effiplan.
- Popolazione · squadre e negozio da API, con ricerca e selezione.
- Effiplan · nomi e colori dinamici; planning personale e ricerca cambi.
- Timbratura · supporto Effiplan; preferenze separate per account.

## Dettagli integrazione portali

- Effiplan: planning collettivo con tutte le pagine della squadra e stesse regole di ricerca cambi di E-Planning.
- Effiplan: timbratura solo su richiesta dell’utente, con verifica dei permessi e dei movimenti; nessun reinvio automatico.
- Assenze Effiplan usate come vincoli nella ricerca, non importate nel calendario come turni.
- Modelli e dizionari API determinano colori di sfondo e testo dei turni, senza palette o squadre fisse.
- Popolazione predefinita del profilo, altre sezioni, preferiti e tutta la popolazione autorizzata selezionabili nell’app.
- Classificazione dei tipi di turno configurabile nelle Impostazioni, senza cambiare nomi o colori ufficiali.
- E-Planning: funzioni esistenti mantenute.

## Aggiornamenti precedenti

- Aggiornamenti · controllo automatico e pallini di notifica nel menu.
- Novità · riepiloghi brevi e schematici.
- Timbratura · conferma con data e ora, senza doppi invii.
- Calendario · sincronizzazione settimanale con stato salvato.

## Dettagli e versioni precedenti

- Timbratura attiva solo durante il turno corrente e con autorizzazione del portale.
- Conferma con giorno e ora della registrazione e pulsante bloccato per evitare doppi invii nello stesso turno.
- Riconciliazione degli invii incerti senza ripetere automaticamente la timbratura.
- Sincronizzazione calendario dall’icona accanto a Oggi, con conferma e avviso per settimane già sincronizzate.
- Indicatore Calendar persistente per settimana e calendario, con segnalazione dei dati da aggiornare.
- Aggiornamento dati ePlanning spostato nell’header accanto al menu.
- Notifiche calendario personalizzabili: di default 1 giorno e 1 ora prima del turno.
- Titoli degli eventi nel formato “tipo di turno • E-PLANNING”.
- La sincronizzazione aggiorna titoli e notifiche anche degli eventi già importati nella settimana.
- Aggiornamento calendari con richiesta di sincronizzazione a Google e rilevamento automatico delle nuove disponibilità.
- Indicazioni per attivare i calendari mancanti in Google Calendar.
- Novità al primo avvio riassunte in tre punti.
- Selezione calendario: icona di aggiornamento allineata ad Annulla e Conferma nella barra azioni.
- Pulsante Aggiorna nella selezione calendario per rileggere i calendari disponibili sul dispositivo mantenendo la scelta in corso.
- Corretta l’altezza della barra azioni per mostrare interamente i pulsanti dei popup.
- Popup ridisegnati con intestazioni, colori e pulsanti coerenti con l’app.
- Selezione del calendario con nome, account, scelta attuale e conferma esplicita.
- Dettagli giornalieri con schede colorate dei turni.
- Impostazioni disponibili dal menu in alto, con la nuova sezione “Il mio team”.
- Nuova schermata Impostazioni per configurare Google Calendar e la squadra per la ricerca cambi.
- Il collegamento dalla ricerca cambi rimanda alla configurazione squadra nelle Impostazioni.
- Nuovo menu in testata: aggiornamenti, impostazioni e logout in un’unica voce.
- Configurazione del calendario Google spostata nelle Impostazioni.
- Sincronizzazione dei turni settimanali con un calendario Google selezionato sul dispositivo.
- Selezione e modifica del calendario direttamente dalla schermata Settimana.
- Aggiornamenti disponibili segnalati direttamente nell'app.
- Versione e note di rilascio consultabili prima del download.
- Il pulsante aggiornamento apre direttamente nel browser l'APK della Release GitHub.
- Download e installazione sono gestiti e confermati dall'utente nel browser e da Android.
- Rimossi download e installazione interna all'app.
- Riepilogo delle novità al primo avvio della nuova versione.
- Miglioramenti al planning e ricerca dei cambi turno.
