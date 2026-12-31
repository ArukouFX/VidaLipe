# Cómo probar VidaLipe

Usa siempre un perfil ficticio.

## Pruebas automáticas

Necesitas JDK 17 o posterior y el SDK de Android (lo instala Android Studio).

```
./gradlew :core:test                 # fórmulas, seguridad, menús, agua, sueño y lector de informes
./gradlew :app:testDebugUnitTest     # permisos, copias, alarmas, contraste y recorrido por las pantallas
./gradlew :app:lintDebug             # revisión del código de Android
./gradlew :app:connectedDebugAndroidTest  # lectura de un informe ficticio y resumen en PDF; necesita un teléfono conectado
```

En un emulador de PC, agrega `-Pemulador` a los comandos de `:app`.

`tools/generate_test_report.py` dibuja la hoja ficticia que usan las pruebas de lectura.

El recorrido guarda imágenes de cada pantalla, a 720 x 1600, en `app/build/capturas`.

## Instalar en el teléfono

```
./gradlew :app:assemblePrueba
```

Copia `app/build/outputs/apk/prueba/app-prueba.apk` al teléfono, ábrelo y acepta instalarlo. Esta variante está optimizada como la versión final, pero se instala aparte, con sus propios datos.

## APK personal con un plan ya cargado

Para uso propio, se puede armar un APK que ya traiga un plan y una lista de compras:

1. Guarda los textos en `datos-privados/inicial/plan.txt` y `datos-privados/inicial/compras.txt`. Git ignora esa carpeta.
2. Compila con `./gradlew :app:assemblePrueba -Ppersonal`.

Se cargan una sola vez, al completar el perfil, y no reemplazan un plan ya guardado. Ese APK contiene los textos: no lo compartas ni lo publiques.

## Lista de prueba en el Galaxy A12

**Fluidez**
- [ ] La app abre en pocos segundos.
- [ ] «Mis alimentos» y «Lista de compras» se desplazan sin saltos.
- [ ] Con la letra más grande del teléfono no se corta ningún texto.

**Orientación**
- [ ] «Hoy» muestra la próxima comida, el agua, el sueño y el ejercicio del día.
- [ ] La barra de abajo marca la sección en la que estás.
- [ ] «Ver más» muestra la explicación y la fuente.

**Privacidad**
- [ ] En los ajustes del teléfono, la app no tiene acceso a internet.
- [ ] En modo avión todo funciona.

**Informe por foto**
- [ ] «Leer informe con la cámara» propone números y pide compararlos.
- [ ] Con un informe de columnas y barras, aparecen también proteínas, minerales y los datos por zona.
- [ ] El agua corporal aparece en litros o en porcentaje, según el informe.
- [ ] Los datos que no se leyeron muestran un aviso.
- [ ] No deja guardar sin confirmar la comparación.
- [ ] Una foto sin números muestra un mensaje y permite cargar a mano.

**Alarma de agua**
- [ ] Suena y vibra a la hora elegida con la pantalla bloqueada.
- [ ] No suena en las horas de sueño elegidas, tampoco con «Avisar en 10 minutos».
- [ ] Usa la música elegida.
- [ ] «Detener» y «Avisar en 10 minutos» funcionan.
- [ ] Sigue sonando a su hora después de reiniciar el teléfono y desbloquearlo.
- [ ] Al día siguiente vuelve a sonar. Si no, quita a VidaLipe de las apps suspendidas en *Batería*.

**Agua anotada**
- [ ] «Anotar un vaso» suma 250 ml en «Hoy» y «Quitar un vaso» los resta.

**Widget**
- [ ] «Perfil», «Agregar widget» lo pone en la pantalla de inicio.
- [ ] Muestra la comida, el próximo aviso de agua y el ejercicio de hoy.
- [ ] Al anotar ejercicio en la app, el widget se actualiza.

**Bloqueo**
- [ ] Al encenderlo, la app pide la huella o el PIN del teléfono al abrir.
- [ ] Vuelve a pedirlos después de más de un minuto fuera de la app.
- [ ] En la lista de apps recientes no se ve el contenido.

**Plan de ejercicio**
- [ ] Con una situación marcada, no hay plan y se sugiere consultar.
- [ ] «De pie» y «Sentado» cambian la semana. Los dibujos se entienden.
- [ ] «Anotar como hecho» suma los minutos.

**Comidas**
- [ ] «Cómo prepararla» muestra pasos solo con los alimentos de esa comida.
- [ ] «Cambiar esta comida» cambia una sola y conserva lo marcado en la lista.

**Plan y compras propios**
- [ ] Al pegar un plan con días y comidas, cada texto queda en su lugar.
- [ ] «Mi plan» y «Sugerido» cambian lo que se ve en «Comidas», «Hoy», «Compras» y el widget.
- [ ] Al pegar una lista, cada producto queda en un renglón.

**Resumen y voz**
- [ ] «Resumen en PDF» se guarda, se comparte y se lee bien.
- [ ] «Escuchar» lee la pantalla en español y se detiene al tocarlo otra vez.

**Sueño**
- [ ] El recordatorio llega cerca de la hora elegida.
- [ ] Una noche de 23:00 a 7:00 muestra 8 h.

**Copia**
- [ ] «Crear copia» guarda un archivo ZIP.
- [ ] «Borrar todos mis datos» vuelve a la bienvenida.
- [ ] «Elegir copia» recupera los datos y las fotos.
