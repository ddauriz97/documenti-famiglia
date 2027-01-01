<p align="center">
  <img src="docs/screenshots/banner-it.png" alt="Documenti di famiglia: i documenti della famiglia, cifrati, offline, solo sul tuo telefono" width="100%">
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Italiano</b>
</p>

# Documenti di famiglia

**I documenti di tutta la famiglia in un unico posto: carte d'identità, passaporti, patenti, tessere
sanitarie, permessi di soggiorno, documenti dell'auto e altro ancora. Cifrati, offline e salvati solo
sul tuo telefono.**

Documenti di famiglia è un'app Android semplice per tenere insieme i documenti della famiglia e le loro
scadenze, senza consegnarli a nessuno. Non ci sono account, cloud o server di alcun tipo:
**l'app non ha nemmeno il permesso di collegarsi a internet.**

## Perché Documenti di famiglia

| | |
|---|---|
| 🔒 **Niente esce dal telefono** | Niente server, cloud, account, statistiche o pubblicità. L'app non ha il permesso internet, quindi *non può* inviare i tuoi dati da nessuna parte, e puoi verificarlo tu. |
| 🛡️ **Tutto cifrato** | Database, foto e allegati sono cifrati sul telefono. La chiave sta nel chip di sicurezza del telefono e non ne esce mai. |
| ✨ **Facile da usare** | Aggiungi una persona, fotografi la tessera e hai finito. Copi qualsiasi numero con un tocco, ricevi un avviso prima delle scadenze e condividi una copia in pochi secondi. |

## Schermate

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/it/01-home.png" width="250"><br><sub>Tutto a colpo d'occhio, con quello che va rinnovato</sub></td>
    <td align="center"><img src="docs/screenshots/it/02-document.png" width="250"><br><sub>Foto, numeri e date: un tocco per copiarli</sub></td>
    <td align="center"><img src="docs/screenshots/it/03-person.png" width="250"><br><sub>Numeri personali di oltre 60 Paesi, dati sanitari</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/it/04-share.png" width="250"><br><sub>Condivisione in PDF con filigrana</sub></td>
    <td align="center"><img src="docs/screenshots/it/05-crop.png" width="250"><br><sub>Ogni foto ritagliata e raddrizzata</sub></td>
    <td align="center"><img src="docs/screenshots/it/06-privacy.png" width="250"><br><sub>Riservata per come è fatta</sub></td>
  </tr>
</table>

<sub>L'app blocca gli screenshot per proteggere i documenti, quindi queste immagini sono ricostruzioni
fedeli delle sue schermate, fatte con gli stessi colori, carattere, icone e testi dell'app
(<code>tools/screenshots</code>). Persone e documenti sono di fantasia.</sub>

## Cosa fa

**Per tutta la famiglia**
- Una scheda per ogni persona: nome, data e luogo di nascita, gruppo sanguigno, allergie, farmaci,
  medico di base e contatto di emergenza, che chiami con un tocco
- **Codice fiscale calcolato in automatico**, sempre modificabile per i casi particolari (omocodia),
  oppure letto dal codice a barre della tessera sanitaria
- Numeri personali di **oltre 60 Paesi**, come personnummer svedese, PESEL, BSN, NIR, Steuer-ID,
  DNI/NIE, SSN, Aadhaar e CPF, con un controllo che segnala gli errori di battitura. Puoi aggiungere
  numeri di più Paesi, comodo con la doppia cittadinanza
- Anche i veicoli: libretto, assicurazione, bollo, revisione, tagliando

