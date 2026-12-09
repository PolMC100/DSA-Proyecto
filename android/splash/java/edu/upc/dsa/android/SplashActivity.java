package edu.upc.dsa.android;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Pantalla de bienvenida (issue #54).
 *
 * Es la primera actividad que se abre (LAUNCHER en el AndroidManifest).
 * Enseña el logo un momento y decide a dónde ir:
 *   - si en SharedPreferences hay una sesión guardada (login recordado) -> menú principal;
 *   - si no -> pantalla de login.
 * Después se cierra con finish() para que el botón "atrás" no vuelva al splash.
 */
public class SplashActivity extends AppCompatActivity {

    /** Mismo fichero y clave que usa el login recordado para guardar la sesión. */
    public static final String PREFS = "dsa_prefs";
    public static final String CLAVE_USUARIO = "usuario";

    private static final long DURACION_MS = 1500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable irALaSiguiente = this::irALaSiguientePantalla;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(irALaSiguiente, DURACION_MS);
    }

    @Override
    protected void onDestroy() {
        // Si el usuario sale durante el splash, no abrimos otra pantalla después.
        handler.removeCallbacks(irALaSiguiente);
        super.onDestroy();
    }

    private void irALaSiguientePantalla() {
        Class<?> destino = haySesionGuardada() ? MenuActivity.class : LoginActivity.class;
        startActivity(new Intent(this, destino));
        finish();
    }

    /** true si el login recordado guardó un usuario en SharedPreferences. */
    boolean haySesionGuardada() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String usuario = prefs.getString(CLAVE_USUARIO, null);
        return usuario != null && !usuario.isEmpty();
    }
}
