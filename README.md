# Family Docs · Documenti di famiglia

**English** · [Italiano](#italiano)

An Android app that keeps the documents of the whole family in one place: identity cards, passports,
driving licences, health cards, residence permits, vehicle papers and more. **Completely offline**,
encrypted, open source.

## Features

- A profile for each person: name, date and place of birth, personal numbers from 60+ countries
  (personnummer, PESEL, BSN, NIR, SSN, Aadhaar, CPF, CURP, codice fiscale…) with check-digit validation
- Italian tax code (codice fiscale) calculated automatically, always editable (omocodia), or read from the
  health card barcode
- Each document has its issuing country, with the national name (Personalausweis, DNI, Aadhaar card…),
  suggested extra fields (CAN, licence categories, EHIC number…) and custom fields
- Health and emergency card: blood type, allergies, medications, doctor, emergency contact
- Vehicles with registration, insurance, road tax, roadworthiness test and service
- Photos with corner cropping and perspective correction, extra pages and PDF attachments
- Swipe between front, back and pages in full-screen "show" mode
- Expiry reminders, "to renew" list, calendar events, renewal history
- Sharing as a single PDF or images, with watermark and redaction
- Travel check (domestic, EU/Schengen, rest of the world)
- Encrypted backups, manual or weekly to a folder of your choice
- Light, dark or automatic theme; English and Italian

## Privacy

- **No internet permission**: the app cannot connect to the network
- Database encrypted with SQLCipher, photos and files with AES-256-GCM, key in the Android Keystore
- Unlock with fingerprint, face or phone PIN; automatic lock
- Screenshots and recent-apps previews blocked; excluded from Google backup
- No Google services or third-party dependencies at runtime

Copies of documents have no legal value: they are for reference and filling in forms.

## Try it

Every push to `main` is built by GitHub Actions. Open **Releases** from your phone, download the latest `.apk`
and open it.

## Translations

All texts live in `tools/strings_part*.py` (English and Italian side by side);
`python3 tools/make_strings.py` regenerates `values/strings.xml` and `values-it/strings.xml`.

## Credits

- Places of birth (`app/src/main/assets/luoghi.tsv`): from
  [python-codicefiscale](https://github.com/fabiocaccamo/python-codicefiscale) (MIT), based on ANPR and ISTAT data
- Personal-number algorithms checked against [python-stdnum](https://arthurdejong.org/python-stdnum/)
- Font: [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans), SIL Open Font License (see `OFL-PlusJakartaSans.txt`)

## License

GPLv3: see [LICENSE](LICENSE).

---

## Italiano

App Android per tenere in un unico posto i documenti di tutta la famiglia, **completamente offline**,
cifrata e open source. Ha le stesse funzioni descritte sopra: schede delle persone con i numeri personali
di oltre 60 Paesi e il codice fiscale calcolato (sempre modificabile), documenti con il Paese di rilascio
e il nome nazionale, salute ed emergenza, veicoli, foto ritagliate e raddrizzate, allegati PDF, promemoria
e calendario, condivisione con filigrana e oscuramento, controllo viaggio, backup cifrati e tema chiaro,
scuro o automatico. Nessun permesso internet.

Le versioni di prova si scaricano dalla pagina **Releases** del repository.
