/*
 * #%L
 * Netarchivesuite - common - test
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
package dk.netarkivet.common.utils.arc;

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.batch.ARCBatchFilter;
import dk.netarkivet.common.utils.batch.FileBatchJob;
import dk.netarkivet.testutils.TestFileUtils;
import org.archive.io.arc.ARCRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class ARCBatchJob.
 */
@SuppressWarnings({"serial"})
public class ARCBatchJobTester {
    // Reference to test files:
    private static final File ARC_DIR = new File("tests/dk/netarkivet/common/utils/arc/data/working/");
    private static final File ORIGINALS = new File("tests/dk/netarkivet/common/utils/arc/data/input/");
    private static final File ARC_FILE = new File(ARC_DIR, "fyensdk.arc");
    private static final File ARC_GZ_FILE = new File(ARC_DIR, "NetarchiveSuite-netarkivet.arc.gz");
    private static final File NON_EXISTENT_FILE = new File(ARC_DIR, "no_such_file.arc");

    // Feature of the last record of fyensdk.arc:
    private static final String LAST_URL = "http://www.fyens.dk/picturecache"
            + "/imageseries/getpicture.php?Width=100&pictureid=400";
    private static final int TOTAL_RECORDS = 190;
    private static final int RECORDS_PROCESSED_BEFORE_EXCEPTION = 180;
    // Method call counters:
    private int processed;
    // Member for remembering which ShareableRecord was last processed:
    private String lastSeenURL;
    // For instigating Exceptions:
    private Exception testException = new Exception("Test-Exception");

    /**
     * Utility method for printing Exception arrays on System.out.
     *
     * @param es The Exception array to be printed.
     */
    private void printExceptions(Exception[] es) {
        if (es.length > 0) {
            System.out.println();
        }
        for (int i = 0; i < es.length; i++) {
            es[i].printStackTrace();
        }
    }

    /**
     * @see setUp()
     */
    @BeforeEach
    public void setUp() throws Exception {
        FileUtils.removeRecursively(ARC_DIR);
        TestFileUtils.copyDirectoryNonCVS(ORIGINALS, ARC_DIR);
        processed = 0;
        // testFile = new File(ARC_DIR + ARC_FILE_NAME);
        // arcgzFile = new File(ARC_DIR + ARC_GZ_FILE_NAME);
    }

    /**
     * Tests ordinary, non-failing execution of a batch job.
     */
    @Test
    public void testOrdinaryRun() {
        TestARCBatchJob job = new TestARCBatchJob();
        job.processFile(ARC_FILE, new ByteArrayOutputStream());
        Exception[] es = job.getExceptionArray();
        printExceptions(es);
        assertEquals(TOTAL_RECORDS, processed, "Should have processed 190 entries in normal run");
        assertEquals(0, es.length, "Should not have seen any exceptions in normal run");
    }

    /**
     * Verify that the given ShareableARCRecord contains the right record.
     */
    @Test
    public void testContent() {
        TestARCBatchJob job = new TestARCBatchJob();
        job.processFile(ARC_FILE, new ByteArrayOutputStream());
        assertEquals(LAST_URL, lastSeenURL, "Should get the expected record last");
    }

    /**
     * Verifies that thrown Exceptions in process get collected TODO Check more error conditions -- the exception
     * handling is tricky!
     */
    @Test
    public void testOneJob_ExceptionInProcess() {
        ARCBatchJob job = new TestARCBatchJob() {
            public void processRecord(ARCRecord record, OutputStream os) {
                super.processRecord(record, new ByteArrayOutputStream());
                if (!((processed - 1) < RECORDS_PROCESSED_BEFORE_EXCEPTION)) {
                    throw new ArgumentNotValid("testOneJob_ExceptionInProcess");
                }
            }
        };
        job.processFile(ARC_FILE, new ByteArrayOutputStream());
        Exception[] es = job.getExceptionArray();
        assertEquals(TOTAL_RECORDS, processed, "Should have gotten through all records");
        final int numExceptions = TOTAL_RECORDS - RECORDS_PROCESSED_BEFORE_EXCEPTION;
        if (numExceptions != es.length) {
            printExceptions(es);
        }
        assertEquals(numExceptions, es.length, "Exceptions list should have one entry per failing record");
        for (int i = 0; i < numExceptions; i++) {
            assertInstanceOf(ArgumentNotValid.class, es[i], "Exception should be of type ArgumentNotValid");
        }
    }

