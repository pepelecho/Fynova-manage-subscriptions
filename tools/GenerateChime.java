/*
 * Genera el tono de los avisos de Fynova (app/src/main/res/raw/reminder_chime.wav): un "cha-ching" de caja registradora.
 *
 * Obra original del proyecto, sin muestras ni sonidos de terceros: síntesis pura con senoidales (el timbre metálico sale de
 * parciales no armónicos) y un poco de ruido para el golpe mecánico. Dedicada al dominio público con CC0 1.0
 * (https://creativecommons.org/publicdomain/zero/1.0/): se puede usar, modificar y redistribuir sin condiciones.
 *
 * Uso (desde la raíz del repositorio, con cualquier JDK 11+):
 *   java tools/GenerateChime.java app/src/main/res/raw/reminder_chime.wav
 * Para otro sonido basta con cambiar las constantes de abajo (golpe, campanilla y monedas) y volver a ejecutarlo.
 */
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;

public class GenerateChime {
    static final int RATE = 44100;
    static final double LENGTH = 1.5; // segundos en total

    /** Campanilla de la caja: {frecuencia, instante, volumen}; la segunda es la quinta superior ("cha-CHING"). */
    static final double[][] BELLS = {
        {2093.0, 0.10, 1.00},
        {3136.0, 0.13, 0.55},
    };

    /** Parciales metálicos de la campanilla: {razón, volumen, caída en s}. */
    static final double[][] BELL_PARTIALS = {
        {1.00, 1.00, 0.85},
        {2.32, 0.55, 0.50},
        {3.90, 0.30, 0.30},
        {5.70, 0.14, 0.18},
    };

    /** Monedas que caen: {frecuencia, instante, volumen}. */
    static final double[][] COINS = {
        {3951.0, 0.42, 0.50},
        {4699.0, 0.50, 0.42},
        {3520.0, 0.56, 0.36},
        {5274.0, 0.63, 0.28},
    };

    public static void main(String[] args) throws IOException {
        File out = new File(args.length > 0 ? args[0] : "reminder_chime.wav");
        int n = (int) (RATE * LENGTH);
        double[] mix = new double[n];

        // "Cha": golpe mecánico del cajón: ruido filtrado muy breve más un golpe grave
        Random rnd = new Random(42); // semilla fija: el resultado es siempre el mismo archivo
        double lowpass = 0;
        for (int i = 0; i < (int) (0.07 * RATE); i++) {
            double t = i / (double) RATE;
            double env = Math.exp(-t / 0.018);
            lowpass += 0.35 * ((rnd.nextDouble() * 2 - 1) - lowpass);
            mix[i] += 0.55 * env * lowpass + 0.45 * env * Math.sin(2 * Math.PI * 140 * t);
        }

        // "Ching": campanilla de la caja registradora
        for (double[] bell : BELLS) {
            int start = (int) (bell[1] * RATE);
            for (int i = start; i < n; i++) {
                double t = (i - start) / (double) RATE;
                double attack = Math.min(1.0, t / 0.002);
                double v = 0;
                for (double[] p : BELL_PARTIALS) v += p[1] * Math.exp(-t / p[2]) * Math.sin(2 * Math.PI * bell[0] * p[0] * t);
                mix[i] += 0.8 * bell[2] * attack * v;
            }
        }

        // Monedas: "tin-tin-tin" agudos y secos
        for (double[] coin : COINS) {
            int start = (int) (coin[1] * RATE);
            for (int i = start; i < n; i++) {
                double t = (i - start) / (double) RATE;
                double attack = Math.min(1.0, t / 0.001);
                double v = Math.exp(-t / 0.09) * Math.sin(2 * Math.PI * coin[0] * t)
                    + 0.5 * Math.exp(-t / 0.05) * Math.sin(2 * Math.PI * coin[0] * 2.76 * t);
                mix[i] += 0.55 * coin[2] * attack * v;
            }
        }

        double peak = 0;
        for (double v : mix) peak = Math.max(peak, Math.abs(v));
        int fade = (int) (0.10 * RATE);
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(pcm);
        for (int i = 0; i < n; i++) {
            double gain = 0.85 / peak * (i > n - fade ? (n - i) / (double) fade : 1.0);
            short s = (short) Math.round(mix[i] * gain * 32767);
            data.writeByte(s & 0xFF);
            data.writeByte((s >> 8) & 0xFF);
        }
        byte[] bytes = pcm.toByteArray();
        try (DataOutputStream w = new DataOutputStream(new FileOutputStream(out))) {
            w.writeBytes("RIFF"); le32(w, 36 + bytes.length); w.writeBytes("WAVE");
            w.writeBytes("fmt "); le32(w, 16); le16(w, 1); le16(w, 1); le32(w, RATE); le32(w, RATE * 2); le16(w, 2); le16(w, 16);
            w.writeBytes("data"); le32(w, bytes.length); w.write(bytes);
        }
        System.out.println(out + ": " + bytes.length / 1024 + " KB, " + LENGTH + " s");
    }

    static void le16(DataOutputStream w, int v) throws IOException { w.writeByte(v & 0xFF); w.writeByte((v >> 8) & 0xFF); }
    static void le32(DataOutputStream w, int v) throws IOException { le16(w, v & 0xFFFF); le16(w, (v >> 16) & 0xFFFF); }
}
