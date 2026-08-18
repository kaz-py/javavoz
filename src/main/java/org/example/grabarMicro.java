package org.example;

import javax.sound.sampled.*;
import javax.xml.crypto.Data;

import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;

public class grabarMicro {
    private Model model;
    private Recognizer recognizer;
    private TargetDataLine microphone;
    private volatile boolean escuchando = false;

    private Consumer<String> onTextoReconocido;
    private Runnable onApagadoDetectado;

    public grabarMicro(String rutaModelo) throws IOException {
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        this.model = new Model(rutaModelo);
        this.recognizer = new Recognizer(model, 16000f);
    }

    public void setOnTextoReconocido(Consumer<String> onTextoReconocido) {
        this.onTextoReconocido = onTextoReconocido;
    }
    public void setOnApagadoDetectado(Runnable listener) {
        this.onApagadoDetectado = listener;
    }
    public  void iniciarEscucha() throws Exception {
        escuchando = true;
        try{

            AudioFormat format = new AudioFormat(16000.0f, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            microphone = (TargetDataLine) AudioSystem.getLine(info);
            microphone.open(format);
            microphone.start();

            byte[] buffer = new byte[4096];

            while (escuchando){
                int bytesLeidos = microphone.read(buffer,0, buffer.length);

                if (bytesLeidos > 0){

                    if (recognizer.acceptWaveForm(buffer,bytesLeidos)) {
                        String resultadoJson = recognizer.getResult();

                        if (procesarTexto(resultadoJson)) {
                            break;

                        } else {
                            String parcialJson = recognizer.getPartialResult();
                            if (procesarTexto(parcialJson)) {
                                break;
                            }
                        }
                    }
                }
            }
        } catch (LineUnavailableException e) {
             e.printStackTrace();
        } finally {
            detenerYLiberar();
        }
    }

    private boolean procesarTexto(String json){
        if (json == null || json.isEmpty()) {
            return false;
        }

        String textoLimpio = json.toLowerCase();

        if (onTextoReconocido != null) {
            onTextoReconocido.accept(json);
        }

        if (textoLimpio.contains("apagar")) {
            if (onApagadoDetectado != null) {
                escuchando = false;
                onApagadoDetectado.run();
            }
            return true;
        }
        return false;
    }

    public void detenerYLiberar(){
        escuchando = false;

        if (microphone != null) {
            microphone.stop();
            microphone.close();
        }

        if (recognizer != null){
            recognizer.close();
        }

        if (model != null){
            model.close();
        }
    }

}