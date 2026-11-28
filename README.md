# MPAZ Notifica
DSY1105, sección 007V, Evaluación Parcial 4 (presentada en la Evaluación Parcial 5)

Integrante: Maximiliano Alexander Améstica Piña

App Android para que Inspectoría General y los profesores jefes de la Escuela Marcela Paz envíen comunicados a los apoderados y quede registro de cada envío. El envío por correo, SMS y WhatsApp es simulado y todos los datos son ficticios.

## Funcionalidades
- Inicio de sesión por perfil (Inspectoría y Profesor Jefe) con validaciones.
- Redactar comunicados con asunto, cuerpo, tipo, alcance, destino y PDF opcional.
- Confirmación antes de enviar y resumen de despachados y fallidos.
- Historial con filtros por tipo, emisor y fecha, y detalle con el estado de envío por apoderado.
- Cambio del canal preferente de cada apoderado.
- Datos guardados en el teléfono con Room (modo local).
- Recursos nativos: selector de PDF y vibración.

## Usuarios de prueba
- Inspectoría General: inspectoria@mpaznotifica.cl / inspectoria123
- Profesor Jefe 4° Básico A: profesor.4basicoA@mpaznotifica.cl / profesor123

## Endpoints
- API externa y microservicios: pendientes, el docente indicó que quedan para después por falta de ambiente backend. La app funciona en modo local con Room.

## Cómo ejecutar
1. Abrir en Android Studio la carpeta que tiene settings.gradle.kts.
2. Esperar el Sync de Gradle (necesita internet la primera vez). Usar JDK 21.
3. Correr la app en un emulador o teléfono con Android 7.0 o superior.

## Pruebas unitarias
- JUnit 5, Kotest y MockK (versiones de la Guía 15). Son 40 pruebas.
- ReglasComunicadoTest (26): reglas del colegio (permisos, validaciones, destinatarios, canal y filtros), sin mockear nada.
- MensajeriaSimuladaTest (4): cuándo un envío queda despachado o fallido.
- MpazRepositorioTest (10): con MockK se simulan la base y los DAO, y se comprueba cada función del repositorio.
- Ejecutar desde la terminal de Android Studio: `.\gradlew.bat testDebugUnitTest` (en Mac o Linux: `./gradlew testDebugUnitTest`).

## APK firmado
1. Crear la llave: Build > Generate Signed App Bundle / APK > APK > Create new (alias `mpaz`).
2. Elegir la variante release y marcar las firmas V1 y V2.
3. Opcional para compilar desde Gradle: copiar `keystore.properties.example` como `keystore.properties`, completar las 4 propiedades y correr `./gradlew assembleRelease`. Ese archivo no se sube porque tiene claves.
4. APK firmado en el repositorio: `app/release/app-release.apk`.
5. Llave de firma en el repositorio: `llave/mpaz.realese.jks`. Es una llave creada solo para este curso.
