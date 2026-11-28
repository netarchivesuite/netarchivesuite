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

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.common.utils.IteratorUtils;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.StringAsserts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test the persistence framework for Domain.
 */
public class DomainDAOTester extends DataModelTestCase {

    private static final int NUM_DOMAINS = 4;

    /**
     * Reset the domain DAO.
     */
    public static void resetDomainDAO() {
        DomainDAO.resetSingleton();
    }

    /**
     * Set the domain DAO to a specific object.
     */
    public static void setDomainDAO(DomainDAO dao) throws NoSuchFieldException, IllegalAccessException {
        Field f = ReflectUtils.getPrivateField(DomainDAO.class, "instance");
        f.set(null, dao);
    }

    /**
     * Returns the domain object for the specified name. Creates the domain in the DB if it doesn't exist.
     */
    public static Domain getDomain(String domainName) {
        DomainDAO dao = DomainDAO.getInstance();
        if (!dao.exists(domainName)) {
            Domain domain = Domain.getDefaultDomain(domainName);
            domain.addSeedList(TestInfo.seedlist);
            DomainConfiguration cfg1 = TestInfo.getDefaultConfig(domain);
            domain.addConfiguration(cfg1);
            dao.create(domain);
        }
        return dao.read(domainName);
    }

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Check that creation of a new Domain instance succeeds.
     */
    @Test
    @Tag("SlowTest")
    public void testCreateAndRead() {
        DomainDAO dao = DomainDAO.getInstance();
        Domain wd = TestInfo.getDefaultNewDomain();
        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);
        String domainName = wd.getName();

        Connection conn = HarvestDBConnection.get();
        try {
            dao.create(conn, wd);
        } finally {
            HarvestDBConnection.release(conn);
        }

        // check that it is possible to retrieve the domain information again
        DomainDAO dao2 = DomainDAO.getInstance();
        Domain wd2 = dao2.read(domainName);

        cfg1 = wd.getConfiguration(TestInfo.DEFAULTCFGNAME);

        DomainConfiguration cfg2 = wd2.getConfiguration(TestInfo.DEFAULTCFGNAME);

        /* Verify that saved and loaded data identical */
        assertEquals(wd.getName(), wd2.getName(), "Retrieved data must match stored data");
        assertEquals(cfg1.getMaxObjects(), cfg2.getMaxObjects(), "Retrieved data must match stored data");
        assertEquals(cfg1.getMaxRequestRate(), cfg2.getMaxRequestRate(), "Retrieved data must match stored data");
        CollectionAsserts.assertIteratorEquals("Retrieved data must match stored data", cfg1.getSeedLists(),
                cfg2.getSeedLists());
        assertEquals( cfg1.getOrderXmlName(), cfg2.getOrderXmlName(),"Retrieved data must match stored data");
        CollectionAsserts.assertIteratorEquals("Retrieved data must match stored data", cfg1.getPasswords(),
                cfg2.getPasswords());

        SeedList seedlist1 = wd.getSeedList(TestInfo.SEEDLISTNAME);
        SeedList seedlist2 = wd2.getSeedList(TestInfo.SEEDLISTNAME);
        assertEquals( seedlist1.getSeedsAsString(),
                seedlist2.getSeedsAsString(),"Retrieved data must match stored data");

