package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.models.Partida;
import org.junit.Test;

public class ObjectHelperTest {

    /** El ejemplo de la issue #55. */
    @Test
    public void setterYGetterDelNombre() throws Exception {
        Jugador e = new Jugador();
        ObjectHelper.setter(e, "nombre", "Pepito");
        assertEquals("Pepito", ObjectHelper.getter(e, "nombre"));
        assertEquals("Pepito", e.getNombre());
    }

    @Test
    public void numerosYBooleanos() throws Exception {
        Jugador e = new Jugador();
        ObjectHelper.setter(e, "creditos", 250);
        ObjectHelper.setter(e, "bot", true);
        assertEquals(250, ObjectHelper.getter(e, "creditos"));
        assertEquals(true, ObjectHelper.getter(e, "bot"));
    }

    @Test
    public void textoAEnum() throws Exception {
        Partida p = new Partida();
        ObjectHelper.setter(p, "estado", "EN_CURSO");
        assertEquals(Partida.Estado.EN_CURSO, ObjectHelper.getter(p, "estado"));
    }

    @Test
    public void atributoQueNoExiste() {
        Jugador e = new Jugador();
        assertThrows(NoSuchMethodException.class, () -> ObjectHelper.getter(e, "email"));
        assertThrows(NoSuchMethodException.class, () -> ObjectHelper.setter(e, "email", "a@b.c"));
    }
}
