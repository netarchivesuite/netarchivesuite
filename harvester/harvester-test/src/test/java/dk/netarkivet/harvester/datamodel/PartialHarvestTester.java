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

import dk.netarkivet.common.utils.IteratorUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test cases specific to the PartialHarvest class.
 */
public class PartialHarvestTester extends DataModelTestCase {
    private static final String harvestName = "Event Harvest";
    private static final String order1xml = "default_orderxml";
    private static final String order2xml = "OneLevel-order";
    private static final Map<String, String> attributeValues = new HashMap<String, String>();
    private PartialHarvest harvest;

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        Schedule sched = ScheduleDAO.getInstance().read("DefaultSchedule");
        harvest = new PartialHarvest(new ArrayList<DomainConfiguration>(), sched, harvestName, "", "Everybody");
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Test that adding a single seed results in creation of all the appropriate objects.
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedsSimpleCase() {
        Set<String> seedlist = new HashSet<String>();
        seedlist.add("http://www.mydomain.dk/page1.jsp?aparam=avalue");

        final long maxbytes = 20000L;
        final int maxobjects = -1;
        harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        String expectedName = harvestName + "_" + order1xml + "_" + maxbytes + "Bytes" + "_UnlimitedObjects";

        Iterator<DomainConfiguration> dci = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc = dci.next();
        assertEquals(expectedName, dc.getName(), "DomainConfiguration should have expected name, ");
        assertEquals("mydomain.dk", dc.getDomainName(), "Should have expected domain name");
        assertEquals(maxbytes, dc.getMaxBytes(), "Should have expected byte limits");
        Iterator<SeedList> si = dc.getSeedLists();
        SeedList sl = si.next();
        assertEquals(expectedName, sl.getName(), "Should have expected seedlist name");
        assertTrue(seedlist.contains(sl.getSeedsAsString().trim()), "Seedlist should contain specified URL");
        // Should be no more domainconfigurations or seedlists
        assertFalse(dci.hasNext(), "Should only be one configuration in the harvest");
        assertFalse(si.hasNext(), "Should only be one seedlist in the configuration");
    }

    /**
     * Test names of seedlist with max bytes and max object defined.
     */
    @Tag("SlowTest")
    @Test
    public void testMixedLimitsSeedlistNames() {
        Set<String> seedlist = new HashSet<String>();
        seedlist.add("http://www.mydomain.dk/page1.jsp?aparam=avalue");
        final long maxbytes = 1024L;
        final int maxobjects = 250;
        harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);

        // maxbytes and max objects defined
        String expectedName = harvestName + "_" + order1xml + "_" + maxbytes + "Bytes" + "_" + maxobjects + "Objects";

