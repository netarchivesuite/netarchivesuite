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
package dk.netarkivet.archive.arcrepository.distribute;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.archive.arcrepository.ArcRepository;
import dk.netarkivet.archive.arcrepository.bitpreservation.AdminDataMessage;
import dk.netarkivet.archive.arcrepositoryadmin.AdminData;
import dk.netarkivet.archive.bitarchive.distribute.*;
import dk.netarkivet.archive.checksum.distribute.CorrectMessage;
import dk.netarkivet.archive.checksum.distribute.GetAllChecksumsMessage;
import dk.netarkivet.archive.checksum.distribute.GetAllFilenamesMessage;
import dk.netarkivet.archive.checksum.distribute.GetChecksumMessage;
import dk.netarkivet.archive.distribute.ReplicaClient;
import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.distribute.*;
import dk.netarkivet.common.distribute.JMSConnectionTester.DummyServer;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.NotImplementedException;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.batch.ChecksumJob;
import dk.netarkivet.testutils.TestFileUtils;
import dk.netarkivet.testutils.TestMessageListener;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class ArcRepositoryServer.
 */
@SuppressWarnings({"deprecation"})
public class ArcRepositoryServerTester {
    /**
     * The test log directories for Controller and AdminData.
     */
    private static final File TEST_DIR = new File("tests/dk/netarkivet/archive/arcrepository/data/get");

    private static final File ORIGINALS_DIR = new File(TEST_DIR, "originals");

    private static final File WORKING_DIR = new File(TEST_DIR, "working");

    private static final File BITARCHIVE_DIR = new File(WORKING_DIR, "bitarchive1");

    /**
     * The test log directories for Controller and AdminData.
     */
    private static final File CLOG_DIR = new File(WORKING_DIR, "log/controller");

    private static final File ALOG_DIR = new File(WORKING_DIR, "log/admindata");
    /**
     * The files that are uploaded during the tests and that must be removed afterwards.
     */
    private static final List<String> STORABLE_FILES = Arrays.asList(new String[]{"get1.ARC", "get2.ARC"});
    /**
     *
     */
    public final File TESTLOGPROP = new File("tests/dk/netarkivet/testlog.prop");
    ReloadSettings rs = new ReloadSettings();
    UseTestRemoteFile rf = new UseTestRemoteFile();
    private File file;
    private JMSConnection con;
    private JMSConnectionTester.DummyServer dummyServer;

    @BeforeEach
    public void setUp() throws Exception {
        rs.setUp();
        rf.setUp();
        JMSConnectionMockupMQ.useJMSConnectionMockupMQ();

        FileUtils.removeRecursively(WORKING_DIR);
        assertTrue(ORIGINALS_DIR.isDirectory(), "OriginalDir doesn't exist '" + ORIGINALS_DIR.getAbsolutePath() + "'");
        TestFileUtils.copyDirectoryNonCVS(ORIGINALS_DIR, WORKING_DIR);
        FileUtils.createDir(CLOG_DIR);
        FileUtils.createDir(ALOG_DIR);

        Settings.set(ArchiveSettings.DIRS_ARCREPOSITORY_ADMIN, ALOG_DIR.getAbsolutePath());
        con = JMSConnectionFactory.getInstance();
        dummyServer = new JMSConnectionTester.DummyServer();
        con.setListener(Channels.getError(), dummyServer);
    }

    @AfterEach
    public void tearDown() throws Exception {
        AdminData.getUpdateableInstance().close();
        FileUtils.removeRecursively(WORKING_DIR);
        if (dummyServer != null) {
            con.removeListener(Channels.getError(), dummyServer);
        }
        rf.tearDown();
        rs.tearDown();
    }

