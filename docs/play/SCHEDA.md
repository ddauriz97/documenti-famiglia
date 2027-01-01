# Scheda per Google Play

Tutto il materiale per pubblicare l'app sul Play Store. I testi si copiano da qui, le immagini sono in questa cartella.

Nome del pacchetto: `app.familydocs`
Informativa sulla privacy: https://github.com/ddauriz97/documenti-famiglia/blob/main/PRIVACY.md

## Testi (italiano, lingua predefinita)

**Nome dell'app** (21/30)

```
Documenti di famiglia
```

**Breve descrizione** (76/80)

```
Carte d'identità, patenti e tessere di tutta la famiglia. Cifrate e offline.
```

**Descrizione completa** (2266/4000)

```
Tutti i documenti della tua famiglia in un posto solo: carta d'identità, passaporto, patente, tessera sanitaria, permesso di soggiorno, libretto e assicurazione dell'auto. Sempre con te, anche senza connessione.

PRIVATA PER DAVVERO
• Nessun server e nessun account: l'app non ha nemmeno il permesso di accedere a internet.
• Tutto cifrato: database, foto e PDF sono protetti con una chiave custodita nel telefono.
• Sblocco con impronta, volto o PIN, e blocco automatico quando esci.
• Niente pubblicità, niente statistiche, niente tracciamento.

SEMPRE IN ORDINE
• Fronte, retro e pagine in più per ogni documento, con ritaglio automatico dei bordi.
• Numero e scadenza letti dalla foto del passaporto o della carta elettronica, sul telefono.
• Numero, ente di rilascio e scadenza a portata di mano, da copiare con un tocco.
• Promemoria prima della scadenza, anche nel tuo calendario.
• Codice fiscale calcolato in automatico e sempre modificabile, con codice a barre.
• Dati sanitari e contatti di emergenza per ogni persona.
• Sezione veicoli: libretto, assicurazione, bollo, revisione e tagliando.

LE TESSERE SEMPRE CON TE
• Scansiona il codice a barre di tessere fedeltà e carte a scalare, e alla cassa mostra il telefono.
• Le più usate in cima, il saldo delle carte a scalare sotto controllo.

CONDIVIDI SOLO QUELLO CHE SERVE
• Scegli i documenti di una o più persone e inviali in un unico PDF o come immagini.
• Aggiungi una filigrana («Copia per check-in Hotel Roma») e oscura i dati che non vuoi mostrare.

PENSATA PER TUTTI
• Documenti e codici di molti paesi: personnummer svedese, NIE spagnolo, Steuer-ID tedesco, Aadhaar indiano e tanti altri, con controllo dei numeri.
• Più cittadinanze? Puoi aggiungere documenti di paesi diversi alla stessa persona.
• In viaggio: vedi subito quali documenti servono per l'Italia, l'area Schengen o il resto del mondo.
• Tema chiaro e scuro, immagini per ogni persona, in italiano e in inglese.

BACKUP SOTTO IL TUO CONTROLLO
Backup cifrati con password, nella cartella che scegli tu, anche automatici ogni settimana.

OPEN SOURCE
Il codice è pubblico (licenza GPLv3) su GitHub: chiunque può verificare che i dati non escono dal telefono.

Nota: le copie salvate nell'app non sostituiscono i documenti originali.
```

## Testi (inglese, traduzione aggiunta a mano)

**App name** (22/30)

```
Family Docs: ID wallet
```

**Short description** (78/80)

```
IDs, passports, licences and health cards for your family. Encrypted, offline.
```

**Full description** (2063/4000)

```
All your family's documents in one place: ID cards, passports, driving licences, health cards, residence permits, vehicle registration and insurance. Always with you, even without a connection.

TRULY PRIVATE
• No servers and no account: the app doesn't even have permission to access the internet.
• Everything encrypted: database, photos and PDFs are protected with a key kept on your phone.
• Unlock with fingerprint, face or PIN, with automatic locking when you leave.
• No ads, no analytics, no tracking.

ALWAYS UP TO DATE
• Front, back and extra pages for every document, with edge cropping.
• Number and expiry date read from your passport or electronic ID photo, on your phone.
• Number, issuing authority and expiry date at hand, copied with one tap.
• Reminders before documents expire, also in your calendar.
• Health details and emergency contacts for every person.
• Vehicles: registration, insurance, road tax, inspection and service.

YOUR STORE CARDS TOO
• Scan the barcode of loyalty and prepaid cards, then show your phone at the checkout.
• The ones you use most come first, and prepaid balances stay under control.

SHARE ONLY WHAT'S NEEDED
• Pick documents from one or more people and send them as a single PDF or as images.
• Add a watermark ("Copy for Hotel Roma check-in") and black out details you don't want to show.

MADE FOR EVERYONE
• Documents and ID numbers from many countries: Swedish personnummer, Spanish NIE, German Steuer-ID, Indian Aadhaar, US SSN and many more, with number checks.
• Dual citizenship? Add documents from different countries to the same person.
• Travelling: see at a glance which documents you need at home, in the Schengen area or elsewhere.
• Light and dark theme, pictures for each person, in English and Italian.

BACKUPS UNDER YOUR CONTROL
Password-encrypted backups in the folder you choose, also automatically every week.

OPEN SOURCE
The code is public (GPLv3) on GitHub: anyone can check that your data never leaves the phone.

Note: copies stored in the app do not replace the original documents.
```

## Immagini

| Cosa | File |
|---|---|
| Icona 512×512 | `icon-512.png` |
| Immagine in evidenza 1024×500 | `it/feature-1024x500.png` · `en/feature-1024x500.png` |
| Screenshot telefono (7) | `it/phone-01.png` … `phone-07.png` · `en/…` |

Le immagini si rigenerano con `tools/screenshots/make_screenshots.py` e poi `tools/screenshots/make_play_assets.py`.

## Risposte ai moduli («Contenuti dell'app»)

- **Norme sulla privacy**: l'indirizzo dell'informativa qui sopra.
- **Accesso all'app**: tutte le funzionalità sono disponibili senza credenziali. Lo sblocco usa il blocco schermo del telefono, non un account.
- **Annunci**: l'app non contiene annunci.
- **Classificazione dei contenuti**: categoria «Tutte le altre app» (utilità/produttività). A tutte le domande su violenza, sesso, linguaggio, droghe, gioco d'azzardo: No. Interazione tra utenti: No. Condivisione della posizione: No. Acquisti digitali: No.
- **Pubblico di destinazione**: 18 anni e oltre. L'app non è pensata per i bambini.
- **Sicurezza dei dati**: «La tua app raccoglie o condivide uno dei tipi di dati richiesti?» → **No**. I dati restano solo sul telefono e Google non li considera «raccolti» quando non lasciano il dispositivo. Non serve indicare la cancellazione dell'account perché non ci sono account.
- **App governative**: No. **Funzionalità finanziarie**: nessuna. **App di notizie**: No.
- **App per la salute**: l'app permette di annotare gruppo sanguigno, allergie e farmaci. Se il modulo lo chiede, scegli la voce più vicina alla gestione di dati sanitari personali, senza funzioni mediche.
- **Categoria dello store**: Produttività. **Tag**: documenti, sicurezza, famiglia.
- **Email di contatto**: obbligatoria e pubblica; usa un indirizzo che non ti dispiace mostrare.
