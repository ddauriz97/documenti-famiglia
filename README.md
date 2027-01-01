<p align="center">
  <img src="docs/screenshots/banner-en.png" alt="Family Docs: your family's documents, encrypted, offline, only on your phone" width="100%">
</p>

<p align="center">
  <b>English</b> · <a href="README.it.md">Italiano</a>
</p>

# Family Docs

**All your family's documents in one place: identity cards, passports, driving licences, health cards,
residence permits, car papers and more. Encrypted, offline, and stored only on your phone.**

Family Docs is a simple Android app to keep your family's documents and their expiry dates in one
place, without handing them to anyone. No account, no cloud and no servers of any kind:
**the app doesn't even have permission to connect to the internet.**

## Why Family Docs

| | |
|---|---|
| 🔒 **Nothing leaves your phone** | No servers, no cloud, no accounts, no analytics, no ads. The app has no internet permission at all, so it *can't* send your data anywhere, and you can check that yourself. |
| 🛡️ **Encrypted, always** | The database, the photos and the attachments are encrypted on the phone. The key lives in the phone's security chip and never leaves it. |
| ✨ **Easy to use** | Add a person, take a photo of the card, done. Copy any number with one tap, get a reminder before something expires, share a copy in seconds. |

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/en/01-home.png" width="250"><br><sub>Everything at a glance, with what needs renewing</sub></td>
    <td align="center"><img src="docs/screenshots/en/02-document.png" width="250"><br><sub>Photos, numbers and dates: tap to copy</sub></td>
    <td align="center"><img src="docs/screenshots/en/03-person.png" width="250"><br><sub>Personal numbers from 60+ countries, health info</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/en/04-share.png" width="250"><br><sub>Share a PDF with a watermark</sub></td>
    <td align="center"><img src="docs/screenshots/en/05-crop.png" width="250"><br><sub>Crop and straighten every photo</sub></td>
    <td align="center"><img src="docs/screenshots/en/06-privacy.png" width="250"><br><sub>Private by design</sub></td>
  </tr>
</table>

<sub>The app blocks screenshots to protect your documents, so these images are faithful recreations of its
screens, made from the app's own colours, font, icons and texts (<code>tools/screenshots</code>). The people
and documents shown are fictional.</sub>

## What it does

**For the whole family**
- A profile for every person: name, date and place of birth, blood type, allergies, medications,
  family doctor and emergency contact, with one-tap calling
- Personal numbers from **more than 60 countries**, such as Swedish personnummer, PESEL, BSN, NIR,
  Steuer-ID, DNI/NIE, SSN, SIN, Aadhaar, PAN, CPF and CURP, with check-digit validation that warns
  you about typos. You can add numbers from several countries, which helps with dual citizenship
- Italian tax code (*codice fiscale*) calculated automatically, always editable for special cases
  (omocodia), or read from the health card barcode
- Vehicles too: registration, insurance, road tax, roadworthiness test, service

**For every document**
- The issuing country with its national name (Personalausweis, Carte nationale d'identité,
  Cartão de Cidadão, Aadhaar card…) and the useful extra fields (CAN, licence categories, EHIC number…)
- **Details read from the photo** of passports and electronic ID cards (the lines with the `<<<` symbols):
  number, expiry, country and date of birth, which you confirm before they're filled in. All on the phone
- Front and back photos with corner cropping and perspective correction, extra pages and PDF attachments
- Full-screen "show" mode at maximum brightness: swipe between front, back and pages
- One tap copies any number or date, handy when you're filling in a form online

**Your store cards**
- Point the camera at the barcode of a loyalty or prepaid card and the app saves it: at the checkout you show
  your phone, with a sharp code at maximum brightness
- The cards you use most are at the top of the home screen, and a long press on the app icon opens them directly
- Colour and icon suggested from the store name, and a warning if you already have the card
- Prepaid cards with balance, PIN and expiry date: enter what you spent and the balance updates

