#!/usr/bin/env python3
"""
Lista las municiones de TacZ Caliber Ammo por calibre y escribe AMMO_IDS.md, con la caja que
le corresponde a cada una y el NBT listo para pegar en una loot table.

Uso:
    python3 tools/list_ammo_ids.py "<ruta>/data/tacz_caliber_ammo/index/ammo"
"""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    base = Path(sys.argv[1])
    lines = [
        "# Municiones por calibre (TacZ Caliber Ammo)",
        "",
        "Para una caja llena en una loot table: item `tacz_ammo_crates:box_<calibre>` con NBT",
        '`{AmmoId:"<id de munición>",AmmoCount:<capacidad>}`. La capacidad está en crates.json.',
        "",
    ]
    for cal in sorted(p for p in base.iterdir() if p.is_dir()):
        ids = sorted(f.stem for f in cal.glob("*.json"))
        if cal.name == "universal":
            lines += [f"## universal (sin caja)", ""]
        else:
            lines += [f"## {cal.name}  ->  `tacz_ammo_crates:box_{cal.name}`", ""]
        lines += [f"- `tacz_caliber_ammo:{cal.name}/{i}`" for i in ids]
        lines.append("")
    out = ROOT / "AMMO_IDS.md"
    out.write_text("\n".join(lines), encoding="utf-8")
    print(f"OK: {out}")


if __name__ == "__main__":
    main()
