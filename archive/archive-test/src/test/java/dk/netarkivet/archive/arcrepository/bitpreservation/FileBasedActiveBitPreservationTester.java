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
package dk.netarkivet.archive.arcrepository.bitpreservation;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.archive.arcrepositoryadmin.AdminData;
import dk.netarkivet.archive.arcrepositoryadmin.UpdateableAdminData;
import dk.netarkivet.archive.bitarchive.BitarchiveAdmin;
import dk.netarkivet.archive.bitarchive.distribute.BatchMessage;
import dk.netarkivet.archive.bitarchive.distribute.BatchReplyMessage;
import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.distribute.*;
import dk.netarkivet.common.distribute.arcrepository.*;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.exceptions.NotImplementedException;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.KeyValuePair;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.batch.BatchLocalFiles;
import dk.netarkivet.common.utils.batch.ChecksumJob;
import dk.netarkivet.common.utils.batch.FileBatchJob;
import dk.netarkivet.common.utils.batch.FileListJob;
import dk.netarkivet.testutils.LogbackRecorder;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.preconfigured.MockupJMS;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.archive.io.arc.ARCReaderFactory;
import org.archive.io.arc.ARCRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jms.Message;
import javax.jms.MessageListener;
import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test for the class FileBasedActiveBitPreservation.
 */
@SuppressWarnings({"unused", "deprecation"})
public class FileBasedActiveBitPreservationTester {

