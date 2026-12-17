# Mínim 2 - EJ5: Repositori de vídeos de suport (Franklin Fayomi, G5)

## Què està implementat:
- **Backend**: nova ruta dummy `GET /dsaApp/media` (`MediaService.java`) que retorna una llista fixa de vídeos.
  Model `Video` amb `video` (URL) i `description`. Sense base de dades. Quan rep la petició escriu
  `Peticion GET /media recibida` per consola.
- **Android** (repo `cristianparis-star/DSAShooterAndroid`, branca `franklin/minimo2-media`): botó
  "Videos de soporte" al menú que obre `MediaActivity`. La pantalla crida `GET /media` amb Retrofit
  i mostra els vídeos en un RecyclerView (URL + descripció). En prémer un vídeo s'obre al navegador o a YouTube.

## Què funciona:
- `GET /dsaApp/media` respon 200 amb la llista en JSON (veure `respuesta_media.json`) i apareix al Swagger
  (`http://localhost:8080/swagger/`).
- L'app demana la llista amb Retrofit (`enqueue`) i la mostra; si falla, mostra un missatge d'error.

## Què queda pendent:
- Els vídeos són dades fixes (dummy); no es guarden a la base de dades.
- No hi ha reproductor dins l'app: l'enllaç s'obre fora.

## Evidències:
- `respuesta_media.json`: resposta real de la ruta.
- Captures del Swagger i de la pantalla a l'emulador.
