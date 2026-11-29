package dev.crimsonhex.power;

public final class Poses {
    public static final int NONE = 0;
    /** Fliegen: Arme seitlich ausgebreitet, Hände leuchten rot. */
    public static final int FLY = 1;
    /** Chaos-Strahl: beide Hände nach vorne. */
    public static final int BEAM = 2;
    /** Telekinese: rechte Hand hält etwas fest. */
    public static final int TELEKINESIS = 3;
    /** Schild-Aktivierung: Arme vor der Brust gekreuzt. */
    public static final int SHIELD = 4;
    /** Hex-Welle: Arme werden explosionsartig ausgestreckt. */
    public static final int HEX = 5;
    /** Keine Arm-Animation, aber leuchtende Hände (z. B. Schild aktiv oder Flug bereit). */
    public static final int AURA = 6;

    private Poses() {}
}
