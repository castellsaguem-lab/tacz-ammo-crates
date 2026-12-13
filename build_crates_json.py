#!/usr/bin/env python3
"""
Genera src/main/resources/data/tacz_ammo_crates/crates.json con una caja por calibre de
TacZ Caliber Ammo, leyendo los calibres de su carpeta data/tacz_caliber_ammo/calibers.

Uso:
    python3 tools/build_crates_json.py "<ruta>/data/tacz_caliber_ammo/calibers"

Aquí abajo están la capacidad y la textura de cada calibre. Las texturas son archivos de
tools/box_textures/ (sin 'ammobox' ni '.png'); algunas se reciclan entre calibres.
Si un calibre nuevo no aparece en la tabla se crea con capacidad 30 y textura 'ammobox9mm'.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src" / "main" / "resources" / "data" / "tacz_ammo_crates" / "crates.json"

# calibre (carpeta/id en Caliber Ammo): (capacidad, textura)
TABLE = {
    # pistola / subfusil
    "9x18":           (50, "9x18mm"),
    "9x19":           (50, "9x19mm"),
    "9x21":           (50, "9mm"),
    "d357":           (50, "357"),
    "d45_acp":        (50, "45acp"),
    "d22_wmr":        (50, "22"),
    "5_7x28":         (50, "fn57x28mm"),
    "4_6x30":         (50, "hk_4_6x30"),
    "d50_ae":         (20, "50beowulf"),
    "d500_magnum":    (20, "38special"),
    "d45_70":         (20, "380"),
    # fusil
    "5_45x39":        (60, "5_45x39mm"),
    "5_56x45":        (60, "5_56mm"),
    "5_8x42":         (60, "5_45x39mm"),
    "6_8x51":         (60, "7_62x51mm"),
    "7_62x25":        (60, "7_62x25mm"),
    "7_62x39":        (60, "7_62x39mm"),
    "9x39":           (60, "9x39mm"),
    "d300_blk":       (60, "300winchester"),
    "d366_tkm":       (60, "7_62x39mm"),
    "7_62x51":        (40, "7_62x51mm"),
    "7_62x54r":       (40, "7_62x54mm"),
    "7_92x57_mauser": (40, "7_92x57mm"),
    "9_3x64":         (40, "7_62x45mm"),
    "d308_marlin":    (40, "308winchester"),
    "d30_06":         (40, "7_62x45mm"),
    "d338":           (40, "300winchester"),
    # escopeta y pesadas
    "12_70":          (20, "12gauge"),
    "20_70":          (20, "12gauge"),
    "23x75_r":        (20, "12gauge"),
    "12_7x55":        (20, "14_5x114mm"),
    "12_7x108":       (20, "14_5x114mm"),
    "d50_bmg":        (20, "50bmg"),
    # explosivos / especiales
    "26_75":          (10, "itric_bolt"),
    "30x29":          (10, "itric_bolt"),
    "40_vog_25":      (10, "itric_bolt"),
    "40x46":          (10, "itric_bolt"),
    "72_5":           (10, "itric_bolt"),
}
SKIP = {"universal"}  # munición universal: no es un calibre


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    cal_dir = Path(sys.argv[1])
    crates = []
    for f in sorted(cal_dir.glob("*.json")):
        cid = f.stem
        if cid in SKIP:
            continue
        text = f.read_text(encoding="utf-8").strip()
        name = json.loads(text)["name"] if text else cid
        capacity, texture = TABLE.get(cid, (30, "9mm"))
        crates.append({
            "id": f"box_{cid}",
            "caliber": cid,
            "caliber_name": name,
            "capacity": capacity,
            "texture": texture,
            "name_en": f"{name} Ammo Box",
            "name_es": f"Caja de munición {name}",
        })
    data = {
        "_comment": ("Una caja por calibre de TacZ Caliber Ammo. caliber = id del calibre (sin prefijo se "
                     "asume tacz_caliber_ammo:). Cada caja acepta cualquier munición de ese calibre. "
                     "texture = archivo de tools/box_textures. Tras editar: tools/generate_assets.py y recompilar."),
        "crates": crates,
    }
    OUT.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"OK: {len(crates)} cajas -> {OUT}")


if __name__ == "__main__":
    main()
