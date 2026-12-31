package io.github.arukoufx.vidalipe.core

// Archivo generado por tools/generate_food_catalog.py. No editar a mano.
// Energía y proteínas por 100 g de alimento crudo o tal como se compra. Fuente: USDA SR28.

enum class Food(
    val usdaCode: String,
    val role: FoodRole,
    val basePortionGrams: Int,
    /** Gramos de una unidad, para alimentos que se cuentan. `null` si se pesan. */
    val unitGrams: Int?,
    val kcalPer100: Double,
    val proteinPer100: Double,
    val tags: Set<FoodTag>,
) {
    // Oats
    OATS("20038", FoodRole.GRAIN, 45, null, 389.0, 16.89, setOf(FoodTag.GLUTEN)),
    // Bread, whole-wheat, commercially prepared
    WHOLE_BREAD("18075", FoodRole.GRAIN, 60, 30, 252.0, 12.45, setOf(FoodTag.GLUTEN, FoodTag.SOY, FoodTag.DAIRY)),
    // Bread, white, commercially prepared (includes soft bread crumbs)
    WHITE_BREAD("18069", FoodRole.GRAIN, 60, 30, 266.0, 8.85, setOf(FoodTag.GLUTEN, FoodTag.SOY, FoodTag.DAIRY)),
    // Tortillas, ready-to-bake or -fry, corn
    CORN_TORTILLA("18363", FoodRole.GRAIN, 75, 25, 218.0, 5.7, emptySet()),
    // Corn flour, masa, unenriched, white
    CORN_FLOUR("20019", FoodRole.GRAIN, 45, null, 363.0, 8.46, emptySet()),
    // Rice, white, long-grain, regular, raw, enriched
    WHITE_RICE("20044", FoodRole.STARCH, 65, null, 365.0, 7.13, emptySet()),
    // Rice, brown, long-grain, raw
    BROWN_RICE("20036", FoodRole.STARCH, 65, null, 367.0, 7.54, emptySet()),
    // Pasta, dry, unenriched
    PASTA("20420", FoodRole.STARCH, 65, null, 371.0, 13.04, setOf(FoodTag.GLUTEN, FoodTag.EGG)),
    // Pasta, whole-wheat, dry
    WHOLE_PASTA("20124", FoodRole.STARCH, 65, null, 352.0, 13.87, setOf(FoodTag.GLUTEN, FoodTag.EGG)),
    // Potatoes, flesh and skin, raw
    POTATO("11352", FoodRole.STARCH, 250, null, 77.0, 2.05, emptySet()),
    // Sweet potato, raw, unprepared
    SWEET_POTATO("11507", FoodRole.STARCH, 230, null, 86.0, 1.57, emptySet()),
    // Cassava, raw
    CASSAVA("11134", FoodRole.STARCH, 140, null, 160.0, 1.36, emptySet()),
    // Quinoa, uncooked
    QUINOA("20035", FoodRole.STARCH, 65, null, 368.0, 14.12, emptySet()),
    // Cornmeal, whole-grain, yellow
    POLENTA("20020", FoodRole.STARCH, 65, null, 362.0, 8.12, emptySet()),
    // Chicken, broiler or fryers, breast, skinless, boneless, meat only, raw
    CHICKEN("05062", FoodRole.PROTEIN, 130, null, 120.0, 22.5, setOf(FoodTag.MEAT)),
    // Beef, round, tip round, roast, separable lean only, trimmed to 0" fat, select, raw
    BEEF("23653", FoodRole.PROTEIN, 120, null, 122.0, 21.38, setOf(FoodTag.MEAT)),
    // Pork, fresh, loin, tenderloin, separable lean only, raw
    PORK("10060", FoodRole.PROTEIN, 130, null, 109.0, 20.95, setOf(FoodTag.MEAT, FoodTag.PORK)),
    // Fish, whiting, mixed species, raw
    WHITE_FISH("15132", FoodRole.PROTEIN, 150, null, 90.0, 18.31, setOf(FoodTag.FISH)),
    // Fish, tuna, light, canned in water, drained solids
    CANNED_TUNA("15121", FoodRole.PROTEIN, 100, null, 86.0, 19.44, setOf(FoodTag.FISH)),
    // Fish, sardine, Atlantic, canned in oil, drained solids with bone
    CANNED_SARDINES("15088", FoodRole.PROTEIN, 80, null, 208.0, 24.62, setOf(FoodTag.FISH)),
    // Egg, whole, raw, fresh
    EGGS("01123", FoodRole.PROTEIN, 100, 50, 143.0, 12.56, setOf(FoodTag.EGG)),
    // Lentils, raw
    LENTILS("16069", FoodRole.PROTEIN, 65, null, 352.0, 24.63, emptySet()),
    // Chickpeas (garbanzo beans, bengal gram), mature seeds, raw
    CHICKPEAS("16056", FoodRole.PROTEIN, 65, null, 378.0, 20.47, emptySet()),
    // Beans, black, mature seeds, raw
    BLACK_BEANS("16014", FoodRole.PROTEIN, 65, null, 341.0, 21.6, emptySet()),
    // Beans, kidney, red, mature seeds, raw
    RED_BEANS("16032", FoodRole.PROTEIN, 65, null, 337.0, 22.53, emptySet()),
    // Beans, white, mature seeds, raw
    WHITE_BEANS("16049", FoodRole.PROTEIN, 65, null, 333.0, 23.36, emptySet()),
    // Tofu, raw, firm, prepared with calcium sulfate
    TOFU("16426", FoodRole.PROTEIN, 120, null, 144.0, 17.27, setOf(FoodTag.SOY)),
    // Milk, lowfat, fluid, 1% milkfat, with added vitamin A and vitamin D
    MILK("01082", FoodRole.DAIRY, 250, null, 42.0, 3.37, setOf(FoodTag.DAIRY)),
    // Yogurt, plain, low fat, 12 grams protein per 8 ounce
    YOGURT("01117", FoodRole.DAIRY, 200, null, 63.0, 5.25, setOf(FoodTag.DAIRY)),
    // Cheese, fresh, queso fresco
    FRESH_CHEESE("01228", FoodRole.DAIRY, 40, null, 299.0, 18.09, setOf(FoodTag.DAIRY)),
    // Soymilk (all flavors), unsweetened, with added calcium, vitamins A and D
    SOY_DRINK("16222", FoodRole.DAIRY, 250, null, 33.0, 2.86, setOf(FoodTag.SOY)),
    // Tomatoes, red, ripe, raw, year round average
    TOMATO("11529", FoodRole.VEGETABLE, 120, null, 18.0, 0.88, emptySet()),
    // Lettuce, green leaf, raw
    LETTUCE("11253", FoodRole.VEGETABLE, 80, null, 15.0, 1.36, emptySet()),
    // Carrots, raw
    CARROT("11124", FoodRole.VEGETABLE, 100, null, 41.0, 0.93, emptySet()),
    // Squash, summer, zucchini, includes skin, raw
    ZUCCHINI("11477", FoodRole.VEGETABLE, 120, null, 17.0, 1.21, emptySet()),
    // Pumpkin, raw
    PUMPKIN("11422", FoodRole.VEGETABLE, 120, null, 26.0, 1.0, emptySet()),
    // Broccoli, raw
    BROCCOLI("11090", FoodRole.VEGETABLE, 100, null, 34.0, 2.82, emptySet()),
    // Spinach, raw
    SPINACH("11457", FoodRole.VEGETABLE, 100, null, 23.0, 2.86, emptySet()),
    // Cabbage, raw
    CABBAGE("11109", FoodRole.VEGETABLE, 100, null, 25.0, 1.28, emptySet()),
    // Cucumber, with peel, raw
    CUCUMBER("11205", FoodRole.VEGETABLE, 120, null, 15.0, 0.65, emptySet()),
    // Beans, snap, green, raw
    GREEN_BEANS("11052", FoodRole.VEGETABLE, 100, null, 31.0, 1.83, emptySet()),
    // Eggplant, raw
    EGGPLANT("11209", FoodRole.VEGETABLE, 120, null, 25.0, 0.98, emptySet()),
    // Peppers, sweet, red, raw
    BELL_PEPPER("11821", FoodRole.VEGETABLE, 100, null, 31.0, 0.99, emptySet()),
    // Apples, raw, with skin
    APPLE("09003", FoodRole.FRUIT, 180, 180, 52.0, 0.26, emptySet()),
    // Bananas, raw
    BANANA("09040", FoodRole.FRUIT, 120, 120, 89.0, 1.09, emptySet()),
    // Oranges, raw, all commercial varieties
    ORANGE("09200", FoodRole.FRUIT, 150, 150, 47.0, 0.94, emptySet()),
    // Pears, raw
    PEAR("09252", FoodRole.FRUIT, 170, 170, 57.0, 0.36, emptySet()),
    // Tangerines, (mandarin oranges), raw
    MANDARIN("09218", FoodRole.FRUIT, 180, 90, 53.0, 0.81, emptySet()),
    // Papayas, raw
    PAPAYA("09226", FoodRole.FRUIT, 180, null, 43.0, 0.47, emptySet()),
    // Mangos, raw
    MANGO("09176", FoodRole.FRUIT, 180, null, 60.0, 0.82, emptySet()),
    // Strawberries, raw
    STRAWBERRIES("09316", FoodRole.FRUIT, 180, null, 32.0, 0.67, emptySet()),
    // Pineapple, raw, all varieties
    PINEAPPLE("09266", FoodRole.FRUIT, 180, null, 50.0, 0.54, emptySet()),
    // Peaches, yellow, raw
    PEACH("09236", FoodRole.FRUIT, 150, 150, 39.0, 0.91, emptySet()),
    // Kiwifruit, green, raw
    KIWI("09148", FoodRole.FRUIT, 140, 70, 61.0, 1.14, emptySet()),
    // Oil, olive, salad or cooking
    OLIVE_OIL("04053", FoodRole.FAT, 10, null, 884.0, 0.0, emptySet()),
    // Oil, sunflower, linoleic, (approx. 65%)
    SUNFLOWER_OIL("04506", FoodRole.FAT, 10, null, 884.0, 0.0, emptySet()),
    // Avocados, raw, all commercial varieties
    AVOCADO("09037", FoodRole.FAT, 60, null, 160.0, 2.0, emptySet()),
    // Nuts, almonds
    ALMONDS("12061", FoodRole.SNACK, 20, null, 579.0, 21.15, setOf(FoodTag.NUTS)),
    // Nuts, walnuts, english
    WALNUTS("12155", FoodRole.SNACK, 20, null, 654.0, 15.23, setOf(FoodTag.NUTS)),
    // Peanuts, all types, dry-roasted, without salt
    PEANUTS("16390", FoodRole.SNACK, 20, null, 587.0, 24.35, setOf(FoodTag.NUTS)),
    // Seeds, sunflower seed kernels, dried
    SUNFLOWER_SEEDS("12036", FoodRole.SNACK, 20, null, 584.0, 20.78, emptySet()),
    // Seeds, pumpkin and squash seed kernels, dried
    PUMPKIN_SEEDS("12014", FoodRole.SNACK, 20, null, 559.0, 30.23, emptySet()),
}
