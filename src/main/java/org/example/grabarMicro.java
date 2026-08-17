package org.example;

import javax.sound.sampled.*;
import org.vosk.Model;
import org.vosk.Recognizer;

public class grabarMicro {
    public static void main(String[] args) throws Exception {
        // iniciamos el formato del micro
        AudioFormat formato = new AudioFormat(16000f, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, formato);

        // verificamos si soporta la linea de audio
        if (!AudioSystem.isLineSupported(info)) {
            System.out.println("Formato no soportado por el mixer default.");
            return;
        }

        // detectamos el target y iniciamos el microfono
        TargetDataLine linea = (TargetDataLine) AudioSystem.getLine(info);
        linea.open(formato);
        linea.start();
        //esperamos
        Thread.sleep(500);

        // cargamos el modelo de reconocimiento
        Model model = new Model("vosk-model-es-0.42");
        Recognizer recognizer = new Recognizer(model, 16000f);

        //damos la indicacion y guardamos el audio en una lista de bytes
        System.out.println("Habla ahora (grabando 10 segundos)...");
        byte[] chunk = new byte[4096];
        long finEn = System.currentTimeMillis() + 10000;

        //leemos cada linea de los chunks y lo agregamos al reconocimiento si hay algun dato
        while (System.currentTimeMillis() < finEn) {
            int leidos = linea.read(chunk, 0, chunk.length);
            if (leidos > 0) recognizer.acceptWaveForm(chunk, leidos);
        }

        // paramos el micro
        linea.stop();
        linea.close();

        // escribimos el texto reconocido
        System.out.println("Texto reconocido:");
        System.out.println(recognizer.getFinalResult());

        recognizer.close();
        model.close();
    }
}