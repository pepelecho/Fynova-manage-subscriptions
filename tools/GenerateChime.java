/*
 * Genera el tono de los avisos de Fynova (app/src/main/res/raw/reminder_chime.wav): un pitido electrónico breve,
 * suave y ascendente, como el de confirmación de un terminal de pago moderno.
 *
 * Obra original del proyecto, sin muestras ni sonidos de terceros: síntesis pura con senoidales. Dedicada al dominio
 * público con CC0 1.0 (https://creativecommons.org/publicdomain/zero/1.0/): se puede usar, modificar y redistribuir
 * sin condiciones.
 *
 * Características: 260 ms, un solo tono que sube de 659 Hz (mi) a 880 Hz (la) con un deslizamiento suave, inicio sin golpe
 * (30 ms), caída gradual, un poco de segundo armónico para dar calidez, sin reverberación ni frecuencias agudas, y a
 * un volumen bastante inferior al de un pitido de notificación corriente.
 *
 * Uso (desde la raíz del repositorio, con cualquier JDK 11+):
 *   java tools/GenerateChime.java app/src/main/res/raw/reminder_chime.wav
 * Para otro sonido basta con cambiar las constantes de abajo y volver a ejecutarlo.
 */
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class GenerateChime {
    static final int RATE = 44100;
    static final double LENGTH = 0.26;      // segundos
    static final double START_HZ = 659.25;  // mi5
    static final double END_HZ = 880.00;    // la5
    static final double GLIDE = 0.14;       // el deslizamiento ocupa los primeros 140 ms
    static final double ATTACK = 0.030;     // entrada suave
    static final double RELEASE = 0.110;    // caída gradual
    static final double PEAK = 0.32;        // volumen máximo (1.0 = máximo digital): discreto a propósito
    static final double HARMONIC2 = 0.16;   // calidez; el tercer armónico apenas suma
    static final double HARMONIC3 = 0.04;

    public static void main(String[] args) throws IOException {
        File out = new File(args.length > 0 ? args[0] : "reminder_chime.wav");
        int n = (int) (RATE * LENGTH);
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(pcm);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            // Frecuencia: sube con una curva suave (coseno elevado) y se queda en la nota final
            double g = Math.min(1.0, t / GLIDE);
            double ease = 0.5 - 0.5 * Math.cos(Math.PI * g);
            double hz = START_HZ + (END_HZ - START_HZ) * ease;
            phase += 2 * Math.PI * hz / RATE;
            double tone = Math.sin(phase) + HARMONIC2 * Math.sin(2 * phase) + HARMONIC3 * Math.sin(3 * phase);
            // Envolvente: entrada y salida en coseno elevado (sin golpes ni chasquidos)
            double env = 1.0;
            if (t < ATTACK) env = 0.5 - 0.5 * Math.cos(Math.PI * t / ATTACK);
            else if (t > LENGTH - RELEASE) env = 0.5 - 0.5 * Math.cos(Math.PI * (LENGTH - t) / RELEASE);
            double norm = 1.0 + HARMONIC2 + HARMONIC3;
            short s = (short) Math.round(PEAK * env * tone / norm * 32767);
            data.writeByte(s & 0xFF);
            data.writeByte((s >> 8) & 0xFF);
        }
        byte[] bytes = pcm.toByteArray();
        try (DataOutputStream w = new DataOutputStream(new FileOutputStream(out))) {
            w.writeBytes("RIFF"); le32(w, 36 + bytes.length); w.writeBytes("WAVE");
            w.writeBytes("fmt "); le32(w, 16); le16(w, 1); le16(w, 1); le32(w, RATE); le32(w, RATE * 2); le16(w, 2); le16(w, 16);
            w.writeBytes("data"); le32(w, bytes.length); w.write(bytes);
        }
        System.out.println(out + ": " + bytes.length / 1024 + " KB, " + (int) (LENGTH * 1000) + " ms");
    }

    static void le16(DataOutputStream w, int v) throws IOException { w.writeByte(v & 0xFF); w.writeByte((v >> 8) & 0xFF); }
    static void le32(DataOutputStream w, int v) throws IOException { le16(w, v & 0xFFFF); le16(w, (v >> 16) & 0xFFFF); }
}
