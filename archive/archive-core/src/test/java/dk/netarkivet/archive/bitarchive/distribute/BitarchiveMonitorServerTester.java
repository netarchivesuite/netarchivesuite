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
package dk.netarkivet.archive.bitarchive.distribute;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.archive.bitarchive.BitarchiveMonitor;
import dk.netarkivet.archive.bitarchive.BitarchiveMonitorApplication;
import dk.netarkivet.archive.checksum.distribute.CorrectMessage;
import dk.netarkivet.archive.checksum.distribute.GetChecksumMessage;
import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.distribute.*;
import dk.netarkivet.common.exceptions.NotImplementedException;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.RememberNotifications;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.batch.FileBatchJob;
import dk.netarkivet.common.utils.batch.TestChecksumJob;
import dk.netarkivet.testutils.ClassAsserts;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.TestMessageListener;
import dk.netarkivet.testutils.preconfigured.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.ObjectMessage;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the BitarchiveMonitorServer class.
 */
@SuppressWarnings({"unused", "unchecked", "serial"})
public class BitarchiveMonitorServerTester {

    static final ChannelID THE_BAMON = Channels.getTheBamon();
    static final ChannelID THE_ARCREPOS = Channels.getTheRepos();
    static final ChannelID ALL_BA = Channels.getAllBa();
    static final ChannelID ANY_BA = Channels.getAnyBa();

