package com.example.trabajadera.datos;

/** Formas de entrar en la cuenta. Los nombres se guardan en Firestore: no cambiarlos. */
public enum TipoPropietario {
    /** Correo y contraseña: solo lo tienen las cuentas antiguas, ya no se puede usar para entrar. */
    BASIC,
    GOOGLE
}
