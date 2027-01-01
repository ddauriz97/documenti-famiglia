# Lettura delle righe `<<<`

`app/src/main/assets/mrz.bin` contiene i pesi (un byte ciascuno) di una piccola rete che legge una riga di
testo OCR-B. È addestrata da zero, solo con righe e documenti inventati: nessuna foto di documenti veri.

Per rifarla (circa mezz'ora su un computer comune):

```
pip install "jax[cpu]" optax numpy opencv-python-headless pillow
mkdir data
python righe.py data/val.npz 3000 900000000
for i in $(seq 0 15); do python righe.py data/tr$i.npz 16000 $((1000000*(i+1))); done
python addestra.py 28
python esporta.py model.pkl ../../app/src/main/assets/mrz.bin
```

- `foto.py` crea foto simulate di documenti interi, con la risposta giusta, per misurare la lettura
- `campioni.py` rifà le immagini usate dai test dell'app
- `OCRB7.ttf` è il carattere OCR-B di Matthew Skala e Norbert Schwarz (pubblico dominio). La rete inclusa è
  stata addestrata anche con Scanline (Open Metric Fonts, SIL OFL), un secondo disegno dello stesso carattere:
  è facoltativo, basta metterlo qui come `scanline.ttf`
