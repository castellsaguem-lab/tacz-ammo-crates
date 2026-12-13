#!/usr/bin/env python3
"""
Genera, a partir de crates.json, todo lo que necesita cada caja:
  - assets/tacz_ammo_crates/models/item/<id>.json   (modelo del item)
  - assets/tacz_ammo_crates/textures/item/<id>.png   (copiada de tools/box_textures/ammobox<texture>.png)
  - assets/tacz_ammo_crates/lang/en_us.json y es_es.json

Uso (desde la raíz del proyecto):
    python3 tools/generate_assets.py

Si la textura indicada no existe en tools/box_textures se dibuja un icono de relleno.
Requiere Pillow:  pip install pillow
"""
import json
import shutil
import sys
from pathlib import Path

from PIL import Image

MOD_ID = "tacz_ammo_crates"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
CRATES = RES / "data" / MOD_ID / "crates.json"
TEXTURES_SRC = ROOT / "tools" / "box_textures"
ASSETS = RES / "assets" / MOD_ID

STATIC_LANG = {
    "en_us": {
        f"itemGroup.{MOD_ID}": "TACZ Ammo Crates",
        f"tooltip.{MOD_ID}.caliber": "Caliber: %s",
        f"tooltip.{MOD_ID}.ammo": "Ammo: %s",
        f"tooltip.{MOD_ID}.empty": "Empty",
        f"message.{MOD_ID}.other_type": "This box already holds a different ammo type",
        f"tooltip.{MOD_ID}.count": "Rounds: %s / %s",
        f"tooltip.{MOD_ID}.usage.deposit": "Any ammo of this caliber fits. Right-click ammo with the box (or the box with ammo) to load it",
        f"tooltip.{MOD_ID}.usage.withdraw": "Hold the box and right-click an empty slot to unload a stack",
    },
    "es_es": {
        f"itemGroup.{MOD_ID}": "Cajas de munición TACZ",
        f"tooltip.{MOD_ID}.caliber": "Calibre: %s",
        f"tooltip.{MOD_ID}.ammo": "Munición: %s",
        f"tooltip.{MOD_ID}.empty": "Vacía",
        f"message.{MOD_ID}.other_type": "La caja ya contiene otro tipo de munición",
        f"tooltip.{MOD_ID}.count": "Balas: %s / %s",
        f"tooltip.{MOD_ID}.usage.deposit": "Admite cualquier munición de este calibre. Clic derecho con la caja sobre munición (o al revés) para cargarla",
        f"tooltip.{MOD_ID}.usage.withdraw": "Con la caja en el cursor, clic derecho en un hueco vacío para sacar un stack",
    },
}


def hex_to_rgb(value):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def shade(rgb, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in rgb)


def draw_icon(band_rgb):
    """Icono 16x16 de una caja metálica con una franja del color del calibre."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    outline = (28, 30, 26, 255)
    body = (84, 90, 72, 255)
    body_dark = (64, 69, 55, 255)
    lid = (112, 119, 96, 255)
    metal = (190, 192, 190, 255)

    def rect(x0, y0, x1, y1, color):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                px[x, y] = color

    rect(1, 4, 14, 13, outline)          # contorno
    rect(2, 5, 13, 12, body)             # cuerpo
    rect(2, 5, 13, 6, lid)               # tapa
    rect(2, 12, 13, 12, body_dark)       # sombra inferior
    rect(6, 2, 9, 3, outline)            # asa
    rect(7, 3, 8, 3, body_dark)
    band = band_rgb + (255,)
    rect(2, 8, 13, 10, band)             # franja del calibre
    rect(2, 8, 13, 8, shade(band_rgb, 1.2) + (255,))
    rect(2, 10, 13, 10, shade(band_rgb, 0.7) + (255,))
    rect(7, 6, 8, 8, metal)              # cierre
    px[7, 8] = outline
    px[8, 8] = outline
    return img


def main():
    data = json.loads(CRATES.read_text(encoding="utf-8"))
    crates = data["crates"]

    (ASSETS / "models" / "item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "textures" / "item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "lang").mkdir(parents=True, exist_ok=True)

    lang = {code: dict(entries) for code, entries in STATIC_LANG.items()}

    for crate in crates:
        cid = crate["id"]
        model = {"parent": "item/generated", "textures": {"layer0": f"{MOD_ID}:item/{cid}"}}
        (ASSETS / "models" / "item" / f"{cid}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")

        texture = ASSETS / "textures" / "item" / f"{cid}.png"
        source = TEXTURES_SRC / f"ammobox{crate.get('texture', '')}.png"
        if source.exists():
            shutil.copyfile(source, texture)
        else:
            print(f"AVISO: no existe {source.name}; uso un icono de relleno para {cid}")
            draw_icon(hex_to_rgb(crate.get("color", "#888888"))).save(texture)

        lang["en_us"][f"item.{MOD_ID}.{cid}"] = crate.get("name_en", cid)
        lang["es_es"][f"item.{MOD_ID}.{cid}"] = crate.get("name_es", crate.get("name_en", cid))

    for code, entries in lang.items():
        (ASSETS / "lang" / f"{code}.json").write_text(
            json.dumps(entries, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    print(f"OK: {len(crates)} cajas -> modelos, texturas y lang generados en {ASSETS}")


if __name__ == "__main__":
    main()