    /**
     * Test visit() StoreMessage methods arguments.
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testVisitNulls() {
        ArcRepository arc = ArcRepository.getInstance();
        ArcRepositoryServer arcServ = new ArcRepositoryServer(arc);

        // Test StoreMessage
        try {
            arcServ.visit((StoreMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test RemoveAndGetFileMessage
        try {
            arcServ.visit((RemoveAndGetFileMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test AdminDataMessage
        try {
            arcServ.visit((AdminDataMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test UploadMessage
        try {
            arcServ.visit((UploadMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test BatchReplyMessage
        try {
            arcServ.visit((BatchReplyMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test BatchMessage
        try {
            arcServ.visit((BatchMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test GetMessage
        try {
            arcServ.visit((GetMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test GetFileMessage
        try {
            arcServ.visit((GetFileMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test GetAllFilenamesMessage
        try {
            arcServ.visit((GetAllFilenamesMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test GetAllChecksumsMessage
        try {
            arcServ.visit((GetAllChecksumsMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test GetChecksumMessage
        try {
            arcServ.visit((GetChecksumMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // Test CorrectMessage
        try {
            arcServ.visit((CorrectMessage) null);
            fail("Should throw ArgumentNotValid exception");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        arc.close();
    }

    /**
     * Test a BatchMessage is sent to the_bamon queue.
     */
    // TODO seems to be no reason why this cannot be mocked by creating an ArcRepositoryServer with a mock
    // ArcRepository.
    @Tag("FailsOnJenkins")
    @Test
    public void testVisitBatchMessage() {
        // Create dummy server and listen on the TheArcrepos queue
        DummyServer serverTheBamonQueue = new DummyServer();
        serverTheBamonQueue.reset();
        con.setListener(Channels.getTheBamon(), serverTheBamonQueue);

        ArcRepository arc = ArcRepository.getInstance();
        BatchMessage msg = new BatchMessage(Channels.getTheBamon(), Channels.getError(), new TestBatchJobRuns(),
                Settings.get(CommonSettings.USE_REPLICA_ID));

        new ArcRepositoryServer(arc).visit(msg);

        ((JMSConnectionMockupMQ) con).waitForConcurrentTasksToFinish();

        assertEquals(1, serverTheBamonQueue.msgReceived, "Server should have received 1 message");
        arc.close();
    }