    /**
     * Verifies that all possible filters are respected.
     */
    @Test
    public void testFiltering() {
        /*
         * We do not need to verify that BatchFilter.NO_FILTER is respected, as this is done in testBatchARCFiles().
         */
        ARCBatchJob job = new TestARCBatchJob() {
            public ARCBatchFilter getFilter() {
                return ARCBatchFilter.EXCLUDE_FILE_HEADERS;
            }
        };
        job.processFile(ARC_FILE, new ByteArrayOutputStream());
        Exception[] es = job.getExceptionArray();
        printExceptions(es);
        assertEquals(TOTAL_RECORDS - 1, processed, "Should have processed all but one records");
        assertEquals(0, es.length, "Filtered batch should not throw any exceptions");
    }

    @Test
    public void testSequentialRuns() {
        testOrdinaryRun();
        processed = 0;
        testOrdinaryRun();
    }

    /**
     * Verify that ARCBatchJob objects can be serialized and deserialized without harm.
     */
    @Test
    public void testSerializability() {
        // Take two jobs: one for study and one for reference.
        SerializableARCBatchJob job1 = new SerializableARCBatchJob();
        SerializableARCBatchJob job2 = new SerializableARCBatchJob();

        // Work on both jobs ordinarily:
        job1.initialize(new ByteArrayOutputStream());
        job2.initialize(new ByteArrayOutputStream());
        doStuff(job1);
        doStuff(job2);
        // Now serialize and deserialize the studied job (but NOT the reference):
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ObjectOutputStream ous = new ObjectOutputStream(baos);
            ous.writeObject(job1);
            ous.close();
            baos.close();
            ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()));
            job1 = (SerializableARCBatchJob) ois.readObject();
        } catch (IOException e) {
            fail(e.toString());
        } catch (ClassNotFoundException e) {
            fail(e.toString());
        }

        // Then, work on both jobs again (finishing them properly):
        doStuff(job1);
        doStuff(job2);
        job1.finish(new ByteArrayOutputStream());
        job2.finish(new ByteArrayOutputStream());
        // Finally, compare their visible states:
        List<FileBatchJob.ExceptionOccurrence> state1 = job1.getExceptions();
        List<FileBatchJob.ExceptionOccurrence> state2 = job2.getExceptions();

        assertEquals(state1.size(),
                state2.size(), "The two jobs should have the same number of " + "registered exceptions.");
        for (int i = 0; i < state1.size(); i++) {
            assertEquals(state1.get(i).toString(), state2.get(i).toString(), "Found differing registered exceptions: " + state1.get(i).toString()
                    + state2.get(i).toString());
        }
    }

    /**
     * Makes the given job process a few null records and handle an Exception.
     *
     * @param job the given job
     */
    private void doStuff(SerializableARCBatchJob job) {
        job.processRecord(null, new ByteArrayOutputStream());
        job.handleException(testException, new File("aFile"), 0L);
        job.processRecord(null, new ByteArrayOutputStream());
    }


    /**
     * Test failure mode when file does not exist.
     */
    @Test
    public void testNonExistentFile() {
        TestARCBatchJob job = new TestARCBatchJob();
        boolean success = job.processFile(NON_EXISTENT_FILE, new ByteArrayOutputStream());
        assertEquals(1, job.getExceptionArray().length, "Should record exactly one exception");
        assertFalse(success, "Should fail on missing file");
    }

    private static class SerializableARCBatchJob extends ARCBatchJob {
        /**
         * @return A filter that allows all records.
         * @see ARCBatchJob#getFilter()
         */
        public ARCBatchFilter getFilter() {
            return ARCBatchFilter.NO_FILTER;
        }

        /**
         * Does nothing.
         */
        public void initialize(OutputStream os) {
        }

        /**
         * Does nothing.
         */
        public void finish(OutputStream os) {
        }

        /**
         * Does nothing.
         */
        public void processRecord(ARCRecord record, OutputStream os) {
        }

        public void handleException(Exception e, File arcfile, long index) {
            super.handleException(e, arcfile, index);
        }

        public Exception[] getExceptionArray() {
            return super.getExceptionArray();
        }
    }

    /**
     * A very simple ARCBatchJob that simply counts relevant method calls in the parents class's designated fields. It
     * also exposes ARCBatchJob's internal list of Exceptions.
     */
    private class TestARCBatchJob extends ARCBatchJob {
        /**
         * @return A filter that allows all records.
         * @see ARCBatchJob#getFilter()
         */
        public ARCBatchFilter getFilter() {
            return ARCBatchFilter.NO_FILTER;
        }

        /**
         * Does nothing.
         */
        public void initialize(OutputStream os) {
        }

        /**
         * Does nothing.
         */
        public void finish(OutputStream os) {
        }

        /**
         * Increases the processed counter by 1 and records the record URL.
         */
        public void processRecord(ARCRecord record, OutputStream os) {
            processed++;
            lastSeenURL = record.getMetaData().getUrl();

        }

        public Exception[] getExceptionArray() {
            return super.getExceptionArray();
        }

    }
}
