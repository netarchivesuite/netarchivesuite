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
package dk.netarkivet.common.distribute;

import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unittests of the class dk.netarkivet.common.distribute.Channels.
 */
public class ChannelsTester {
    ReloadSettings rs = new ReloadSettings();

    @BeforeEach
    public void setUp() {
        rs.setUp();
    }

    @AfterEach
    public void tearDown() {
        Channels.reset();
        rs.tearDown();
    }

    /**
     * This test checks that changing settings and resetting actually changes things.
     *
     * @throws Exception
     */
    @Test
    public void testReset() throws Exception {
        String env = Settings.get(CommonSettings.ENVIRONMENT_NAME);
        assertEquals( env + "_ONE_THE_BAMON", Channels
                .getTheBamon().getName(),"Channel must have default name before changing settings");
        Settings.set(CommonSettings.USE_REPLICA_ID, "TWO");
        assertEquals(env + "_ONE_THE_BAMON", Channels
                .getTheBamon().getName(),"Channel name must not change just because setting does");
        Channels.reset();
        assertEquals(env + "_TWO_THE_BAMON", Channels
                .getTheBamon().getName(),"Channel name should change after resetting channels");
    }

    /**
     * This test checks that changing settings and resetting actually changes things.
     *
     * @throws Exception
     */
    @Test
    public void testBadLocation() throws Exception {
        Channels.reset();
        String env = Settings.get(CommonSettings.ENVIRONMENT_NAME);
        assertEquals(
                env + "_" + Settings.get(CommonSettings.USE_REPLICA_ID) + "_THE_BAMON", Channels.getTheBamon()
                        .getName(), "Channel must have default name before changing settings");
        Settings.set(CommonSettings.USE_REPLICA_ID, "NOWHERE");
        try {
            Channels.reset();
            Channels.getTheBamon();
            fail("Should fail when getting channel after setting bad location");
        } catch (UnknownID e) {
            // Expected exception
        }
    }

    /**
     * Test method to get BAMOn channel for a particular location.
     */
    @Test
    public void testGetBAMONForReplica() {
        ChannelID ch1 = Channels.getBaMonForReplica("TWO");
        assertFalse(ch1.getName().lastIndexOf("TWO") == -1, "Should get channel for TWO, not " + ch1.getName());
        ChannelID ch2 = Channels.getBaMonForReplica("ONE");
        assertFalse(ch2.getName().lastIndexOf("ONE") == -1, "Should get channel for ONE, not " + ch2.getName());
        try {
            ChannelID ch3 = Channels.getBaMonForReplica("AB");
            fail("Should throw exception, not return " + ch3.getName());
        } catch (ArgumentNotValid e) {
            // expected
        }

        Settings.set(CommonSettings.ENVIRONMENT_NAME, "A_B");
        Channels.reset();
        ChannelID ch = Channels.getBaMonForReplica("ONE");
        StringAsserts.assertStringContains("Should find channel even when environment " + "contains underscores",
                "ONE", ch.getName());
    }

    /**
     * Verify that getting the JMS channel for the index server - does not throw an exception - returns a non-null
     * value.
     */
    @Test
    public void testGetThisIndexClient() {
        assertNotNull(Channels.getThisIndexClient(), "Should return a non-null ChannelID");
    }

    /**
     * Verify that getting the JMS channel for the local index client - does not throw an exception - returns a non-null
     * value.
     */
    @Test
    public void testGetTheIndexServer() {
        assertNotNull(Channels.getTheIndexServer(), "Should return a non-null ChannelID");
    }

    /**
     * Test if static method Channels.isTopic(String name) works. Only names containing substring "ALL_BA" is considered
     * a name for a topic.
     */
    @Test
    public void testIsTopic() {
        ChannelID[] queues = new ChannelID[]{Channels.getAnyBa(), //
                Channels.getTheRepos(), //
                Channels.getTheIndexServer(), //
                Channels.getError(), //
                Channels.getThisIndexClient(), //
        };

        for (ChannelID queue : queues) {
            String queueName = queue.getName();
            assertFalse(Channels.isTopic(queueName), queueName + " is not a topic");
        }

        ChannelID[] topics = new ChannelID[]{Channels.getAllBa(), Channels.getTheMonitorServer(),};

        for (ChannelID topic : topics) {
            String topicName = topic.getName();
            assertTrue(Channels.isTopic(topicName), topicName + " is a topic");
        }
    }
}
