/*
 * #%L
 * Netarchivesuite - archive - test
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
package dk.netarkivet.archive.bitarchive;

import dk.netarkivet.common.distribute.arcrepository.BatchStatus;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.batch.ARCBatchFilter;
import dk.netarkivet.common.utils.batch.FileBatchJob;
import dk.netarkivet.testutils.FileAsserts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import static dk.netarkivet.testutils.CollectionUtils.list;
import static org.junit.jupiter.api.Assertions.*;

/**
 * This class tests the bitarchive's batch() method.
 */
@SuppressWarnings({"serial"})
public class BitarchiveTesterBatch extends BitarchiveTestCase {
    static final File ORIGINALS_DIR = new File(new File(TestInfo.DATA_DIR, "batch"), "originals");
    private static List<String> arcFiles = list("Upload3.ARC", "fyensdk.arc", "Upload1.ARC", "Upload2.ARC");
    private static int ARCHIVE_SIZE = arcFiles.size();

    protected File getOriginalsDir() {
        return ORIGINALS_DIR;
    }

    /**
     * At start of test, set up an archive we can run against.
     */
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        File fileDir = new File(TestInfo.WORKING_DIR, "filedir");
        fileDir.mkdirs();
        for (String filename : arcFiles) {
            FileUtils.copyFile(new File(getOriginalsDir(), filename), new File(fileDir, filename));
        }
    }

    /**
     * At end of test, remove any files we managed to upload.
     */
    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Test null arguments.
     */
    @Test
    public void testBatchNoCode() {
        try {
            archive.batch(TestInfo.baAppId, null);
            fail("Null batch process should raise ArgumentNotValid");
        } catch (ArgumentNotValid e) {
            // Correct case
        }
    }

    /**
     * Test that exceptions thrown in the batch program are thrown back to the caller.
     */
    @Test
    public void testBatchExceptionInBatch() {
        // reinitialize bitarchive
        Bitarchive.getInstance().close();
        archive = Bitarchive.getInstance();
        BatchStatus status = archive.batch(TestInfo.baAppId, new FileBatchJob() {
            public void initialize(OutputStream os) {
            }

            public boolean processFile(File f, OutputStream os) {
                throw new IOFailure("Testing IO throws");
            }

            public void finish(OutputStream os) {
            }
        });
        assertEquals(4, status.getNoOfFilesProcessed(), "Status should show all files processed");
        assertEquals(4, status.getFilesFailed().size(), "Status should show all files failed");
    }

    /**
     * Test that the batch code actually runs, that it enters each of the initialize() and finish() methods, and that
     * process() is called at least once.
     */
    @Test
    public void testBatchCodeRuns() {
        // reinitialize bitarchive
        Bitarchive.getInstance().close();
        archive = Bitarchive.getInstance();
        TestFileBatchJob job = new TestFileBatchJob();
        BatchStatus lbs = archive.batch(TestInfo.baAppId, job);
        assertTrue(job.initialized, "initialize() should been called on job");
        assertEquals( arcFiles.size(), job.processedFileList.size(),"some calls should have been made to process()");
        assertTrue(job.finished, "finish() should have been called on job");
        lbs.getResultFile().copyTo(TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Started> in output", "Started", TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Processed> in output", "Processed", TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Finished> in output", "Finished", TestInfo.BATCH_OUTPUT_FILE);
    }

    /**
     * Test that the batch code writes its expected output
     */
    @Test
    public void testBatchCodeOutput() {
        // reinitialize bitarchive
        Bitarchive.getInstance().close();
        archive = Bitarchive.getInstance();
        FileBatchJob job = new TestFileBatchJob();
        BatchStatus lbs = archive.batch(TestInfo.baAppId, job);
        lbs.getResultFile().copyTo(TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Started> in output", "Started", TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Processed> in output", "Processed", TestInfo.BATCH_OUTPUT_FILE);
        FileAsserts.assertFileContains("Did not log <Finished> in output", "Finished", TestInfo.BATCH_OUTPUT_FILE);
    }

    /**
     * Test that the batch code runs once for each entry. Both for multiple entries in a file and in several files.
     */
    @Test
    public void testBatchCodeRunsAll() {
        // reinitialize bitarchive
        Bitarchive.getInstance().close();
        archive = Bitarchive.getInstance();
        TestFileBatchJob job = new TestFileBatchJob();
        archive.batch(TestInfo.baAppId, job);
        assertEquals( ARCHIVE_SIZE, job.processedFileList.size(),"Number of processed files is incorrect");
    }

    /**
     * Test that filters work in BatchJobs.
     */
    @Test
    public void testBatchCodeFiltersWork() {
        // reinitialize bitarchive
        Bitarchive.getInstance().close();
        archive = Bitarchive.getInstance();
        TestFileBatchJob job = new TestFileBatchJob();
        assertBatchJobProcessesCorrectly("No filter", job, "fyensdk.arc", "Upload1.ARC", "Upload2.ARC", "Upload3.ARC");

        job = new TestFileBatchJob();
        job.processOnlyFileNamed("Upload2.ARC");
        assertBatchJobProcessesCorrectly("Single file", job, "Upload2.ARC");

        job = new TestFileBatchJob();
        job.processOnlyFilesNamed(list("Upload2.ARC", "fyensdk.arc"));
        assertBatchJobProcessesCorrectly("File list", job, "Upload2.ARC", "fyensdk.arc");

        job = new TestFileBatchJob();
        job.processOnlyFileNamed("Upload....");
        assertBatchJobProcessesCorrectly("Quotable regexp", job);

        job = new TestFileBatchJob();
        job.processOnlyFilesMatching("Upload..ARC");
        assertBatchJobProcessesCorrectly("Regexp with dot", job, "Upload2.ARC", "Upload3.ARC", "Upload1.ARC");

        job = new TestFileBatchJob();
        job.processOnlyFilesMatching(".*.ARC");
        assertBatchJobProcessesCorrectly("Starry regexp", job, "Upload2.ARC", "Upload3.ARC", "Upload1.ARC");

        job = new TestFileBatchJob();
        job.processOnlyFilesMatching("(Upload2|fyensdk).(arc|ARC)");
        assertBatchJobProcessesCorrectly("Quotable regexp", job, "Upload2.ARC", "fyensdk.arc");

        job = new TestFileBatchJob();
        job.processOnlyFilesMatching(list("Upload[23].ARC", "fy.*rc"));
        assertBatchJobProcessesCorrectly("Multiple regexps", job, "fyensdk.arc", "Upload2.ARC", "Upload3.ARC");

        job = new TestFileBatchJob();
        job.processOnlyFilesMatching(list("Upload[23].ARC", ".*3.ARC"));
        assertBatchJobProcessesCorrectly("Multiple regexps with overlap", job, "Upload2.ARC", "Upload3.ARC");

    }


    /**
     * Method that checks, if a BatchJob have processed the correct files, and the correct number of files.
     */
    private BatchStatus assertBatchJobProcessesCorrectly(String message, TestFileBatchJob job, String... files) {
        BatchStatus lbs = archive.batch(TestInfo.baAppId, job);
        for (String file : files) {
            assertTrue(job.processedFileList.contains(file),
                    message + ": Should have processed file " + file + " but only had " + job.processedFileList);
        }
        assertEquals(files.length,
                job.processedFileList.size(),message + ": Should have processed exactly " + files.length + " files");
        return lbs;
    }

    /**
     * Subclass of FileBatchJob used locally for test purposes.
     */
    class TestFileBatchJob extends FileBatchJob {
        public List<String> processedFileList = new ArrayList<String>();
        boolean initialized;
        boolean finished;

        public ARCBatchFilter getFilter() {
            return ARCBatchFilter.NO_FILTER;
        }

        public void initialize(OutputStream os) {
            initialized = true;
            try {
                os.write("Started batch job\n".getBytes());
            } catch (IOException e) {
                throw new IOFailure("Cannot write to OutputStream ", e);
            }
        }

        public boolean processFile(File file, OutputStream os) {
            processedFileList.add(file.getName());
            try {
                os.write(("Processed file " + file.getName()).getBytes());
            } catch (IOException e) {
                throw new IOFailure("Cannot write to OutputStream ", e);
            }
            return true;
        }

        public void finish(OutputStream os) {
            finished = true;
            try {
                os.write("Batch Job Finished".getBytes());
            } catch (IOException e) {
                throw new IOFailure("Cannot write to OutputStream ", e);
            }
        }
    }
}
