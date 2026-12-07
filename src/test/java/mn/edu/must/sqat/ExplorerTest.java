package mn.edu.must.sqat;

import mn.edu.must.sqat.GumballMachine.State;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Мини bounded model checker.
 *
 * 4 event, гүн 0..5, эхлэлийн бохь 0, 1, 3. Итератив гүнзгийрүүлэлтээр
 * (depth 0, 1, 2, ...) хайж, хамгийн богино сөрөг жишээг эхлээд олно.
 * Бүх дарааллыг шалгаж дууссаны дараа зөрчлийн тоог assert хийнэ.
 */
class ExplorerTest {

    private static final int MAX_DEPTH = 5;
    private static final int[] INITIAL_GUMBALLS = {0, 1, 3};

    private enum Event {
        INSERT_COIN("insertCoin") {
            @Override void apply(GumballMachine m) { m.insertCoin(); }
        },
        EJECT_COIN("ejectCoin") {
            @Override void apply(GumballMachine m) { m.ejectCoin(); }
        },
        TURN_CRANK("turnCrank") {
            @Override void apply(GumballMachine m) { m.turnCrank(); }
        },
        REFILL_2("refill(2)") {
            @Override void apply(GumballMachine m) { m.refill(2); }
        };

        private final String label;

        Event(String label) {
            this.label = label;
        }

        abstract void apply(GumballMachine m);

        String label() {
            return label;
        }
    }

    private static final Event[] EVENTS = Event.values();

    private record Counterexample(int initialGumballs, int depth,
                                  int[] eventIndexes, List<String> brokenInvariants) {
    }

    @Test
    void allShortSequencesPreserveInvariants() {
        long checked = 0;
        long nonEmpty = 0;
        long violations = 0;
        Counterexample shortest = null;

        System.out.println("=== Mini bounded model checker (iterative deepening) ===");
        System.out.println("Events: insertCoin, ejectCoin, turnCrank, refill(2)");
        System.out.println("Initial gumballs: [0, 1, 3], max depth: " + MAX_DEPTH);

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            long depthChecked = 0;
            long depthViolations = 0;
            int sequencesAtDepth = power(EVENTS.length, depth);

            for (int initial : INITIAL_GUMBALLS) {
                for (int code = 0; code < sequencesAtDepth; code++) {
                    int[] sequence = decode(code, depth);
                    GumballMachine machine = new GumballMachine(initial);
                    for (int eventIndex : sequence) {
                        EVENTS[eventIndex].apply(machine);
                    }

                    checked++;
                    depthChecked++;
                    if (depth > 0) {
                        nonEmpty++;
                    }

                    List<String> broken = checkInvariants(machine);
                    if (!broken.isEmpty()) {
                        violations++;
                        depthViolations++;
                        if (shortest == null) {
                            shortest = new Counterexample(initial, depth,
                                    sequence.clone(), List.copyOf(broken));
                        }
                    }
                }
            }

            System.out.printf("depth %d: %d executions, %d violating sequences%n",
                    depth, depthChecked, depthViolations);
        }

        System.out.println("------------------------------------------------------");
        System.out.printf("TOTAL checked executions: %d%n", checked);
        System.out.printf("Non-empty sequences: %d%n", nonEmpty);
        System.out.printf("TOTAL violating sequences: %d%n", violations);

        if (shortest != null) {
            System.out.printf("SHORTEST COUNTEREXAMPLE: initial gumballs=%d, depth=%d%n",
                    shortest.initialGumballs(), shortest.depth());
            System.out.println("  sequence: " + formatSequence(shortest.eventIndexes()));
            System.out.println("  violated: " + String.join("; ", shortest.brokenInvariants()));
        } else {
            System.out.println("SHORTEST COUNTEREXAMPLE: none");
        }
        System.out.println("------------------------------------------------------");

        assertEquals(0L, violations,
                "Invariant violations found. Shortest counterexample: " +
                        (shortest == null ? "none" : formatSequence(shortest.eventIndexes())));
    }

    private static int power(int base, int exponent) {
        int result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= base;
        }
        return result;
    }

    /** code-г 4-тын тооллын системээр задалж event индексүүд гаргана. */
    private static int[] decode(int code, int depth) {
        int[] sequence = new int[depth];
        for (int i = 0; i < depth; i++) {
            sequence[i] = code % EVENTS.length;
            code /= EVENTS.length;
        }
        return sequence;
    }

    private static String formatSequence(int[] sequence) {
        if (sequence.length == 0) {
            return "(empty)";
        }
        List<String> labels = new ArrayList<>();
        for (int index : sequence) {
            labels.add(EVENTS[index].label());
        }
        return String.join(" -> ", labels);
    }

    private static List<String> checkInvariants(GumballMachine m) {
        List<String> broken = new ArrayList<>();

        // I1: gumballs >= 0
        if (m.getGumballs() < 0) {
            broken.add("I1 (gumballs >= 0): gumballs=" + m.getGumballs());
        }

        // I2: state == SOLD_OUT <=> gumballs == 0
        boolean soldOut = m.getState() == State.SOLD_OUT;
        boolean zeroGumballs = m.getGumballs() == 0;
        if (soldOut != zeroGumballs) {
            broken.add("I2 (SOLD_OUT <=> gumballs==0): state=" + m.getState()
                    + ", gumballs=" + m.getGumballs());
        }

        // I3: hasCoin == true <=> state == READY
        boolean ready = m.getState() == State.READY;
        if (m.hasCoin() != ready) {
            broken.add("I3 (hasCoin <=> READY): hasCoin=" + m.hasCoin()
                    + ", state=" + m.getState());
        }

        return broken;
    }
}