**Never miss an expiry date**
- A "to renew" list and notifications on your phone, with the advance notice you choose
- Optional events in your calendar (e.g. Google Calendar), updated automatically
- Renewal history: when you renew a document, the old one goes to the archive
- Travel check: are everyone's documents valid until you're back? (domestic, EU/Schengen, rest of the world)

**Share safely**
- A single PDF (front and back on one page) or separate images
- **Watermark** ("Copy for Hotel Roma check-in · 06/12/2026") so the copy can't be reused
- **Cover parts** you don't want to send

**Backups you control**
- Encrypted backup file protected by your password, which you can restore on another phone
- Optional weekly automatic backup to a folder of your choice

Light, dark or automatic theme · English and Italian.

## Privacy and security

- **No internet permission.** The app's manifest doesn't request `INTERNET`, so Android doesn't let it
  open network connections. In *Settings → Apps → Family Docs → Permissions* you won't find any network access.
- **Camera only for reading and taking photos.** It's used for card barcodes, read on the phone without saving
  any image, and to open the camera app when you photograph a document.
- **Encrypted storage.** The database uses SQLCipher (AES-256), and photos and attachments use AES-256-GCM,
  with the key in the Android Keystore.
- **Locked app.** You unlock it with your fingerprint, face or phone PIN, and it locks again after 30 seconds
  in the background.
- **No screenshots.** Screenshots and recent-apps previews are blocked.
- **No Google backup.** The app's data is excluded from Android cloud backup and device transfer. Your
  backups are the encrypted files you choose to make.
- **Shared copies are temporary.** The files you share are decrypted into a temporary folder that's
  emptied the next time you share or open the app.
- **Calendar and sharing are optional and explicit.** Only the document type and the person's name go to
  the calendar, never the numbers.

Because the app is open source, anyone can check all of this in the code.

Copies of documents have no legal value: they're for reference and for filling in forms.

## Download

The app will soon be on Google Play. Meanwhile, get the latest `.apk` from [**Releases**](https://github.com/ddauriz97/documenti-famiglia/releases/latest),
open it on your phone and allow the installation. You need Android 9 or later.

To check that the app really comes from this project, compare the signing certificate's SHA-256 fingerprint:

```
04:5D:16:7E:8C:0A:F2:6B:C3:D0:D3:4E:C7:54:48:CB:4C:D3:A1:CD:1F:FE:92:4A:46:B0:70:BA:E8:E9:C4:A4
```

**Updates.** The app never goes online, so it can't check for updates by itself. In *Settings → Updates*,
the button opens this project's releases page in your browser. To get notified automatically, you can use
[Obtainium](https://github.com/ImranR98/Obtainium).

## Build it yourself

Every push to `main` is built by GitHub Actions (see `.github/workflows/build.yml`). To build locally,
use Android Studio, or run `gradle assembleDebug` with JDK 17 and Gradle 8.11.

- Kotlin, Jetpack Compose, Material 3
- Room + SQLCipher, AndroidX Biometric, WorkManager
- ZXing (barcode), all on the phone
- A small network of its own for the `<<<` lines on documents (`app/src/main/assets/mrz.bin`), trained only
  on made-up lines: see `tools/mrz` to rebuild it

## Translations

All texts live in `tools/strings_part*.py`, with English and Italian side by side.
`python3 tools/make_strings.py` regenerates the Android resources. New languages are welcome.

## Privacy policy

See [PRIVACY.md](PRIVACY.md).

## Credits

- Places of birth (`app/src/main/assets/luoghi.tsv`): from
  [python-codicefiscale](https://github.com/fabiocaccamo/python-codicefiscale) (MIT), based on ANPR and ISTAT data
- Personal-number algorithms checked against [python-stdnum](https://arthurdejong.org/python-stdnum/)
- OCR-B font used to train the document reader (`tools/mrz/OCRB7.ttf`): by Matthew Skala and Norbert
  Schwarz, public domain
- Font: [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans), SIL Open Font License
  (`OFL-PlusJakartaSans.txt`)
- Icons: [Material Design Icons](https://github.com/google/material-design-icons), Apache 2.0

## License

[GPLv3](LICENSE): free to use, study, modify and share, as long as it stays open.