    /**
     * The BA monitor client and server used for testing
     */
    BitarchiveMonitorServer bam_server;
    JMSConnectionMockupMQ con;

    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.BAMON_ORIGINALS, TestInfo.BAMON_WORKING);
    private UseTestRemoteFile ulrf = new UseTestRemoteFile();
    private MockupJMS mjms = new MockupJMS();
    private ReloadSettings rls = new ReloadSettings();

    @BeforeEach
    public void setUp() {
        rls.setUp();
        mjms.setUp();
        ulrf.setUp();
        mtf.setUp();
        File commontempdir = new File(TestInfo.BAMON_WORKING, "commontempdir");
        commontempdir.mkdir();
        assertTrue(commontempdir.exists(), "commontempdir not created");
        JMSConnectionMockupMQ.useJMSConnectionMockupMQ();
        con = (JMSConnectionMockupMQ) JMSConnectionFactory.getInstance();
        Settings.set(ArchiveSettings.BITARCHIVE_BATCH_JOB_TIMEOUT,
                String.valueOf(TestInfo.BITARCHIVE_BATCH_MESSAGE_TIMEOUT));
        Settings.set(ArchiveSettings.BITARCHIVE_HEARTBEAT_FREQUENCY,
                String.valueOf(TestInfo.BITARCHIVE_HEARTBEAT_FREQUENCY));
        Settings.set(ArchiveSettings.BITARCHIVE_ACCEPTABLE_HEARTBEAT_DELAY,
                String.valueOf(TestInfo.BITARCHIVE_ACCEPTABLE_HEARTBEAT_DELAY));
        Settings.set(CommonSettings.DIR_COMMONTEMPDIR, commontempdir.getAbsolutePath());
    }

    @AfterEach
    public void tearDown() {
        if (bam_server != null) {
            bam_server.close();
        }
        mtf.tearDown();
        JMSConnectionMockupMQ.clearTestQueues();
        ulrf.tearDown();
        mjms.tearDown();
        rls.tearDown();
        RememberNotifications.resetSingleton();
        Channels.reset();
    }

    /**
     * Verify that batch jobs do not have to wait for each other. In particular, check that the postprocessing of one
     * job can overtake the postprocessing of another.
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testParallelBatchJobs() throws InterruptedException {
        bam_server = BitarchiveMonitorServer.getInstance();
        TestMessageListener client = new TestMessageListener();
        JMSConnectionFactory.getInstance().setListener(Channels.getThisReposClient(), client);
        final MockupBitarchiveBatch mockupBitarchiveBatch = new MockupBitarchiveBatch("EnesteBitarkiv");
        final BlockingRF brf = new BlockingRF();

        // Make sure the bamon knows about our mockup bitarchive by sending a
        // heartbeat
        mockupBitarchiveBatch.heartBeat(bam_server);

        // Send a batch message 'job1'
        bam_server.visit(noActionBatchMessage("job1"));
        // Simulate reply for 'job1' in a version that blocks until job2 reply
        // arrives
        new Thread() {
            public void run() {
                bam_server.visit(mockupBitarchiveBatch.replyForLatestJob(brf));
            }
        }.start();
        // give a little time for it to get stuck
        synchronized (this) {
            wait(50);
        }
        // Send a batchmessage 'job2'
        bam_server.visit(noActionBatchMessage("job2"));
        // Simulate reply for 'job2' in a version that wakes up the blocked job
        new Thread() {
            public void run() {
                bam_server.visit(mockupBitarchiveBatch.replyForLatestJob(brf.getWaker()));
            }
        }.start();

        // wait for it to be done
        synchronized (this) {
            wait(400);
        }
        ((JMSConnectionMockupMQ) JMSConnectionFactory.getInstance()).waitForConcurrentTasksToFinish();

        // check results
        assertEquals(null, brf.failed, "Should list no failed jobs");
        assertEquals(2, client.getNumReceived(), "Should have gotten 2 messages");
        assertEquals(0, client.getNumNotOk(), "Should have gotten 0 Not OK messages, but got " + client.getNumNotOk());
        assertEquals(2, client.getNumOk(), "Should have gotten 2 OK messages");
        assertBatchResultIs(client, 0, "job2", BlockingRF.WAKER_CONTENT);
        assertBatchResultIs(client, 1, "job1", BlockingRF.STD_CONTENT);
    }

    /**
     * @return A batch message from THE_PRES with a job that does nothing.
     */
    private BatchMessage noActionBatchMessage(String id) {
        BatchMessage result = new BatchMessage(Channels.getTheBamon(), Channels.getThisReposClient(),
                new FileBatchJob() {
                    public void initialize(OutputStream os) {
                    }

                    public boolean processFile(File file, OutputStream os) {
                        return true;
                    }

                    public void finish(OutputStream os) {
                    }
                }, Settings.get(CommonSettings.USE_REPLICA_ID));
        JMSConnectionMockupMQ.updateMsgID(result, id);
        return result;
    }

    /**
     * Assert that the index'th message in client is a BatchReply to a message of id=replyOf and with
     * content=expectedResult.
     */
    private void assertBatchResultIs(TestMessageListener client, int index, String replyOf, String expectedResult) {
        BatchReplyMessage brm = (BatchReplyMessage) client.getAllReceived().get(index);
        assertEquals(replyOf,
                brm.getReplyOfId(), "Batch-reply no. " + index + " should be response to job '" + replyOf + "'");
        File tmpFile = mtf.working(TestInfo.BAMON_TMP_FILE);
        brm.getResultFile().copyTo(tmpFile);
        assertEquals(expectedResult,
                new String(FileUtils.readBinaryFile(tmpFile)), "Should forward batch reply unmodified");
        tmpFile.delete();
    }

    /**
     * Test that BitarchiveMonitorServer is a singleton.
     */
    @Test
    public void testSingletonicity() {
        ClassAsserts.assertSingleton(BitarchiveMonitorServer.class);
    }


    /**
     * Verify that the BA monitor can timeout if no reply is received within the timeout limit.
     *
     * @throws InterruptedException
     */
    @Test
    public void testBatchTimeout() throws InterruptedException {

        bam_server = new TestBitarchiveMonitorServer();

        String ba_App_Id = "BA_App_1";
        TestChecksumJob job = new TestChecksumJob("testBatchReceive_ID");
        job.setBatchJobTimeout(TestInfo.BITARCHIVE_BATCH_MESSAGE_TIMEOUT);

        // register a listener that simulates the arc repository
        TestListener arcrepos = new TestListener();
        con.setListener(Channels.getTheRepos(), arcrepos);

        // send a heartbeat to let monitor know that ba_App_Id is alive
        HeartBeatMessage hbm = new HeartBeatMessage(Channels.getTheBamon(), ba_App_Id);
        con.send(hbm);
        con.waitForConcurrentTasksToFinish();

        // register a listener that simulates a bitarchive
        TestListener bitarchive = new TestListener();
        con.setListener(Channels.getAllBa(), bitarchive);

        // send a batch message to the monitor
        BatchMessage bm = new BatchMessage(THE_BAMON, Channels.getTheRepos(), job,
                Settings.get(CommonSettings.USE_REPLICA_ID));
        con.send(bm);
        con.waitForConcurrentTasksToFinish();

        // sleep a bit longer than the monitor's timeout
        try {
            Thread.sleep(TestInfo.BITARCHIVE_BATCH_MESSAGE_TIMEOUT + TestInfo.JUST_A_BIT_LONGER);
        } catch (InterruptedException e) {
            fail("Unexpected interruption whilst sleeping before sending a " + "late BatchEndedMessage");
        }

        // simulate a bitarchive that replies too late: send a
        // late batch ended message
        NetarkivetMessage bem = new BatchEndedMessage(THE_BAMON, ba_App_Id, bitarchive.getLastMessage().getID(), null);

        con.send(bem);
        con.waitForConcurrentTasksToFinish();

        synchronized (this) {
            wait(50);
        }

        if (arcrepos.getLastBatchReplyMessage() == null) {
            fail("BA Monitor never sent a BatchReplyMessage.");
        } else if (arcrepos.getLastBatchReplyMessage().isOk()) {
            fail("BA Monitor reports no error for timed out batch message.");
        } else {
            StringAsserts.assertStringContains("BA Monitor reports error but doesn't indicate that it is"
                    + " a time-out error.", "timeout", arcrepos.getLastBatchReplyMessage().getErrMsg());
        }
    }

    /**
     * Verify that we can register a heartbeat from a bit archive application, i.e. that we can receive a heartbeat
     * message and register its data (originating BA application and timestamp).
     */
    @Test
    public void testReceiveHeartBeat() {
        bam_server = new TestBitarchiveMonitorServer();

        String ba_App_Id = "BA_App_1";
        NetarkivetMessage message = new HeartBeatMessage(THE_BAMON, ba_App_Id);

        con.send(message);
        con.waitForConcurrentTasksToFinish();

        List<HeartBeatMessage> receivedHeartBeatMsgs = ((TestBitarchiveMonitorServer) bam_server).getHeartBeatMsg();
        assertTrue(receivedHeartBeatMsgs.contains(message),
                "BA Monitor server was expected to contain the HeartBeatMessage: " + message);

        Set<String> runningBAApps = getLiveApps(bam_server);
        assertTrue(runningBAApps.contains(ba_App_Id),
                "BA application with id: " + ba_App_Id + " not found among live BA applications.");
    }

    /**
     * Test that listener is registered and unregistered properly.
     */
    @Test
    public void testListening() {
        testListeningPerReplica("ONE", "TWO");
        testListeningPerReplica("TWO", "ONE");
    }

    /**
     * Verify that the BitarchiveMonitorServer listens to the expected Channel (local THE_BAMON), and that it stops
     * listening after cleanup.
     *
     * @param replicaId      The replica for which a BitarchiveMonitorServer is constructed and tested.
     * @param otherReplicaId A replica which the constructed BitarchiveMonitorServer should NOT serve.
     */
    private void testListeningPerReplica(String replicaId, String otherReplicaId) {
        Settings.set(CommonSettings.USE_REPLICA_ID, replicaId);
        JMSConnectionMockupMQ jms = (JMSConnectionMockupMQ) JMSConnectionFactory.getInstance();
        BitarchiveMonitorServer bamon = BitarchiveMonitorServer.getInstance();
        assertTrue(jms.getListeners(Channels.getBaMonForReplica(replicaId))
                .contains(bamon), "The BAMON should listen to THE_BAMON");
        assertEquals(1,
                con.getListeners(Channels.getBaMonForReplica(replicaId)).size(), "Only the BAMON should listen to THE_BAMON");
        assertFalse(jms.getListeners(Channels.getBaMonForReplica(otherReplicaId)).contains(bamon),
                "The BAMON should not listen to THE_BAMON for other replicas");
        bamon.cleanup();
        assertTrue(jms.getListeners(Channels.getBaMonForReplica(replicaId)).isEmpty(),
                "The BAMON should stop listening to THE_BAMON after cleanup");
        Channels.reset();
    }

    /**
     * Verify that we can determine which BA applications are 'live' at a given time. TODO: Make sure that we wait
     * exactly long enough for a heartbeat.
     */
    @Test
    public void testDeterminationOfLiveBAapps() {
        bam_server = BitarchiveMonitorServer.getInstance();

        String baAppId1 = TestInfo.BITARCHIVE_APP_DIR_1;
        NetarkivetMessage message = new HeartBeatMessage(THE_BAMON, baAppId1);
        con.send(message);
        message = new HeartBeatMessage(THE_BAMON, baAppId1);
        con.send(message);

        String baAppId2 = TestInfo.BITARCHIVE_SERVER_DIR_1;
        message = new HeartBeatMessage(THE_BAMON, baAppId2);
        con.send(message);

        con.waitForConcurrentTasksToFinish();

        // By now each BA application should have sent out at least one
        // heartbeat:
        Set<String> runningBAApps = getLiveApps(bam_server);

        bam_server.close();
        assertTrue(runningBAApps.contains(baAppId1), "The BA monitor's list of running BA applications was expected to contain the id " + baAppId1
                + " but only has " + runningBAApps);
        assertTrue(runningBAApps.contains(baAppId2), "The BA monitor's list of running BA applications was expected to contain the id " + baAppId2
                + " but only has " + runningBAApps);
    }

    /**
     * Verify that we can process a BatchEndedMessage from a BA application i.e. update the internal state of the BA
     * monitor correctly. TODO Update to reflect new API for batch output
     */
    @Test
    public void testProcessBatchEndedMessage() {
        bam_server = new TestBitarchiveMonitorServer();
        Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, TestInfo.BITARCHIVE_APP_DIR_1);
        Settings.set(CommonSettings.DIR_COMMONTEMPDIR, TestInfo.BITARCHIVE_SERVER_DIR_1);
        BitarchiveServer bas = BitarchiveServer.getInstance();

        // Make sure we know about the BA server
        HeartBeatMessage hbm = new HeartBeatMessage(THE_BAMON, bas.getBitarchiveAppId());
        con.send(hbm);
        con.waitForConcurrentTasksToFinish();
        Set<String> runningBAApps = getLiveApps(bam_server);
        assertTrue(
                runningBAApps.contains(bas.getBitarchiveAppId()),
                "The BA monitor's list of running BA applications was expected to contain: " + bas.getBitarchiveAppId());

        String jobMsgId = "some originatingBatchMsgId";
        BatchEndedMessage batchEndedMessage = new BatchEndedMessage(THE_BAMON, bas.getBitarchiveAppId(), jobMsgId, null);

        con.send(batchEndedMessage);
        con.waitForConcurrentTasksToFinish();

        bas.close();

        List<BatchEndedMessage> batchEndedMsg = ((TestBitarchiveMonitorServer) bam_server).getBatchEndedMsg();

        boolean found = false;
        for (BatchEndedMessage aBatchEndedMsg : batchEndedMsg) {
            BatchEndedMessage msg = (BatchEndedMessage) aBatchEndedMsg;
            if (msg.getBitarchiveID().equals(bas.getBitarchiveAppId())) {
                if (msg.getOriginatingBatchMsgID().equals(jobMsgId)) {
                    found = true;
                    break;
                }
            }
        }

        assertTrue(
                found, "Expected to find a BatchEndedMessage at BA Monitor, with BA Application Id: "
                        + bas.getBitarchiveAppId() + " and BatchMessageId: " + jobMsgId);

    }

    /**
     * Invokes getRunningBAApplicationIds() through reflection.
     */
    private Set<String> getLiveApps(BitarchiveMonitorServer bamonServer) {
        try {
            Field bamonField = ReflectUtils.getPrivateField(BitarchiveMonitorServer.class, "bamon");
            BitarchiveMonitor bamon = (dk.netarkivet.archive.bitarchive.BitarchiveMonitor) bamonField.get(bamonServer);
            Method m = ReflectUtils.getPrivateMethod(BitarchiveMonitor.class, "getRunningBitarchiveIDs");
            Object result = m.invoke(bamon);
            return (Set<String>) result;
        } catch (Exception e) {
            e.printStackTrace();
            throw new PermissionDenied("Couldn't call getRunningBitarchiveIDs().", e);
        }
    }

    /**
     * Verify that we are able to declare a batch job completed and a send BatchReply to the requester.
     */
    @Test
    public void testDeclareBatchJobCompleted() {
        bam_server = new TestBitarchiveMonitorServer();

        // Set up a BitarchiveServer:
        Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, TestInfo.BITARCHIVE_APP_DIR_1);
        Settings.set(CommonSettings.DIR_COMMONTEMPDIR, TestInfo.BITARCHIVE_SERVER_DIR_1);
        BitarchiveServer bas1 = BitarchiveServer.getInstance();

        TestChecksumJob job = new TestChecksumJob("testBatchReceive_ID"); // job is used for
        // carrying an id to
        // recognize later
        BatchMessage batchMessage = new BatchMessage(THE_BAMON, Channels.getTheRepos(), job,
                Settings.get(CommonSettings.USE_REPLICA_ID));

        TestBatchReplyListener batchReplyListener = new TestBatchReplyListener();
        con.setListener(THE_ARCREPOS, batchReplyListener);

        long timeout = System.currentTimeMillis() + 500L;

        con.send(batchMessage);
        con.waitForConcurrentTasksToFinish();

        while (System.currentTimeMillis() < timeout
                && ((TestBitarchiveMonitorServer) bam_server).getBatchEndedMsg().size() < 1) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                // Early wake is fine.
            }
        }
        bas1.close();
        // Check that BA Monitor has received a BatchEndedMessage from both
        // BitarchiveServer instances:

        List<BatchEndedMessage> batchEndedMsg = ((TestBitarchiveMonitorServer) bam_server).getBatchEndedMsg();
        boolean bas1Done = false;

        int batchEndedCount = 0;
        for (BatchEndedMessage beMsg : batchEndedMsg) {
            ++batchEndedCount;
            if (beMsg.getBitarchiveID().equals(bas1.getBitarchiveAppId())) {
                bas1Done = true;
            }
        }

        assertTrue(
                bas1Done, "The BA monitor expected, but did not receive BatchEndedMessage from BA Application:"
                        + bas1.getBitarchiveAppId());
        assertTrue(batchEndedMsg.size() == batchEndedCount, "The BA monitor received another number of messages than expected. Expected:" + batchEndedMsg.size()
                + " Received:" + batchEndedCount);

        // Sleeping for a few milliseconds gives the BAMon time to reply.
        int retries = 10;
        int tries = 0;
        while (tries < retries && batchReplyListener.batchReplyMsg == null) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                // Early wake-up is fine.
            }
            tries++;
        }

        /**
         * Check that a BatchReplyMessage has been put out on THE_ARCREPOS queue:
         */
        BatchReplyMessage batchReplyMessage = batchReplyListener.getBatchReplyMsg();
        assertTrue((batchReplyMessage != null), "No batch reply found on the queue:" + THE_ARCREPOS);
        assertTrue(batchReplyMessage.getReplyOfId()
                .equals(batchMessage.getID()), "The queue:" + THE_ARCREPOS + " was expected to contain a BatchReplyMessage for BatchMessage: "
                + batchMessage + " BatchReplyMessage was:" + batchReplyMessage);
    }

    /**
     * Testing GetChecksumMessage.
     * Requires file TestInfo.BATCH_ONE_CHECKSUM_OUTPUT_FILE
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testGetChecksumMessage() throws InterruptedException, IOException {
        assertTrue(TestInfo.BATCH_ONE_CHECKSUM_OUTPUT_FILE.isFile(),
                "Missing file '" + TestInfo.BATCH_ONE_CHECKSUM_OUTPUT_FILE.getAbsolutePath() + "' needed by RemoteFileFactory");

        bam_server = BitarchiveMonitorServer.getInstance();
        Thread.sleep(200);

        // Set up a listener on the reply queue for batch messages
        TestMessageListener listener = new TestMessageListener();
        con.setListener(THE_ARCREPOS, listener);

        String repId = Settings.get(CommonSettings.USE_REPLICA_ID);

        MockupBitarchiveBatch mbb = new MockupBitarchiveBatch(repId);
        mbb.heartBeat(bam_server);

        GetChecksumMessage gcm = new GetChecksumMessage(Channels.getTheBamon(), Channels.getTheRepos(),
                "requestedFile.arc", repId);

        JMSConnectionMockupMQ.updateMsgID(gcm, "gcm1");

        bam_server.visit(gcm);

        con.waitForConcurrentTasksToFinish();

        synchronized (this) {
            wait(50);
        }

        bam_server.visit(mbb.replyForLatestJob(RemoteFileFactory
                .getMovefileInstance(TestInfo.BATCH_ONE_CHECKSUM_OUTPUT_FILE)));

        synchronized (this) {
            wait(200);
        }

        con.waitForConcurrentTasksToFinish();

        assertEquals(1, listener.getNumReceived(), "The listener should have one message");
        NetarkivetMessage msg = listener.getReceived();
        assertInstanceOf(GetChecksumMessage.class, msg, "The following message should be a GetChecksumMessage reply: '" + msg + "'");

        GetChecksumMessage returnMsg = (GetChecksumMessage) msg;

        assertEquals("requestedFile.arc", returnMsg.getArcfileName(), "Did not give expected arcfilename");
        assertEquals("0192837465", returnMsg.getChecksum(), "Did not give expected checksum");
    }

    /**
     * Tests the opportunity to correct a entry in the archive through CorrectMessage.
     * Uses the file TestInfo.CORRECT_ARC_FILE and file TestInfo.BAD_ARC_FILE
     */
    @Tag("FailsOnJenkins")
    @Test
    public void testCorrectMessage() throws InterruptedException {
        assertTrue(TestInfo.CORRECT_ARC_FILE.isFile(), "Missing file '" + TestInfo.CORRECT_ARC_FILE.getAbsolutePath() + "' needed by RemoteFileFactory");
        assertTrue(TestInfo.BAD_ARC_FILE.isFile(), "Missing file '" + TestInfo.BAD_ARC_FILE.getAbsolutePath() + "' needed by RemoteFileFactory");

        bam_server = BitarchiveMonitorServer.getInstance();

        TestMessageListener listener = new TestMessageListener();
        con.setListener(THE_BAMON, listener);

        // Mockup listener replacement of a bitarchive.
        TestMessageListener baListener = new TestMessageListener();
        con.setListener(ALL_BA, baListener);

        // Mockup listener replacement of the arc repository.
        TestMessageListener arcListener = new TestMessageListener();
        con.setListener(THE_ARCREPOS, arcListener);

        // retrieve replica id
        String repId = Settings.get(CommonSettings.USE_REPLICA_ID);

        String badChecksum = "error-123";
        String credentials = "exampleCredentials";

        RemoteFile rf = RemoteFileFactory.getCopyfileInstance(TestInfo.CORRECT_ARC_FILE);

        CorrectMessage cm = new CorrectMessage(THE_BAMON, THE_ARCREPOS, badChecksum, rf, repId, credentials);

        JMSConnectionMockupMQ.updateMsgID(cm, "cm1");

        bam_server.visit(cm);

        con.waitForConcurrentTasksToFinish();

        synchronized (this) {
            wait(50);
        }

        NetarkivetMessage msg1 = baListener.getReceived();
        assertTrue(msg1 instanceof RemoveAndGetFileMessage,
                "The message '" + msg1 + "' should be of the type RemoveAndGetFileMessage");
        RemoveAndGetFileMessage ragfm = (RemoveAndGetFileMessage) msg1;

        ragfm.setFile(TestInfo.BAD_ARC_FILE);
        bam_server.visit(ragfm);

        con.waitForConcurrentTasksToFinish();

        synchronized (this) {
            wait(50);
        }

        NetarkivetMessage msg2 = baListener.getReceived();
        assertTrue(msg2 instanceof UploadMessage, "The message '" + msg2 + "' should be of the type UploadMessage");
        UploadMessage um = (UploadMessage) msg2;

        bam_server.visit(um);

        con.waitForConcurrentTasksToFinish();

        synchronized (this) {
            wait(50);
        }

        NetarkivetMessage msg3 = arcListener.getReceived();
        assertTrue(msg3 instanceof CorrectMessage, "The message '" + msg3 + "' should be of the type CorrectMessage");

        CorrectMessage res = (CorrectMessage) msg3;

        assertNotNull(res.getRemovedFile(), "The remoteFile in the reply to the CorrectMessage must not be null.");
        assertEquals("file-2.arc", res.getRemovedFile()
                .getName(), "The remoteFile should refer to the file 'file-2.arc'");
    }

    /**
     * Ensure, that the application dies if given the wrong input.
     */
    public void testApplication() {
        ReflectUtils.testUtilityConstructor(BitarchiveMonitorApplication.class);

        PreventSystemExit pse = new PreventSystemExit();
        PreserveStdStreams pss = new PreserveStdStreams(true);
        pse.setUp();
        pss.setUp();

        try {
            BitarchiveMonitorApplication.main(new String[]{"ERROR"});
            fail("It should throw an exception ");
        } catch (SecurityException e) {
            // expected !
        }

        pss.tearDown();
        pse.tearDown();

        assertEquals(1, pse.getExitValue(), "Should give exit code 1");
        assertTrue(pss.getOut().contains("This application takes no arguments"),
                "Should tell that no arguments are expected.");
    }

    /**
     * A mockup Bitarchive that knows how to send heartbeats and how to create a reply of the last received batch job.
     */
    private static class MockupBitarchiveBatch extends TestMessageListener {
        private String id;

        public MockupBitarchiveBatch(String id) {
            this.id = id;
            JMSConnectionFactory.getInstance().setListener(Channels.getAllBa(), this);
        }

        public BatchEndedMessage replyForLatestJob(RemoteFile result) {
            return new BatchEndedMessage(Channels.getTheBamon(), id, getIDOfLatestJob(), result);
        }

        public void heartBeat(BitarchiveMonitorServer bamon) {
            bamon.visit(new HeartBeatMessage(Channels.getTheBamon(), id));
        }

        private String getIDOfLatestJob() {
            ((JMSConnectionMockupMQ) JMSConnectionFactory.getInstance()).waitForConcurrentTasksToFinish();
            NetarkivetMessage resMsg = getLastInstance(BatchMessage.class);
            assertNotNull(resMsg, "The last instance of BatchMessage should not be null.");
            return resMsg.getID();
        }
    }

    /**
     * Cannot use NullRemoteFile in tests, as the BAMON just ignores NullRemoteFiles. Therefore, we need another passive
     * implementation of RemoteFile.
     */
    abstract class AltNullRemoteFile implements RemoteFile {
        public void copyTo(File destFile) {
        }

        public void appendTo(OutputStream out) {
        }

        public InputStream getInputStream() {
            return null;
        }

        public void cleanup() {
        }

        public long getSize() {
            return 0;
        }

        public String getName() {
            return null;
        }

        public String getChecksum() {
            return null;
        }
    }

    /**
     * A RemoteFile that blocks for 5 seconds, then fails, on appendTo(). To avoid this, call getWaker().appendTo().
     */
    private class BlockingRF extends AltNullRemoteFile {
        public static final String WAKER_CONTENT = "WAKING SOON";
        private static final String FIRST_STD_MESSAGE = "BLOCKING...";
        private static final String SECOND_STD_MESSAGE = "UNBLOCKED";
        public static final String STD_CONTENT = FIRST_STD_MESSAGE + SECOND_STD_MESSAGE;
        public String failed = null;
        private boolean woken = false;

        public void appendTo(OutputStream out) {
            PrintStream pw = new PrintStream(out);
            pw.print(FIRST_STD_MESSAGE);
            try {
                synchronized (this) {
                    wait(5000);
                }
                if (!woken) {
                    failed = "Was not woken up";
                    return;
                }
                synchronized (this) {
                    wait(200);
                }
                pw.print(SECOND_STD_MESSAGE);
                pw.close();
            } catch (InterruptedException e) {
                failed = "Interrupted! " + woken;
            }
        }

        public RemoteFile getWaker() {
            return new AltNullRemoteFile() {
                public void appendTo(OutputStream out) {
                    PrintStream ps = new PrintStream(out);
                    ps.print(WAKER_CONTENT);
                    ps.close();
                    synchronized (BlockingRF.this) {
                        BlockingRF.this.woken = true;
                        BlockingRF.this.notifyAll();
                    }
                }
            };
        }
    }

    private class TestBitarchiveMonitorServer extends BitarchiveMonitorServer {
        protected int countmsgProcessed = 0;
        protected List<BatchMessage> batchMsg = new ArrayList<BatchMessage>();
        protected List<BatchEndedMessage> batchEndedMsg = new ArrayList<BatchEndedMessage>();
        protected List<HeartBeatMessage> heartBeatMsg = new ArrayList<HeartBeatMessage>();

        public void onMessage(Message msg) {
            synchronized (this) {
                ObjectMessage objMsg = (ObjectMessage) msg;
                try {

                    NetarkivetMessage netMsg = (NetarkivetMessage) objMsg.getObject();

                    if (netMsg instanceof BatchMessage) {
                        batchMsg.add((BatchMessage) netMsg);
                    } else if (netMsg instanceof BatchEndedMessage) {
                        batchEndedMsg.add((BatchEndedMessage) netMsg);
                    } else if (netMsg instanceof HeartBeatMessage) {
                        heartBeatMsg.add((HeartBeatMessage) netMsg);
                    } else {
                        throw new UnknownID("TestBitarchiveMonitorServer unable to handle this message type: " + msg);
                    }
                } catch (JMSException e) {
                    throw new UnknownID("JMSException thrown in TestBitarchiveMonitorServer", e);
                }
            }
            ++countmsgProcessed;
            super.onMessage(msg);
        }

        protected List<BatchMessage> getBatchMsg() {
            return batchMsg;
        }

        protected List<BatchEndedMessage> getBatchEndedMsg() {
            return batchEndedMsg;
        }

        protected List<HeartBeatMessage> getHeartBeatMsg() {
            return heartBeatMsg;
        }

        protected BatchReplyMessage getBatchReplyMessage(String batchJobId) {
            throw new NotImplementedException("Should return the BatchReplyMessage, identified by this batchJobID: "
                    + batchJobId + ". Only for test purposes.");
        }

        protected int getCountmsgProcessed() {
            return countmsgProcessed;
        }

    } // end class TestBitarchiveMonitorServer

    private class TestListener implements MessageListener {
        private NetarkivetMessage lastMessage = null;
        private BatchReplyMessage lastBatchReplyMessage = null;

        public TestListener() {
        }

        public NetarkivetMessage getLastMessage() {
            return lastMessage;
        }

        public NetarkivetMessage getLastBatchReplyMessage() {
            return lastBatchReplyMessage;
        }

        public void onMessage(Message msg) {
            NetarkivetMessage content = JMSConnection.unpack(msg);
            if (content instanceof NetarkivetMessage) {
                lastMessage = (NetarkivetMessage) content;
            }
            if (content instanceof BatchReplyMessage) {
                lastBatchReplyMessage = (BatchReplyMessage) content;
            }
        }
    }

    private class TestBatchReplyListener implements MessageListener {
        private BatchReplyMessage batchReplyMsg;

        public TestBatchReplyListener() {
        }

        public BatchReplyMessage getBatchReplyMsg() {
            return batchReplyMsg;
        }

        public void onMessage(Message msg) {
            NetarkivetMessage content = JMSConnection.unpack(msg);
            if (content instanceof BatchReplyMessage) {
                batchReplyMsg = (BatchReplyMessage) content;
            }
        }
    } // end class TestMessageListener

}
