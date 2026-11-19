/*
 * Genera el tono de los avisos de Fynova (app/src/main/res/raw/reminder_chime.wav).
 *
 * Obra original del proyecto, sin muestras ni sonidos de terceros: es síntesis aditiva pura (senoidales con el
 * reparto de armónicos de una campana pequeña). Dedicada al dominio público con CC0 1.0
 * (https://creativecommons.org/publicdomain/zero/1.0/): se puede usar, modificar y redistribuir sin condiciones.
 *
 * Uso (desde la raíz del repositorio, con cualquier JDK 11+):
 *   java tools/GenerateChime.java app/src/main/res/raw/reminder_chime.wav
 * Para otro sonido basta con cambiar las notas, los tiempos o la caída de [NOTES] y volver a ejecutarlo.
 */
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class GenerateChime {
    static final int RATE = 44100;
    static final double LENGTH = 1.7; // segundos en total

    /** {frecuencia en Hz, instante de entrada en s, volumen relativo}: dos notas ascendentes (sol y do agudos). */
    static final double[][] NOTES = {
        {783.99, 0.00, 1.00},
        {1046.50, 0.20, 0.90},
    };

    /** Parciales de una campana pequeña: {razón sobre la fundamental, volumen, duración de la caída en s}. */
    static final double[][] PARTIALS = {
        {1.00, 1.00, 0.55},
        {2.00, 0.45, 0.35},
        {2.76, 0.28, 0.25},
        {5.40, 0.10, 0.12},
    };

    public static void main(String[] args) throws IOException {
        File out = new File(args.length > 0 ? args[0] : "reminder_chime.wav");
        int n = (int) (RATE * LENGTH);
        double[] mix = new double[n];
        for (double[] note : NOTES) {
            int start = (int) (note[1] * RATE);
            for (int i = start; i < n; i++) {
                double t = (i - start) / (double) RATE;
                double attack = Math.min(1.0, t / 0.004); // 4 ms: sin chasquido al empezar
                double v = 0;
                for (double[] p : PARTIALS) v += p[1] * Math.exp(-t / p[2]) * Math.sin(2 * Math.PI * note[0] * p[0] * t);
                mix[i] += note[2] * attack * v;
            }
        }
        // Un eco corto y suave da cuerpo al sonido
        double[] echoed = mix.clone();
        int delay = (int) (0.14 * RATE);
        for (int i = delay; i < n; i++) echoed[i] += 0.22 * mix[i - delay];
        double peak = 0;
        for (double v : echoed) peak = Math.max(peak, Math.abs(v));
        int fade = (int) (0.08 * RATE);
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(pcm);
        for (int i = 0; i < n; i++) {
            double gain = 0.8 / peak * (i > n - fade ? (n - i) / (double) fade : 1.0);
            short s = (short) Math.round(echoed[i] * gain * 32767);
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
