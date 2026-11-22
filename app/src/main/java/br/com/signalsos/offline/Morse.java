package br.com.signalsos.offline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Timing for the continuous SOS distress signal. */
public final class Morse {
    public static final int SOS_UNIT_MS = 240;
    public static final int SOS_REPETITIONS = 3;
    private static final String SOS = "...---...";

    public static final class Pulse {
        public final boolean on;
        public final int durationMs;

        public Pulse(boolean on, int durationMs) {
            this.on = on;
            this.durationMs = durationMs;
        }
    }

    private Morse() {}

    public static List<Pulse> sos(int unitMs, int repetitions) {
        if (unitMs < 100 || unitMs > 1000 || repetitions < 1 || repetitions > 30) {
            throw new IllegalArgumentException("Intervalo ou número de repetições inválido");
        }

        List<Pulse> pulses = new ArrayList<>();
        for (int cycle = 0; cycle < repetitions; cycle++) {
            if (cycle > 0) {
                pulses.add(new Pulse(false, 7 * unitMs));
            }
            for (int i = 0; i < SOS.length(); i++) {
                if (i > 0) {
                    pulses.add(new Pulse(false, unitMs));
                }
                int signalUnits = SOS.charAt(i) == '.' ? 1 : 3;
                pulses.add(new Pulse(true, signalUnits * unitMs));
            }
        }
        return Collections.unmodifiableList(pulses);
    }
}
