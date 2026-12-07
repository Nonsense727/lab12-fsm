package mn.edu.must.sqat;

import mn.edu.must.sqat.GumballMachine.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Шилжилтийн 100% хамралттай тестүүд.
 * Хүснэгтийн мөр бүрд яг нэг тест тохирно.
 */
class GumballMachineTest {

    // ---------- Эхлэлийн 2 шилжилт ----------

    @Test
    void testInitialIdle() {
        GumballMachine m = new GumballMachine(3);

        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void testInitialSoldOut() {
        GumballMachine m = new GumballMachine(0);

        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    // ---------- IDLE төлөв (4 шилжилт) ----------

    @Test
    void testIdleInsertCoinGoesReady() {
        GumballMachine m = new GumballMachine(3);

        assertTrue(m.insertCoin());
        assertEquals(State.READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void testIdleEjectCoinIgnored() {
        GumballMachine m = new GumballMachine(3);

        assertFalse(m.ejectCoin());
        assertEquals(State.IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void testIdleTurnCrankIgnored() {
        GumballMachine m = new GumballMachine(3);

        assertFalse(m.turnCrank());
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void testIdleRefillAddsGumballs() {
        GumballMachine m = new GumballMachine(1);

        assertTrue(m.refill(2));
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertFalse(m.hasCoin());
    }

    // ---------- READY төлөв (5 шилжилт) ----------

    @Test
    void testReadyInsertCoinIgnored() {
        GumballMachine m = new GumballMachine(3);
        m.insertCoin();

        assertFalse(m.insertCoin());
        assertEquals(State.READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void testReadyEjectCoinReturnsToIdle() {
        GumballMachine m = new GumballMachine(3);
        m.insertCoin();

        assertTrue(m.ejectCoin());
        assertEquals(State.IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void testReadyTurnCrankWithGumballsLeftGoesIdle() {
        GumballMachine m = new GumballMachine(3);
        m.insertCoin();

        assertTrue(m.turnCrank());
        assertEquals(State.IDLE, m.getState());
        assertEquals(2, m.getGumballs());
        assertEquals(1, m.getDispensed());
        assertFalse(m.hasCoin());
    }

    @Test
    void testReadyTurnCrankLastGumballSoldOut() {
        GumballMachine m = new GumballMachine(1);
        m.insertCoin();

        assertTrue(m.turnCrank());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    void testRegressionLastGumballClearsCoin() {
        // Checker-ийн сөрөг жишээ: эхлэлийн бохь 1, insertCoin -> turnCrank
        GumballMachine m = new GumballMachine(1);
        assertTrue(m.insertCoin());
        assertTrue(m.turnCrank());

        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(1, m.getDispensed());
        assertFalse(m.hasCoin(), "I3: hasCoin зөвхөн READY үед true байх ёстой");
    }

    @Test
    void testReadyRefillStaysReady() {
        GumballMachine m = new GumballMachine(1);
        m.insertCoin();

        assertTrue(m.refill(2));
        assertEquals(State.READY, m.getState());
        assertEquals(3, m.getGumballs());
        assertTrue(m.hasCoin());
    }

    // ---------- SOLD_OUT төлөв (4 шилжилт) ----------

    @Test
    void testSoldOutInsertCoinIgnored() {
        GumballMachine m = new GumballMachine(0);

        assertFalse(m.insertCoin());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin());
    }

    @Test
    void testSoldOutEjectCoinIgnored() {
        GumballMachine m = new GumballMachine(0);

        assertFalse(m.ejectCoin());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
    }

    @Test
    void testSoldOutTurnCrankIgnored() {
        GumballMachine m = new GumballMachine(0);

        assertFalse(m.turnCrank());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void testSoldOutRefillGoesIdle() {
        GumballMachine m = new GumballMachine(0);

        assertTrue(m.refill(2));
        assertEquals(State.IDLE, m.getState());
        assertEquals(2, m.getGumballs());
        assertFalse(m.hasCoin());
    }

    // ---------- Guard=false салбар (шилжилтийн тоонд орохгүй) ----------

    @Test
    void testRefillNonPositiveIgnored() {
        GumballMachine m = new GumballMachine(2);

        assertFalse(m.refill(0));
        assertFalse(m.refill(-5));
        assertEquals(State.IDLE, m.getState());
        assertEquals(2, m.getGumballs());
    }
}
