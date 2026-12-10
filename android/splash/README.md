# Splash screen de la app Android (issue #54)

La app Android todavía no está en este repo (la tiene Cristian), así que la
pantalla de bienvenida se entrega aquí lista para copiar a su proyecto.

| Fichero | Dónde va en el proyecto Android |
| --- | --- |
| `java/edu/upc/dsa/android/SplashActivity.java` | `app/src/main/java/<paquete>/` (cambia la línea `package`) |
| `res/layout/activity_splash.xml` | `app/src/main/res/layout/` |
| `res/drawable/logo_splash.xml` | `app/src/main/res/drawable/` |
| `AndroidManifest-fragmento.xml` | dentro de `<application>` del `AndroidManifest.xml` |

## Qué hace

1. Es la actividad `LAUNCHER`: lo primero que se ve al abrir la app.
2. Muestra el logo y un `ProgressBar` durante 1,5 s (`Handler.postDelayed`).
3. Mira en `SharedPreferences` (`dsa_prefs`, clave `usuario`):
   - hay usuario guardado (login recordado) → `MenuActivity`;
   - no hay → `LoginActivity`.
4. Llama a `finish()` para que "atrás" no vuelva al splash, y en `onDestroy`
   cancela el salto si el usuario sale antes de tiempo.

## Qué hay que ajustar al integrarlo

- `LoginActivity` y `MenuActivity`: si en la app se llaman de otra forma, cambia
  los nombres en `irALaSiguientePantalla()`.
- El login recordado debe guardar el usuario con la misma clave, por ejemplo:
  `getSharedPreferences(SplashActivity.PREFS, MODE_PRIVATE).edit().putString(SplashActivity.CLAVE_USUARIO, usuario).apply();`
  y el botón de cerrar sesión debe borrarla (`remove(CLAVE_USUARIO)`).
