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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import dk.netarkivet.common.exceptions.ArgumentNotValid;

/**
 * Tests of the JobStatus class. Currently, only the static method getLocalizedString is tested here.
 */
public class JobStatusTester {

    /**
     * Test getLocalizedString.
     */
    @Test
    public void testGetLocalizedString() {
        Locale en = new Locale("en");
        assertEquals("New", JobStatus.NEW.getLocalizedString(en));
        assertEquals("Done", JobStatus.DONE.getLocalizedString(en));
        assertEquals("Submitted", JobStatus.SUBMITTED.getLocalizedString(en));
        assertEquals("Started", JobStatus.STARTED.getLocalizedString(en));
        assertEquals("Failed", JobStatus.FAILED.getLocalizedString(en));
        assertEquals("Resubmitted", JobStatus.RESUBMITTED.getLocalizedString(en));
        assertEquals("Failed (Rejected for Resubmission)", JobStatus.FAILED_REJECTED.getLocalizedString(en));
    }

    @Test
    public void testLegalChange() {
        JobStatus status = JobStatus.FAILED_REJECTED;
        assertTrue(status.legalChange(JobStatus.FAILED),
                "Should be legal to change JobStatus from FAILED_REJECTED " + "back to FAILED");
    }

    @Test
    public void testFromOrdinal() {
        assertEquals(JobStatus.NEW, JobStatus.fromOrdinal(0));
        assertEquals(JobStatus.SUBMITTED, JobStatus.fromOrdinal(1));
        assertEquals(JobStatus.STARTED, JobStatus.fromOrdinal(2));
        assertEquals(JobStatus.DONE, JobStatus.fromOrdinal(3));
        assertEquals(JobStatus.FAILED, JobStatus.fromOrdinal(4));
        assertEquals(JobStatus.RESUBMITTED, JobStatus.fromOrdinal(5));
        assertEquals(JobStatus.FAILED_REJECTED, JobStatus.fromOrdinal(6));
        try {
            JobStatus.fromOrdinal(7);
            fail("Should throw ArgumentNotValid on invalid status, but didn't");
        } catch (ArgumentNotValid e) {
            // Expected
        }
    }

}
