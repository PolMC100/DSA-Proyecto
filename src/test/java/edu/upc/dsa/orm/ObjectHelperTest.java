package edu.upc.dsa.orm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import edu.upc.dsa.domain.models.Jugador;
import edu.upc.dsa.domain.models.Partida;
import java.math.BigDecimal;
import org.junit.Test;

public class ObjectHelperTest {

    /** El ejemplo de la issue #55. */
    @Test
    public void setterYGetterDelNombre() {
        Jugador e = new Jugador();
        ObjectHelper.setter(e, "nombre", "Pepito");
        assertEquals("Pepito", ObjectHelper.getter(e, "nombre"));
        assertEquals("Pepito", e.getNombre());
    }

    @Test
    public void getterUsaIsEnLosBooleanos() {
        Jugador e = new Jugador("J1", "Bot 1", true);
        assertEquals(Boolean.TRUE, ObjectHelper.getter(e, "bot"));
    }

    /** Así lo usará la Session al guardar: un valor por cada "?" del INSERT. */
    @Test
    public void leeTodosLosAtributosDeUnObjeto() {
        Jugador e = new Jugador("J1", "Pepito", false);
        e.setUsuario("pepito");
        e.setCreditos(50);
        assertEquals("J1", ObjectHelper.getter(e, "idJugador"));
        assertEquals("pepito", ObjectHelper.getter(e, "usuario"));
        assertEquals(50, ObjectHelper.getter(e, "creditos"));
        assertEquals(1, ObjectHelper.getter(e, "nivel"));
    }

    /** Así lo usará la Session al leer: objeto vacío y un setter por columna. */
    @Test
    public void rellenaUnObjetoVacioConLosTiposDeJdbc() {
        Jugador e = ObjectHelper.crearInstancia(Jugador.class);
        ObjectHelper.setter(e, "idJugador", "J1");
        ObjectHelper.setter(e, "creditos", 250L);               // BIGINT
        ObjectHelper.setter(e, "nivel", new BigDecimal("3"));   // DECIMAL
        ObjectHelper.setter(e, "bot", 1);                       // TINYINT(1)
        ObjectHelper.setter(e, "experiencia", (short) 40);      // SMALLINT
        assertEquals("J1", e.getIdJugador());
        assertEquals(250, e.getCreditos());
        assertEquals(3, e.getNivel());
        assertTrue(e.isBot());
        assertEquals(40, e.getExperiencia());
    }

    @Test
    public void funcionaConOtraClaseSinTocarNada() {
        Partida p = new Partida();
        ObjectHelper.setter(p, "estado", "EN_CURSO");           // los enum se guardan como texto
        assertEquals(Partida.Estado.EN_CURSO, ObjectHelper.getter(p, "estado"));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(p, "estado", "PAUSADA"));
    }

    @Test
    public void rechazaValoresQueNoEncajan() {
        Jugador e = new Jugador();
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(e, "nivel", null));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(e, "nivel", 2.5));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(e, "nivel", Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(e, "nivel", "tres"));
        assertEquals(1, e.getNivel());
    }

    @Test
    public void noRecortaNumerosQueNoCaben() {
        ConByte o = new ConByte();
        ObjectHelper.setter(o, "valor", 100L);
        assertEquals((byte) 100, o.getValor());
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(o, "valor", 300));
        assertEquals((byte) 100, o.getValor());
    }

    @Test
    public void atributoInexistenteONulo() {
        Jugador e = new Jugador();
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.getter(e, "email"));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.setter(e, "email", "a@b.c"));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.getter(null, "nombre"));
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.getter(e, " "));
    }

    @Test
    public void creaInstanciasVacias() {
        Jugador j = ObjectHelper.crearInstancia(Jugador.class);
        assertNotNull(j);
        assertEquals(1, j.getNivel());
        assertThrows(IllegalArgumentException.class, () -> ObjectHelper.crearInstancia(SinConstructorVacio.class));
    }

    static class SinConstructorVacio {
        SinConstructorVacio(int x) { }
    }

    public static class ConByte {
        private byte valor;
        public byte getValor() { return valor; }
        public void setValor(byte valor) { this.valor = valor; }
    }
}
