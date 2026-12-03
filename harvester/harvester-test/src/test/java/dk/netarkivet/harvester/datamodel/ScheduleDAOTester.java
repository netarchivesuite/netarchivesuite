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
import dk.netarkivet.common.exceptions.PermissionDenied;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ScheduleDAOTester extends DataModelTestCase {
    /**
     * Reset the DAO instance
     */
    public static void resetDAO() {
        ScheduleDAO.reset();
    }

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Verify that the standard usage works: Get an instance of a ScheduleDAO create a new schedule and retrieve the
     * stored data from it
     *
     * @param schedule A schedule to test.
     */
    public void doTestNormalUsage(final Schedule schedule) {
        ScheduleDAO scheduledao = ScheduleDAO.getInstance();
        assertNotNull(scheduledao, "Expected valid jobDAO");
        scheduledao.create(schedule);

        // now verify that it is possible to retrieve stored information
        ScheduleDAO newscheduledao = ScheduleDAO.getInstance();
        Schedule readschedule = newscheduledao.read(schedule.getName());
        assertNotNull(readschedule, "Previously stored schedule expected");
        assertEquals(schedule.getName(), readschedule.getName(), "Read data must match stored data");
        assertEquals(schedule.getComments(), readschedule.getComments(), "Read data must match stored data");
        assertEquals(schedule.getStartDate(), readschedule.getStartDate(), "Read data must match stored data");
        if (schedule instanceof RepeatingSchedule) {
            assertInstanceOf(RepeatingSchedule.class, readschedule, "Read schedule must be repeating: " + readschedule);
            assertEquals(((RepeatingSchedule) schedule).getRepeats(),
                    ((RepeatingSchedule) readschedule).getRepeats(), "Number of repeats must be the same");
        } else {
            assertInstanceOf(TimedSchedule.class, readschedule, "Read schedule must be timed: " + readschedule);
            assertEquals(((TimedSchedule) schedule).getEndDate(),
                    ((TimedSchedule) readschedule).getEndDate(), "Read data must match stored data");
        }
        assertEquals(schedule.getFrequency(), readschedule.getFrequency(), "Read data must match stored data");
    }

    /**
     * Test an hourly schedule.
     */
    @Tag("SlowTest")
    @Test
    public void testNormalUsageHourly() {
        doTestNormalUsage(TestInfo.TESTSCHEDULE_HOURLY);
    }

    /**
     * Test a daily schedule.
     */
    @Tag("SlowTest")
    @Test
    public void testNormalUsageDaily() {
        doTestNormalUsage(TestInfo.TESTSCHEDULE_DAILY);
    }

    /**
     * Test a weekly schedule.
     */
    @Tag("SlowTest")
    @Test
    public void testNormalUsageWeekly() {
        doTestNormalUsage(TestInfo.TESTSCHEDULE_WEEKLY);
    }

    /**
     * Test a monthly schedule.
     */
    @Tag("SlowTest")
    @Test
    public void testNormalUsageMonthly() {
        doTestNormalUsage(TestInfo.TESTSCHEDULE_MONTHLY);
    }

    /**
     * Test schedule with minute-based frequency
     */
    @Tag("SlowTest")
    @Test
    public void testNormalUsageMinutes() {
        doTestNormalUsage(TestInfo.TESTSCHEDULE_MINUTES);
    }

    /**
     * Verify that basic exceptions works: Get an instance of a ScheduleDAO create a null schedule and retrieve null
     * data from it
     */
    @Tag("SlowTest")
    @Test
    public void testBasicArgumentExceptions() {
        ScheduleDAO scheduledao = ScheduleDAO.getInstance();
        /** verify that create with null throws an exception */
        try {
            scheduledao.create(null);
            fail("null is not an allowed argument to create.");
        } catch (ArgumentNotValid e) {
            // expected
        }

        /** verify that create with null throws an exception */
        try {
            Schedule sch = TestInfo.getDefaultSchedule();
            scheduledao.create(sch);
            fail("Not allowed to create multiple schedules with identical names.");
        } catch (PermissionDenied e) {
            // expected
        }

        /** verify that read with null throws an exception */
        try {
            scheduledao.read(null);
            fail("null is not an allowed argument to read.");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    /**
     * Test retrieval of all schedules DEFAULTSCHEDULE is already there in the schedules list. add one
     * HERE_AND_NOW_SCHEDULE schedule more and retrieve and count all schedules
     */
    @Tag("SlowTest")
    @Test
    public void testGetAllSchedules() {
        ScheduleDAO scheduledao = ScheduleDAO.getInstance();

        // Retrieve all schedules and count schedules already present = 2

        int original_count = 0;
        Iterator<Schedule> original_slw = scheduledao.getAllSchedules();
        List<Schedule> original_schedules = new ArrayList<Schedule>();
        while (original_slw.hasNext()) {
            original_schedules.add(original_slw.next());
            ++original_count;
        }

        // Add one more new schedule
        scheduledao.create(TestInfo.HERE_AND_NOW_SCHEDULE);

        int count = 0;
        Iterator<Schedule> slw = scheduledao.getAllSchedules();
        List<Schedule> schedules = new ArrayList<Schedule>();
        while (slw.hasNext()) {
            schedules.add(slw.next());
            ++count;
        }
        // not the most stringent test but probably sufficient
        int added_schedules = count - original_count;
        assertEquals(1, added_schedules, "1 schedule added, 1 schedule expected, but got " + schedules);
    }

    /**
     * Check that updating an entry that has already been modified results in an IOFailure
     */
    @Tag("SlowTest")
    @Test
    public void testOptimisticLocking() {
        // create the schedule
        Schedule schedule = TestInfo.TESTSCHEDULE_HOURLY;
        ScheduleDAO scheduledao = ScheduleDAO.getInstance();
        assertNotNull(scheduledao, "Expected valid jobDAO");
        scheduledao.create(schedule);

        // retrieve two instances of the schedule
        Schedule readschedule1 = scheduledao.read(schedule.getName());
        Schedule readschedule2 = scheduledao.read(schedule.getName());

        // Updating the first schedule should succeed and increment the
        // edition number, even though no changes were made to the schedule
        scheduledao.update(readschedule1);

        try {
            scheduledao.update(readschedule2);
            fail("The edition of readschedule expired when readschedule1 was updated");
        } catch (PermissionDenied e) {
            // expected
        }

    }

    @Tag("SlowTest")
    @Test
    public void testGetDefaultScheduleName() {
        ScheduleDAO scheduledao = ScheduleDAO.getInstance();
        String defaultSchedule = scheduledao.getDefaultScheduleName();
        boolean existsOne = scheduledao.existsDefaultSchedule();
        boolean existsTwo = (defaultSchedule.isEmpty() ? false : scheduledao.exists(defaultSchedule));
        assertEquals(existsOne, existsTwo);
    }

}