        // Test that we can't create it again.
        conn = HarvestDBConnection.get();
        try {
            dao.create(conn, wd);
            fail("Should not be able to create an already existing domain " + wd);
        } catch (PermissionDenied expected) {
            // Expected case
        }
    }

    /**
     * Check check updating of an existing entry.
     */
    @Tag("SlowTest")
    @Test
    public void testUpdate() {
        DomainDAO dao = DomainDAO.getInstance();

        /* Create domain to update */
        Domain wd = TestInfo.getDefaultNewDomain();
        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        String domainName = wd.getName();
        dao.create(wd);

        try {
            dao.update(null);
            fail("Null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            Domain wdnew = Domain.getDefaultDomain("UnknownId.com");
            dao.update(wdnew);
            fail("Unknown ID");
        } catch (UnknownID e) {
            // expected
        }

        // modify the domain definition and update
        wd.addSeedList(TestInfo.seedlist2);
        dao.update(wd);

        // check that the modified domain can be retrieved
        DomainDAO dao2 = DomainDAO.getInstance();
        Domain wd2 = dao2.read(domainName);
        wd2.getSeedList(TestInfo.SEEDLISTNAME2);
    }

    /**
     * Check that updating an entry that has already been modified results in an IOFailure.
     */
    @Tag("SlowTest")
    @Test
    public void testOptimisticLocking() {
        DomainDAO dao = DomainDAO.getInstance();

        /* Create domain to update */
        Domain wd = TestInfo.getDefaultNewDomain();
        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        dao.create(wd);

        // Load the domain into 2 different instances
        Domain inst1 = dao.read(wd.getName());
        Domain inst2 = dao.read(wd.getName());

        assertEquals(inst2.getEdition(), inst1.getEdition(), "The instances should have the same edition number");

        // updating the first instance should succeed
        // notice that an update of an unmodified instance still
        // is expected to increment the edition counter
        dao.update(inst1);

        try {
            dao.update(inst2);
            fail("The previous update of inst1 should result in an inst2 update error");
        } catch (PermissionDenied e) {
            // expected
        }

    }

    /**
     * Test retrieval of all domains.
     */
    @Tag("SlowTest")
    @Test
    public void testGetAllDomains() {
        DomainDAO dao = DomainDAO.getInstance();

        // count domains already present
        Iterator<Domain> dwl = dao.getAllDomains();

        List<Domain> domains = new ArrayList<Domain>();
        while (dwl.hasNext()) {
            Domain wd = (Domain) dwl.next();
            domains.add(wd);
        }

        // Add a whole bunch of new domains
        for (int i = 0; i < NUM_DOMAINS; ++i) {
            Domain wd = Domain.getDefaultDomain("www" + i + ".com");
            wd.addSeedList(TestInfo.seedlist);
            wd.addConfiguration(TestInfo.getDefaultConfig(wd));
            dao.create(wd);
        }

        // Retrieve the list of created domains
        dwl = dao.getAllDomains();

        List<Domain> newDomains = new ArrayList<Domain>();
        while (dwl.hasNext()) {
            Domain wd = (Domain) dwl.next();
            newDomains.add(wd);
        }

        // not really the most stringent test but probably sufficient
        int added_domains = newDomains.size() - domains.size();
        assertEquals(NUM_DOMAINS, added_domains, NUM_DOMAINS + " domains added, " + NUM_DOMAINS + " domains expected.\nOriginal domains: "
                + domains + "\nNew domains: " + newDomains);
    }

    /**
     * Test for bug #121: Trying to access a non-existing domain creates part of the domain structure.
     */
    @Tag("SlowTest")
    @Test
    public void testAccessNonExisting() {
        DomainDAO dao = DomainDAO.getInstance();

        assertFalse(dao.exists(TestInfo.DEFAULTNEWDOMAINNAME),
                "Domain '" + TestInfo.DEFAULTNEWDOMAINNAME + "' should not exist");
        try {
            dao.read(TestInfo.DEFAULTNEWDOMAINNAME);
            fail("Should not be able to read '" + TestInfo.DEFAULTNEWDOMAINNAME + "' before creating it");
        } catch (UnknownID expected) {
            //
        }

        assertFalse(dao.exists(TestInfo.DEFAULTNEWDOMAINNAME),
                "Domain '" + TestInfo.DEFAULTNEWDOMAINNAME + "' should not exist after failed read");

        Domain wd = TestInfo.getDefaultNewDomain();
        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        dao.create(wd);
        assertTrue(dao.exists(TestInfo.DEFAULTNEWDOMAINNAME),
                "Domain '" + TestInfo.DEFAULTNEWDOMAINNAME + "' should exist");

        dao.read(TestInfo.DEFAULTNEWDOMAINNAME);
    }

    /**
     * Test that an existing domain can be read.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testRead() throws Exception {
        DomainDAO dao = DomainDAO.getInstance();
        Domain d = dao.read("dr.dk");
        assertNotNull(d, "Domain should exist");
        assertEquals("dr.dk", d.getName(), "Domain name should be correct");
        assertEquals("fuld_dybde", d.getDefaultConfiguration().getName(), "Default configuration should be correct");
        int count = 0;
        for (Iterator<DomainConfiguration> i = d.getAllConfigurations(); i.hasNext(); i.next(), count++) {
        }
        assertEquals(1, count, "Number of configurations should be 1");
        assertFalse(d.getAllPasswords().hasNext(), "Number of password entries should be 0");
        assertEquals(1, d.getAllDomainOwnerInfo().length, "Amount of domain owner info should be correct");
        count = 0;
        for (Iterator<SeedList> i = d.getAllSeedLists(); i.hasNext(); i.next(), count++) {
        }
        assertEquals(1, count, "Number of seedlists should be 1");
        assertEquals(1, d.getAllDomainOwnerInfo().length, "Amount of owner info should be 1");
    }

    /**
     * Test HarvestInfo read and write.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testReadAndWriteHarvestInfo() throws Exception {
        DomainDAO dao = DomainDAO.getInstance();
        Domain domain0 = dao.read("dr.dk");

        // Testinfo
        HarvestInfo[] his = new HarvestInfo[]{
                new HarvestInfo(Long.valueOf(4), domain0.getName(), "fuld_dybde", new Date(400000L), 40, 1,
                        StopReason.DOWNLOAD_COMPLETE),
                new HarvestInfo(Long.valueOf(2), domain0.getName(), "fuld_dybde", new Date(300000L), 30, 2,
                        StopReason.OBJECT_LIMIT),
                new HarvestInfo(Long.valueOf(3), domain0.getName(), "fuld_dybde", new Date(200000L), 20, 3,
                        StopReason.OBJECT_LIMIT),
                new HarvestInfo(Long.valueOf(1), domain0.getName(), "fuld_dybde", new Date(100000L), 10, 4,
                        StopReason.OBJECT_LIMIT)};

        // clear history
        DomainHistory domainHistory0 = domain0.getHistory();
        assertFalse(domainHistory0.getHarvestInfo().hasNext(), "There should be 0 harvest infos before adding");

        domainHistory0.addHarvestInfo(his[0]);
        domainHistory0.addHarvestInfo(his[1]);
        domainHistory0.addHarvestInfo(his[2]);
        domainHistory0.addHarvestInfo(his[3]);

        dao.update(domain0);

        Domain domain1 = dao.read("dr.dk");
        DomainHistory domainHistory1 = domain1.getHistory();

        List<HarvestInfo> readhislist = new ArrayList<HarvestInfo>();

        for (Iterator<HarvestInfo> i = domainHistory1.getHarvestInfo(); i.hasNext(); ) {
            readhislist.add(i.next());
        }

        HarvestInfo[] readhis = readhislist.toArray(new HarvestInfo[0]);

        assertTrue(Arrays.equals(his, readhis), "The info read should be the same as the info stored:" + Arrays.asList(his) + "\n" + "but was: "
                + Arrays.asList(readhis));
    }

    /**
     * Test that we get the right harvestinfo when asking based on an old harvestinfo.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testGetHarvestInfoBasedOnPreviousHarvestDefinition() throws Exception {
        DomainDAO dao = DomainDAO.getInstance();
        try {
            dao.getHarvestInfoBasedOnPreviousHarvestDefinition(null);
            fail("Should throw exception on null argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        HarvestDefinition hd = HarvestDefinition.createFullHarvest("Full Harvest", "Test of full harvest", null, 2000,
                Constants.DEFAULT_MAX_BYTES, Constants.DEFAULT_MAX_JOB_RUNNING_TIME);
        hd.setSubmissionDate(new Date());
        HarvestDefinitionDAO.getInstance().create(hd);

        Domain domain0 = dao.read("dr.dk");
        DomainConfiguration config0 = domain0.getDefaultConfiguration();
        Domain domain1 = dao.read("netarkivet.dk");
        DomainConfiguration config1 = domain1.getDefaultConfiguration();
        Domain domain2 = dao.read("statsbiblioteket.dk");
        DomainConfiguration config2 = domain2.getDefaultConfiguration();

        // milliseconds cleared since they disappear in the DAO
        long time = System.currentTimeMillis() / 1000 * 1000;
        // An older harvest info that should NOT be returned
        Date then = new Date(time);
        HarvestInfo old_hi0 = new HarvestInfo(Long.valueOf(42L), domain0.getName(), config0.getName(), then, 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE);
        domain0.getHistory().addHarvestInfo(old_hi0);
        dao.update(domain0);

        // An older harvest info with same harvest definition that should NOT be returned
        // HarvestInfo old_hi1 = new HarvestInfo(hd.getOid(), domain1.getName(), config1.getName(), then);
        // old_hi1.setStopReason(StopReason.SIZE_LIMIT);
        // config1.addHarvestInfo(old_hi1);
        // jobDAO.update(domain1);

        // Three harvest infos, one for each type
        Date now = new Date(time + 1000);
        HarvestInfo hi0 = new HarvestInfo(hd.getOid(), domain0.getName(), config0.getName(), now, 1L, 1L,
                StopReason.OBJECT_LIMIT);
        domain0.getHistory().addHarvestInfo(hi0);
        dao.update(domain0);

        HarvestInfo hi1 = new HarvestInfo(hd.getOid(), domain1.getName(), config1.getName(), now, 1L, 1L,
                StopReason.OBJECT_LIMIT);
        domain1.getHistory().addHarvestInfo(hi1);
        dao.update(domain1);

        HarvestInfo hi2 = new HarvestInfo(hd.getOid(), domain2.getName(), config2.getName(), now, 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE);
        domain2.getHistory().addHarvestInfo(hi2);
        dao.update(domain2);

        // A newer harvest info that should NOT be returned
        Date later = new Date(time + 2000);
        HarvestInfo new_hi0 = new HarvestInfo(Long.valueOf(43L), domain0.getName(), config0.getName(), later, 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE);
        domain0.getHistory().addHarvestInfo(new_hi0);
        dao.update(domain0);

        HarvestDefinitionDAO.getInstance().update(hd);

        // Test that we get exactly the three harvest infos
        Iterator<HarvestInfo> i = dao.getHarvestInfoBasedOnPreviousHarvestDefinition(hd);
        List<HarvestInfo> tmp = new ArrayList<HarvestInfo>(3);
        while (i.hasNext()) {
            tmp.add(i.next());
        }
        HarvestInfo[] hi = tmp.toArray(new HarvestInfo[0]);
        assertEquals(3,
                hi.length, "There should be three pieces of HarvestInfo for harvest," + "but found " + Arrays.asList(hi));

        assertTrue(hi[0].equals(hi0) || hi[1].equals(hi0) || hi[2].equals(hi0),
                "One harvestinfo should be hi0" + hi[0] + "," + hi[1] + "," + hi[2]);

        assertTrue(hi[0].equals(hi1) || hi[1].equals(hi1) || hi[2].equals(hi1),
                "One harvestinfo should be hi1" + hi[0] + "," + hi[1] + "," + hi[2]);

        assertTrue(hi[0].equals(hi2) || hi[1].equals(hi2) || hi[2].equals(hi2),
                "One harvestinfo should be hi2" + hi[0] + "," + hi[1] + "," + hi[2]);
    }

    @Tag("SlowTest")
    @Test
    public void testGetCountDomains() throws Exception {
        assertEquals(4, DomainDAO.getInstance().getCountDomains(), "Must have expected number of domains");
    }

    /**
     * Test that crawler traps can be reread from DAO
     */
    @Tag("SlowTest")
    @Test
    public void testReadWriteCrawlerTraps() {
        // Add some crawler traps
        Domain d = Domain.getDefaultDomain("adomain.dk");
        List<String> definedregexps = new ArrayList<String>();
        definedregexps.add(".*dr\\.dk.*/.*\\.cgi");
        definedregexps.add(".*statsbiblioteket\\.dk/gentofte.*");
        boolean strictMode = true;
        d.setCrawlerTraps(definedregexps, strictMode);

        // write and read the crawler traps
        DomainDAO.getInstance().create(d);
        Domain d2 = DomainDAO.getInstance().read("adomain.dk");

        // compare
        List<String> foundregexps = d2.getCrawlerTraps();
        assertEquals(definedregexps, foundregexps, "Crawler traps should be saved as given");
    }

    private void checkDomainGlob(DomainDAO dao, final String glob, final String[] domains) {
        List<String> match1 = dao.getDomains(glob);
        List<String> match1res = Arrays.asList(domains);
        assertEquals(domains.length,
                match1.size(), "Should find " + domains.length + " domains total, only got " + match1);
        int i = 0;
        for (String s : match1res) {
            assertEquals("Domain " + i + " should be " + s, s, match1.get(i));
            i++;
        }
    }

    @Tag("SlowTest")
    @Test
    public void testGetDomainHarvestInfo() throws Exception {
        DomainDAO dao = DomainDAO.getInstance();

        final String domainName = "netarkivet.dk";
        Domain d = dao.read(domainName);
        DomainConfiguration dc = d.getDefaultConfiguration();
        HarvestInfo hi = new HarvestInfo(42L, 1L, domainName, dc.getName(), new Date(2L), 10000L, 100L,
                StopReason.DOWNLOAD_COMPLETE);
        d.getHistory().addHarvestInfo(hi);
        d.updateConfiguration(dc);
        dao.update(d);

        Domain d2 = dao.read(domainName);
        assertEquals(1,
                IteratorUtils.toList(d2.getHistory().getHarvestInfo()).size(), "Domain should have harvest info after load");
        dc = d2.getDefaultConfiguration();
        assertEquals(Long.valueOf(1), d2.getHistory()
                .getMostRecentHarvestInfo(dc.getName()).getJobID(), "Default config should have harvest info for job 1");

        // For bug 570, test if having some history info with no job id
        // generates too many entries.
        hi = new HarvestInfo(42L, null, domainName, dc.getName(), new Date(1L), 10L, 2L, StopReason.DOWNLOAD_COMPLETE);
        d2.getHistory().addHarvestInfo(hi);
        hi = new HarvestInfo(42L, null, domainName, dc.getName(), new Date(3L), 11L, 3L, StopReason.DOWNLOAD_COMPLETE);
        d2.getHistory().addHarvestInfo(hi);
        d2.updateConfiguration(dc);
        dao.update(d2);
        d2 = dao.read(domainName);
        assertEquals(3,
                IteratorUtils.toList(d2.getHistory().getHarvestInfo()).size(), "Domain should now have two more harvest infos");
    }

    /**
     * Test that we cannot store a domain that drops configs, seedlists or passwords that are in use.
     */
    @Tag("SlowTest")
    @Test
    public void testDeleteSubparts() {
        DomainDAO dao = DomainDAO.getInstance();

        final String domainName = "kb.dk";
        Domain d = dao.read(domainName);

        // passwords
        d.removePassword("alphapassword");
        dao.update(d);
        // Should not get a failure.
        d = dao.read(domainName);
        assertFalse(d.hasPassword("alphapassword"), "Password should be deleted in stored version");

        try {
            d.removePassword("testpassword");
            dao.update(d);
            fail("Should get exception trying to delete used password");
        } catch (PermissionDenied e) {
            StringAsserts.assertStringContains("Should mention config in error message",
                    d.getConfiguration("fuld_dybde").getName(), e.getMessage());
        }
        d = dao.read(domainName);
        assertTrue(d.hasPassword("testpassword"), "Undeletable password should still exist in stored version");

        // seedlists
        d.removeSeedList("deletable");
        dao.update(d);
        d = dao.read(domainName);
        assertFalse(d.hasSeedList("deletable"), "Seedlist should be deleted in stored version");

        try {
            d.removeSeedList("default");
            dao.update(d);
            fail("Should get exception trying to delete used seedlist");
        } catch (PermissionDenied e) {
            StringAsserts.assertStringContains("Should mention config in error message", d.getDefaultConfiguration()
                    .getName(), e.getMessage());
        }
        d = dao.read(domainName);
        assertTrue(d.hasSeedList("default"), "Seedlist should still exist in stored version");

        // configurations
        final String defaultConfigName = d.getDefaultConfiguration().getName();
        assertFalse(dao.mayDelete(d.getConfiguration(defaultConfigName)),
                "mayDelete should not allow deletion of default config " + defaultConfigName);
        try {
            d.removeConfiguration(defaultConfigName);
            dao.update(d);
            fail("Should get error trying to delete the default config");
        } catch (PermissionDenied e) {
            // expected
        }
        d = dao.read(domainName);
        assertTrue(d.hasConfiguration(defaultConfigName), "Default config should still exist in stored version");

        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        PartialHarvest hd = (PartialHarvest) hddao.read(42L);
        List<DomainConfiguration> configs = new ArrayList<DomainConfiguration>();
        final String nonDefaultConfigName = "fuld_dybde";
        configs.add(d.getConfiguration(nonDefaultConfigName));
        // hddao.addDomainConfiguration(hd, new DomainConfigurationKey(
        // d.getConfiguration(nonDefaultConfigName)));
        hd.setDomainConfigurations(configs);
        hddao.update(hd);

        assertFalse(dao.mayDelete(d.getConfiguration(nonDefaultConfigName)),
                "mayDelete should not allow deletion of config '" + nonDefaultConfigName + "'");
        try {
            d.removeConfiguration(nonDefaultConfigName);
            dao.update(d);
            fail("Should get error trying to delete used config");
        } catch (PermissionDenied e) {
            // Test that the error gives good output.
            StringAsserts.assertStringContains("Should mention harvest def in error message", hd.getName(),
                    e.getMessage());
        }
        d = dao.read(domainName);
        assertTrue(d.hasConfiguration(nonDefaultConfigName), "Used config should still exist");

        // Now take config out of harvest and see it go away
        assertFalse(dao.mayDelete(d.getConfiguration(nonDefaultConfigName)),
                "mayDelete should not yet allow deletion of " + nonDefaultConfigName);
        configs.clear();
        configs.add(d.getDefaultConfiguration());
        hddao.addDomainConfiguration(hd, new SparseDomainConfiguration(d.getDefaultConfiguration()));
        hd.setDomainConfigurations(configs);

        hddao.update(hd);
        assertTrue(dao.mayDelete(d.getConfiguration(nonDefaultConfigName)),
                "mayDelete should allow deletion of " + nonDefaultConfigName);
        d.removeConfiguration(nonDefaultConfigName);
        dao.update(d);
        d = dao.read(domainName);
        assertFalse(d.hasConfiguration(nonDefaultConfigName), "Deleted config should be gone from domain");
    }

    /**
     * Test that we can add and retrieve owner info.
     */
    @Tag("SlowTest")
    @Test
    public void testInsertOwnerInfo() {
        DomainDAO dao = DomainDAO.getInstance();
        String domainName = "kb.dk";
        Domain d = dao.read(domainName);
        assertTrue(d.getAllDomainOwnerInfo().length == 0, "Domain should not have ownerinfo before insertion");
        final Date now = new Date();
        d.addOwnerInfo(new DomainOwnerInfo(now, "a string"));
        dao.update(d);
        Domain d2 = dao.read(d.getName());
        DomainOwnerInfo[] info = d2.getAllDomainOwnerInfo();
        assertEquals(1, info.length, "Should have one ownerinfo after insertion");
        assertEquals(now, info[0].getDate(), "Should have same date on ownerinfo");
        assertEquals("a string", info[0].getInfo(), "Should have same info on ownerinfo");
        d2.addOwnerInfo(new DomainOwnerInfo(now, "another string"));
        dao.update(d2);

        Domain d3 = dao.read(d.getName());
        info = d3.getAllDomainOwnerInfo();
        assertEquals(2, info.length, "Should have two ownerinfo after insertion");
    }

    /**
     * Test that we can add and retrieve owner info.
     */
    @Tag("SlowTest")
    @Test
    public void testInsertPassword() {
        DomainDAO dao = DomainDAO.getInstance();
        String domainName = "dr.dk";
        Domain d = dao.read(domainName);
        assertEquals(0, IteratorUtils.toList(d.getAllPasswords())
                .size(), "Domain should not have passwords before insertion");
        d.addPassword(new Password("foo", "bar", "baz", "qux", "quux", "quuux"));
        dao.update(d);
        Domain d2 = dao.read(d.getName());
        List<Password> info = IteratorUtils.toList(d2.getAllPasswords());
        assertEquals(1, info.size(), "Should have one password after insertion");
        assertEquals("foo", info.get(0).getName(), "Should have same name on password");
        assertEquals("bar", info.get(0).getComments(), "Should have same comment on password");
        assertEquals("baz", info.get(0).getPasswordDomain(), "Should have same url on password");
        assertEquals("qux", info.get(0).getRealm(), "Should have same realm on password");
        assertEquals("quux", info.get(0).getUsername(), "Should have same username on password");
        assertEquals("quuux", info.get(0).getPassword(), "Should have same password on password");
        d2.addPassword(new Password("foo2", "bar", "baz", "qux", "quux", "quuux"));
        dao.update(d2);

        Domain d3 = dao.read(d.getName());
        info = IteratorUtils.toList(d3.getAllPasswords());
        assertEquals(2, info.size(), "Should have two passwords after insertion");
    }

    @Tag("SlowTest")
    @Test
    public void testReadSparse() {
        DomainDAO dao = DomainDAO.getInstance();
        try {
            dao.readSparse(null);
            fail("Should throw exception on null.");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            dao.readSparse("Fnord.dk");
            fail("Should throw exception on unknown.");
        } catch (UnknownID e) {
            // expected
        }

        try {
            dao.readSparse("Fnord");
            fail("Should throw exception on invalid.");
        } catch (ArgumentNotValid e) {
            // expected
        }

        String domainName = "dr.dk";
        SparseDomain d = dao.readSparse(domainName);
        assertEquals(domainName, d.getName(), "Name should be right");
        Iterator<String> domainConfigurationNames = d.getDomainConfigurationNames().iterator();
        assertTrue(domainConfigurationNames.hasNext(), "Should have configs");
        assertEquals("fuld_dybde", domainConfigurationNames.next(), "Should have right config");
        assertFalse(domainConfigurationNames.hasNext(), "Should have no more configs");
    }

    /**
     * Test getting all domains from database, but in the order that domains are sorted by - Default configuration
     * template - Default configuration max byte limit
     */
    @Tag("SlowTest")
    @Test
    public void testGetAllDomainsInSnapshotHarvestOrder() {
        // First, make sure we have something interesting to sort...
        DomainDAO dao = DomainDAO.getInstance();
        Domain d1 = dao.read("dr.dk");
        d1.getDefaultConfiguration().setOrderXmlName("FullSite-order");
        d1.getDefaultConfiguration().setMaxBytes(2000000);
        dao.update(d1);
        Domain d2 = dao.read("kb.dk");
        d2.getDefaultConfiguration().setOrderXmlName("Max_20_2-order");
        d2.getDefaultConfiguration().setMaxBytes(1000000);
        dao.update(d2);
        Domain d3 = dao.read("netarkivet.dk");
        d3.getDefaultConfiguration().setOrderXmlName("FullSite-order");
        d3.getDefaultConfiguration().setMaxBytes(1000000);
        dao.update(d3);
        Domain d4 = dao.read("statsbiblioteket.dk");
        d4.getDefaultConfiguration().setOrderXmlName("Max_20_2-order");
        d4.getDefaultConfiguration().setMaxBytes(2000000);
        dao.update(d4);

        Iterator<Domain> i = DomainDAO.getInstance().getAllDomainsInSnapshotHarvestOrder();
        Domain reference = (Domain) i.next();
        while (i.hasNext()) {
            Domain next = (Domain) i.next();
            DomainConfiguration cfg1 = reference.getDefaultConfiguration();
            DomainConfiguration cfg2 = next.getDefaultConfiguration();
            assertTrue(
                    cfg1.getOrderXmlName().compareTo(cfg2.getOrderXmlName()) < 0
                            || (cfg1.getOrderXmlName().compareTo(cfg2.getOrderXmlName()) == 0)
                            && cfg1.getMaxBytes() > cfg2.getMaxBytes(),
                    "Order should be right, comparing " + cfg1 + " and " + cfg2 + ":\n(" + cfg1.getOrderXmlName() + ","
                            + cfg1.getMaxBytes() + "," + cfg1.getDomainName() + ")" + "\n(" + cfg2.getOrderXmlName()
                            + "," + cfg2.getMaxBytes() + "," + cfg2.getDomainName() + ")");
            reference = next;
        }
    }

    /**
     * Check constructor of DomainHarvestInfo().
     */
    @Tag("SlowTest")
    @Test
    public void testDomainHarvestInfoConstructor() {
        long jobId = 42L;
        String domain = "netarkivet.dk";
        String harvestName = "TestHarvest";
        long harvestId = 1L;
        int harvestNum = 0;
        String configName = "defaultconfig";
        Date startDate = new Date();
        Date endDate = new Date();
        long bytesDownloaded = 42000L;
        long docsdownloaded = 995L;
        StopReason theReason = StopReason.DOWNLOAD_COMPLETE;
        DomainHarvestInfo dhi = new DomainHarvestInfo(domain, jobId, harvestName, harvestId, harvestNum, configName,
                startDate, endDate, bytesDownloaded, docsdownloaded, theReason);
        assertEquals(domain, dhi.getDomain());
        assertEquals(jobId, dhi.getJobID());
        assertEquals(harvestName, dhi.getHarvestName());
        assertEquals(harvestId, dhi.getHarvestID());

        assertEquals(harvestNum, dhi.getHarvestNum());
        assertEquals(configName, dhi.getConfigName());
        assertEquals(startDate, dhi.getStartDate());
        assertEquals(endDate, dhi.getEndDate());
        assertEquals(bytesDownloaded, dhi.getBytesDownloaded());
        assertEquals(docsdownloaded, dhi.getDocsDownloaded());
        assertEquals(theReason, dhi.getStopReason());
    }
}
