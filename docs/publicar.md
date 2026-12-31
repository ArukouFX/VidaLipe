# Publicar una versión

## 1. Crear la clave de firma (una sola vez)

En tu computadora, fuera de la carpeta del repositorio:

```
keytool -genkeypair -v -keystore vidalipe.jks -alias vidalipe -keyalg RSA -keysize 4096 -validity 10000
```

Guarda el archivo y las contraseñas en dos lugares seguros. **Si se pierde la clave, no se podrá actualizar la app**: habrá que desinstalarla, y eso borra los datos del teléfono. Nunca la subas a GitHub.

## 2. Conectar la clave

Crea `keystore.properties` en la raíz del proyecto. Git lo ignora.

```
storeFile=/ruta/a/vidalipe.jks
storePassword=...
keyAlias=vidalipe
keyPassword=...
```

## 3. Compilar y verificar

```
./gradlew :core:test :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`.

Antes de publicar:

- [ ] Sube `versionCode` y `versionName` en `app/build.gradle.kts`.
- [ ] Si cambió la base de datos, sube su versión y agrega una migración con prueba.
- [ ] Instala el APK encima de la versión anterior y revisa que los datos sigan ahí.
- [ ] Completa la [prueba en el teléfono](probar.md).
- [ ] Comprueba que las capturas usan perfiles ficticios.

## 4. Crear la publicación

En GitHub, abre *Releases*, *Draft a new release*, crea la etiqueta `v0.4.1` y adjunta el APK.