    /**
     * Test message is sent and returned, and set "Not OK" if an error occurs.
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testStoreNoSuchFile() {
        file = new File(BITARCHIVE_DIR, "NO_SUCH_FILE");
        ArcRepository arc = ArcRepository.getInstance();
        try {
            new StoreMessage(Channels.getError(), file);
            fail("Should get error making a storemessage with " + "non-existing file");
        } catch (ArgumentNotValid e) {
            // expected
        }

        Settings.set(CommonSettings.REMOTE_FILE_CLASS, NullRemoteFile.class.getName());

        file = new File(new File(BITARCHIVE_DIR, "filedir"), STORABLE_FILES.get(0).toString());
        StoreMessage msg = new StoreMessage(Channels.getError(), file);
        JMSConnectionMockupMQ.updateMsgID(msg, "store1");

        dummyServer.reset();

        new ArcRepositoryServer(arc).visit(msg);

        ((JMSConnectionMockupMQ) JMSConnectionMockupMQ.getInstance()).waitForConcurrentTasksToFinish();

        assertFalse(msg.isOk(), "Message should have been tagged NotOK");
        assertEquals(1, dummyServer.msgNotOK, "Server should have received 1 incorrect message");
        arc.close();
    }


    /**
     * Test message is resent.
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testGet() {
        file = new File(BITARCHIVE_DIR, STORABLE_FILES.get(0).toString());
        GetMessage msg = new GetMessage(Channels.getTheRepos(), Channels.getError(), "", 0);
        JMSConnectionMockupMQ testCon = (JMSConnectionMockupMQ) JMSConnectionMockupMQ.getInstance();
        TestMessageListener listener = new TestMessageListener();
        testCon.setListener(Channels.getAllBa(), listener);
        ArcRepositoryServer arc = new ArcRepositoryServer(ArcRepository.getInstance());
        arc.visit(msg);
        testCon.waitForConcurrentTasksToFinish();
        assertEquals(1, listener.getNumReceived(), "Message should have been sent to the bitarchive queue");

        arc.close();
    }

    @Tag("FailsOnJenkins")
    @Test
    public void testVisitBadMessages() throws IllegalArgumentException, IllegalAccessException, NoSuchFieldException,
            InterruptedException {
        file = new File(new File(BITARCHIVE_DIR, "filedir"), STORABLE_FILES.get(0).toString());
        int getReplicaClientValue = 0;

        CountCallsTestArcRepository arc = new CountCallsTestArcRepository();
        ArcRepositoryServer arcServ = new ArcRepositoryServer(arc);

        JMSConnectionMockupMQ testCon = (JMSConnectionMockupMQ) JMSConnectionMockupMQ.getInstance();
        TestMessageListener listenReposClient = new TestMessageListener();
        testCon.setListener(Channels.getThisReposClient(), listenReposClient);
        TestMessageListener listenError = new TestMessageListener();
        testCon.setListener(Channels.getError(), listenError);

        // An error reply should be sent to the error queue.
        StoreMessage storeMsg = new StoreMessage(Channels.getError(), file);
        JMSConnectionMockupMQ.updateMsgID(storeMsg, "storeMsg1");
        arcServ.visit(storeMsg);
        assertTrue(arc.calls.containsKey("store"), "The function 'store' should have been called");
        assertEquals(Integer.valueOf(1), arc.calls.get("store"), "The function 'store' should have been called once.");


        // An error reply should be sent to the error queue.
        RemoveAndGetFileMessage ragf = new RemoveAndGetFileMessage(Channels.getTheRepos(), Channels.getError(),
                "filename", "ONE", "checksum", "credentials");
        JMSConnectionMockupMQ.updateMsgID(ragf, "removeAndGetFile1");
        arcServ.visit(ragf);
        assertTrue(arc.calls.containsKey("removeAndGetFile"), "The function 'removeAndGetFile' should have been called");
        assertEquals(Integer.valueOf(1),
                arc.calls.get("removeAndGetFile"), "The function 'removeAndGetFile' should have been called once.");

        // admin data message sends and reply
        AdminDataMessage ad = new AdminDataMessage("filename", "checksum");
        JMSConnectionMockupMQ.updateMsgID(ad, "adminData1");
        arcServ.visit(ad);
        assertTrue(arc.calls.containsKey("updateAdminData"), "The function 'updateAdminData' should have been called");
        assertEquals(Integer.valueOf(1),
                arc.calls.get("updateAdminData"), "The function 'updateAdminData' should have been called once.");
        testCon.waitForConcurrentTasksToFinish();
        assertEquals(ad.getID(), listenReposClient.getAllReceived()
                .get(0).getID(), "It should be a reply to the admin data message");

        // test Upload message
        UploadMessage upmsg = new UploadMessage(Channels.getTheRepos(), Channels.getError(),
                RemoteFileFactory.getCopyfileInstance(file));
        arcServ.visit(upmsg);
        assertTrue(arc.calls.containsKey("onUpload"), "The function 'onUpload' should have been called");
        assertEquals(Integer.valueOf(1),
                arc.calls.get("onUpload"), "The function 'onUpload' should have been called once.");

        // test BatchReplyMessage
        BatchReplyMessage brmsg = new BatchReplyMessage(Channels.getTheRepos(), Channels.getError(),
                "originatingBatchMsgId", 0, Collections.<File>emptyList(), RemoteFileFactory.getCopyfileInstance(file));
        arcServ.visit(brmsg);
        assertTrue(arc.calls.containsKey("onBatchReply"), "The function 'onBatchReply' should have been called");
        assertEquals(Integer.valueOf(1),
                arc.calls.get("onBatchReply"), "The function 'onBatchReply' should have been called once.");

        // test BatchMessage
        BatchMessage bm = new BatchMessage(Channels.getThisIndexClient(), new ChecksumJob(), "ONE");
        JMSConnectionMockupMQ.updateMsgID(bm, "bm1");
        arcServ.visit(bm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetMessage
        GetMessage gm = new GetMessage(Channels.getThisIndexClient(), Channels.getError(), "filename", 0L);
        JMSConnectionMockupMQ.updateMsgID(gm, "gm1");
        arcServ.visit(gm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetFileMessage
        GetFileMessage gfm = new GetFileMessage(Channels.getThisIndexClient(), Channels.getError(), "filename", "ONE");
        JMSConnectionMockupMQ.updateMsgID(gfm, "gfm1");
        arcServ.visit(gfm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetAllFilenamesMessage
        GetAllFilenamesMessage gafm = new GetAllFilenamesMessage(Channels.getThisIndexClient(), Channels.getError(),
                "ONE");
        JMSConnectionMockupMQ.updateMsgID(gafm, "gafm1");
        arcServ.visit(gafm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetAllChecksumsMessage
        GetAllChecksumsMessage gacm = new GetAllChecksumsMessage(Channels.getThisIndexClient(), Channels.getError(),
                "ONE");
        JMSConnectionMockupMQ.updateMsgID(gacm, "gacm1");
        arcServ.visit(gacm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetChecksumMessage 1
        GetChecksumMessage gcm = new GetChecksumMessage(Channels.getThisIndexClient(), Channels.getError(), "filename",
                "ONE");
        JMSConnectionMockupMQ.updateMsgID(gcm, "gcm1");
        arcServ.visit(gcm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        // test GetChecksumMessage 2
        GetChecksumMessage gcm2 = new GetChecksumMessage(Channels.getThisIndexClient(), Channels.getError(), "ONE",
                "filename");
        JMSConnectionMockupMQ.updateMsgID(gcm2, "gcm2");
        gcm2.setIsReply();
        arcServ.visit(gcm2);
        assertTrue(arc.calls.containsKey("onChecksumReply"), "The function 'onChecksumReply' should have been called");
        assertEquals(Integer.valueOf(1),
                arc.calls.get("onChecksumReply"), "The function 'onChecksumReply' should have been called once.");

        // test CorrectMessage
        CorrectMessage cm = new CorrectMessage(Channels.getThisIndexClient(), Channels.getError(), "badChecksum",
                RemoteFileFactory.getCopyfileInstance(file), "ONE", "Credentials");
        JMSConnectionMockupMQ.updateMsgID(cm, "correct1");
        arcServ.visit(cm);
        assertTrue(arc.calls.containsKey("getReplicaClientFromReplicaId"),
                "The function 'getReplicaClientFromReplicaId' should have been called");
        assertEquals(
                Integer.valueOf(++getReplicaClientValue), arc.calls.get("getReplicaClientFromReplicaId"), "The function 'getReplicaClientFromReplicaId' should have been called once.");

        arcServ.close();
    }

    public class CountCallsTestArcRepository extends ArcRepository { // FIXME:MOCK

        public Map<String, Integer> calls = new HashMap<String, Integer>();

        public CountCallsTestArcRepository() {
            super();
        }

        private void addCall(String call) {
            if (calls.containsKey(call)) {
                Integer num = calls.get(call);
                num += 1;
                calls.put(call, num);
            } else {
                calls.put(call, Integer.valueOf(1));
            }
        }

        public void store(RemoteFile rf, StoreMessage replyInfo) {
            addCall("store");
            throw new NotImplementedException("TESTING");
        }

        public void removeAndGetFile(RemoveAndGetFileMessage msg) {
            addCall("removeAndGetFile");
            throw new NotImplementedException("TESTING");
        }

        public void updateAdminData(AdminDataMessage msg) {
            addCall("updateAdminData");
            throw new NotImplementedException("TESTING");
        }

        public void onUpload(UploadMessage msg) {
            addCall("onUpload");
            throw new NotImplementedException("TESTING");
        }

        public void onBatchReply(BatchReplyMessage msg) {
            addCall("onBatchReply");
            throw new NotImplementedException("TESTING");
        }

        public ReplicaClient getReplicaClientFromReplicaId(String repId) {
            addCall("getReplicaClientFromReplicaId");
            return null;
        }

        public void onChecksumReply(GetChecksumMessage msg) {
            addCall("onChecksumReply");
            throw new NotImplementedException("TESTING");
        }
    }
}
