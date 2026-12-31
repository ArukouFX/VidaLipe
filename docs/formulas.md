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
- **Agua y sueño:** la alarma no suena en las horas de sueño elegidas (al inicio, de 23:00 a 7:00), tampoco si se pospone. La cantidad se reparte entre las alarmas que quedan.
- **Agua:** hasta 500 ml por toma y 4 litros por día. El máximo de [NIOSH](https://stacks.cdc.gov/view/cdc/45851) es de 1,4 litros por hora.
- **Aviso de baja de peso:** 5 % o más en un año ([AAFP](https://www.aafp.org/pubs/afp/issues/2021/0700/p34.html)).

### Reglas de prudencia propias

No tienen una fuente única. Son decisiones conservadoras del proyecto:

- No se ofrece bajar de peso desde los 65 años ni con IMC menor a 25.
- La lactancia y las dietas médicas bloquean los cálculos, igual que el embarazo.
- Aviso si se baja más de 1 kg por semana.
- Derivación con IMC menor a 18,5, IMC de 35 o más, o cintura del 60 % de la altura.
- Un registro de sueño de más de 16 horas se rechaza como error de carga.

## Plan de ejercicio

Sigue los bloqueos anteriores. Antes de mostrarlo pregunta por seis situaciones, basadas en el [PAR-Q+](https://vancouver.ca/files/cov/parq-plus.pdf): corazón o presión, dolor en el pecho, mareos o desmayos, enfermedad crónica o medicación, lesiones y ejercicio solo con supervisión. Con una sola respuesta afirmativa no hay plan y deriva a un profesional. No reemplaza al cuestionario original.

| Opción | Semana |
|---|---|
| De pie | Caminar 5 días y fuerza 2 días. Equilibrio 1 día, o 3 desde los 65 años |
| Sentado | Movilidad en silla 5 días y fuerza en silla 2 días. No reemplaza las caminatas |

- Los totales siguen a la [OMS](https://www.who.int/europe/news-room/fact-sheets/item/physical-activity). Empezar con poco es una recomendación del [CDC](https://www.cdc.gov/physical-activity-basics/adding-older-adults).
- Los movimientos y repeticiones son del NHS: [sentado](https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/sitting-exercises/), [fuerza](https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/strength-exercises/) y [equilibrio](https://www.nhs.uk/live-well/exercise/strength-and-flexibility-exercises/balance-exercises/).
- Reglas propias: las caminatas empiezan en 10, 20 o 30 minutos según la actividad. Suben 5 minutos cada dos semanas con al menos tres días anotados, hasta 30. Después de más de 14 días sin registros vuelven al comienzo.

## Menús

1. Cada día reparte grupos fijos entre desayuno, almuerzo, merienda y cena.
2. Lo rechazado y lo restringido nunca se usa. Lo aceptado tiene prioridad.
3. Cada semana usa hasta 26 alimentos distintos, para que la lista de compras sea manejable. El menú cambia cada lunes.
4. Las porciones se ajustan a la energía orientativa, sin bajar del piso.
5. «Cambiar esta comida» reemplaza solo esa comida, con las mismas restricciones. La lista de compras se ajusta y conserva lo marcado.
6. Si los alimentos permitidos no alcanzan, la app lo dice y no arma un menú pobre.

`tools/generate_food_catalog.py` genera la tabla de alimentos a partir de los archivos oficiales de USDA SR28.

## Plan de comida propio

- Se puede escribir por día o pegar entero. La app solo reconoce títulos de días y comidas; no cambia, completa ni evalúa el contenido.
- Está disponible también cuando la app no calcula menús, para quien ya tiene un plan de su profesional.
- Mientras está en uso no se muestran energía, proteínas ni una lista de compras calculada.

## Preparación

Cada alimento tiene un paso fijo. Solo se nombran los alimentos de esa comida.

| Alimento | Regla | Fuente |
|---|---|---|
| Pollo | Centro a 74 °C | [FoodSafety.gov](https://www.foodsafety.gov/print/pdf/node/10) |
| Carne de vaca y cerdo, en piezas | Centro a 63 °C y 3 minutos de reposo | La misma |
| Pescado | Opaco y se separa con un tenedor | La misma |
| Huevo | Clara y yema firmes | La misma |
| Porotos y garbanzos secos | Remojo de 5 horas, agua nueva y hervor fuerte de 10 minutos | [Health Canada](https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/chemical-contaminants/natural-toxins/lectins-legumes.html) |
| Yuca dulce | Nunca cruda. Pelar, trozar, remojar y hervir | [CFS Hong Kong](https://www.cfs.gov.hk/english/multimedia/multimedia_pub/multimedia_pub_fsf_19_01.html) |

Los demás tiempos son orientativos y propios del proyecto.

## Lectura de informes

La app busca cada número por su lugar en la hoja: a la derecha de su nombre, al final de su barra, debajo de su título o en la figura del cuerpo. Hace dos lecturas con distinto contraste.

- Lee peso, grasa, músculo, agua (litros o porcentaje), grasa visceral, metabolismo basal, proteínas, minerales, masa grasa, masa libre de grasa, índice muscular, relación cintura y cadera, y masa magra y grasa de brazos, tronco y piernas.
- Endereza una hoja fotografiada con hasta unos 5 grados de giro.
- Si un dato no se pudo leer, su campo queda visible y vacío, con un aviso.
- La relación cintura y cadera no es la cintura en centímetros: la app pide medirla con una cinta.
- Marca un número como dudoso si las dos lecturas no coinciden, si falta la coma o si las partes no suman el peso.
- No lee las metas del equipo: peso ideal, control de peso, puntuación ni calorías recomendadas.
- Los datos adicionales solo se guardan y se muestran. Ninguna fórmula los usa.
- Puede confundir un número parecido, como 3 y 9. Por eso no se guarda nada sin confirmar la comparación.
