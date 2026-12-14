package edu.upc.dsa.orm;

import edu.upc.dsa.db.ConexionBD;

/** Abre la conexión con la BD y devuelve una Session lista para usar (issue #56). */
public final class FactorySession {

    private FactorySession() { }

    public static Session openSession() throws Exception {
        return new SessionImpl(ConexionBD.getConnection());
    }
}
