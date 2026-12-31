"""Genera FoodCatalog.kt con los valores oficiales de USDA SR28 (dominio público).

Uso: python3 tools/generate_food_catalog.py CARPETA_SR28 > core/src/main/kotlin/io/github/arukoufx/vidalipe/core/FoodCatalog.kt
CARPETA_SR28 debe contener FOOD_DES.txt y NUT_DATA.txt.
"""
import pathlib
import sys

# id | código USDA | funciones | porción base (g) | gramos por unidad (0 = se pesa) | etiquetas
FOODS = """
OATS|20038|GRAIN|45|0|GLUTEN
WHOLE_BREAD|18075|GRAIN|60|30|GLUTEN SOY DAIRY
WHITE_BREAD|18069|GRAIN|60|30|GLUTEN SOY DAIRY
CORN_TORTILLA|18363|GRAIN|75|25|
CORN_FLOUR|20019|GRAIN|45|0|
WHITE_RICE|20044|STARCH|65|0|
BROWN_RICE|20036|STARCH|65|0|
PASTA|20420|STARCH|65|0|GLUTEN EGG
WHOLE_PASTA|20124|STARCH|65|0|GLUTEN EGG
POTATO|11352|STARCH|250|0|
SWEET_POTATO|11507|STARCH|230|0|
CASSAVA|11134|STARCH|140|0|
QUINOA|20035|STARCH|65|0|
POLENTA|20020|STARCH|65|0|
CHICKEN|05062|PROTEIN|130|0|MEAT
BEEF|23653|PROTEIN|120|0|MEAT
PORK|10060|PROTEIN|130|0|MEAT PORK
WHITE_FISH|15132|PROTEIN|150|0|FISH
CANNED_TUNA|15121|PROTEIN|100|0|FISH
CANNED_SARDINES|15088|PROTEIN|80|0|FISH
EGGS|01123|PROTEIN|100|50|EGG
LENTILS|16069|PROTEIN|65|0|
CHICKPEAS|16056|PROTEIN|65|0|
BLACK_BEANS|16014|PROTEIN|65|0|
RED_BEANS|16032|PROTEIN|65|0|
WHITE_BEANS|16049|PROTEIN|65|0|
TOFU|16426|PROTEIN|120|0|SOY
MILK|01082|DAIRY|250|0|DAIRY
YOGURT|01117|DAIRY|200|0|DAIRY
FRESH_CHEESE|01228|DAIRY|40|0|DAIRY
SOY_DRINK|16222|DAIRY|250|0|SOY
TOMATO|11529|VEGETABLE|120|0|
LETTUCE|11253|VEGETABLE|80|0|
CARROT|11124|VEGETABLE|100|0|
ZUCCHINI|11477|VEGETABLE|120|0|
PUMPKIN|11422|VEGETABLE|120|0|
BROCCOLI|11090|VEGETABLE|100|0|
SPINACH|11457|VEGETABLE|100|0|
CABBAGE|11109|VEGETABLE|100|0|
CUCUMBER|11205|VEGETABLE|120|0|
GREEN_BEANS|11052|VEGETABLE|100|0|
EGGPLANT|11209|VEGETABLE|120|0|
BELL_PEPPER|11821|VEGETABLE|100|0|
APPLE|09003|FRUIT|180|180|
BANANA|09040|FRUIT|120|120|
ORANGE|09200|FRUIT|150|150|
PEAR|09252|FRUIT|170|170|
MANDARIN|09218|FRUIT|180|90|
PAPAYA|09226|FRUIT|180|0|
MANGO|09176|FRUIT|180|0|
STRAWBERRIES|09316|FRUIT|180|0|
PINEAPPLE|09266|FRUIT|180|0|
PEACH|09236|FRUIT|150|150|
KIWI|09148|FRUIT|140|70|
OLIVE_OIL|04053|FAT|10|0|
SUNFLOWER_OIL|04506|FAT|10|0|
AVOCADO|09037|FAT|60|0|
ALMONDS|12061|SNACK|20|0|NUTS
WALNUTS|12155|SNACK|20|0|NUTS
PEANUTS|16390|SNACK|20|0|NUTS
SUNFLOWER_SEEDS|12036|SNACK|20|0|
PUMPKIN_SEEDS|12014|SNACK|20|0|
"""


def main(folder: str) -> None:
    base = pathlib.Path(folder)
    rows = [r.split("|") for r in FOODS.strip().splitlines()]
    codes = {r[1] for r in rows}
    names, values = {}, {}
    for line in (base / "FOOD_DES.txt").open(encoding="latin1"):
        cells = [c.strip("~") for c in line.rstrip().split("^")]
        if cells[0] in codes:
            names[cells[0]] = cells[2]
    for line in (base / "NUT_DATA.txt").open(encoding="latin1"):
        cells = [c.strip("~") for c in line.split("^")[:3]]
        if cells[0] in codes and cells[1] in ("208", "203"):
            values[cells[0], cells[1]] = float(cells[2])
    print("package io.github.arukoufx.vidalipe.core\n")
    print("// Archivo generado por tools/generate_food_catalog.py. No editar a mano.")
    print("// Energía y proteínas por 100 g de alimento crudo o tal como se compra. Fuente: USDA SR28.\n")
    print("enum class Food(")
    print("    val usdaCode: String,\n    val role: FoodRole,\n    val basePortionGrams: Int,")
    print("    /** Gramos de una unidad, para alimentos que se cuentan. `null` si se pesan. */")
    print("    val unitGrams: Int?,\n    val kcalPer100: Double,\n    val proteinPer100: Double,\n    val tags: Set<FoodTag>,\n) {")
    for food, code, role, portion, unit, tags in rows:
        print(f"    // {names[code]}")
        tag_code = "setOf(" + ", ".join(f"FoodTag.{t}" for t in tags.split()) + ")" if tags else "emptySet()"
        unit_code = unit if unit != "0" else "null"
        print(f'    {food}("{code}", FoodRole.{role}, {portion}, {unit_code}, {values[code, "208"]}, {values[code, "203"]}, {tag_code}),')
    print("}")


main(sys.argv[1])
