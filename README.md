# TACZ Ammo Crates

Addon para TACZ + TacZ Caliber Ammo (Minecraft 1.20.1, Forge 47.x). Añade **una caja de munición
por calibre**, estilo Tarkov: cada caja admite **cualquier munición de su calibre** (todas las
variantes de Caliber Ammo y también la munición nativa de TACZ), se llena y vacía desde el
inventario y las armas recargan directamente de ella.
No añade loot tables, recetas ni nada más: eso lo defines tú.

## Compilar

Necesitas JDK 17.

    ./gradlew build          # el jar queda en build/libs/

TACZ se baja de Modrinth con la versión de `gradle.properties` (`tacz_version`, mínimo 1.2.0).
TacZ Caliber Ammo no hace falta para compilar (se enlaza por reflexión), solo en el juego.

## Compilar con GitHub Actions

Sube el proyecto a un repositorio de GitHub (rama `main`). El workflow `.github/workflows/build.yml`
compila en cada push y deja el jar en la pestaña Actions, dentro del run, como artefacto
`tacz_ammo_crates-jar`. También puedes lanzarlo a mano con "Run workflow". Si subes un tag
(`git tag v1.0.0 && git push --tags`) además crea un Release con el jar adjunto.

## Uso en el juego

- Con la **caja en el cursor**, clic derecho sobre un hueco con munición de su calibre: la mete.
- Con la **caja en el cursor**, clic derecho sobre un hueco vacío: saca un stack de munición.
- Con **munición en el cursor**, clic derecho sobre la caja: la mete.
- Una caja guarda **una variante a la vez** (p. ej. 9x19mm 7N31). La primera que metes fija el
  tipo y queda libre al vaciarla. Si intentas meter otra, avisa y no hace nada.
- Las armas compatibles con ese calibre recargan de la caja sin sacar nada.
- La pestaña creativa trae cada caja vacía y una llena por cada variante de munición.

## Loot tables

Una caja llena necesita su variante y su cantidad en el NBT:

    {
      "type": "minecraft:item",
      "name": "tacz_ammo_crates:box_9x19",
      "functions": [
        { "function": "minecraft:set_nbt",
          "tag": "{AmmoId:\"tacz_caliber_ammo:9x19/7n31\",AmmoCount:50}" }
      ]
    }

`AMMO_IDS.md` lista todas las variantes por calibre y su caja. La capacidad de cada caja está
en `crates.json`. Una caja sin NBT es una caja vacía.

## Cajas y texturas

38 cajas, una por calibre de Caliber Ammo (no hay caja para `universal`). Las texturas son las
de `tools/box_textures`; donde faltaba una para un calibre se ha reciclado otra (ver la tabla
en `tools/build_crates_json.py`).

## Cambiar capacidades, texturas o calibres

1. Edita `src/main/resources/data/tacz_ammo_crates/crates.json` (o la tabla de
   `tools/build_crates_json.py` y vuelve a ejecutarlo).
2. `python3 tools/generate_assets.py` (modelos, texturas y textos; necesita `pip install pillow`).
3. `./gradlew build`.

## Notas

- Cuando TACZ devuelve munición al descargar un arma o al rellenar desde un almacén, no la
  mete en estas cajas (así nunca superan su capacidad); va al inventario.
- La lista de cajas se lee al arrancar: usa el mismo jar en servidor y clientes.
