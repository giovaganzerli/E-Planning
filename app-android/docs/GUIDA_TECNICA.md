# E-PLANNING Android · Guida tecnica e funzionale

Questa guida conserva i dettagli di configurazione, funzionamento e sviluppo.
Per la presentazione del progetto, consulta il [README](../README.md).

Sotto-progetto Android in `app-android/` del repository
[`giovaganzerli/decathlon-eplanning`](https://github.com/giovaganzerli/decathlon-eplanning).
Eseguire tutti i comandi Gradle e i test di questa guida dalla cartella
`app-android/`. L'identificativo dell'app, la firma e le preferenze rimangono
invariati per aggiornare le installazioni esistenti.

Planning personale, mensile e di squadra e ricerca di cambi turno. Progetto indipendente, non un'app ufficiale aziendale.

## Export PDF giornaliero

In **Squadra → EXPORT** si sceglie una o più squadre oppure un negozio/popolazione autorizzata, quindi il giorno. Prima delle 12 viene proposto oggi; dalle 12 viene proposto domani, nel fuso **Europe/Rome**. Le squadre vengono rilette dal portale, indipendentemente dal filtro Collaboratori della vista.

Il documento è un **PDF vettoriale A4 orizzontale**, con sezioni per squadra, collaboratori ordinati alfabeticamente e intervalli orari rappresentati su una linea temporale a tutta larghezza. Dopo la generazione si apre il lettore PDF; tornando nell’app restano i pulsanti **Apri PDF**, **Condividi** e **Salva PDF**. Se manca un lettore PDF, condivisione e salvataggio rimangono disponibili. Non viene inviata alcuna email automaticamente.

Entrambi i portali mostrano tutte le ore e una sola riga per persona, con orario e attività completi sopra le bande nei colori originali. Il testo può uscire dalla banda: le etichette vengono spostate orizzontalmente per evitare sovrapposizioni e ridotte soltanto quando la larghezza totale non basta, senza puntini o righe aggiuntive. Il colore del testo si adatta al fondo effettivo, nero fuori dalle bande e bianco o nero al loro interno. Le squadre senza alcuna persona con intervalli pianificati sono escluse; se nessuna squadra ha turni, non viene creato un PDF vuoto.

Se si esportano singole squadre, ogni squadra inizia su una pagina dedicata e prosegue quando necessario. Per un negozio/intera popolazione viene usata una sola colonna a tutta larghezza, con squadre consecutive e cambio pagina tra le singole righe, ripetendo il titolo della squadra quando continua. Non c’è un limite fisso di due pagine. Inizialmente è selezionato il negozio/popolazione autorizzata; se il portale offre soltanto sezioni, si mantiene la squadra corrente o la prima disponibile.

E‑Planning usa il planning globale giornaliero; Effiplan legge tutte le pagine delle popolazioni autorizzate e ricostruisce le squadre dalle sezioni. Se una persona compare in più sezioni, viene mostrata una sola volta nel PDF del negozio in un gruppo esplicito, senza inventare un’appartenenza univoca. “Tutta la popolazione autorizzata” non viene rinominata “negozio”, perché potrebbe includere più negozi. Gli errori e le date non disponibili interrompono l’export anziché produrre un documento parziale. Le assenze Effiplan sono indicate genericamente, tranne PAV; non vengono effettuate timbrature o modifiche ai planning.

I PDF restano nella cache privata, condivisi tramite URI temporanei in sola lettura. Gli export vecchi oltre 24 ore vengono rimossi alla successiva generazione. Condividere solo con destinatari autorizzati; le copie salvate o inviate ad altre app restano sotto il controllo dell’utente.

## Scelta del portale

Al primo avvio una pagina dedicata, non un popup, permette di scegliere **E-Planning** oppure **Effiplan**. La scelta resta memorizzata. Da **Menu → Impostazioni → Portale → Cambia portale** puoi tornare alla stessa pagina: confermando un portale diverso, la sessione WebView viene chiusa, cookie e storage di accesso cancellati e l’Activity riavviata per richiedere un nuovo login. Annulla mantiene la sessione corrente. Il pulsante è disponibile anche nella pagina di accesso, se è stato scelto il portale sbagliato. Pagina iniziale, testata login e contenuti rispettano gli spazi delle barre di stato e navigazione Android.

E-Planning mantiene tutte le funzioni esistenti. Effiplan supporta login SSO nel portale ufficiale, settimana, mese, planning collettivo, ricerca cambi e timbratura. Calendario, avvisi e indicatori di sincronizzazione sono separati per account e portale. Le preferenze pregresse non vengono eliminate, ma la nuova configurazione richiede una conferma per ciascun account. Anche gli eventi importati nel medesimo calendario hanno marcatori diversi per portale, per non cancellare quelli dell’altro portale.

### Configurazione al primo accesso

Dopo il login una **pagina dedicata** mostra il portale selezionato (modificabile), la squadra rilevata dalle API e i colleghi. Consente di configurare subito i ruoli per i cambi e scegliere se abilitare Google Calendar. La configurazione viene confermata per account e portale, anche per gli account già usati prima dell’introduzione di questa funzione. Si può riaprire dalle Impostazioni.

L’aggiornamento alla nuova revisione di configurazione la ripropone al primo accesso anche a chi l’aveva già confermata nelle versioni precedenti, comprese le build di prova fino alla 0.5.30. Le preferenze compatibili restano precompilate, ma occorre premere **Salva e continua →**. La conferma vale per account e portale: i successivi avvii non richiedono di ripeterla, salvo configurazione incompleta o cambio di appartenenza. Il controllo usa una revisione della configurazione indipendente dalla versione dell’APK, non forza la procedura a ogni aggiornamento futuro.

Accedendo con un **utente diverso sullo stesso dispositivo**, la configurazione viene richiesta al suo primo accesso su ciascun portale, anche se un altro utente l’ha già completata. Squadra, ruoli, calendario, notifiche e conferma restano separati per account (e ruolo Effiplan). Tornando a un account già configurato si recuperano le sue preferenze senza ripetere la procedura.

L’appartenenza viene riletta al login: se cambia, viene proposta la nuova squadra senza riutilizzare i vecchi ruoli. Effiplan usa la sezione del dipendente oppure, quando il ruolo non permette il dossier, cerca l’utente negli organici delle sezioni autorizzate escludendo i colleghi presi in prestito e includendo quelli prestati. Solo un abbinamento univoco viene accettato; non viene usata la popolazione selezionata sul sito. Questo percorso alternativo è stato verificato con una sessione autenticata in sola lettura. E-Planning dà precedenza alla condizione lavorativa attiva.

Sotto la squadra compare **“La squadra non è corretta o non è stata trovata?” → Seleziona squadra manualmente**. La ricerca mostra esclusivamente le squadre restituite dalle API e carica i colleghi prima della conferma. L’utente autenticato deve comparire effettivamente tra i membri: non viene aggiunto artificialmente. In caso contrario la selezione viene rimossa, compare un errore e Salva e continua resta disabilitato fino a una scelta valida. La scelta manuale resta nella bozza fino a Salva e continua; viene conservata agli accessi successivi finché l’appartenenza automatica non cambia. Se il riconoscimento automatico non è disponibile, una scelta manuale già salvata resta utilizzabile solo dopo aver riletto i colleghi autorizzati e verificato nuovamente la presenza dell’utente. Non si ripiega sull’intero negozio e non si modifica l’assegnazione sul portale. I colleghi sono visibili nel popup dei ruoli, non elencati nella pagina iniziale.

Google Calendar è facoltativo. Se disattivato non vengono richiesti permessi; l’icona resta visibile in Settimana e apre un popup per configurare calendario e avvisi. Se attivato occorre scegliere un calendario Google scrivibile e si possono impostare due avvisi (inizialmente 1 giorno e 1 ora prima), anche disabilitandoli entrambi. Un permesso negato o l’assenza di calendari non impediscono di proseguire con la sincronizzazione disattivata. **La configurazione non crea eventi**: la sincronizzazione della settimana resta manuale e richiede conferma.

Squadra, ruoli, calendario e notifiche vengono salvati insieme solo con il pulsante blu fisso **Salva e continua →**. Se il primo accesso non è stato confermato, chiudere l’app ripropone la configurazione al nuovo accesso. Cambiare portale non annulla una configurazione già completata: tornando a un account configurato per la revisione corrente si apre direttamente il planning. Anche aprire una modifica e cambiare portale senza salvarla mantiene valida la configurazione precedente; Annulla non salva la bozza. Un testo ricorda che le preferenze restano modificabili nelle Impostazioni. Logout e cambio portale mantengono le preferenze del relativo account, senza applicarle a un altro account.

La settimana **Effiplan va da domenica a sabato** e la sua numerazione segue il portale: la settimana che contiene il 1° gennaio è la numero 1. **E-Planning resta da lunedì a domenica** con numerazione ISO. Il portale determina gli intervalli API, l’ordine dei giorni nelle viste personali/mensili/di squadra, i riepiloghi ore, Oggi, gli intervalli di sincronizzazione calendario e la selezione/ricerca dei cambi. Per l’API Effiplan il limite finale viene richiesto come domenica successiva (fine esclusiva), ma l’app filtra e mostra solo la settimana domenica–sabato: il sabato entra quindi sempre nel totale, anche ai confini di mese e anno. Tutte le voci `abs` del planning personale, come PAV, vengono mostrate: quelle orarie entrano nel monte ore, quelle senza un intervallo sono indicate come “Tutta la giornata” senza inventare ore non fornite dal portale. Anche le richieste `req` (INDISPO, ferie, malattia, permessi e altre palette) vengono mostrate, ma non concorrono alle ore lavorate. Restano invariate le altre regole di scambio.

Il planning collettivo Effiplan parte dalla **squadra di appartenenza rilevata dal profilo**. Il pulsante **Popolazione**, visibile **solo in Squadra**, permette di tornare a **La mia squadra**, cercare e scegliere un’altra sezione, il negozio presente nell’elenco o **Tutta la popolazione autorizzata**. Sezioni e preferiti sono letti dalle API per la sessione corrente; non esistono elenchi di negozi/squadre inclusi nell’app. L’opzione completa rimuove il filtro di sezione, senza aggirare i permessi server; per un ruolo multinegozio può includere più negozi. Il cambio avviene solo nella vista Squadra, senza modificare i preferiti o la selezione sul sito. Non viene selezionato automaticamente l’intero negozio.

Utenti e turni vengono caricati per la popolazione scelta e per tutte le pagine restituite dall’API. Ricerca cambi e configurazione usano invece la squadra di appartenenza verificata al login e confermata nell’app; la ricerca rilegge separatamente il planning personale. Il parser dei collaboratori Effiplan è distinto da E-Planning e non richiede campi directory/actor; gli omonimi sono distinti tramite identificativo. Dati nascosti o incompleti bloccano la ricerca. Le abilitazioni dei colleghi si configurano già al primo accesso e nelle Impostazioni, separatamente per account/ruolo/squadra; l’algoritmo dei cambi è lo stesso di E-Planning. Le assenze impediscono sovrapposizioni con i cambi proposti; quelle espresse a giornate o mezze giornate sono cautelativamente bloccate per l’intera giornata. Non vengono importate come turni nel calendario.

**Nomi e colori Effiplan:** provengono dai dizionari delle API e dal modello di visualizzazione dell’utente, non da un catalogo ricostruito dal primo account. Il modello decide se il colore arriva da qualifica, luogo/bisogno, attività o tipo di turno; vengono normalizzati anche i colori esadecimali senza `#` e mantenuto il colore del testo. I modelli sono memorizzati solo nella sessione e riletti al massimo dopo cinque minuti; i metadati dei turni arrivano con ogni risposta. In assenza di un colore valido viene usato un fondo neutro, senza attribuire una categoria dal colore. Anche nuovi tipi e colori restituiti in futuro sono gestiti con lo stesso percorso.

In entrambi i portali, **Impostazioni → Tipi di turno** permette di assegnare ai tipi presenti nella squadra/settimana caricata una categoria per la ricerca cambi (Vendita, Workshop, PFL, Accoglienza, non scambiabile o non assegnato). I codici e nomi dei tipi arrivano dalle API; la classificazione è salvata per account/ruolo, non cambia nomi/colori e non modifica il portale. I tipi sconosciuti non vengono considerati scambiabili finché non classificati. Non è necessario aggiungere sigle specifiche del negozio al codice sorgente.

Anche E-Planning mostra in **Squadra** lo stesso selettore Popolazione con ricerca e l’opzione **Tutto il negozio**. La consultazione usa l’API della pagina ufficiale **Pianificazione globale**, distinta dalle API PlanningManager: sette letture giornaliere per la settimana di una squadra, una per la vista giornaliera del negozio. Le letture usano una coda dedicata con al massimo tre richieste contemporanee; il cambio periodo annulla quelle superate. L’avanzamento è visibile e la settimana viene mostrata soltanto quando tutti i giorni sono stati letti, senza confondere risultati incompleti con giornate senza turni. Le squadre sono filtrate per il nome restituito dal portale, senza ampliare a tutto il negozio se una squadra non è presente; nomi ambigui vengono rifiutati. Consultare un’altra squadra non cambia l’appartenenza usata per ricerca cambi e configurazione dei ruoli.

Logout o cambio portale eliminano la selezione della popolazione e i dati operativi in memoria. Calendario, marcatori degli eventi, categorie dei servizi e registrazioni di timbratura Effiplan sono separati per origine, utente e ruolo; la scelta della popolazione non altera il planning personale o la timbratura.

La disponibilità della Pianificazione globale E‑Planning viene verificata direttamente sul portale per ogni data richiesta, senza limiti fissi alla navigazione. Se il server restituisce `GLOBAL_PLANNING_DATE_NOT_VALID`, quel giorno viene indicato come non consultabile e non come un giorno senza turni. Gli altri giorni vengono caricati normalmente e i totali indicano l’eventuale disponibilità parziale. Aggiorna o una nuova apertura del periodo rilegge tutte le date, senza conservare un limite derivato da precedenti rifiuti.

In **Squadra**, il filtro **Collaboratori** permette di mostrare uno o più colleghi, inizialmente **Tutti**. L’elenco deriva dai dati della popolazione selezionata: per E‑Planning dai componenti del planning globale caricato, per Effiplan da tutte le pagine della popolazione restituita dal portale. Il filtro aggiorna grafici e riepiloghi senza nuove richieste e non modifica configurazione, ruoli o ricerca cambi. Cambiare squadra/negozio, portale o account ripristina Tutti; durante la navigazione delle date della stessa popolazione la selezione resta attiva.

Effiplan viene controllato separatamente: una risposta HTTP 200 non basta, deve avere `status: SUCCESS` e un contenuto valido. `FAILED` resta un errore esplicito, non un planning vuoto e non una presunta settimana non pubblicata. La lettura collettiva verifica offset, totale stabile e completezza delle pagine; non applica limiti temporali dedotti da E‑Planning. Cambiare schermata o periodo interrompe le letture Effiplan superate, senza ritentare né eseguire timbrature.

Durante le chiamate dell’accesso, del planning e delle operazioni delle schermate un indicatore animato condiviso mostra portale e secondi trascorsi. Tiene conto delle richieste parallele e concatenate e si spegne al completamento o all’errore; le risposte tardive di una vecchia schermata non nascondono un caricamento nuovo. Dopo 15 secondi indica che l’operazione è ancora in corso: il tempo trascorso non viene interpretato da solo come blocco dell’app.

Il client Effiplan usa il token opaco `x-hq-token`, il ruolo effettivamente selezionato nel portale e il formato JSON previsto dal client ufficiale. Il POST degli eventi è una query di lettura (`realMethod GET` nel client ufficiale), non un aggiornamento del planning. L’unica scrittura implementata è la timbratura richiesta dall’utente tramite il pulsante: `self/clocks`, con gli stessi parametri del client ufficiale. Le letture automatiche non inviano presenze, modifiche del planning o cambi turno.

## Sincronizzazione Google Calendar

Dalla testata apri il **Menu** → **Impostazioni**, tocca **Collega calendario**, consenti l’accesso al calendario e scegli un calendario Google già configurato sul dispositivo. Nella schermata **Settimana**, l’icona calendario accanto a **Oggi** chiede conferma prima di sincronizzare i turni; rieseguirla non duplica gli eventi e rimuove dalla settimana gli eventi creati dall’app che non sono più presenti nel planning.

Dopo una sincronizzazione riuscita, il badge **✓ Calendar** resta memorizzato sul dispositivo per utente, calendario e settimana, anche riavviando l’app. Se i turni o le notifiche cambiano, indica **da aggiornare**. Ricorda l’ultima esportazione riuscita nel provider Android, non verifica le modifiche esterne o l’avvenuto caricamento sui server Google.

Non sono richieste credenziali OAuth o un account aziendale: Android concede l’accesso al provider calendario locale e Google Calendar sincronizza il calendario Google selezionato.

Nelle impostazioni calendario puoi abilitare due avvisi e scegliere gli anticipi (di default 1 giorno e 1 ora). Vengono salvati come promemoria dell’evento, gestiti dall’app calendario; non sono notifiche inviate da E-PLANNING. Alla sincronizzazione della settimana vengono applicati anche agli eventi già importati, con titolo `tipo di turno • E-PLANNING`.

## Timbratura

In **Settimana**, sotto la barra blu, il pulsante registra una presenza reale solo con un turno attualmente in corso (fuso Europe/Rome) e stato `ENTRY` o `DEPARTURE` autorizzato dal portale. Il controllo usa sempre la settimana corrente, anche navigando settimane diverse, e viene aggiornato ogni 30 secondi mentre la schermata è aperta e al ritorno nell’app.

Fuori turno il pulsante è disabilitato con l’indicazione della disponibilità al prossimo turno. Dopo una registrazione confermata mostra giorno e ora e rimane bloccato per quel turno, anche riaprendo l’app. Servizi consecutivi senza interruzione sono considerati un solo turno; il blocco non impedisce l’uso al turno successivo. Anche le registrazioni già visibili sul portale nel turno vengono riconosciute.

Gli invii con esito incerto non vengono ripetuti automaticamente: il pulsante rimane bloccato finché una lettura dello storico conferma la registrazione. In quel caso controllare il portale o il responsabile prima di altre operazioni. L’orario del server è usato quando disponibile; in attesa dello storico, “Confermata il” indica l’ora in cui l’app ha ricevuto l’esito positivo. Nessuna retrodatazione o modifica manuale degli orari.

Su Effiplan lo stato deriva dai movimenti personali `USD/mvt` e dal permesso `U` della voce `clock` del menu ufficiale, non dal campo generico `canStamp`. L’invio usa il formato form previsto dal portale, senza motivo aggiuntivo come il pulsante della home; il server decide entrata/uscita. La registrazione resta separata da quella E-Planning. In sviluppo la scrittura reale non viene eseguita come smoke test.

## Aggiornamenti nell'app

Quando è disponibile una versione più recente, un pallino rosso appare sul pulsante menu nell’header e sulla voce **Aggiornamenti…**. La segnalazione resta attiva fino all’installazione, anche se si apre o chiude il menu. La voce mostra versione e un massimo di quattro brevi novità; il pulsante apre nel browser l’APK della Release GitHub rilevata. Se l’app è aggiornata, il popup mostra la versione corrente e lo stesso riepilogo sintetico, senza lo storico delle versioni.

Android può richiedere il permesso **Consenti da questa fonte** per il browser usato per il download, oltre alla conferma dell'installazione. E-PLANNING non scarica né installa APK e non richiede permessi per installare pacchetti. Le novità della versione installata compaiono solo dopo l’accesso e il completamento della configurazione, una volta per versione dopo la conferma di lettura; non sopra login o configurazione.

Le verifiche automatiche avvengono all'avvio/ritorno nell'app e ogni 5 minuti durante l'utilizzo; è possibile verificarle manualmente da **Menu → Aggiornamenti…**. Il download e l'installazione restano sempre un'azione esplicita dell'utente nel browser.

## Pubblicazione automatica

Ogni push su `main` avvia `../.github/workflows/publish.yml`, con directory di lavoro `app-android/`:

1. Esegue test e Android Lint.
2. Genera una versione crescente (`versionCode = max(2000, versionCode locale) + numero esecuzione`, `versionName = 0.5.<versionCode - 2000>`), superiore anche alle build locali di prova. Il valore locale di base deve restare crescente.
3. Compila un APK non debuggabile con la stessa firma degli APK già installati.
4. Pubblica APK e `update.json` in una GitHub Release, resa pubblica solo quando entrambi i file sono pronti.

Aggiornare `RELEASE_NOTES.md` insieme al codice: è mostrato sia prima sia dopo l'installazione. La CI aggiunge i titoli dei commit successivi alla Release precedente. Non scrivere credenziali o dati personali nei commit o nelle note.

Secrets richiesti nelle impostazioni GitHub Actions:

| Secret | Contenuto |
|---|---|
| `PORTAL_URL` | Origine HTTPS del portale di login |
| `API_BASE_URL` | Origine HTTPS delle API |
| `EFFIPLAN_ORIGIN` | Origine HTTPS di Effiplan, senza percorsi (obbligatoria, anche per le build pubblicate) |
| `ANDROID_KEYSTORE_BASE64` | Keystore di distribuzione codificato in base64 |
| `ANDROID_KEYSTORE_PASSWORD` | Password del keystore |
| `ANDROID_KEY_ALIAS` | Alias della chiave |
| `ANDROID_KEY_PASSWORD` | Password della chiave |

Non cambiare chiave o `applicationId`: Android non aggiornerebbe le installazioni esistenti. Per compatibilità viene mantenuto il certificato storico, proteggendone la chiave come Secret. Il codice pubblico non contiene gli indirizzi operativi; **questi restano recuperabili dall'APK**, non sono credenziali. Nessun bearer aziendale viene inviato a GitHub.

## Sviluppo locale

Richiede JDK 17, SDK Android 35 e le seguenti variabili d'ambiente (oppure un `secrets.properties` locale, ignorato da Git):

```properties
PORTAL_URL=https://login.example.invalid
API_BASE_URL=https://api.example.invalid
EFFIPLAN_ORIGIN=https://legacy.example.invalid
```

Per usare la chiave storica locale viene cercato `~/.android/debug.keystore`; si può impostare `ANDROID_KEYSTORE_PATH` e le altre variabili di firma. Non commettere mai chiavi o file di configurazione privati.

```sh
./gradlew :app:lintDebug
./gradlew :app:publishDebugApk
```

L'APK locale resta in `app/build/outputs/apk/debug/`; gli APK precedenti vengono eliminati solo dopo la build riuscita. Dopo l'attivazione della CI **distribuire gli APK delle Releases**, non build locali con versionCode inferiore. Per riprodurre una versione CI impostare `APP_VERSION_CODE` e `APP_VERSION_NAME`.

Test delle regole senza emulatori:

La pubblicazione verifica subito che entrambi i portali siano configurati nei Secrets, senza scrivere le origini nei log. Anche Gradle rifiuta una configurazione Effiplan assente: non può più essere pubblicato un APK con la relativa scelta disabilitata per un Secret mancante.

```sh
mkdir -p .gradle/rule-tests
javac -d .gradle/rule-tests app/src/main/java/it/giovaganzerli/planning/{SwapSearch,UpdateRules,WorkdayRules,PlanningPortal,EffiplanRules}.java tests/{SwapSearchTest,UpdateRulesTest,WorkdayRulesTest,PortalRulesTest}.java
java -cp .gradle/rule-tests it.giovaganzerli.planning.SwapSearchTest
java -cp .gradle/rule-tests it.giovaganzerli.planning.UpdateRulesTest
java -cp .gradle/rule-tests it.giovaganzerli.planning.WorkdayRulesTest
java -cp .gradle/rule-tests it.giovaganzerli.planning.PortalRulesTest
python3 -m unittest discover -s tests -p 'test_*.py'
./gradlew :app:testEffiplanData
./gradlew :app:testSetupData
```

## Limiti della ricerca cambi

Le abilitazioni sono configurate sul dispositivo, separatamente per utente e squadra. Le proposte sono indicative e non modificano il planning: riposi contrattuali, pause e ulteriori vincoli legali richiedono conferma del responsabile.
## Accesso ai portali

Dopo l’autenticazione l’app acquisisce la sessione da qualunque pagina HTTPS del dominio del portale: `eplanning-it.decathlon.net` per E‑Planning e il dominio Effiplan configurato. Non richiede più un percorso di atterraggio specifico come la home.