        Iterator<DomainConfiguration> dci = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc = dci.next();
        assertEquals(expectedName, dc.getName(), "DomainConfiguration should have expected name, ");
        assertEquals(maxbytes, dc.getMaxBytes(), "Should have expected byte limits");
        assertEquals(maxobjects, dc.getMaxObjects(), "Should have expected objects limits");
    }

    /**
     * Test that adding a single seed results in creation of all the appropriate objects.
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedsInvalid() {
        Set<String> seedlist = new HashSet<String>();
        String badSeed1 = "http:// /";
        String badSeed2 = "www x";
        String badSeed3 = "http://x.y/ /";
        seedlist.add("http://www.x.dk/page1.jsp?aparam=avalue");
        seedlist.add(badSeed1);
        seedlist.add("www");
        seedlist.add(badSeed2);
        seedlist.add("http://a.b//");
        seedlist.add(badSeed3);

        final long maxbytes = 30000L;
        final int maxobjects = -1;
        Set<String> illegalSeeds = harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        assertTrue(illegalSeeds.contains(badSeed1), "Wrong seed '" + badSeed1 + "' must be in illegalSeeds list ");
        assertTrue(illegalSeeds.contains(badSeed2), "Wrong seed '" + badSeed2 + "' must be in illegalSeeds list ");
        assertTrue(illegalSeeds.contains(badSeed3), "Wrong seed '" + badSeed3 + "' must be in illegalSeeds list ");

        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        assertNotNull(updatedHarvest, "No harvest should be generated");
    }

    /**
     * Tests a) Non-default values for maxLoad, maxObjects b) That omitting "http://" is not a problem
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedsNonDefaultValues() {
        Set<String> seedlist = new HashSet<String>();
        seedlist.add("www.mydomain.dk/page1.jsp?aparam=avalue");
        final long maxbytes = -1L; // unlimited
        final int maxobjects = -1;

        harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        String expectedName = harvestName + "_" + order1xml + "_" + "UnlimitedBytes" + "_UnlimitedObjects";

        Iterator<DomainConfiguration> dci = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc = dci.next();
        assertEquals(expectedName, dc.getName(), "DomainConfiguration should have expected name, ");
        assertEquals("mydomain.dk", dc.getDomainName(), "Should have expected domain name");
        assertEquals(maxbytes, dc.getMaxBytes(), "Should have expected byte limits");
        Iterator<SeedList> si = dc.getSeedLists();
        SeedList sl = si.next();
        assertEquals(expectedName, sl.getName(), "Should have expected seedlist name");
        assertEquals(1, seedlist.size(), "Should only contain one seed, but has " + seedlist.size());
        Object[] seedsAsArray = seedlist.toArray();
        assertEquals("http://" + seedsAsArray[0], sl.getSeedsAsString().trim(), "Seedlist should contain specified URL");
        // Should be no more domainconfigurations or seedlists
        assertFalse(dci.hasNext(), "Should only be one configuration in the harvest");
        assertFalse(si.hasNext(), "Should only be one seedlist in the configuration");
    }

    /**
     * Checks that a) parsing of subdomains is ok and b) https is supported
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedsWithSubdomain() {
        Set<String> seedlist = new HashSet<String>();
        seedlist.add("https://www.asubdomain.mydomain.dk/page1.jsp?aparam=avalue");
        final long maxbytes = 50000L;
        final int maxobjects = -1;

        harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        String expectedName = harvestName + "_" + order1xml + "_" + maxbytes + "Bytes" + "_UnlimitedObjects";
        //
        Iterator<DomainConfiguration> dci = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc = dci.next();
        assertEquals(expectedName, dc.getName(), "DomainConfiguration should have expected name, ");
        assertEquals("mydomain.dk", dc.getDomainName(), "Should have expected domain name");
        assertEquals(maxbytes, dc.getMaxBytes(), "Should have expected byte limits");
        Iterator<SeedList> si = dc.getSeedLists();
        SeedList sl = si.next();
        assertEquals(expectedName, sl.getName(), "Should have expected seedlist name");
        assertTrue(seedlist.contains(sl.getSeedsAsString().trim()), "Seedlist should contain specified URL");
        // Should be no more domainconfigurations or seedlists
        assertFalse(dci.hasNext(), "Should only be one configuration in the harvest");
        assertFalse(si.hasNext(), "Should only be one seedlist in the configuration");
    }

    /**
     * Test that we can correctly process a seedlist with multiple entries.
     */
    @Tag("SlowTest")
    @Test
    public void testAddComplexSeedlist() {
        Set<String> seedlist = new HashSet<String>();
        seedlist.add("\thttps://www.asubdomain.mydomain.dk/page1.jsp?aparam=avalue");
        seedlist.add("www.anewdomain.dk/index.html  ");
        seedlist.add("www.mydomain.dk/page2.jsp ");

        final long maxbytes = 60000L;
        final int maxobjects = -1;

        harvest.addSeeds(seedlist, order1xml, maxbytes, maxobjects, attributeValues);
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        String expectedName = harvestName + "_" + order1xml + "_" + maxbytes + "Bytes" + "_UnlimitedObjects";
        // Should be two configurations
        Iterator<DomainConfiguration> dci = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc1 = dci.next();
        DomainConfiguration dc2 = dci.next();
        assertFalse(dci.hasNext(), "Should be exactly two configurations");
        assertEquals(expectedName, dc1.getName(), "Configuration should have expected name");
        assertEquals(expectedName, dc2.getName(), "Configuration should have expected name");
        assertEquals(maxbytes, dc1.getMaxBytes(), "Should have expected byte limits");
        assertEquals(maxbytes, dc2.getMaxBytes(), "Should have expected byte limits");
        String name1 = dc1.getDomainName();
        String name2 = dc2.getDomainName();
        boolean order1 = name1.equals("mydomain.dk") && name2.equals("anewdomain.dk");
        boolean order2 = name2.equals("mydomain.dk") && name1.equals("anewdomain.dk");
        assertTrue(order1 || order2, "The two domains should correspond to the configurations");
        // Check that mydomain config contains both seeds
        DomainConfiguration myDomainConfig = null;
        DomainConfiguration newDomainConfig = null;
        if (order1) {
            myDomainConfig = dc1;
            newDomainConfig = dc2;
        } else {
            myDomainConfig = dc2;
            newDomainConfig = dc1;
        }
        // Check mydomain seedlist
        Iterator<SeedList> mdsli = myDomainConfig.getSeedLists();
        SeedList seedList = mdsli.next();
        assertFalse(mdsli.hasNext(), "Should be one seedlist");
        List<String> seeds = seedList.getSeeds();
        assertTrue(seeds.contains("https://www.asubdomain.mydomain.dk/page1.jsp?aparam=avalue"),
                "Should contain expected seeds");
        assertTrue(seeds.contains("http://www.mydomain.dk/page2.jsp"), "Should contain expected seeds");
        assertEquals(2, seeds.size(), "Seedlist should have two entries");
        // check newdomain seedlist
        Iterator<SeedList> ndsli = newDomainConfig.getSeedLists();
        assertFalse(mdsli.hasNext(), "Should be one seedlist");
        seedList = ndsli.next();
        seeds = seedList.getSeeds();
        assertTrue(seeds.contains("http://www.anewdomain.dk/index.html"), "Should contain expected seed");
        assertEquals(1, seeds.size(), "Seedlist should have one entry");

    }


    /**
     * Test that setting domain configurations actually removes duplicates.
     */
    @Tag("SlowTest")
    @Test
    public void testSetDomainConfigurations() throws Exception {
        List<DomainConfiguration> nodupslist = IteratorUtils.toList(harvest.getDomainConfigurations());

        assertEquals(0, nodupslist.size(), "Should have no entries in domain config list from start");

        DomainDAO ddao = DomainDAO.getInstance();
        Domain d = ddao.read("netarkivet.dk");
        DomainConfiguration dc = d.getDefaultConfiguration();
        List<DomainConfiguration> dclist = new ArrayList<DomainConfiguration>();
        dclist.add(dc);
        dclist.add(dc);
        harvest.setDomainConfigurations(dclist);
        nodupslist = IteratorUtils.toList(harvest.getDomainConfigurations());

        assertEquals(1, nodupslist.size(), "Should have 1 entry in domain config list after adding same twice");

        Domain d2 = ddao.read("netarkivet.dk");
        ddao.update(d2);
        d = ddao.read("netarkivet.dk");

        nodupslist.add(d.getDefaultConfiguration());
        nodupslist.add(dc);

        harvest.setDomainConfigurations(nodupslist);

        nodupslist = IteratorUtils.toList(harvest.getDomainConfigurations());

        assertEquals(1,
                nodupslist.size(), "Should have 1 entry in domain config list after adding" + " same after updates");

        List<DomainConfiguration> list = Collections.emptyList();
        harvest.setDomainConfigurations(list);

        nodupslist = IteratorUtils.toList(harvest.getDomainConfigurations());
        assertEquals(0, nodupslist.size(), "Should have no entries after setting to empty list");
    }

    /**
     * test that we can call addSeeds() multiple times and both update existing configurations and add new ones
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedsMiscNewlines() {
        Set<String> list1 = new HashSet<String>();
        list1.add("www.1.dk\n\r");
        list1.add("www.2.dk/index.jsp\n\n");
        list1.add("www.3.dk\r\n");
        list1.add("3.dk/test\r");
        list1.add("3.dk/tyst");

        final long maxbytes = 90000L;
        final int maxobjects = -1;

        harvest.addSeeds(list1, order1xml, maxbytes, maxobjects, attributeValues);
        //
        // So now we have the following:
        // www.1.dk has one configuration, with one seed
        // www.2.dk has one configuration, with one seed
        // www.3.dk has one configuration, with three seeds
        PartialHarvest updatedHarvest = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition(
                harvestName);
        Iterator<DomainConfiguration> dcs = updatedHarvest.getDomainConfigurations();
        DomainConfiguration dc;
        int count = 0;
        while (dcs.hasNext()) {
            count++;
            dc = dcs.next();
            if (dc.getDomainName().equals("1.dk")) {
                assertEquals(1, dc.getSeedLists().next().getSeeds().size(), "Should have one seed");
            }
            if (dc.getDomainName().equals("2.dk")) {
                assertEquals(1, dc.getSeedLists().next().getSeeds().size(), "Should have one seed");
            }
            if (dc.getDomainName().equals("3.dk")) {
                assertEquals(3, dc.getSeedLists().next().getSeeds().size(), "Should have three seeds");
            }
            assertEquals(maxbytes, dc.getMaxBytes(), "Should have right max bytes");
        }
        assertEquals(3, count, "Three domains should be added");
    }

    /**
     * Verify that you can delete only DomainConfiguration from the list of DomainConfigurations associated with a
     * PartialHarvest.
     */
    @Tag("SlowTest")
    @Test
    public void testRemoveDomainconfiguration() {
        DomainDAO ddao = DomainDAO.getInstance();
        Domain d = ddao.read("netarkivet.dk");
        DomainConfiguration dc = d.getDefaultConfiguration();
        SparseDomainConfiguration dcKey = new SparseDomainConfiguration(dc.getDomainName(), dc.getName());
        List<DomainConfiguration> dclist = new ArrayList<DomainConfiguration>();
        dclist.add(dc);
        harvest.setDomainConfigurations(dclist);
        List<DomainConfiguration> configList = IteratorUtils.toList(harvest.getDomainConfigurations());
        assertTrue(configList.size() == 1, "Should have one config now");
        harvest.removeDomainConfiguration(dcKey);
        configList = IteratorUtils.toList(harvest.getDomainConfigurations());
        assertTrue(configList.size() == 0, "Should have zero configs now");
    }

}
