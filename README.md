# Documenti di famiglia

App Android per tenere in un unico posto i documenti di tutta la famiglia
(carta d'identità, tessera sanitaria, patente, passaporto e altri), **completamente offline**.

## Cosa fa

- Una scheda per ogni persona: nome, cognome, data e luogo di nascita, codice fiscale calcolato
  automaticamente (sempre modificabile, per i casi di omocodia) o letto dal codice a barre della tessera sanitaria
- Scheda salute ed emergenza: gruppo sanguigno, allergie, farmaci, esenzioni, medico e contatto di emergenza
- Veicoli con libretto, assicurazione, bollo, revisione e tagliando
- Numero, ente di rilascio, date e foto fronte/retro di ogni documento
- Ritaglio delle foto trascinando i quattro angoli, con raddrizzamento automatico della prospettiva
- Pagine in più e allegati PDF per ogni documento
- Storico: quando rinnovi un documento, il vecchio va in archivio
- Condivisione in un unico PDF (fronte e retro sulla stessa pagina) o come immagini, con filigrana
  ("Copia per check-in Hotel…") e parti oscurate
- Controllo viaggio: validità dei documenti rispetto alla data di rientro (UE / fuori UE)
- Backup automatico settimanale cifrato in una cartella a scelta
- Scadenze copiate nel calendario del telefono (Google Calendar) con promemoria
- Un tocco su un dato per copiarlo, comodo per compilare moduli online
- Elenco dei documenti da rinnovare e notifiche prima della scadenza
- Modalità "mostra": foto a tutto schermo con luminosità al massimo
- Backup in un file cifrato con password, ripristinabile anche su un altro telefono

## Privacy

- **Nessun permesso internet**: l'app non può collegarsi alla rete
- Database cifrato con SQLCipher, foto cifrate con AES-256-GCM, chiave nel Keystore di Android
- Sblocco con impronta, volto o PIN del telefono; blocco automatico dopo 30 secondi
- Screenshot e anteprime nelle app recenti bloccati
- Escluso dal backup automatico di Google
- Nessuna dipendenza da servizi Google o di terze parti

Le copie dei documenti non hanno valore legale: servono come archivio e promemoria.

## Installare una versione di prova

Ogni modifica caricata su `main` viene compilata da GitHub Actions.
Apri la pagina **Releases** del repository dal telefono, scarica l'ultimo file `.apk` e aprilo.

## Tecnologie

Kotlin, Jetpack Compose, Material 3, Room + SQLCipher, WorkManager, AndroidX Biometric.
Android 9 o successivo.

## Dati inclusi

L'elenco di comuni (anche soppressi) e Stati esteri con i codici catastali (`app/src/main/assets/luoghi.tsv`)
deriva da [python-codicefiscale](https://github.com/fabiocaccamo/python-codicefiscale) (licenza MIT),
che a sua volta usa i dati ANPR e ISTAT.

## Licenza

GPLv3: vedi [LICENSE](LICENSE).
