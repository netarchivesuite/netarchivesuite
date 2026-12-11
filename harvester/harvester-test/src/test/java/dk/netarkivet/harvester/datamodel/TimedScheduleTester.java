/*
 * #%L
 * Netarchivesuite - harvester - test
 * %%
 * Copyright (C) 2005 - 2018 The Royal Danish Library,
 *             the National Library of France and the Austrian National Library.
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, either version 2.1 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 *
 * You should have received a copy of the GNU General Lesser Public
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */
package dk.netarkivet.harvester.datamodel;

/**
 * Tests a timed schedule
 */

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import org.junit.jupiter.api.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import static org.junit.jupiter.api.Assertions.*;

public class TimedScheduleTester {

    /**
     * Test that a schedule with a null startDate starts running immediately
     */
    @Test
    public void testNullStartDate() {
        // Run a job on the 1st of January every year from 2001 to 2005.
        Calendar cal = new GregorianCalendar(2001, Calendar.JANUARY, 1, 9, 30);
        Calendar cal2 = new GregorianCalendar(2005, Calendar.JULY, 23, 9, 30);
        Schedule sched = Schedule.getInstance(null, cal2.getTime(), new MonthlyFrequency(12), "Tilykke", "med");
        int totalCount = 0;
        Date first = sched.getFirstEvent(cal.getTime());
        assertNotNull(first, "Should have non-null first time");
        if (first != null) {
            totalCount++;
        }
        for (int i = 0; i < 10; i++) {
            Date next = sched.getNextEvent(cal.getTime(), 0);
            cal.add(Calendar.MONTH, 12);
            if (next != null) {
                totalCount++;
            }
        }
        assertEquals(5, totalCount, "Should have scheduled 5 times");
    }

    /**
     * test that a never-ending schedule (endDate==null) in fact never ends
     */
    @Test
    public void testNeverEndingSchedule() {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Schedule sched = Schedule.getInstance(cal.getTime(), null, new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        Date first = sched.getFirstEvent(cal.getTime());
        assertNotNull(first, "First date should not be null");
        for (int i = 0; i < 10; i++) {
            cal.add(Calendar.MONTH, 12);
            Date next = sched.getNextEvent(cal.getTime(), 0);
            assertNotNull(next, "Next date should never be null");
        }
    }

    /**
     * Given a timed schedule that should run yearly and end just before the fourth event, test that we get the expected
     * three events
     *
     * @throws Exception
     */
    @Test
    public void testGetNextEvent1() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Calendar cal2 = new GregorianCalendar(1943, Calendar.APRIL, 9, 9, 29);
        Schedule sched = Schedule.getInstance(cal.getTime(), cal2.getTime(), new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date next = sched.getNextEvent(cal.getTime(), 1);
        cal.add(Calendar.MONTH, 12);
        assertEquals(cal.getTime(), next, "Second event must happen next year.");
        next = sched.getNextEvent(cal.getTime(), 2);
        cal.add(Calendar.MONTH, 12);
        assertEquals(cal.getTime(), next, "Third event must happen year after.");
        next = sched.getNextEvent(cal.getTime(), 3);
        assertNull(next, "Fourth event should not happen.");
    }

    /**
     * Given a timed schedule that should run yearly at noon and end just before the fourth event, test that we get the
     * expected three events
     *
     * @throws Exception
     */
    @Test
    public void testGetNextEvent2() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Calendar cal2 = new GregorianCalendar(1943, Calendar.APRIL, 9, 11, 59);
        Schedule sched = Schedule.getInstance(cal.getTime(), cal2.getTime(), new MonthlyFrequency(12, 9, 12, 0),
                "Full flag", "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date next = sched.getNextEvent(cal.getTime(), 1);
        cal.set(Calendar.HOUR, 12);
        cal.set(Calendar.MINUTE, 00);
        cal.add(Calendar.MONTH, 12);
        assertEquals(cal.getTime(), next, "Second event must happen next year.");
        next = sched.getNextEvent(cal.getTime(), 2);
        cal.add(Calendar.MONTH, 12);
        assertEquals(cal.getTime(), next, "Third event must happen year after.");
        next = sched.getNextEvent(cal.getTime(), 3);
        assertNull(next, "Fourth event should not happen.");
    }

    /**
     * Test of invalid arguments
     *
     * @throws Exception
     */
    @Test
    public void testExceptions() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Calendar cal2 = new GregorianCalendar(1943, Calendar.APRIL, 9, 9, 29);
        Schedule sched = Schedule.getInstance(cal.getTime(), cal2.getTime(), new MonthlyFrequency(12, 9, 12, 0),
                "Full flag", "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        try {
            sched.getNextEvent(cal2.getTime(), -1);
            fail("Expected argument not valid on negative argument");
        } catch (ArgumentNotValid e) {
            // Expected
        }
    }
}