**Per ogni documento**
- Il Paese di rilascio con il nome nazionale (Carta d'identità elettronica, Personalausweis, DNI…)
  e i campi utili (comune di rilascio, categorie della patente, numero TEAM…)
- **Dati letti dalla foto** di passaporti e carte elettroniche (le righe con i simboli `<<<`): numero,
  scadenza, Paese e data di nascita, che confermi prima di inserirli. Tutto sul telefono
- Foto fronte e retro con ritaglio sugli angoli e raddrizzamento, pagine in più e allegati PDF
- Modalità "mostra" a tutto schermo con luminosità al massimo, in cui scorri tra fronte, retro e pagine
- Un tocco copia numeri e date, comodo quando compili un modulo online

**Le tessere dei negozi**
- Inquadri il codice a barre di una tessera fedeltà o di una carta a scalare e l'app la salva: alla cassa
  mostri il telefono, con il codice nitido e la luminosità al massimo
- Le tessere più usate stanno in cima alla schermata iniziale, e tenendo premuta l'icona dell'app si aprono subito
- Colore e icona proposti dal nome del negozio, avviso se la tessera c'è già
- Carte a scalare con saldo, PIN e scadenza: scrivi quanto hai speso e il saldo si aggiorna

**Nessuna scadenza dimenticata**
- L'elenco "da rinnovare" e notifiche sul telefono, con l'anticipo che scegli tu
- Eventi nel calendario se vuoi (per esempio Google Calendar), aggiornati da soli
- Storico: quando rinnovi un documento, il vecchio va in archivio
- Controllo viaggio: i documenti di chi parte sono validi fino al rientro? (Italia, UE/Schengen, resto del mondo)

**Condividi in sicurezza**
- Un unico PDF (fronte e retro sulla stessa pagina) o immagini separate
- **Filigrana** ("Copia per check-in Hotel Roma · 06/12/2026"), così la copia non si può riusare
- **Oscura** le parti che non vuoi mandare

**Backup sotto il tuo controllo**
- File di backup cifrato con la tua password, che puoi ripristinare anche su un altro telefono
- Backup automatico settimanale in una cartella che scegli tu, se vuoi

Tema chiaro, scuro o automatico · italiano e inglese.

## Privacy e sicurezza

- **Nessun permesso internet.** Il manifest dell'app non chiede `INTERNET`, quindi Android non le permette
  di aprire connessioni di rete. In *Impostazioni → App → Documenti → Autorizzazioni* non trovi nessun accesso alla rete.
- **Fotocamera solo per leggere e fotografare.** Serve per il codice delle tessere, letto sul telefono senza
  salvare immagini, e per aprire l'app fotocamera quando fotografi un documento.
- **Dati cifrati.** Il database usa SQLCipher (AES-256), foto e allegati usano AES-256-GCM, con la chiave
  nel Keystore di Android.
- **App bloccata.** La sblocchi con impronta, volto o PIN del telefono, e si richiude dopo 30 secondi in
  background.
- **Niente screenshot.** Screenshot e anteprime nelle app recenti sono bloccati.
- **Niente backup su Google.** I dati sono esclusi dal backup cloud di Android e dal trasferimento tra
  telefoni. I backup sono solo i file cifrati che decidi di creare tu.
- **Copie condivise temporanee.** I file che condividi vengono decifrati in una cartella temporanea, che
  si svuota alla condivisione successiva o alla riapertura dell'app.
- **Calendario e condivisione solo se li usi.** Nel calendario finiscono solo il tipo di documento e il
  nome, mai i numeri.

Il codice è open source: chiunque può verificare tutto questo.

Le copie dei documenti non hanno valore legale: servono come promemoria e per compilare moduli.

## Scarica

L'app arriverà presto su Google Play. Nel frattempo scarica l'ultimo `.apk` dalle [**Release**](https://github.com/ddauriz97/documenti-famiglia/releases/latest),
aprilo dal telefono e consenti l'installazione. Serve Android 9 o successivo.

Per verificare che l'app venga davvero da questo progetto, confronta l'impronta SHA-256 del certificato di firma:

```
04:5D:16:7E:8C:0A:F2:6B:C3:D0:D3:4E:C7:54:48:CB:4C:D3:A1:CD:1F:FE:92:4A:46:B0:70:BA:E8:E9:C4:A4
```

**Aggiornamenti.** L'app non va mai online, quindi non può controllarli da sola. In *Impostazioni →
Aggiornamenti* il pulsante apre la pagina delle versioni nel browser. Per essere avvisato in automatico
puoi usare [Obtainium](https://github.com/ImranR98/Obtainium).

## Compilala tu

Ogni modifica su `main` viene compilata da GitHub Actions (vedi `.github/workflows/build.yml`). Per
compilarla sul computer usa Android Studio, oppure `gradle assembleDebug` con JDK 17 e Gradle 8.11.

- Kotlin, Jetpack Compose, Material 3
- Room + SQLCipher, AndroidX Biometric, WorkManager
- ZXing (codici a barre), tutto sul telefono
- Una piccola rete propria per le righe `<<<` dei documenti (`app/src/main/assets/mrz.bin`), addestrata
  solo con righe inventate: `tools/mrz` spiega come rifarla

## Traduzioni

Tutti i testi sono in `tools/strings_part*.py`, con inglese e italiano affiancati.
`python3 tools/make_strings.py` rigenera le risorse Android. Nuove lingue sono benvenute.

## Informativa sulla privacy

Vedi [PRIVACY.md](PRIVACY.md).

## Riconoscimenti

- Luoghi di nascita (`app/src/main/assets/luoghi.tsv`): da
  [python-codicefiscale](https://github.com/fabiocaccamo/python-codicefiscale) (MIT), su dati ANPR e ISTAT
- Algoritmi dei numeri personali verificati con [python-stdnum](https://arthurdejong.org/python-stdnum/)
- Carattere OCR-B con cui è addestrata la lettura dei documenti (`tools/mrz/OCRB7.ttf`): di Matthew Skala
  e Norbert Schwarz, pubblico dominio
- Carattere: [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans), SIL Open Font License
  (`OFL-PlusJakartaSans.txt`)
- Icone: [Material Design Icons](https://github.com/google/material-design-icons), Apache 2.0

## Licenza

[GPLv3](LICENSE): puoi usarla, studiarla, modificarla e condividerla liberamente, purché resti aperta.
