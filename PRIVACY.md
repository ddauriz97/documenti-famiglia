# Informativa sulla privacy · Privacy policy

**Documenti di famiglia / Family Docs** — ultimo aggiornamento / last updated: 1 gennaio 2027 / January 1, 2027

[Italiano](#italiano) · [English](#english)

---

## Italiano

Documenti di famiglia è un'app open source (licenza GPLv3) sviluppata da un singolo sviluppatore privato. Questa informativa spiega quali dati tratta l'app e come.

### In breve
L'app **non raccoglie, non invia e non condivide alcun dato**. Non ha il permesso di accedere a internet, quindi tecnicamente non può trasmettere nulla. Lo sviluppatore non riceve nessuna informazione su di te né sull'uso dell'app.

### Dati salvati sul telefono
Le informazioni che inserisci (persone, veicoli, documenti, numeri, date, dati sanitari, tessere dei negozi con i relativi saldi, foto e PDF) restano **solo sul tuo telefono**:
- il database è cifrato con SQLCipher (AES-256);
- foto e PDF sono cifrati con AES-GCM;
- la chiave di cifratura è custodita nell'Android Keystore del telefono;
- l'app è esclusa dai backup automatici di Android nel cloud.

Se disinstalli l'app, i dati vengono cancellati.

### Niente pubblicità, statistiche o account
L'app non contiene pubblicità, strumenti di analisi, tracciamento, segnalazione automatica degli errori né librerie di terze parti che inviano dati. Non serve creare un account.

### Permessi
- **Notifiche**: per avvisarti delle scadenze dei documenti.
- **Calendario** (facoltativo): solo se scegli di aggiungere le scadenze al calendario. L'app scrive gli eventi nel calendario che scegli tu. Se quel calendario è sincronizzato con un servizio online (per esempio Google Calendar), sarà quel servizio, secondo le sue regole, a sincronizzare gli eventi: l'app non vi accede direttamente.
- **Fotocamera**: per leggere il codice a barre delle tessere. Le immagini vengono analizzate sul telefono mentre inquadri e non vengono salvate. Le foto dei documenti si scattano con l'app fotocamera del telefono: anche per aprirla Android chiede questo permesso. Se lo neghi, puoi scegliere le foto dalla galleria e scrivere a mano il numero delle tessere.
- **Galleria**: l'app riceve solo le immagini che scegli.
- **Biometria / blocco schermo**: per sbloccare l'app. L'impronta o il volto non vengono mai letti dall'app: la verifica la fa Android.

Dalle foto di carte d'identità, passaporti, permessi di soggiorno e visti l'app prova a leggere le righe con i simboli `<<<`. La lettura avviene tutta sul telefono e i dati vengono inseriti solo se li confermi.

### Backup e condivisione
- I **backup** vengono creati solo quando lo chiedi tu (o con il backup automatico, se lo attivi) nella cartella che scegli. Sono cifrati con la password che imposti.
- La **condivisione** di documenti avviene solo quando la avvii tu, verso l'app che scegli (WhatsApp, email…). Da quel momento il file è gestito dall'app che lo riceve.

### Minori
L'app può contenere dati di familiari minorenni inseriti da un adulto, ma non è rivolta ai bambini e non raccoglie dati da nessuno.

### Modifiche e contatti
Eventuali modifiche saranno pubblicate in questa pagina. Per domande: apri una segnalazione su [GitHub](https://github.com/ddauriz97/documenti-famiglia/issues).

---

## English

Family Docs is an open-source app (GPLv3 licence) made by an individual developer. This policy explains which data the app handles and how.

### In short
The app **does not collect, send or share any data**. It does not have permission to access the internet, so it technically cannot transmit anything. The developer receives no information about you or about how you use the app.

### Data stored on your phone
The information you enter (people, vehicles, documents, numbers, dates, health details, store cards and their balances, photos and PDFs) stays **only on your phone**:
- the database is encrypted with SQLCipher (AES-256);
- photos and PDFs are encrypted with AES-GCM;
- the encryption key is kept in the phone's Android Keystore;
- the app is excluded from Android's automatic cloud backups.

Uninstalling the app deletes the data.

### No ads, analytics or accounts
The app contains no ads, analytics, tracking, automatic crash reporting or third-party libraries that send data. No account is needed.

### Permissions
- **Notifications**: to remind you of expiry dates.
- **Calendar** (optional): only if you choose to add expiry dates to your calendar. The app writes events to the calendar you pick. If that calendar syncs with an online service (for example Google Calendar), that service syncs the events under its own terms: the app does not access it directly.
- **Camera**: to read the barcode of your store cards. Images are analysed on the phone while you point the camera and are not saved. Document photos are taken with the phone's camera app: Android asks for this permission to open it too. If you deny it, you can pick photos from the gallery and type card numbers by hand.
- **Gallery**: the app only receives the images you choose.
- **Biometrics / screen lock**: to unlock the app. Your fingerprint or face is never read by the app: Android does the check.

From photos of ID cards, passports, residence permits and visas, the app tries to read the lines with the `<<<` symbols. This happens entirely on the phone, and the details are filled in only if you confirm them.

### Backups and sharing
- **Backups** are created only when you ask (or by the automatic backup, if you turn it on) in the folder you choose. They are encrypted with the password you set.
- **Sharing** documents happens only when you start it, to the app you choose (WhatsApp, email…). From then on the file is handled by the receiving app.

### Children
The app may hold data about underage family members entered by an adult, but it is not directed at children and collects no data from anyone.

### Changes and contact
Any changes will be published on this page. For questions, open an issue on [GitHub](https://github.com/ddauriz97/documenti-famiglia/issues).
