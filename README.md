# Documenti di famiglia

App Android per tenere in un unico posto i documenti di tutta la famiglia
(carta d'identità, tessera sanitaria, patente, passaporto e altri), **completamente offline**.

## Cosa fa

- Una scheda per ogni persona, con codice fiscale e documenti
- Numero, ente di rilascio, date e foto fronte/retro di ogni documento
- Ritaglio delle foto trascinando i quattro angoli, con raddrizzamento automatico della prospettiva
- Condivisione in un unico PDF (fronte e retro sulla stessa pagina) o come foto separate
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

## Licenza

GPLv3: vedi [LICENSE](LICENSE).
