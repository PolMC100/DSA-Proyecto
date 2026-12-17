# Mínimo 2 - EJ5: Repositorio de vídeos de soporte (Franklin Fayomi, G5)

## Qué está implementado
- **Backend**: nueva ruta dummy `GET /dsaApp/media` (`MediaService.java`) que devuelve una lista fija de vídeos.
  Modelo `Video` con `video` (URL) y `description`. Sin base de datos. Al recibir la petición escribe
  `Peticion GET /media recibida` por consola.
- **Android** (repo `cristianparis-star/DSAShooterAndroid`, rama `franklin/minimo2-media`): botón
  "Videos de soporte" en el menú que abre `MediaActivity`. La pantalla llama a `GET /media` con Retrofit
  y muestra los vídeos en un RecyclerView (URL + descripción). Al pulsar un vídeo se abre en el navegador/YouTube.

## Qué funciona
- `GET /dsaApp/media` responde 200 con la lista en JSON (ver `respuesta_media.json`) y aparece en Swagger
  (`http://localhost:8080/swagger/`).
- La app pide la lista con Retrofit (`enqueue`) y la pinta; si falla muestra un mensaje de error.

## Qué queda pendiente
- Los vídeos son datos fijos (dummy); no se guardan en la base de datos.
- No hay reproductor dentro de la app: se abre el enlace fuera.

## Evidencias
- `respuesta_media.json`: respuesta real de la ruta.
- Capturas de Swagger y de la pantalla en el emulador.
