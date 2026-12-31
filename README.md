# VidaLipe

Aplicación Android gratuita que funciona como asistente para mejorar la calidad de vida. A partir del peso, la altura, la edad y el sexo de la persona y, si existe, un informe de composición corporal, explica los resultados en lenguaje simple y ayuda a organizar la alimentación, las compras y el ejercicio.

**Estado:** versión 0.5.1 en prueba. Todavía no hay una versión publicada para instalar.

## Principios

- **Todo queda en el teléfono.** Sin servidores, cuentas, anuncios ni telemetría. La aplicación no pide permiso de internet.
- **Sin IA en el análisis.** Los resultados salen de fórmulas y reglas visibles, con su fuente.
- **El usuario decide.** La exportación de datos es manual y las fotos, opcionales.
- **Lectura clara.** Textos cortos, botones grandes y navegación predecible.

## Qué incluye

- Perfil: peso, altura, edad y sexo. Opcional: actividad, restricciones alimentarias, informe de composición corporal y foto de cuerpo completo
- Carga de mediciones, manual o desde una foto del informe
- Resultados explicados en lenguaje simple
- Menús rotativos según alimentos aceptados y rechazados
- Lista de compras con el motivo de cada producto
- Plan de comida y lista de compras propios, escritos o pegados como texto
- Cambio de una sola comida y pasos para prepararla
- Plan de ejercicio semanal, de pie o sentado, con dibujos
- Seguimiento de peso, cintura, fotos y entrenamiento
- Recordatorio de agua con alarma, frecuencia, cantidad y música a elección
- Registro de sueño con promedio y recordatorio diario
- Widget con lo más importante del día
- Resumen en PDF, lectura en voz alta y bloqueo con la huella o el PIN del teléfono

La foto de cuerpo completo solo sirve para comparar el progreso. No se estima la grasa corporal con ella.

## Documentación

- [Fórmulas, fuentes y reglas de seguridad](docs/formulas.md)
- [Privacidad y permisos](docs/privacidad.md)
- [Cómo probar](docs/probar.md)
- [Cómo publicar una versión](docs/publicar.md)
- [Licencias de terceros](docs/licencias.md)

## Tecnología

Kotlin, Jetpack Compose y Room, para Android 8 o posterior. El equipo de referencia es un Samsung Galaxy A12.

| Carpeta | Contenido |
|---|---|
| `core` | Fórmulas, reglas de seguridad, menús y lector de números. Kotlin puro, sin Android |
| `app` | Pantallas, base de datos local, lectura de fotos y alarmas |
| `tools` | Generadores de la tabla de alimentos y del informe ficticio de prueba |

Los textos están en `app/src/main/res/values/strings.xml`. Para agregar portugués, copia ese archivo a `values-pt` y tradúcelo.

## Aviso de salud

VidaLipe no diagnostica, no trata enfermedades y no reemplaza a un profesional de la salud. No calcula metas en caso de minoría de edad, embarazo, enfermedad renal o antecedentes de trastornos alimentarios.

## Contribuir

No incluyas datos personales ni de salud reales en el código, las pruebas, las capturas o los reportes de errores. Usa siempre perfiles ficticios.

## Licencia

[PolyForm Noncommercial 1.0.0](LICENSE.md). Se permite usar, copiar, modificar y distribuir la aplicación solo con fines no comerciales. El texto de la licencia prevalece sobre este resumen.

Required Notice: Copyright 2026 ArukouFX (https://github.com/ArukouFX/VidaLipe)