    private static final Replica ONE = Replica.getReplicaFromId(TestInfo.REPLICA_ID_ONE);
    private static final Replica TWO = Replica.getReplicaFromId(TestInfo.REPLICA_ID_TWO);
    private static final Replica THREE = Replica.getReplicaFromId("THREE");
    private final Logger log = LoggerFactory.getLogger(FileBasedActiveBitPreservationTester.class);
    FileBasedActiveBitPreservation abp;
    private UseTestRemoteFile rf = new UseTestRemoteFile();
    private ReloadSettings rs = new ReloadSettings();
    private MockupJMS mj = new MockupJMS();
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);

    @BeforeEach
    public void setUp() throws Exception {
        rs.setUp();
        Channels.reset();
        mtf.setUp();
        mj.setUp();
        rf.setUp();

        Settings.set(CommonSettings.ARC_REPOSITORY_CLIENT, MockupArcRepositoryClient.class.getName());
        Settings.set(ArchiveSettings.DIRS_ARCREPOSITORY_ADMIN, TestInfo.WORKING_DIR.getAbsolutePath());
        Settings.set(ArchiveSettings.DIR_ARCREPOSITORY_BITPRESERVATION, TestInfo.WORKING_DIR.getAbsolutePath());
    }

    @AfterEach
    public void tearDown() throws Exception {
        // Make sure admin data instance is closed.
        UpdateableAdminData.getInstance().close();

        // Make sure the ArcRepositoryClient is closed.
        ArcRepositoryClientFactory.getPreservationInstance().close();

        // Close the ActiveBitPreservation if it was instantiated.
        if (abp != null) {
            abp.close();
        }

        MockupArcRepositoryClient.instance = null;

        rf.tearDown();
        mtf.tearDown();
        mj.tearDown();
        rs.tearDown();
    }


    /**
     * Tests the normal behaviour of findMissingFiles.
     *
     * @throws IOException
     */
    @Test
    public void testFindMissingFiles() throws IOException {
        File dir = new File(TestInfo.WORKING_DIR, "referenceFiles");

        /* Set it up so fileListJob will return expected results. */
        File listingDir = new File(new File(dir, "filelistOutput"), "unsorted.txt");
        MockupArcRepositoryClient.getInstance().overrideBatch = new BatchStatus("AP1", Collections.<File>emptySet(), 5,
                RemoteFileFactory.getMovefileInstance(listingDir), new ArrayList<FileBatchJob.ExceptionOccurrence>(0));
        Replica replicaOne = Replica.getReplicaFromId("ONE");

        // Run method.
        FileBasedActiveBitPreservation abp = FileBasedActiveBitPreservation.getInstance();
        abp.findMissingFiles(replicaOne);

        // Clean up
        MockupArcRepositoryClient.getInstance().overrideBatch = null;

        // Check that missing-files file exists and has correct content
        File missing = WorkFiles.getFile(replicaOne, WorkFiles.MISSING_FILES_BA);
        String[] expectedContent = {"g.arc", "h.arc"};
        String[] actualContent = FileUtils.readFile(missing).split("\n");
        for (int i = 0; i < actualContent.length; i++) {
            actualContent[i] = actualContent[i].trim();
        }
        Arrays.sort(expectedContent);
        Arrays.sort(actualContent);
        // Compare sorted arrays
        assertTrue(Arrays.equals(expectedContent, actualContent), "Missing files list should be as expected." + "\nExpected " + Arrays.toString(expectedContent)
                + " but was " + Arrays.toString(actualContent));
        abp.close();
    }

    /**
     * Tests that the correct setup is done when running a checksum batch job and that the checksum batch job generates
     * the expected output.
     * <p>
     * Tests requirements of Assignment 3.1.2
     *
     * @throws FileNotFoundException
     * @throws IOException
     */
    @Test
    public void testRunChecksumJob() throws FileNotFoundException, IOException, NoSuchMethodException,
            InvocationTargetException, IllegalAccessException {
        Method runChecksumJob = ReflectUtils.getPrivateMethod(FileBasedActiveBitPreservation.class, "runChecksumJob",
                Replica.class);

        FileBasedActiveBitPreservation acp = FileBasedActiveBitPreservation.getInstance();

        // Test valid parameters:
        try {
            runChecksumJob.invoke(acp, (Replica) null);
            fail("Argument 'replica' must not be null");
        } catch (InvocationTargetException e) {
            assertEquals(ArgumentNotValid.class, e.getCause().getClass(), "Should have thrown ANV");
            // expected
        }

        Replica replica = Replica.getReplicaFromId(TestInfo.REPLICA_ID_ONE);
        runChecksumJob.invoke(acp, replica);

        File unsortedOutput = WorkFiles.getFile(replica, WorkFiles.CHECKSUMS_ON_BA);
        assertTrue(unsortedOutput.exists(), "No output file generated for unsorted output");

        /*
         * No longer automatically sorting when not needed File sortedOutput = new File(outputSubDir,
         * Constants.SORTED_OUTPUT_FILE); assertTrue("No output file generated for sorted output",
         * sortedOutput.exists());
         */

        assertEquals(0, TestRemoteFile
                .remainingFiles().size(), "Unsorted output file should have been deleted from FTP " + "server");

        /*
         * assertEquals("The two files containing unsorted output" + " and sorted output do not have the same size",
         * unsortedOutput.length(), sortedOutput.length());
         *
         * FileInputStream fis = new FileInputStream(sortedOutput); BufferedReader in = new BufferedReader(new
         * InputStreamReader(fis)); String line = null; String prevArcFileName = null; while ((line = in.readLine()) !=
         * null) { String arcFileName = line.substring(0, line.indexOf(Constants.STRING_FILENAME_SEPARATOR)); if
         * (prevArcFileName != null) { assertTrue("Batch output is not sorted (lexicographically) " +
         * "according to ARC file name", arcFileName.compareTo(prevArcFileName) > 0); } prevArcFileName = arcFileName; }
         * in.close(); fis.close();
         */

        // ChecksumJobTester tests that the correct MD5 checksums are generated.
        acp.close();
    }


    /**
     * Test for bug #462: Should be able to run checksum jobs in either place.
     */
    @Test
    public void testRunChecksumJobElsewhere() throws NoSuchFieldException, IllegalAccessException,
            NoSuchMethodException, InvocationTargetException {
        Method runChecksumJob = ReflectUtils.getPrivateMethod(FileBasedActiveBitPreservation.class, "runChecksumJob",
                Replica.class);

        final FileBasedActiveBitPreservation abp = FileBasedActiveBitPreservation.getInstance();
        // Make a dummy archive repository client that just drops the name
        // into an array.
        final String[] replica = new String[1];
        MockupArcRepositoryClient.instance = new MockupArcRepositoryClient() {
            @Override
            public BatchStatus batch(FileBatchJob job, String replicaId, String... args) {
                replica[0] = replicaId;
                File file = new File(new File(TestInfo.WORKING_DIR, "checksums"), "unsorted.txt");
                file.getParentFile().mkdirs();
                try {
                    new FileWriter(file).close();
                } catch (IOException e) {
                    throw new IOFailure("Can't make empty file " + file, e);
                }
                return new BatchStatus(replicaId, new HashSet<File>(), 0,
                        new TestRemoteFile(file, false, false, false), job.getExceptions());
            }

            public void close() {
                MockupArcRepositoryClient.instance = null;
            }
        };
        // Try to run "checksumjobs" on both allowable locations
        runChecksumJob.invoke(abp, Replica.getReplicaFromId("ONE"));

        assertEquals("ONE", replica[0], "Checksum job should have run on ONE");
        runChecksumJob.invoke(abp, Replica.getReplicaFromId("TWO"));
        assertEquals("TWO", replica[0], "Checksum job should have run on TWO");
        abp.close();
    }

    /**
     * Test normal behaviour of runFileListJob():
     * <p>
     * It should pick normal or reference dir. It should generate the correct files. It should restrict itself to
     * specified files. It should check the number of lines. It should remove the temporary file.
     * <p>
     * Note that we don't need to test if the expected files are found, as the file scanning is done in submethods, but
     * it comes automatically when we check for restriction.
     *
     * @throws IOException
     */
    @Test
    public void testRunFileListJob() throws IOException, NoSuchMethodException, InvocationTargetException,
            IllegalAccessException {
        Method runFilelistJob = ReflectUtils.getPrivateMethod(FileBasedActiveBitPreservation.class, "runFileListJob",
                Replica.class);

        FileBasedActiveBitPreservation abp = FileBasedActiveBitPreservation.getInstance();

        // Check normal run
        final String replicaId = TestInfo.REPLICA_ID_TWO;
        Replica replica = Replica.getReplicaFromId(replicaId);
        // final String otherLocationName = TestInfo.OTHER_LOCATION_NAME;
        // Location otherLocation = Location.get(otherLocationName);
        runFilelistJob.invoke(abp, replica);
        File normalOutputFile = WorkFiles.getFile(replica, WorkFiles.FILES_ON_BA);
        File referenceOutputFile = WorkFiles.getFile(replica, WorkFiles.FILES_ON_REFERENCE_BA);
        assertTrue(normalOutputFile.exists(), "Output should exist");
        assertFalse(referenceOutputFile.exists(), "Reference output should not exist");
        normalOutputFile.delete();

        // Check that wrong counts are caught
        File unsortedFile = new File(TestInfo.WORKING_DIR, "test_file_list_output/filelistOutput/unsorted.txt");
        // requires Java 8
        //MockupArcRepositoryClient.getInstance().overrideBatch = new BatchStatus("AP1", Collections.<File>emptyList(),
        //        17, RemoteFileFactory.getMovefileInstance(unsortedFile), new ArrayList<>(0));
        MockupArcRepositoryClient.getInstance().overrideBatch = new BatchStatus("AP1", Collections.<File>emptyList(),
                17, RemoteFileFactory.getMovefileInstance(unsortedFile), new ArrayList(0));
        runFilelistJob.invoke(abp, replica);

        abp.close();
    }

    /**
     * testGetBitarchiveChecksum().
     *
     * @throws Exception
     */
    @Test
    public void testGetBitarchiveChecksum() throws Exception {
        LogbackRecorder lr = LogbackRecorder.startRecorder();
        AdminData.getUpdateableInstance().addEntry("foobar", null, "md5-1");
        AdminData.getUpdateableInstance().addEntry("barfu", null, "klaf");
        final Map<Replica, String> results = new HashMap<Replica, String>();
        // Test standard case
        MockupArcRepositoryClient.instance = new MockupArcRepositoryClient() {
            public BatchStatus batch(FileBatchJob job, String replicaId) {
                if (job.getClass().equals(ChecksumJob.class)) {

                    if (results.containsKey(Replica.getReplicaFromId(replicaId))) {
                        return new BatchStatus("AP1", Collections.<File>emptyList(), 1, new StringRemoteFile(
                                results.get(Replica.getReplicaFromId(replicaId))),
                                new ArrayList<FileBatchJob.ExceptionOccurrence>(0));
                    } else {
                        return new BatchStatus("AP1", Collections.<File>emptyList(), 0, null,
                                new ArrayList<FileBatchJob.ExceptionOccurrence>(0));
                    }
                } else {
                    return super.batch(job, replicaId);
                }
            }

            public String getChecksum(String replicaId, String filename) {
                if (results.containsKey(Replica.getReplicaFromId(replicaId))) {
                    try {
                        String res = results.get(Replica.getReplicaFromId(replicaId));
                        KeyValuePair<String, String> kvp = ChecksumJob.parseLine(res);
                        if (kvp.getKey().equals(filename)) {
                            return kvp.getValue();
                        }
                        log.warn("Found unexpected file '" + kvp.getKey() + "' while asking replica '"
                                + Replica.getReplicaFromId(replicaId) + "' for file '" + filename + "'");
                    } catch (ArgumentNotValid e) {
                        log.warn("Unexpected error '" + e + "' while asking " + "replica '"
                                + Replica.getReplicaFromId(replicaId) + "' for file '" + filename + "'");
                    }
                }
                return null;
            }
        };
        results.put(ONE, "foobar##md5-1");
        results.put(TWO, "foobar##md5-2");
        results.put(THREE, "foobar##md5-3");
        FilePreservationState fps = (FilePreservationState) FileBasedActiveBitPreservation.getInstance()
                .getPreservationState("foobar");
        assertFalse(fps.getReplicaChecksum(ONE) == null, "Should have received result non-null result for ONE");
        assertEquals(1, fps.getReplicaChecksum(ONE).size(), "Should have expected size for ONE");
        assertEquals("md5-1", fps.getReplicaChecksum(ONE).get(0), "Should have expected value for ONE");

        assertFalse(fps.getReplicaChecksum(TWO) == null, "Should have received result non-null result for TWO");
        assertEquals(1, fps.getReplicaChecksum(TWO).size(), "Should have expected size for TWO");
        assertEquals("md5-2", fps.getReplicaChecksum(TWO).get(0), "Should have expected value for TWO");

        assertFalse(fps.getReplicaChecksum(THREE) == null, "Should have received result non-null result for THREE");
        assertEquals(1, fps.getReplicaChecksum(THREE).size(), "Should have expected size for THREE");
        assertEquals("md5-3", fps.getReplicaChecksum(THREE).get(0), "Should have expected value for THREE");

        // Test fewer checksums
        results.clear();
        results.put(ONE, " ");

        fps = (FilePreservationState) FileBasedActiveBitPreservation.getInstance().getPreservationState("foobar");

        assertFalse(fps.getReplicaChecksum(ONE) == null, "Should have received result non-null result for ONE");
        assertEquals(0, fps.getReplicaChecksum(ONE).size(), "Should have expected size for ONE");
        assertEquals(0, fps.getReplicaChecksum(TWO).size(), "Should have expected size for TWO");

        /*
         * LogUtils.flushLogs(getClass().getName());
         * FileAsserts.assertFileNotContains("Should have no warning about ONE", TestInfo.LOG_FILE,
         * "while asking 'Replica ONE'"); FileAsserts.assertFileNotContains("Should have no warning about TWO",
         * TestInfo.LOG_FILE, "while asking 'Replica TWO'");
         */
        lr.assertLogNotContains("Should have no warning about ONE", "while asking 'Replica ONE'");
        lr.assertLogNotContains("Should have no warning about TWO", "while asking 'Replica TWO'");

        // Test malformed checksums
        results.clear();
        results.put(ONE, "foobar#klaf");
        results.put(TWO, "foobarf##klaff");
        fps = (FilePreservationState) FileBasedActiveBitPreservation.getInstance().getPreservationState("foobar");
        assertEquals(0, fps.getReplicaChecksum(ONE).size(), "Should have expected size for ONE");
        assertEquals(0, fps.getReplicaChecksum(TWO).size(), "Should have expected size for TWO");
        assertEquals(0, fps.getReplicaChecksum(THREE).size(), "Should have expected size for THREE");
        /*
         * LogUtils.flushLogs(getClass().getName());
         * FileAsserts.assertFileContains("Should have warning about ONE in logfile: " +
         * FileUtils.readFile(TestInfo.LOG_FILE), //Before: "while asking replica 'Replica One'",
         * "while asking replica '" + ONE + "'", TestInfo.LOG_FILE);
         * FileAsserts.assertFileContains("Should have warning about TWO in logfile: " +
         * FileUtils.readFile(TestInfo.LOG_FILE), //Before: "while asking replica 'Replica TWO'",
         * "while asking replica '" + TWO + "'", TestInfo.LOG_FILE);
         */
        // Before: "while asking replica 'Replica One'",
        lr.assertLogContains("Should have warning about ONE in log", "while asking replica '" + ONE + "'");
        // Before: "while asking replica 'Replica TWO'",
        lr.assertLogContains("Should have warning about TWO in log", "while asking replica '" + TWO + "'");

        // TODO: More funny cases
        lr.stopRecorder();
    }

    private static class DummyBatchMessageReplyServer implements MessageListener {

        JMSConnection conn = JMSConnectionFactory.getInstance();
        private byte[] encodedKey;
        private BitarchiveRecord bar;

        public DummyBatchMessageReplyServer() {
            conn.setListener(Channels.getTheRepos(), this);
        }

        public void close() {
            conn.removeListener(Channels.getTheRepos(), this);
        }

        public void onMessage(Message msg) {
            try {
                BatchMessage bMsg = (BatchMessage) JMSConnection.unpack(msg);
                BatchStatus lbs = batch(bMsg.getJob(), bMsg.getReplicaId(), null);
                conn.reply(new BatchReplyMessage(bMsg.getTo(), bMsg.getReplyTo(), bMsg.getID(), 4,
                        new ArrayList<File>(), lbs.getResultFile()));
            } catch (IOFailure e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        /**
         * The following three methods are used by the ActiveBitPreservation.
         *
         * @param job  a given FileBatchjob
         * @param file a given RemoteFile (ignored)
         * @return BatchStatus
         * @throws IOException If trouble creating temporary files and writing to this temporary files.
         */
        public BatchStatus batch(FileBatchJob job, String locationName, RemoteFile file) throws IOException {
            BatchStatus lbs = null;
            File tmpfile = File.createTempFile("DummyBatch", "");
            OutputStream os = new FileOutputStream(tmpfile);
            // The file name
            File bitarchive_dir = new File(TestInfo.WORKING_DIR, locationName);
            Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, bitarchive_dir.getAbsolutePath());
            BitarchiveAdmin admin = BitarchiveAdmin.getInstance();
            BatchLocalFiles localBatchRunner = new BatchLocalFiles(admin.getFiles());
            localBatchRunner.run(job, os);
            os.close();
            RemoteFile resultFile = RemoteFileFactory.getInstance(tmpfile, true, false, true);
            if (false) {
                File artificialFailure = new File(bitarchive_dir, TestInfo.REFERENCE_FILES[0]);
                List<File> l = new ArrayList<File>();
                l.add(artificialFailure);
                lbs = new BatchStatus(bitarchive_dir.getName(), l, job.getNoOfFilesProcessed(), null, null);
            } else {

                lbs = new BatchStatus(bitarchive_dir.getName(), job.getFilesFailed(), job.getNoOfFilesProcessed(),
                        resultFile, null);
            }
            return lbs;
        }
    }

    public static class MockupArcRepositoryClient implements ArcRepositoryClient {
        private static MockupArcRepositoryClient instance;
        private BitarchiveRecord overrideGet;
        private File overrideGetFile;
        private File overrideStore;
        private BatchStatus overrideBatch;
        private File overrideRemoveAndGetFile;

        public static MockupArcRepositoryClient getInstance() {
            if (instance == null) {
                instance = new MockupArcRepositoryClient();
            }
            return instance;
        }

        public void close() {
            instance = null;
        }

        public BitarchiveRecord get(String arcfile, long index) throws ArgumentNotValid {
            if (overrideGet != null) {
                return overrideGet;
            }
            File file = new File(TestInfo.GOOD_ARCHIVE_FILE_DIR, arcfile);
            try {
                if (!file.exists()) {
                    return null;
                } else {
                    return new BitarchiveRecord((ARCRecord) ARCReaderFactory.get(file).get(index), arcfile);
                }
            } catch (IOException e) {
                fail("Test failure while reading file '" + file + "'");
                return null;
            }
        }

        public void getFile(String arcfilename, Replica replica, File toFile) {
            if (overrideGetFile != null) {
                FileUtils.copyFile(overrideGetFile, toFile);
                return;
            }
            File file = new File(TestInfo.GOOD_ARCHIVE_FILE_DIR, arcfilename);
            FileUtils.copyFile(file, toFile);
        }

        public void store(File file) throws IOFailure, ArgumentNotValid {
            File f = new File(TestInfo.GOOD_ARCHIVE_FILE_DIR, file.getName());
            if (overrideStore != null) {
                FileUtils.copyFile(overrideStore, f);
                return;
            }
            FileUtils.copyFile(file, f);
        }

        public BatchStatus batch(FileBatchJob job, String locationName, String... args) {
            if (overrideBatch != null) {
                return overrideBatch;
            }
            try {
                File output = File.createTempFile("Batch", ".dat", TestInfo.WORKING_DIR);
                File[] in_files = TestInfo.GOOD_ARCHIVE_FILE_DIR.listFiles();
                FileOutputStream os = new FileOutputStream(output);
                new BatchLocalFiles(in_files).run(job, os);
                os.close();
                return new BatchStatus("BA1", Collections.<File>emptyList(), in_files.length,
                        RemoteFileFactory.getMovefileInstance(output), new ArrayList<FileBatchJob.ExceptionOccurrence>(
                        0));
            } catch (IOException e) {
                fail("IO error during test");
                return null;
            }
        }

        public void updateAdminData(String fileName, String bitarchiveId, ReplicaStoreState newval) {
            UpdateableAdminData adminData = AdminData.getUpdateableInstance();
            if (!adminData.hasEntry(fileName)) {
                adminData.addEntry(fileName, null, "xx");
            }
            adminData.setState(fileName, bitarchiveId, newval);
        }

        public void updateAdminChecksum(String filename, String checksum) {
            UpdateableAdminData adminData = AdminData.getUpdateableInstance();
            adminData.setCheckSum(filename, checksum);
        }

        public File removeAndGetFile(String fileName, String bitarchiveName, String checksum, String credentials) {
            if (overrideRemoveAndGetFile != null) {
                return overrideRemoveAndGetFile;
            }
            File output = null;
            try {
                output = File.createTempFile(fileName, ".removed", TestInfo.WORKING_DIR);
            } catch (IOException e) {
                fail("IO error during test.");
            }
            if (!credentials.equals("XX")) {
                throw new PermissionDenied("Credentials are not XX");
            }
            FileUtils.copyFile(new File(TestInfo.GOOD_ARCHIVE_FILE_DIR, fileName), output);
            return output;
        }

        public File getAllChecksums(String replicaId) {
            try {
                BatchStatus bs = batch(new ChecksumJob(), replicaId);
                File result = File.createTempFile("all", ".checksum", TestInfo.WORKING_DIR);
                bs.copyResults(result);
                return result;
            } catch (IOException e) {
                fail("Got the following error: " + e);
            }
            // This cannot happen!
            return null;
        }

        public File getAllFilenames(String replicaId) {
            try {
                BatchStatus bs = batch(new FileListJob(), replicaId);
                File result = File.createTempFile("all", ".filename", TestInfo.WORKING_DIR);
                bs.copyResults(result);
                return result;
            } catch (IOException e) {
                fail("Got the following error: " + e);
            }
            // This cannot happen!
            return null;
        }

        public File correct(String replicaId, String checksum, File file, String credentials) {
            throw new NotImplementedException("TODO: ME!");

        }

        @Override
        public String getChecksum(String replicaId, String filename) {
            throw new NotImplementedException("TODO: ME!");
        }
    }

}
