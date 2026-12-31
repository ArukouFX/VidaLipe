# Fórmulas y reglas

Todo el análisis está en el módulo [`core`](../core/src/main/kotlin/io/github/arukoufx/vidalipe/core), sin IA. Cada regla tiene pruebas automáticas.

## De dónde sale cada número

La app muestra una etiqueta en cada resultado:

| Etiqueta | Significado |
|---|---|
| Medido por ti | Peso y cintura |
| Anotado por ti | Horas de sueño |
| Dato de tu informe | Lo estimó el equipo de composición corporal |
| Calculado con tus medidas | Cuenta exacta, como el IMC |
| Estimación | Resultado de una fórmula con margen de error |

## Fórmulas

| Resultado | Cálculo | Fuente |
|---|---|---|
| IMC | peso (kg) / altura (m)² | [OMS](https://www.who.int/es/news-room/fact-sheets/detail/obesity-and-overweight) |
| Cintura y altura | cintura / altura. Referencia: 0,40 a 0,49. Aumentada: 0,50 a 0,59. Alta: 0,60 o más. No se aplica con IMC de 35 o más | [NICE NG246](https://www.nice.org.uk/guidance/NG246/chapter/identifying-and-assessing-overweight-obesity-and-central-adiposity) |
| Gasto en reposo | 10 × peso + 6,25 × altura (cm) − 5 × edad, + 5 en hombres o − 161 en mujeres | [Mifflin y otros, 1990](https://pubmed.ncbi.nlm.nih.gov/2305711/) |
| Gasto diario | reposo × 1,40 a 1,69 (tranquilo), 1,70 a 1,99 (activo) o 2,00 a 2,40 (muy activo) | [FAO/OMS/UNU](https://www.fao.org/3/y5686e/y5686e07.htm) |
| Proteínas | 0,83 g por kg por día | [OMS/FAO/UNU, 2007](https://iris.who.int/handle/10665/43411) |
| Actividad semanal | 150 minutos moderados y 2 días de fuerza. Un minuto intenso cuenta como dos. Desde los 65 años, 3 días de equilibrio | [OMS](https://www.who.int/europe/news-room/fact-sheets/item/physical-activity) |
| Bebidas por día | 1,6 litros en mujeres y 2 en hombres: el 80 % del agua total de EFSA (2 y 2,5 litros). El resto llega con la comida | [EFSA](https://www.efsa.europa.eu/en/press/news/nda100326), [80 % de bebidas](https://pmc.ncbi.nlm.nih.gov/articles/PMC4473081/table/Tab1) |
| Sueño | 7 horas o más hasta los 60 años, 7 a 9 de 61 a 64, 7 a 8 desde los 65 | [CDC](https://www.cdc.gov/sleep/about/) |
| Alimentos | kcal y proteínas por 100 g, en crudo | [USDA SR28](https://fdc.nal.usda.gov/) |

Límites conocidos:

- El estudio de Mifflin incluyó personas de 19 a 78 años. Fuera de ese rango la app avisa.
- Si falta el nivel de actividad, se usa el más bajo y se avisa.
- El IMC no distingue músculo de grasa.
- Los valores de los alimentos son promedios. No incluyen aceite, azúcar o salsas que se agreguen.

## Reglas de seguridad

La app **no calcula resultados, metas, menús ni cantidad de agua**, y deriva a un profesional, con:

- menos de 18 años;
- embarazo o lactancia;
- enfermedad renal;
- trastorno alimentario actual o pasado (además, no muestra gráficos ni fotos de cuerpo);
- dieta indicada por un profesional, insulina u otra medicación que exige cuidar las comidas;
- preguntas de seguridad sin responder.

Además:

- **Piso de energía:** nunca menos de 1200 kcal en mujeres ni 1500 en hombres ([AHA/ACC/TOS, 2013](https://pmc.ncbi.nlm.nih.gov/articles/PMC5819889/table/T4)), ni menos que el gasto en reposo.
- **Reducción máxima:** 500 kcal por día (misma fuente).
- **Sin ayunos:** todos los días tienen cuatro comidas.
- **Agua:** hasta 500 ml por toma y 4 litros por día. El máximo de [NIOSH](https://stacks.cdc.gov/view/cdc/45851) es de 1,4 litros por hora.
- **Aviso de baja de peso:** 5 % o más en un año ([AAFP](https://www.aafp.org/pubs/afp/issues/2021/0700/p34.html)).

### Reglas de prudencia propias

No tienen una fuente única. Son decisiones conservadoras del proyecto:

- No se ofrece bajar de peso desde los 65 años ni con IMC menor a 25.
- La lactancia y las dietas médicas bloquean los cálculos, igual que el embarazo.
- Aviso si se baja más de 1 kg por semana.
- Derivación con IMC menor a 18,5, IMC de 35 o más, o cintura del 60 % de la altura.
- Un registro de sueño de más de 16 horas se rechaza como error de carga.

## Menús

1. Cada día reparte grupos fijos entre desayuno, almuerzo, merienda y cena.
2. Lo rechazado y lo restringido nunca se usa. Lo aceptado tiene prioridad.
3. Cada semana usa hasta 26 alimentos distintos, para que la lista de compras sea manejable. El menú cambia cada lunes.
4. Las porciones se ajustan a la energía orientativa, sin bajar del piso.
5. Si los alimentos permitidos no alcanzan, la app lo dice y no arma un menú pobre.

`tools/generate_food_catalog.py` genera la tabla de alimentos a partir de los archivos oficiales de USDA SR28.
