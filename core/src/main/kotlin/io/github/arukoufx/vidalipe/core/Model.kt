package io.github.arukoufx.vidalipe.core

/** Sexo que usan las fórmulas publicadas. */
enum class Sex { FEMALE, MALE }

/**
 * Nivel de actividad y su rango de PAL (factor que multiplica el gasto en reposo).
 * Fuente: [Source.FAO_ENERGY], tabla 5.3.
 */
enum class ActivityLevel(val palLow: Double, val palHigh: Double) {
    LIGHT(1.40, 1.69),
    ACTIVE(1.70, 1.99),
    VIGOROUS(2.00, 2.40),
}

/** Situaciones en las que la app no calcula metas ni menús y deriva a un profesional. */
enum class Condition {
    PREGNANCY_OR_BREASTFEEDING,
    KIDNEY_DISEASE,
    EATING_DISORDER_HISTORY,

    /** Dieta indicada por un profesional o medicación que obliga a cuidar lo que se come (por ejemplo, insulina). */
    MEDICAL_DIET,
}

enum class Goal { MAINTAIN, LOSE_GRADUALLY }

/** De dónde sale cada número. La interfaz lo muestra siempre. */
enum class Origin {
    /** Lo midió la persona con una balanza o una cinta. */
    MEASURED,

    /** Lo anotó la persona de memoria, como sus horas de sueño. */
    NOTED,

    /** Figura en un informe. Los equipos de composición corporal lo estiman, no lo miden directamente. */
    REPORTED,

    /** Cuenta exacta hecha con datos medidos. */
    CALCULATED,

    /** Resultado de una fórmula con margen de error. */
    ESTIMATED,
}

data class Person(
    val ageYears: Int,
    val sex: Sex,
    val heightCm: Double,
    val weightKg: Double,
    val activity: ActivityLevel? = null,
    /** `null` mientras la persona no haya respondido las preguntas de seguridad. */
    val conditions: Set<Condition>? = null,
)

data class BodyReport(
    val bodyFatPercent: Double? = null,
    val muscleMassKg: Double? = null,
    val waterPercent: Double? = null,
    val visceralFatLevel: Double? = null,
    val restingKcal: Double? = null,
) {
    val isEmpty: Boolean
        get() = listOf(bodyFatPercent, muscleMassKg, waterPercent, visceralFatLevel, restingKcal).all { it == null }
}

/** Fuentes citadas por cada fórmula o regla. */
enum class Source(val citation: String, val url: String) {
    MIFFLIN(
        "Mifflin MD, St Jeor ST y otros. Am J Clin Nutr, 1990",
        "https://pubmed.ncbi.nlm.nih.gov/2305711/",
    ),
    FAO_ENERGY(
        "FAO/OMS/UNU. Human energy requirements, 2001, cap. 5",
        "https://www.fao.org/3/y5686e/y5686e07.htm",
    ),
    WHO_BMI(
        "OMS. Obesidad y sobrepeso, nota descriptiva",
        "https://www.who.int/es/news-room/fact-sheets/detail/obesity-and-overweight",
    ),
    NICE_WAIST(
        "NICE. Guía NG246, peso y obesidad central",
        "https://www.nice.org.uk/guidance/NG246/chapter/identifying-and-assessing-overweight-obesity-and-central-adiposity",
    ),
    AHA_WEIGHT(
        "AHA/ACC/TOS. Guía de manejo del peso en adultos, 2013",
        "https://pmc.ncbi.nlm.nih.gov/articles/PMC5819889/table/T4",
    ),
    WHO_PROTEIN(
        "OMS/FAO/UNU. Protein and amino acid requirements, 2007",
        "https://iris.who.int/handle/10665/43411",
    ),
    WHO_ACTIVITY(
        "OMS. Actividad física, nota descriptiva",
        "https://www.who.int/europe/news-room/fact-sheets/item/physical-activity",
    ),
    WHO_DIET(
        "OMS. Alimentación sana, nota descriptiva",
        "https://www.who.int/news-room/fact-sheets/detail/healthy-diet",
    ),
    AAFP_WEIGHT_LOSS(
        "American Family Physician. Pérdida de peso involuntaria, 2021",
        "https://www.aafp.org/pubs/afp/issues/2021/0700/p34.html",
    ),
    USDA_SR28(
        "USDA. National Nutrient Database, SR28",
        "https://fdc.nal.usda.gov/",
    ),

    EFSA_WATER(
        "EFSA. Valores de referencia de agua, 2010",
        "https://www.efsa.europa.eu/en/press/news/nda100326",
    ),
    NIOSH_WATER(
        "NIOSH/CDC. Heat Stress: Hydration, 2017",
        "https://stacks.cdc.gov/view/cdc/45851",
    ),
    NHS_SITTING(
        "NHS. Sitting exercises",
        "https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/sitting-exercises/",
    ),
    NHS_STRENGTH(
        "NHS. Strength exercises",
        "https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/strength-exercises/",
    ),
    NHS_BALANCE(
        "NHS. Balance exercises",
        "https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/balance-exercises/",
    ),
    CDC_ACTIVITY(
        "CDC. Older Adults: Adding Activity Recommendations",
        "https://www.cdc.gov/physical-activity-basics/adding-older-adults",
    ),
    PAR_Q(
        "PAR-Q+. Preguntas de salud antes de hacer ejercicio",
        "https://vancouver.ca/files/cov/parq-plus.pdf",
    ),
    FOOD_SAFETY(
        "FoodSafety.gov. Temperaturas mínimas de cocción",
        "https://www.foodsafety.gov/print/pdf/node/10",
    ),
    HEALTH_CANADA_LEGUMES(
        "Health Canada. Lectins in Dry Legumes",
        "https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/chemical-contaminants/natural-toxins/lectins-legumes.html",
    ),
    CFS_CASSAVA(
        "Centre for Food Safety, Hong Kong. Yuca y cianuro",
        "https://www.cfs.gov.hk/english/multimedia/multimedia_pub/multimedia_pub_fsf_19_01.html",
    ),
    CDC_SLEEP(
        "CDC. About Sleep",
        "https://www.cdc.gov/sleep/about/",
    ),

    /** Regla prudente del proyecto, sin una fuente única. */
    PROJECT_RULE("Regla de prudencia de VidaLipe", "docs/formulas.md"),
}
