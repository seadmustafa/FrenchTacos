"""Pret dhe ngjesh fotot për udhëzuesin: python3 foto.py <dosja e PNG-ve> <boxes.json>. Shkruan web/foto/*.webp dhe web/fotot.js."""
import json, sys
from pathlib import Path
from PIL import Image

burimi, kutite = Path(sys.argv[1]), json.loads(Path(sys.argv[2]).read_text())
web = Path(__file__).parent.parent / "web"
# Pjesa që duhet parë (x, y, gjerësi, lartësi), që teksti të lexohet pa zmadhim.
PRERJET = {
    "p-hyrja": (300, 130, 600, 500), "p-produktet": (210, 0, 780, 640), "p-stafi": (210, 0, 780, 640),
    "p-arka": (210, 0, 780, 560), "p-klientet": (200, 0, 1000, 600), "p-fshirja": (200, 0, 760, 400),
    "i-databaza": (0, 32, 620, 230), "i-pronari": (0, 170, 620, 180), "i-emaili": (0, 266, 740, 180), "i-gati": (0, 316, 760, 180),
    "i-dosja": (0, 0, 886, 446), "n-loget": (0, 0, 886, 446), "n-sherbimi": (0, 0, 860, 420),
}
fotot = {}
for emri, k in kutite.items():
    x, y, w, h = PRERJET.get(emri, (0, 0, k["w"], k["h"]))
    img = Image.open(burimi / f"{emri}.png").convert("RGB")
    s = img.width / k["w"]
    img.crop([round(v * s) for v in (x, y, x + w, y + h)]).save(web / "foto" / f"{emri}.webp", quality=88, method=6)
    fotot[emri] = {"w": w, "h": h, "shenjat": [[a - x, b - y, c, d] for a, b, c, d in k["marks"]], "konsole": k.get("konsole", False)}
(web / "fotot.js").write_text("const FOTOT = " + json.dumps(fotot, separators=(",", ":")) + "\n")
print(len(fotot), "foto,", sum(f.stat().st_size for f in (web / "foto").iterdir()) // 1024, "KB")
