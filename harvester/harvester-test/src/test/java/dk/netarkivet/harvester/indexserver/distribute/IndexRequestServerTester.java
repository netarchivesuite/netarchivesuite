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
package dk.netarkivet.harvester.indexserver.distribute;

import dk.netarkivet.common.distribute.JMSConnectionFactory;
import dk.netarkivet.common.distribute.JMSConnectionMockupMQ;
import dk.netarkivet.common.distribute.indexserver.RequestType;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.harvester.indexserver.MockupMultiFileBasedCache;
import dk.netarkivet.testutils.ClassAsserts;
import dk.netarkivet.testutils.GenericMessageListener;
import dk.netarkivet.testutils.preconfigured.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class IndexRequestServerTester {
    private static final Set<Long> JOB_SET = new HashSet<Long>(Arrays.asList(new Long[]{2L, 4L, 8L, 16L, 32L}));
    private static final Set<Long> JOB_SET2 = new HashSet<Long>(Arrays.asList(new Long[]{1L, 3L, 7L, 15L, 31L}));

    IndexRequestServer server;
    ReloadSettings rs = new ReloadSettings();
    private UseTestRemoteFile ulrf = new UseTestRemoteFile();
    private PreventSystemExit pse = new PreventSystemExit();
    private PreserveStdStreams pss = new PreserveStdStreams();
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);
    private MockupJMS mjms = new MockupJMS();
    private MockupMultiFileBasedCache mmfbc = new MockupMultiFileBasedCache();

    @BeforeEach
    public void setUp() {
        rs.setUp();
        ulrf.setUp();
        mjms.setUp();
        mtf.setUp();
        pss.setUp();
        pse.setUp();
        mmfbc.setUp();
    }

    @AfterEach
    public void tearDown() {
        if (server != null) {
            server.close();
        }

        mmfbc.tearDown();
        pse.tearDown();
        pss.tearDown();
        mtf.tearDown();
        mjms.tearDown();
        ulrf.tearDown();
        rs.tearDown();
    }

    /**
     * Verify that factory method - does not throw exception - returns non-null value.
     */
    @Test
    public void testGetInstance() {
        assertNotNull(IndexRequestServer.getInstance(), "Factory method should return non-null object");
        server = ClassAsserts.assertSingleton(IndexRequestServer.class);
    }

    /**
     * Verify that visit() - throws exception on null message or message that is not ok - returns a non-ok message if
     * handler fails with exception or no handler registered
     */
    @Test
    public void testVisitFailures() throws InterruptedException {
        server = IndexRequestServer.getInstance();
        mmfbc.setMode(MockupMultiFileBasedCache.Mode.FAILING);
        server.setHandler(RequestType.CDX, mmfbc);
        server.start();
        try {
            server.visit((IndexRequestMessage) null);
            fail("Should throw ArgumentNotValid on null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        JMSConnectionMockupMQ.updateMsgID(irMsg, "irMsg1");
        GenericMessageListener listener = new GenericMessageListener();
        JMSConnectionMockupMQ conn = (JMSConnectionMockupMQ) JMSConnectionFactory.getInstance();
        conn.setListener(irMsg.getReplyTo(), listener);

        server.visit(irMsg);
        conn.waitForConcurrentTasksToFinish();
        // Give a little time to reply
        Thread.sleep(200);
        conn.waitForConcurrentTasksToFinish();

        assertEquals(1, listener.messagesReceived.size(), "Should have received reply");
        assertInstanceOf(IndexRequestMessage.class, listener.messagesReceived.get(0), "Should be the right type");
        IndexRequestMessage msg = (IndexRequestMessage) listener.messagesReceived.get(0);
        assertEquals(irMsg.getID(), msg.getID(), "Should be the right message");
        assertFalse(msg.isOk(), "Should not be OK");

        irMsg = new IndexRequestMessage(RequestType.DEDUP_CRAWL_LOG, JOB_SET, null);
        JMSConnectionMockupMQ.updateMsgID(irMsg, "irMsg2");

        server.visit(irMsg);
        conn.waitForConcurrentTasksToFinish();
        // Give a little time to reply
        Thread.sleep(200);
        conn.waitForConcurrentTasksToFinish();

        assertEquals(2, listener.messagesReceived.size(), "Should have received reply");
        assertInstanceOf(IndexRequestMessage.class, listener.messagesReceived.get(1), "Should be the right type");
        msg = (IndexRequestMessage) listener.messagesReceived.get(1);
        assertEquals(irMsg.getID(), msg.getID(), "Should be the right message");
        assertFalse(msg.isOk(), "Should not be OK");

        irMsg = new IndexRequestMessage(RequestType.DEDUP_CRAWL_LOG, JOB_SET, null);
        JMSConnectionMockupMQ.updateMsgID(irMsg, "irMsg3");

    }


    /**
     * Verify that a message sent to the index server queue is dispatched to the appropriate handler if non-null and ok.
     * Verify that no call is made if message is null or not ok.
     */
    @Test
    public void testIndexServerListener() throws InterruptedException {
        // Start server and set a handler

        server = IndexRequestServer.getInstance();
        server.setHandler(RequestType.CDX, mmfbc);
        server.start();
        Thread.sleep(200); // necessary for the unittest to pass

        // Send OK message
        IndexRequestMessage irm = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        JMSConnectionMockupMQ.updateMsgID(irm, "ID-0");
        JMSConnectionMockupMQ conn = (JMSConnectionMockupMQ) JMSConnectionFactory.getInstance();
        conn.send(irm);
        conn.waitForConcurrentTasksToFinish();
        // Give a little time to reply
        Thread.sleep(200);
        conn.waitForConcurrentTasksToFinish();

        assertHandlerCalledWithParameter(mmfbc);

        // Send not-OK message
        irm = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        JMSConnectionMockupMQ.updateMsgID(irm, "ID-1");
        irm.setNotOk("Not OK");
        conn.send(irm);
        conn.waitForConcurrentTasksToFinish();
        // Give a little time to reply
        Thread.sleep(200);
        conn.waitForConcurrentTasksToFinish();

        // Check handler is NOT called
        assertEquals(1, mmfbc.cacheCalled, "Should NOT have called handler again");
    }


    @Test
    public void testUnblocking() throws InterruptedException {
        mmfbc.setMode(MockupMultiFileBasedCache.Mode.WAITING);
        server = IndexRequestServer.getInstance();
        server.setHandler(RequestType.CDX, mmfbc);
        server.start();
        Thread.sleep(200); // necessary for the unittest to pass

        // A message to visit with
        IndexRequestMessage irm = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        // Another message to visit with
        IndexRequestMessage irm2 = new IndexRequestMessage(RequestType.CDX, JOB_SET2, null);

        // Listen for replies
        GenericMessageListener listener = new GenericMessageListener();
        JMSConnectionMockupMQ conn = (JMSConnectionMockupMQ) JMSConnectionFactory.getInstance();
        conn.setListener(irm.getReplyTo(), listener);

        // Send both messages
        conn.send(irm);
        conn.send(irm2);
        conn.waitForConcurrentTasksToFinish();
        // Give a little time to reply
        Thread.sleep(200);
        conn.waitForConcurrentTasksToFinish();

        assertEquals(2, listener.messagesReceived.size(), "Should have replies from both messages");

        // Now, we test that the threads have actually run simultaneously, and
        // have awaken each other; not just timed out.
        assertTrue(mmfbc.woken, "Threads should have been woken up");
    }

    private void assertHandlerCalledWithParameter(MockupMultiFileBasedCache mjic) {
        // Check the handler is called
        assertEquals(1, mjic.cacheCalled, "Handler should be called");
        assertEquals(JOB_SET, mjic.cacheParameter, "Handler should be called with right parameter");
    }
}
