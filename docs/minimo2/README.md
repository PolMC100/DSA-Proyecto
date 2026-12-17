# Mínimo 2 - EJ5: Repositorio de vídeos de soporte (Franklin Fayomi, G5)

## Qué està implementat:
- **Backend**: nova ruta dummy `GET /dsaApp/media` (`MediaService.java`) que retorna una llista fixa de videos.
   Model `Video` amb `video` (URL) i `description`. Sense cap base de dades. Al rebre una petició escriu
  `Peticion GET /media recibida` per consola.
- **Android** (repo `cristianparis-star/DSAShooterAndroid`, branca `franklin/minimo2-media`): botó
  "Videos de soporte" al menú que obre `MediaActivity`. La pantalla crida al `GET /media`amb Retrofit,
  i mostra el videos en un RecyclerView (URL + descripció). Al donar a un video s'obre al navegador/YouTube.

## Qué funciona:
- `GET /dsaApp/media` respon amb un 200 amb la llista a JSON (ver `respuesta_media.json`) i apareiz al Swagger:
  (`http://localhost:8080/swagger/`).
- L'app demana la llista amb Retrofit (`enqueue`) i la pinta; si falla, es mostra un missatge d'error.

## Qué queda pendent:
- Els videos son dades fixes (dummy); no es guardaran a la base de dades.
- No hi ha reproductor dintre de l'app: s'obre l'enllaç fora.

## Evidències:
- `respuesta_media.json`: resposta real de la ruta. 
- Cptures de Swagger i de la pantalla a l'emulador.
