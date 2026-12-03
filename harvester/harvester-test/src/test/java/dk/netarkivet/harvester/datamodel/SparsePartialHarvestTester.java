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

/**
 * Test cases specific to class SparsePartialHarvest
 */

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class SparsePartialHarvestTester extends DataModelTestCase {
    private static final String harvestName = "Event Harvest";
    private PartialHarvest harvest;

    // private static final String order1 = "default_orderxml";
    // private static final String order2 = "OneLevel-order";

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        Schedule sched = ScheduleDAO.getInstance().read("DefaultSchedule");
        harvest = new PartialHarvest(new ArrayList<DomainConfiguration>(), sched, harvestName, "", "Everybody");
        HarvestDefinitionDAO.getInstance().create(harvest);
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Test constructor.
     */
    @Tag("SlowTest")
    @Test
    public void testConstructor() {
        SparsePartialHarvest sph = new SparsePartialHarvest(harvest.oid, harvest.harvestDefName, harvest.comments,
                harvest.getNumEvents(), harvest.submissionDate, harvest.isActive, harvest.getEdition(), harvest
                .getSchedule().getName(), harvest.getNextDate(), harvest.getAudience(), harvest.getChannelId(), harvest.getCrawlerTraps());
        assertEquals(harvest.getOid(), sph.getOid(), "Should have same oid");
    }

    /**
     * Test the method getSparsePartialHarvest
     */
    @Tag("SlowTest")
    @Test
    public void testGetSparsePartialHarvest() {
        if (harvest.oid == null) {
            harvest.setOid(Long.valueOf(1L));
        }
        SparsePartialHarvest sph = HarvestDefinitionDBDAO.getInstance().getSparsePartialHarvest(harvestName);
        assertNotNull(sph, "Should be not null");

        PartialHarvest sphComplete = (PartialHarvest) HarvestDefinitionDBDAO.getInstance().getHarvestDefinition(
                harvestName);
        assertEquals(sph.getName(),
                sphComplete.getName(), "the SparsePartialHarvest and PartialHarvest should have same name");
        assertEquals(
                sph.getScheduleName(), sphComplete.getSchedule().getName(), "the SparsePartialHarvest and PartialHarvest should have same named schedule ");
        assertEquals(sph.getOid(),
                sphComplete.getOid(), "the SparsePartialHarvest and PartialHarvest should have same oid");
        assertEquals(
                sph.getSubmissionDate(), sphComplete.getSubmissionDate(), "the SparsePartialHarvest and PartialHarvest should have same SubmissionDate");
        assertEquals(sph.getComments(),
                sphComplete.getComments(), "the SparsePartialHarvest and PartialHarvest should have same comments");
        assertEquals(sph.getNextDate(),
                sphComplete.getNextDate(), "the SparsePartialHarvest and PartialHarvest should have same NextDate");
        assertEquals(sph.getEdition(),
                sphComplete.getEdition(), "the SparsePartialHarvest and PartialHarvest should have same edition");

        assertEquals(sph.getNumEvents(),
                sphComplete.getNumEvents(), "the SparsePartialHarvest and PartialHarvest should have same NumEvents");
        assertEquals(sph.isActive(),
                sphComplete.isActive, "the SparsePartialHarvest and PartialHarvest should have same active-state");
    }
}
