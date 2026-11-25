package com.jvprz.spectrobesreforged.client.feature.incubator;

import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.*;

/** Local amplitude capture. No recording, speech service or raw audio networking. */
public final class MicrophoneInput implements AutoCloseable {

    private static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    private static final DataLine.Info LINE = new DataLine.Info(TargetDataLine.class, FORMAT);

    public record Device(String id, String name) {}

    private volatile TargetDataLine line;
    private volatile boolean stopped = true,
        failed;
    private volatile int level;
    private Thread worker;

    public static List<Device> devices() {
        var result = new ArrayList<Device>();
        result.add(new Device("", ""));
        for (var info : AudioSystem.getMixerInfo()) {
            if (AudioSystem.getMixer(info).isLineSupported(LINE)) result.add(new Device(id(info), info.getName()));
        }
        return List.copyOf(result);
    }

    private static String id(Mixer.Info info) {
        return info.getName() + "|" + info.getVendor() + "|" + info.getVersion();
    }

    public int level() {
        return level;
    }

    public boolean failed() {
        return failed;
    }

    public synchronized void start() {
        if (worker != null) return;
        stopped = false;
        worker = new Thread(this::capture, "Spectrobes microphone");
        worker.setDaemon(true);
        worker.start();
    }

    private void capture() {
        TargetDataLine opened = null;
        try {
            String selected = ClientConfig.microphoneDevice();
            if (selected.isEmpty()) opened = (TargetDataLine) AudioSystem.getLine(LINE);
            else {
                for (var info : AudioSystem.getMixerInfo())
                    if (id(info).equals(selected)) {
                        opened = (TargetDataLine) AudioSystem.getMixer(info).getLine(LINE);
                        break;
                    }
                if (opened == null) throw new LineUnavailableException("Selected microphone unavailable");
            }
            opened.open(FORMAT, 3200);
            line = opened;
            if (stopped) return;
            opened.start();
            byte[] buffer = new byte[640];
            double filtered = 0;
            while (!stopped) {
                int count = opened.read(buffer, 0, buffer.length);
                double sum = 0;
                for (int i = 0; i + 1 < count; i += 2) {
                    double sample = (short) ((buffer[i] & 255) | (buffer[i + 1] << 8)) / 32768.0;
                    sum += sample * sample;
                }
                double rms = Math.sqrt(sum / Math.max(1, count / 2)) * ClientConfig.microphoneGain();
                double strength = rms < .008 ? 0 : Math.clamp(1 + (20 * Math.log10(rms / .008)) / 2.1, 1, 16);
                filtered += (strength - filtered) * (strength > filtered ? .45 : .20);
                level = (int) Math.round(filtered);
            }
        } catch (Exception unavailable) {
            if (!stopped) failed = true;
        } finally {
            if (opened != null) opened.close();
            level = 0;
        }
    }

    @Override
    public void close() {
        stopped = true;
        var current = line;
        if (current != null) current.close();
        level = 0;
    }
}
