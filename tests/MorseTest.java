import static br.com.signalsos.offline.Morse.SOS_REPETITIONS;
import static br.com.signalsos.offline.Morse.SOS_UNIT_MS;

import br.com.signalsos.offline.Morse;
import java.util.ArrayList;
import java.util.List;

public class MorseTest {
    private static final int[] SIGNAL_UNITS = {1, 1, 1, 3, 3, 3, 1, 1, 1};

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkPulse(Morse.Pulse pulse, boolean on, int units) {
        check(pulse.on == on && pulse.durationMs == units * SOS_UNIT_MS,
                "Pulso ou intervalo com duração incorreta");
    }

    private static void checkInvalid(int unitMs, int repetitions) {
        try {
            Morse.sos(unitMs, repetitions);
            throw new AssertionError("Parâmetros inválidos aceitos");
        } catch (IllegalArgumentException expected) {
            // Expected for values outside the supported bounds.
        }
    }

    private static void checkPulseStartsPerSecond(List<Morse.Pulse> pulses) {
        List<Integer> starts = new ArrayList<>();
        int elapsedMs = 0;
        for (Morse.Pulse pulse : pulses) {
            if (pulse.on) {
                starts.add(elapsedMs);
            }
            elapsedMs += pulse.durationMs;
        }
        // The first and fourth starts bound the shortest window containing those pulses.
        for (int fourth = 3; fourth < starts.size(); fourth++) {
            check(starts.get(fourth) - starts.get(fourth - 3) >= 1_000,
                    "Mais de três inícios de pulso em uma janela de 1 s");
        }
    }

    public static void main(String[] args) {
        List<Morse.Pulse> pulses = Morse.sos(SOS_UNIT_MS, SOS_REPETITIONS);
        check(pulses.size() == 53, "Três ciclos sem pausa final");
        int index = 0;
        for (int cycle = 0; cycle < SOS_REPETITIONS; cycle++) {
            if (cycle > 0) {
                checkPulse(pulses.get(index++), false, 7);
            }
            for (int symbol = 0; symbol < SIGNAL_UNITS.length; symbol++) {
                if (symbol > 0) {
                    checkPulse(pulses.get(index++), false, 1);
                }
                checkPulse(pulses.get(index++), true, SIGNAL_UNITS[symbol]);
            }
        }
        check(pulses.stream().mapToInt(pulse -> pulse.durationMs).sum() == 19_920,
                "Duração nominal dos três ciclos");
        checkPulseStartsPerSecond(pulses);
        check(Morse.sos(100, 1).size() == 17, "Limites inferiores permitidos");
        check(Morse.sos(1000, 30).size() == 539, "Limites superiores permitidos");
        checkInvalid(99, 1);
        checkInvalid(1001, 1);
        checkInvalid(240, 0);
        checkInvalid(240, 31);
        System.out.println("SignalSOS Morse: cadência, duração e limites OK");
    }
}
