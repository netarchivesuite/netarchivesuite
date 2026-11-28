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

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-tests for the Schedule class.
 */
public class ScheduleTester extends DataModelTestCase {

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    @Tag("SlowTest")
    @Test
    public void testValidityOfArguments() {
        try {
            Date startDate = new Date(System.currentTimeMillis());
            new TimedSchedule(startDate, null, TestInfo.FREQUENCY, null, "");
            fail("Null not valid schedule name");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            Date startDate = new Date(System.currentTimeMillis());
            new TimedSchedule(startDate, null, null, TestInfo.DEFAULT_SCHEDULE_NAME, "");
            fail("Null not valid schedule name");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            Date startDate = new Date(System.currentTimeMillis());
            new TimedSchedule(startDate, null, TestInfo.FREQUENCY, "", "");
            fail("Empty string not a valid schedule name");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            Date startDate = new Date(System.currentTimeMillis());
            new TimedSchedule(startDate, null, TestInfo.FREQUENCY, TestInfo.DEFAULT_SCHEDULE_NAME, null);
            fail("Empty string not a valid schedule name");
        } catch (ArgumentNotValid e) {
            // expected
        }

        Schedule sched = Schedule.getInstance(null, null, new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        try {
            sched.getFirstEvent(null);
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    /**
     * Test the first event happens at the given time if the given time is given as the first possible.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent1() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Schedule sched = Schedule.getInstance(cal.getTime(), null, new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date first = sched.getFirstEvent(cal.getTime());
        assertEquals(cal.getTime(), first, "First event must happen immediately.");
    }

    /**
     * Test the first event happens at first time matching frequency requirements if the given time is given as the
     * first possible.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent2() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Schedule sched = Schedule.getInstance(cal.getTime(), null, new MonthlyFrequency(12, 9, 12, 0), "Full flag",
                "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date first = sched.getFirstEvent(cal.getTime());
        cal.set(Calendar.HOUR, 12);
        cal.set(Calendar.MINUTE, 00);
        assertEquals(cal.getTime(), first, "First event must happen at noon.");
    }

    /**
     * Tests that first event happens now if no first time is given.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent3() throws Exception {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MILLISECOND, 0);
        Schedule sched = Schedule.getInstance(null, null, new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        assertTrue(sched instanceof TimedSchedule, "Schedule should be timed");
        Date first = sched.getFirstEvent(cal.getTime());
        assertEquals(cal.getTime(), first, "First event must happen immediately.");
    }

    /**
     * Tests that first event happens at first possible time allowed by frequency requirements if no first time is
     * given.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent4() throws Exception {
        Schedule sched = Schedule.getInstance(null, null, new MonthlyFrequency(12, 9, 12, 0), "Full flag",
                "In rememberance of the German occupation");
        assertTrue(sched instanceof TimedSchedule, "Schedule should be timed");
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MONTH, Calendar.MAY);
        cal.set(Calendar.DAY_OF_MONTH, 10);
        cal.set(Calendar.HOUR_OF_DAY, 10);
        cal.set(Calendar.MINUTE, 37);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date first = sched.getFirstEvent(cal.getTime());
        cal.set(Calendar.MONTH, Calendar.JUNE);
        cal.set(Calendar.DAY_OF_MONTH, 9);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        assertEquals(cal.getTime(), first, "First event must happen at noon.");
    }

    /**
     * Tests that first event happens at given first time if now is before then.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent5() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Calendar cal2 = new GregorianCalendar(1943, Calendar.APRIL, 9, 9, 29);
        Calendar cal3 = new GregorianCalendar(1935, Calendar.APRIL, 9, 9, 29);
        Schedule sched = Schedule.getInstance(cal.getTime(), cal2.getTime(), new MonthlyFrequency(12), "Half flag",
                "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date first = sched.getFirstEvent(cal3.getTime());
        assertEquals(cal.getTime(), first, "First event must happen at correct time.");
    }

    /**
     * Tests that first event happens at given first time if now is before then but at time allowed by frequency
     * requirements.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetFirstEvent6() throws Exception {
        Calendar cal = new GregorianCalendar(1940, Calendar.APRIL, 9, 9, 30);
        Calendar cal2 = new GregorianCalendar(1943, Calendar.APRIL, 9, 9, 29);
        Calendar cal3 = new GregorianCalendar(1935, Calendar.APRIL, 9, 9, 29);
        Schedule sched = Schedule.getInstance(cal.getTime(), cal2.getTime(), new MonthlyFrequency(12, 9, 12, 0),
                "Full flag", "In rememberance of the German occupation");
        assertInstanceOf(TimedSchedule.class, sched, "Schedule should be timed");
        Date first = sched.getFirstEvent(cal3.getTime());
        cal.set(Calendar.HOUR_OF_DAY, 12);
        cal.set(Calendar.MINUTE, 00);
        assertEquals(cal.getTime(), first, "First event must happen at noon.");
    }

    @Tag("SlowTest")
    @Test
    public void testEquals() {
        // Three identical schedules:
        Schedule sch = TestInfo.getDefaultSchedule();
        Schedule sch_2 = TestInfo.getDefaultSchedule();
        Schedule sch_3 = TestInfo.getDefaultSchedule();

        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+1"));
        cal.setTimeInMillis(0);
        cal.set(2005, Calendar.APRIL, 1, 0, 0, 0);
        Date startDate = new Date(cal.getTime().getTime());
        cal.set(2007, Calendar.FEBRUARY, 1, 0, 0, 0);
        Date endDate = new Date(cal.getTime().getTime());

        // A different schedule:
        Schedule sch_4 = new TimedSchedule(startDate, endDate, new HourlyFrequency(1), "NonDefaultSchedule", "");

        // reflexive: for any non-null reference value x, x.equals(x) should return true.
        assertTrue(sch.equals(sch), "Schedule.equals() is not reflexive");

        // symmetric: for any non-null reference values x and y, x.equals(y) should return true if and only if
        // y.equals(x) returns true.
        if (sch.equals(sch_2)) {
            assertTrue(sch_2.equals(sch), "Schedule.equals() is not symmetric");
            assertFalse(sch.equals(sch_4), "Schedule.equals() is not symmetric");
        } else {
            fail("Symmetry: Schedule sch does not equal Schedule sch_2");
        }

        // transitive: for any non-null reference values x, y, and z, if x.equals(y) returns true and y.equals(z)
        // returns true, then x.equals(z) should return true.
        if (sch.equals(sch_2) && sch_2.equals(sch_3)) {
            assertTrue(sch.equals(sch_3), "Schedule.equals() is not transitive");
        } else {
            fail("Transitivity failure...");
        }

        // consistent: for any non-null reference values x and y, multiple invocations of x.equals(y) consistently
        // return true or consistently return false, provided no information used in equals comparisons on the objects
        // is modified.
        for (int i = 0; i < 10; i++) {
            assertTrue(sch.equals(sch_2), "Schedule.equals() is not consistent");
            assertFalse(sch.equals(sch_4), "Schedule.equals() is not consistent");
        }

        // null-property:
        assertFalse(sch.equals(null), "Schedule.equals() does not satisfy null-rule");
    }

    @Tag("SlowTest")
    @Test
    public void testHashCode() {

        // Two identical schedules:
        Schedule sch = TestInfo.getDefaultSchedule();
        Schedule sch_2 = TestInfo.getDefaultSchedule();

        // Equality property:
        if (sch.equals(sch_2)) {
            assertTrue(sch.hashCode() == sch_2.hashCode(), "Equal schedules do not have identical hashcodes");
        } else {
            fail("The two schedules are not equal");
        }

        // Consistency:
        for (int i = 0; i < 10; i++) {
            if (i > 0) {
                int prevHashCode = sch.hashCode();
                assertTrue(prevHashCode == sch.hashCode(), "Schedule.hashCode() is not consistent");
            }
        }
    }

}
