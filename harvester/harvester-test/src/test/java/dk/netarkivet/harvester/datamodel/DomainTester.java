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
import dk.netarkivet.common.exceptions.IllegalState;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.common.utils.Named;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.harvester.HarvesterSettings;
import dk.netarkivet.harvester.datamodel.extendedfield.*;
import dk.netarkivet.harvester.webinterface.DomainDefinition;
import dk.netarkivet.harvester.webinterface.ExtendedFieldConstants;
import dk.netarkivet.testutils.CollectionAsserts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class DomainTester extends DataModelTestCase {
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Test extended fields
     */
    @Tag("SlowTest")
    @Test
    public void testExtendedFields() {
        ExtendedFieldDAO extDAO = ExtendedFieldDBDAO.getInstance();
        ExtendedField extField = new ExtendedField(null, (long) ExtendedFieldTypes.DOMAIN, "Test", "12345",
                ExtendedFieldDataTypes.STRING, true, 1, "defaultvalue", "", ExtendedFieldConstants.MAXLEN_EXTF_NAME);
        extDAO.create(extField);

        extField = new ExtendedField(null, (long) ExtendedFieldTypes.DOMAIN, "Boolean", "",
                ExtendedFieldDataTypes.BOOLEAN, true, 1, "true", "", ExtendedFieldConstants.MAXLEN_EXTF_BOOLEAN);
        extDAO.create(extField);

        ExtendedFieldDAO extDAO2 = ExtendedFieldDBDAO.getInstance();
        extField = extDAO2.read(Long.valueOf(1));
        assertEquals(extField.getExtendedFieldID().longValue(), 1);
        extField = extDAO2.read(Long.valueOf(2));
        assertEquals(extField.getExtendedFieldID().longValue(), 2);

        Domain d = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        assertEquals("defaultvalue", d.getExtendedFieldValue(Long.valueOf(1)).getContent());
        assertEquals(true, d.getExtendedFieldValue(Long.valueOf(2)).getBooleanValue());
    }

    @Tag("SlowTest")
    @Test
    public void testExtendedFields2() {
        ExtendedFieldDAO extDAO = ExtendedFieldDBDAO.getInstance();
        ExtendedField extField = new ExtendedField(null, (long) ExtendedFieldTypes.DOMAIN, "Test", "0000",
                ExtendedFieldDataTypes.NUMBER, false, 1, "", "", ExtendedFieldConstants.MAXLEN_EXTF_NAME);
        extDAO.create(extField);

        ExtendedFieldDAO extDAO2 = ExtendedFieldDBDAO.getInstance();
        extField = extDAO2.read(Long.valueOf(1));
        assertEquals(extField.getExtendedFieldID().longValue(), 1);

        Domain d = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        assertEquals("", d.getExtendedFieldValue(Long.valueOf(1)).getContent());
    }

    /**
     * Test setters and getters with correct parameters.
     */
    @Tag("SlowTest")
    @Test
    public void testSetAndGet() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);

        wd.addSeedList(TestInfo.seedlist);

        DomainConfiguration newcfg = new DomainConfiguration("Deep", wd,
                Arrays.asList(new SeedList[]{TestInfo.seedlist}), new ArrayList<Password>());

        newcfg.setOrderXmlName(TestInfo.ORDER_XML_NAME);
        newcfg.setMaxObjects(10);
        newcfg.setMaxRequestRate(11);

        wd.addConfiguration(newcfg);
        wd.setDefaultConfiguration(newcfg.getName());

        assertEquals(TestInfo.DOMAIN_NAME, wd.getName(), "Expecting name we asked for");

        // Retrieve the configuration
        DomainConfiguration cfg = wd.getConfiguration("Deep");

        assertEquals("Deep", cfg.getName(), "Expecting value just set");
        assertEquals(TestInfo.ORDER_XML_NAME, cfg.getOrderXmlName(), "Expecting value just set");
        assertEquals(10, cfg.getMaxObjects(), "Expecting value just set");
        assertEquals(11, cfg.getMaxRequestRate(), "Expecting value just set");
        assertEquals(TestInfo.seedlist.getName(),
                ((Named) cfg.getSeedLists().next()).getName(), "Expecting value just set");
    }

    /**
     * Test setters with incorrect parameters.
     */
    @Tag("SlowTest")
    @Test
    public void testSetAndGetArgumentNotValid() {
        try {
            Domain.getDefaultDomain("");
            fail("Empty string not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            Domain.getDefaultDomain(null);
            fail("Null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);

        try {
            wd.addConfiguration(null);
            fail("null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.addSeedList(null);
            fail("null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.addPassword(null);
            fail("null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.setDefaultConfiguration(null);
            fail("null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.setDefaultConfiguration("Default");
            fail("No configuration has yet been added");
        } catch (UnknownID e) {
            // expected
        }

        /* Test invalid configuration parameters */
        Domain d = TestInfo.getDefaultDomain();
        DomainConfiguration cfg = new DomainConfiguration("test", d, Arrays.asList(new SeedList[]{TestInfo.seedlist}),
                new ArrayList<Password>());

        try {
            cfg.setOrderXmlName("");
            fail("Empty string not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            cfg.setOrderXmlName(null);
            fail("Null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            cfg.setMaxObjects(-2);
            fail("argument must be >-1");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            cfg.setMaxRequestRate(-1);
            fail("Argument must be non negativ");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            cfg.addSeedList(d, null);
            fail("Null not a valid argument");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    /**
     * Verify that configurations with unknown seedlists are rejected by Domain.
     */
    @Tag("SlowTest")
    @Test
    public void testUnknownSeedList() {
        try {
            Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
            wd.addSeedList(TestInfo.seedlist);

            DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
            cfg1.addSeedList(wd, new SeedList("Unknown-seedlist", TestInfo.SEEDS1));
            wd.addConfiguration(cfg1);
            fail("The seedlist is unknown");
        } catch (UnknownID e) {
            // expected
        }
    }

    /**
     * Verify that removing a seedlist used by a configuration is rejected.
     */
    @Tag("SlowTest")
    @Test
    public void testSeedListRemoved() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        try {
            wd.removeSeedList("Default-seeds");
            fail("The seedlist is in use by one of the configurations");
        } catch (PermissionDenied e) {
            // expected
        }
    }

    /**
     * Verify that adding a seedlist with an already used name fails.
     */
    @Tag("SlowTest")
    @Test
    public void testDuplicateSeedListName() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        try {
            wd.addSeedList(TestInfo.seedlist);
            fail("Not allowed to add Seeds with the same name twice");
        } catch (PermissionDenied e) {
            // expected
        }
    }

    /**
     * Verify that adding a configuration with an already used name fails.
     */
    @Tag("SlowTest")
    @Test
    public void testDuplicateCfgName() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        try {
            DomainConfiguration cfg2 = TestInfo.getDefaultConfig(wd);
            wd.addConfiguration(cfg2);
        } catch (PermissionDenied e) {
            // expected
        }
    }

    /**
     * Test removal of a configuration. Removing the default configuration is not allowed. At least one cfg must always
     * exists.
     */
    @Tag("SlowTest")
    @Test
    public void testRemoveConfiguration() {
        DomainDAO dao = DomainDAO.getInstance();
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);

        DomainConfiguration cfg2 = new DomainConfiguration("Another", wd,
                Arrays.asList(new SeedList[]{TestInfo.seedlist}), new ArrayList<Password>());
        cfg1.setOrderXmlName(TestInfo.ORDER_XML_NAME);
        cfg2.setOrderXmlName(TestInfo.ORDER_XML_NAME);
        wd.addConfiguration(cfg1);
        wd.addConfiguration(cfg2);
        dao.create(wd);
        String defaultcfgName = Settings.get(HarvesterSettings.DOMAIN_DEFAULT_CONFIG);
        assertEquals(wd.getDefaultConfiguration()
                .getName(), defaultcfgName, "The default configuration does not change when adding new configs");

        try {
            wd.removeConfiguration(defaultcfgName);
            fail("It is not allowed to remove the default configuration");
        } catch (PermissionDenied e) {
            // expected
        }

        // check it is possible to change the default config and remove
        assertEquals(wd.getDefaultConfiguration().getName(),
                defaultcfgName, "The first configuration added becomes the default");
        wd.setDefaultConfiguration("Another");
        dao.update(wd);
        assertEquals("Another", wd.getDefaultConfiguration().getName(), "New default");
        wd.removeConfiguration(defaultcfgName);
    }

    /**
     * Test that we can update a configuration.
     *
     * @throws Exception
     */
    @Tag("SlowTest")
    @Test
    public void testUpdateConfiguration() throws Exception {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        DomainConfiguration conf = d.getDefaultConfiguration();
        final List<SeedList> seedlists = Arrays.asList(new SeedList[]{d.getSeedList(Settings
                .get(HarvesterSettings.DEFAULT_SEEDLIST))});
        try {
            DomainConfiguration conf2 = new DomainConfiguration(TestInfo.CONFIGURATION_NAMEJOB4, d, seedlists,
                    new ArrayList<Password>());
            d.updateConfiguration(conf2);
            fail("Should not be able to update non-existing config");
        } catch (UnknownID e) {
            // expected
        }
        d.addPassword(TestInfo.password);
        DomainConfiguration conf2 = new DomainConfiguration(conf.getName(), d, seedlists,
                Arrays.asList(new Password[]{TestInfo.password}));
        d.updateConfiguration(conf2);
        DomainConfiguration conf3 = d.getDefaultConfiguration();
        assertEquals(conf2, conf3, "Default config must now equals new config");
        assertNotEquals(conf, conf3, "New and old config should not be the same");
    }

    /**
     * Test that we can add a new seedlist.
     */
    @Tag("SlowTest")
    @Test
    public void testAddSeedList() {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        assertFalse(d.hasSeedList(TestInfo.SEEDLISTNAME), "New seedlist must not exist beforehand");
        d.addSeedList(new SeedList(TestInfo.SEEDLISTNAME, TestInfo.SEEDS1));
        assertTrue(d.hasSeedList(TestInfo.SEEDLISTNAME), "New seedlist should exist afterwards");
        // Note that getSeedList adds a newline. Is that reasonable?
        String expected = TestInfo.SEEDS1;
        String result = d.getSeedList(TestInfo.SEEDLISTNAME).getSeedsAsString();
        BufferedReader expectedReader = new BufferedReader(new StringReader(expected));
        BufferedReader resultsReader = new BufferedReader(new StringReader(result));
        String s;
        try {
            while ((s = expectedReader.readLine()) != null) {
                assertEquals(s, resultsReader.readLine(), "New seedlist should have correct contents");
            }
        } catch (IOException e1) {
            fail("New seedlist should have correct contents");
        }
        // Also check that we can't add an existing seed list
        try {
            d.addSeedList(new SeedList(TestInfo.SEEDLISTNAME, TestInfo.SEEDS2));
            fail("Should not be allowed to re-add a seedlist");
        } catch (PermissionDenied e) {
            // Expected
        }
        // Confirm that failed add didn't change stuff
        expected = TestInfo.SEEDS1;
        result = d.getSeedList(TestInfo.SEEDLISTNAME).getSeedsAsString();
        expectedReader = new BufferedReader(new StringReader(expected));
        resultsReader = new BufferedReader(new StringReader(result));
        try {
            while ((s = expectedReader.readLine()) != null) {
                assertEquals(s, resultsReader.readLine(), "Failed add should not have changed contents");
            }
        } catch (IOException e1) {
            fail("Failed add should not have changed contents");
        }
    }

    @Tag("SlowTest")
    @Test
    public void testGetSeedList() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        try {
            wd.getSeedList(null);
            fail("An empty name should not return a seedlist");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.getSeedList("");
            fail("An empty name should not return a seedlist");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            wd.getSeedList("unknown-name");
            fail("An unknown seedlist name should not return a seedlist");
        } catch (UnknownID e) {
            // expected
        }

        // verify that it is possible to retrive the added list
        SeedList seedlist = wd.getSeedList("Default-seeds");
        assertNotNull(seedlist, "valid id should return valid list");
    }

    @Tag("SlowTest")
    @Test
    public void testUpdateSeedList() {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        try {
            d.updateSeedList(new SeedList(TestInfo.SEEDLISTNAME, TestInfo.SEEDS1));
            fail("Should not be allowed to update non-existing seedlist");
        } catch (UnknownID e) {
            // Expected
        }
        d.addSeedList(new SeedList(TestInfo.SEEDLISTNAME, TestInfo.SEEDS1));

        String expected = TestInfo.SEEDS1;
        String result = d.getSeedList(TestInfo.SEEDLISTNAME).getSeedsAsString();
        BufferedReader expectedReader = new BufferedReader(new StringReader(expected));
        BufferedReader resultsReader = new BufferedReader(new StringReader(result));
        String s;
        try {
            while ((s = expectedReader.readLine()) != null) {
                assertEquals(s, resultsReader.readLine(), "Seed list contents should be correct before update");
            }
        } catch (IOException e1) {
            fail("Seed list contents should be correct before update");
        }

        d.updateSeedList(new SeedList(TestInfo.SEEDLISTNAME, TestInfo.SEEDS2));

        expected = TestInfo.SEEDS1;
        result = d.getSeedList(TestInfo.SEEDLISTNAME).getSeedsAsString();
        expectedReader = new BufferedReader(new StringReader(expected));
        resultsReader = new BufferedReader(new StringReader(result));
        try {
            while ((s = expectedReader.readLine()) != null) {
                assertEquals(s, resultsReader.readLine(), "Seed list contents should be updatede");
            }
        } catch (IOException e1) {
            fail("Seed list contents should be updated");
        }

        assertFalse(d.hasSeedList(TestInfo.SEEDLISTNAME_JOB4), "Domain should not have unknown seedlist");

    }

    /**
     * Removing the last seed list is not allowed. At least one seed list must always exists.
     */
    @Tag("SlowTest")
    @Test
    public void testRemoveSeedList() {
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);

        try {
            wd.removeSeedList(Settings.get(HarvesterSettings.DEFAULT_SEEDLIST));
            fail("Removing last seedlist not allowed");
        } catch (PermissionDenied e) {
            // Expected
        }

        // verify that it is possible at all to remove seeds
        wd.addSeedList(TestInfo.seedlist2);
        wd.removeSeedList(TestInfo.seedlist2.getName());
    }

    /**
     * Check that it is possible to retrieve all configurations.
     */
    @Tag("SlowTest")
    @Test
    public void testGetAllConfigurations() {
        // Create some configurations to retrieve
        Domain wd = Domain.getDefaultDomain(TestInfo.DOMAIN_NAME);
        wd.addSeedList(TestInfo.seedlist);

        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        wd.addConfiguration(cfg1);

        DomainConfiguration cfg2 = new DomainConfiguration("Deep", wd,
                Arrays.asList(new SeedList[]{TestInfo.seedlist}), new ArrayList<Password>());
        wd.addConfiguration(cfg2);

        Iterator<DomainConfiguration> cfglist = wd.getAllConfigurations();

        DomainConfiguration cfg0 = (DomainConfiguration) cfglist.next();
        DomainConfiguration cfgA = (DomainConfiguration) cfglist.next();
        DomainConfiguration cfgB = (DomainConfiguration) cfglist.next();
        assertFalse(cfglist.hasNext(), "Only 3 configurations expected");

        assertNotNull(cfg0, "valid config expected");
        assertNotNull(cfgA, "valid config expected");
        assertNotNull(cfgB, "valid config expected");
        assertFalse(cfgA.getName().equals(cfgB.getName()), "The configs must be different");
    }


    // test invalid values
    @Tag("SlowTest")
    @Test
    public void testAddOwnerInfoInvalidParams() {

        Domain dom = Domain.getDefaultDomain("itu.dk");

        try {
            dom.addOwnerInfo(null);
            fail("not be null");
        } catch (ArgumentNotValid e) { //
        }

    }

    // get all the historical data about the domain
    @Tag("SlowTest")
    @Test
    public void testGetHistoricalData() {
        // get he historical data
        Date date = new Date();
        Domain domain = Domain.getDefaultDomain("itu.dk");
        DomainHistory domainHistory = domain.getHistory();

        Long harvestID = Long.valueOf(1234);

        HarvestInfo harvestinfo = new HarvestInfo(harvestID, "bar", "foo", date, 42, 1, StopReason.DOWNLOAD_COMPLETE);
        domainHistory.addHarvestInfo(harvestinfo);

        assertNotNull(domainHistory.getHarvestInfo(), "expect not null");
        assertTrue(domainHistory.getHarvestInfo().hasNext(), "at least one info expected");

        assertEquals(42, (domainHistory.getHarvestInfo().next()).getSizeDataRetrieved(), "Expecting prev. set size");
    }

    /*
     * public void testgetHistoricalDataInvalidParams() { Domain domain = Domain.getDefaultDomain("itu.dk");
     *
     * try { DomainHistory domainHistory = new DomainHistory(null); fail("Parameter not be null"); } catch
     * (ArgumentNotValid e) { //expected } }
     */
    // test by adding informations to Harvest
    @Tag("SlowTest")
    @Test
    public void testAddHarvestInfo() {
        // Domain domain = new Domain("itu.dk");
        DomainHistory domainHistory = new DomainHistory();

        Date date = new Date();

        Long harvestID = Long.valueOf(1234);

        HarvestInfo harvestinfo = new HarvestInfo(harvestID, "bar", "foo", date, 1L, 1L, StopReason.DOWNLOAD_COMPLETE);
        domainHistory.addHarvestInfo(harvestinfo);

        HarvestInfo harvesInfo_2 = domainHistory.getHarvestInfo().next();

        assertEquals(harvesInfo_2.getDate(), date, "Should have the same date");
        assertEquals(harvesInfo_2.getHarvestID(), harvestID, "Should have the same harvestID");
    }

    // test the reason why harvest stopped
    @Tag("SlowTest")
    @Test
    public void testSetStopReason() {
        Long harvestID = Long.valueOf(1234);
        StopReason stopReason = StopReason.DOWNLOAD_COMPLETE;

        Date date = new Date();

        HarvestInfo harvestinfor = new HarvestInfo(harvestID, "bar", "foo", date, 1L, 1L, stopReason);

        assertEquals(StopReason.DOWNLOAD_COMPLETE, harvestinfor.getStopReason(), "Output should give the same");
    }

    // test the number of obtained URLs
    @Tag("SlowTest")
    @Test
    public void testSetCountObjectRetrieved() {
        Long harvestID = Long.valueOf(1234);

        Date date = new Date();

        HarvestInfo harvestinfor = new HarvestInfo(harvestID, "bar", "foo", date, 1L, 1000L,
                StopReason.DOWNLOAD_COMPLETE);
        assertEquals(1000L, harvestinfor.getCountObjectRetrieved(), "should give the same");
    }

    // test total amount of data download from the domain
    @Tag("SlowTest")
    @Test
    public void testSetSizeDataRetrieved() {
        Long harvestID = Long.valueOf(1234);

        Date date = new Date();

        HarvestInfo harvestinfor = new HarvestInfo(harvestID, "bar", "foo", date, 1000L, 1L,
                StopReason.DOWNLOAD_COMPLETE);

        assertEquals(1000L, harvestinfor.getSizeDataRetrieved(), "Should be the same");
    }

    // test create, update and load for the domains
    @Tag("SlowTest")
    @Test
    public void testLoadAndVerifyAllDomainCreated() {
        DomainDAO dao = DomainDAO.getInstance();
        IngestDomainList ingestDList = new IngestDomainList();

        assertFalse(dao.exists("jp.dk"), "Domains should not exist until created");
        assertFalse(dao.exists("bb.dk"), "Domains should not exist until created");

        File domainfile = new File(TestInfo.TEMPDIR, TestInfo.DOMAIN_LIST);
        ingestDList.updateDomainInfo(domainfile, null, new Locale("en"));

        assertTrue(dao.exists("jp.dk"), "Domains should exist after updating domain info");
        assertTrue(dao.exists("borsen.dk"), "Domains should exist");

        Domain myDomain = dao.read("borsen.dk");
        String domainName = myDomain.getName();

        assertEquals("borsen.dk", domainName, "the right domain name");
    }

    // test invalid values with constructor
    @Tag("SlowTest")
    @Test
    public void testSetAndGetInvalidValues() {
        Date date = new Date();
        final Long defaultHid = Long.valueOf(1L);

        try {
            new HarvestInfo(null, "foo", "bar", date, 1L, 1L, StopReason.DOWNLOAD_COMPLETE);
            fail("parameters should not be null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(defaultHid, null, "bar", date, 1L, 1L, StopReason.DOWNLOAD_COMPLETE);
            fail("parameters should not be null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(defaultHid, "foo", null, date, 1L, 1L, StopReason.DOWNLOAD_COMPLETE);
            fail("parameters should not be null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(defaultHid, "foo", "bar", null, 1L, 1L, StopReason.DOWNLOAD_COMPLETE);
            fail("parameters should not be null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(defaultHid, "foo", "bar", date, -1L, 1L, StopReason.DOWNLOAD_COMPLETE);
            fail("One of the parameters should not be negative");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(defaultHid, "foo", "bar", date, 1L, -1L, StopReason.DOWNLOAD_COMPLETE);
            fail("One of the parameters should not be negative");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new HarvestInfo(Long.valueOf(1L), "foo", "bar", date, 1L, 1L, null);
            fail("parameters should not be null");
        } catch (ArgumentNotValid e) {
            // expected
        }

    }

    /**
     * Test that getting a new domain actually does that.
     */
    @Tag("SlowTest")
    @Test
    public void testGetDefaultDomain() throws Exception {
        Domain d = Domain.getDefaultDomain("foo.dk");
        assertNotNull(d, "Default domain should be obtainable");
        assertEquals("foo.dk", d.getName(), "Domain name for default domain should be right");
        DomainConfiguration conf = d.getDefaultConfiguration();
        assertNotNull(conf, "Configuration for default domain should not be null");
        assertTrue(conf.getSeedLists().hasNext(), "Configuration should have a seedlist");
        SeedList seedlist = d.getSeedList((conf.getSeedLists().next()).getName());
        assertNotNull(seedlist, "Default seedlist should exist");
        String expectedSeedlistAsString = "http://www.foo.dk\nhttps://www.foo.dk\nhttp://foo.dk\nhttps://foo.dk";
        assertEquals(expectedSeedlistAsString, seedlist.getSeedsAsString()
                .trim(), "Default seedlist should contain the domain");
        Domain d1 = Domain.getDefaultDomain("1.2.3.4");
        assertNotNull(d1, "Default domain for IP should be obtainable");
        seedlist = d1.getSeedList((conf.getSeedLists().next()).getName());
        assertNotNull(seedlist, "Default seedlist should exist");
        expectedSeedlistAsString = "http://1.2.3.4\nhttps://1.2.3.4";
        assertEquals(expectedSeedlistAsString, seedlist.getSeedsAsString().trim(), "Default seedlist should contain the domain");
    }

    /**
     * Test that we can add a password
     */
    @Tag("SlowTest")
    @Test
    public void testAddPassword() throws Exception {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        assertFalse(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should not exist at start");
        d.addPassword(TestInfo.password);
        assertTrue(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should exist after adding");
        assertEquals(TestInfo.password,
                d.getPassword(TestInfo.PASSWORD_NAME), "Password added should be the same as found");
        try {
            d.addPassword(TestInfo.password);
            fail("Should not be able to add password twice");
        } catch (PermissionDenied e) {
            // Expected
        }
    }

    @Tag("SlowTest")
    @Test
    public void testUpdatePassword() throws Exception {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        assertFalse(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should not exist at start");
        try {
            d.updatePassword(TestInfo.password);
            fail("Should not be able to update missing password");
        } catch (UnknownID e) {
            // Expected
        }
        d.addPassword(TestInfo.password);
        assertTrue(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should exist after adding");
        assertEquals(TestInfo.password,
                d.getPassword(TestInfo.PASSWORD_NAME), "Password added should be the same as found");
        Password p2 = new Password(TestInfo.PASSWORD_NAME, "Secret comment!", "www.snort.dk", "backdoor", "cracker",
                "letmein");
        d.updatePassword(p2);
        assertEquals(p2, d.getPassword(TestInfo.PASSWORD_NAME), "New password should be found instead of old");
        assertNotEquals(p2, TestInfo.password, "Old and new password should not be the same");
    }

    /**
     * Test that we can remove an existing password.
     */
    @Tag("SlowTest")
    @Test
    public void testRemovePassword() throws Exception {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        d.addPassword(TestInfo.password);
        assertTrue(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should exist after adding");
        DomainConfiguration conf = d.getDefaultConfiguration();
        conf.addPassword(d, TestInfo.password);
        try {
            d.removePassword(TestInfo.PASSWORD_NAME);
            fail("Should not be allowed to remove password in use");
        } catch (PermissionDenied e) {
            // Expected
        }
        conf.removePassword(TestInfo.PASSWORD_NAME);
        d.removePassword(TestInfo.PASSWORD_NAME);
        assertFalse(d.hasPassword(TestInfo.PASSWORD_NAME), "Password should be gone after removePassword");
        try {
            d.removePassword(TestInfo.PASSWORD_NAME);
            fail("Should not be able to remove unknown password");
        } catch (UnknownID e) {
            // Expected
        }
    }

    /**
     * Test setting and getting the regular expressions used for exclusions
     */
    @Tag("SlowTest")
    @Test
    public void testSetCrawlerTraps() {
        Domain d = Domain.getDefaultDomain("dr.dk");
        assertEquals(d.getCrawlerTraps(),
                Collections.<String>emptyList(), "Crawler traps should return empty list if not defined");

        List<String> definedregexps = new ArrayList<String>();
        definedregexps.add(".*dr\\.dk.*/.*\\.cgi");
        definedregexps.add(".*statsbiblioteket\\.dk/gentofte.*");
        boolean strictMode = true;
        d.setCrawlerTraps(definedregexps, strictMode);
        List<String> foundregexps = d.getCrawlerTraps();
        assertEquals(definedregexps, foundregexps, "Crawler traps should be remembered as given");

        // Test that a crawlertrap-regexp only consisting of whitespace is not considered
        // as a valid crawlertrap-regexp and not stored

        definedregexps = new ArrayList<String>();
        definedregexps.add(" ");
        d.setCrawlerTraps(definedregexps, strictMode);
        assertEquals(0, d
                .getCrawlerTraps().size(), "Crawler traps containing only whitespace should not be considered as a valid crawler-trap");

        // Whitespace is not removed from a crawler-trap containing other characters than whitespace.
        definedregexps = new ArrayList<String>();
        definedregexps.add("http://valid crawlertrap ");
        d.setCrawlerTraps(definedregexps, strictMode);
        assertEquals(definedregexps, d.getCrawlerTraps(), "Leading and trailing whitespace should be conserved in a regexp containing other "
                + "characters than whitespace");

        try {
            d.setCrawlerTraps(null, strictMode);
            fail("Expected error on null argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        final String invalidRegexp = ".*starpaint\\dk\\";
        definedregexps.add(invalidRegexp);

        try {
            d.setCrawlerTraps(definedregexps, strictMode);
            fail("Expected error on invalid regexp in strictMode");
        } catch (ArgumentNotValid e) {
            // Expected
        }
        strictMode = false;
        try {
            d.setCrawlerTraps(definedregexps, strictMode);
        } catch (ArgumentNotValid e) {
            fail("Unexpected error on invalid regexp in strictMode=false");
        }
    }

    /**
     * Tests for assignment 4.1.1: Adding alias information in database
     */
    @Tag("SlowTest")
    @Test
    public void testAliasGettersAndSetters() {
        // Create Domain fnord.dk
        DomainDefinition.createDomains("fnord.dk");

        DomainDAO dao = DomainDAO.getInstance();
        Domain d = dao.read("netarkivet.dk");
        Date before = new Date();
        assertNull(d.getAliasInfo(), "Should have no alias info before setting");

        // Check that non-public setter doesn't force an update of
        // lastAliasUpdate
        Date date = new GregorianCalendar(2005, 9, 8).getTime();
        d.setAliasInfo(new AliasInfo("netarkivet.dk", "fnord.dk", date));
        assertEquals("fnord.dk", d.getAliasInfo().getAliasOf(), "Should have set alias after rawSetAliasInfo");
        assertEquals(date, d.getAliasInfo().getLastChange(), "Should have set lastUpdate to given date");
        // Check that setting alias to the same as before does not
        // force an update of lastAliasUpdate
        d.updateAlias("fnord.dk");
        assertNotNull(d.getAliasInfo().getLastChange(), "Should have updated lastUpdate on non-changing set");

        // Try an actual alias setting
        d.updateAlias("kb.dk");
        dao.update(d);
        assertEquals("kb.dk", d.getAliasInfo().getAliasOf(), "Should have alias set");
        assertNotNull(d.getAliasInfo().getLastChange(), "Should have lastupdate set");
        Date after = new Date();
        assertFalse(d.getAliasInfo().getLastChange().after(after)
                || d.getAliasInfo().getLastChange().before(before), "Should have lastUpdate set within time being set");
        Date setTo = d.getAliasInfo().getLastChange();
        // Sleep for long enough that we can distinguish Date objects before
        // and after
        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
            fail("Interrupted during short sleep, remaining tests uncertain");
        }
        // Test error scenarios: Unknown domain, transitivity
        try {
            d.updateAlias("fnord2.dk");
            fail("Should fail on non-existing domain");
        } catch (UnknownID e) {
            // Expected
        }
        assertEquals("kb.dk", d.getAliasInfo().getAliasOf(), "Should have alias unchanged after error");
        assertEquals(setTo, d.getAliasInfo().getLastChange(), "Should have lastAliasUpdate unchanged after error");

        // Test transitivity
        // Test that we cannot alias
        // statsbiblioteket.dk -> netarkivet.dk -> kb.dk when
        // netarkivet.dk -> kb.dk is already established
        Domain d2 = dao.read("statsbiblioteket.dk");
        try {
            d2.updateAlias("netarkivet.dk");
            d = dao.read("netarkivet.dk");
            fail("Should not allow transitive (to aliased) alias - " + d + " is aliased to "
                    + d.getAliasInfo().getAliasOf());
        } catch (IllegalState e) {
            // Expected
        }
        assertEquals("kb.dk", d.getAliasInfo().getAliasOf(), "Should have alias unchanged after error");
        assertEquals(setTo, d.getAliasInfo().getLastChange(), "Should have lastAliasUpdate unchanged after error");

        // Test that we cannot alias
        // netarkivet.dk -> kb.dk -> statsbiblioteket.dk when
        // netarkivet.dk -> kb.dk is already established
        Domain d3 = dao.read("kb.dk");
        try {
            d3.updateAlias("statsbiblioteket.dk");
            fail("Should not allow transitive alias (from father) - " + dao.getAliases(d3.getName())
                    + " are aliases of " + d3);
        } catch (IllegalState e) {
            // Expected
        }
        assertEquals("kb.dk", d.getAliasInfo().getAliasOf(), "Should have alias unchanged after error");
        assertEquals(setTo, d.getAliasInfo().getLastChange(), "Should have lastAliasUpdate unchanged after error");

        // Check that we cannot alias a domain to itself.
        try {
            d.updateAlias(d.getName());
            fail("Should not be allowed to be aliased to itself");
        } catch (IllegalState e) {
            // Expected
        }

        // Check that we can set the domain to point to another (i.e. we're
        // not just blocking all updates after one has been set).
        d.updateAlias("statsbiblioteket.dk");
        assertEquals("statsbiblioteket.dk", d.getAliasInfo().getAliasOf(), "Domain should set other alias");
        assertTrue(d.getAliasInfo().getLastChange().after(after), "Should have lastUpdate set within time being set");

        // Check that we can unset alias
        d.updateAlias(null);
        assertNull(d.getAliasInfo(), "Domain should now not be alias");
    }

    /**
     * Tests that bug 891 and 971 is fixed: Automatic sorting of configurations and seed-lists on domain-page. Fixed by
     * adding new Domain methods that return sorted lists: getAllConfigurationsAsSortedList(),
     * getAllSeedListsAsSortedList(), getAllPasswordsAsSortedList() Note these methods uses Locale to sort according to
     * language
     */
    @Tag("SlowTest")
    @Test
    public void testGetSortedSeedlistAndDomainConfigurationsAndPasswords() {
        Domain d = Domain.getDefaultDomain(TestInfo.DEFAULTNEWDOMAINNAME);
        Locale dkLocale = new Locale("da");
        Locale ukLocale = new Locale("en");
        Locale origDefault;

        // save original default locale value for later checks (should stay the same)
        origDefault = Locale.getDefault();

        // now contains one seedlist named defaultseeds
        List<SeedList> allSeeds = d.getAllSeedListsAsSortedList(Locale.ENGLISH);
        SeedList s0 = allSeeds.get(0);
        assertEquals("defaultseeds", s0.getName(), "The one seedlist should be named defaultseeds");
        assertEquals(1, allSeeds.size(), "Only one seedlist should exist now");
        List<Password> allPasswords = d.getAllPasswordsAsSortedList(Locale.ENGLISH);
        assertEquals(0, allPasswords.size(), "No passwords should exist now");
        List<DomainConfiguration> allConfigs = d.getAllConfigurationsAsSortedList(Locale.ENGLISH);
        assertEquals(1, allConfigs.size(), "Only one DomainConfiguration should exist now");
        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 1. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        SeedList s1 = new SeedList("Plidderpladder", "http://plidder");
        SeedList s2 = new SeedList("ny liste", "http://plidder");
        SeedList s3 = new SeedList("Anden liste", "http://plidder");
        SeedList s4 = new SeedList("Abe liste", "http://plidder");
        SeedList s5 = new SeedList("abe liste", "http://plidder");
        SeedList s6 = new SeedList("åse liste", "http://plidder");
        SeedList s7 = new SeedList("Åse liste", "http://plidder");
        SeedList s8 = new SeedList("ø liste", "http://plidder");
        SeedList s9 = new SeedList("Æble liste", "http://plidder");
        SeedList defaultSeeds = new SeedList("defaultseeds", "http://www.unknowndomain.dk\nhttps://www.unknowndomain.dk\nhttp://unknowndomain.dk\nhttps://unknowndomain.dk");
        d.addSeedList(s1);
        d.addSeedList(s2);
        d.addSeedList(s3);
        d.addSeedList(s4);
        d.addSeedList(s5);
        d.addSeedList(s6);
        d.addSeedList(s7);
        d.addSeedList(s8);
        d.addSeedList(s9);

        // With java 5:
        // DK sequence is "abe liste", "Abe liste", "Anden liste", "defaultseeds", "ny liste", "Plidderpladder"
        // "Æble liste", "ø liste", "åse liste", "Åse liste"
        // With java 6:
        // DK sequence is "Abe liste", "abe liste", "Anden liste", "defaultseeds", "ny liste", "Plidderpladder"
        // "Æble liste", "ø liste", "Åse liste", "åse liste"

        allSeeds = d.getAllSeedListsAsSortedList(dkLocale);

        CollectionAsserts.assertListEquals("List of seeds should have expected content, in order", allSeeds, s4, s5,
                s3, defaultSeeds, s2, s1, s9, s8, s7, s6);

        List<String> names = extractNamesFromItems(s4, s5, s3, defaultSeeds, s2, s1, s9, s8, s7, s6);

        assertEquals(allSeeds.size(), names.size());

        for (int i = 0; i < allSeeds.size(); i++) {
            assertEquals(allSeeds.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }

        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 2. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        // Now we check, that UK sequence is "abe liste", "Abe liste",
        // "Æble liste", "Anden liste", "åse liste", "Åse liste","ny liste",
        // "ø liste", "Plidderpladder"

        allSeeds = d.getAllSeedListsAsSortedList(ukLocale);

        names = extractNamesFromItems(s5, s4, s9, s3, s6, s7, defaultSeeds, s2, s1, s8);

        for (int i = 0; i < allSeeds.size(); i++) {
            assertEquals(allSeeds.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }

        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 3. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        // Testing getAllConfigurationsAsSortedList()
        // Assuming currentconfig has name: "defaultconfig"
        DomainConfiguration defaultConfig = d.getDefaultConfiguration();
        assertTrue(defaultConfig
                .getName().equals("defaultconfig"), "defaultConfig must have name 'defaultconfig', not " + defaultConfig.getName());
        // Add eight more configurations
        DomainConfiguration dc1 = cloneConfigWithNewName(defaultConfig, "SvendBent");
        DomainConfiguration dc2 = cloneConfigWithNewName(defaultConfig, "gurli");
        DomainConfiguration dc3 = cloneConfigWithNewName(defaultConfig, "cirkus");
        DomainConfiguration dc4 = cloneConfigWithNewName(defaultConfig, "åse");
        DomainConfiguration dc5 = cloneConfigWithNewName(defaultConfig, "ø");
        DomainConfiguration dc6 = cloneConfigWithNewName(defaultConfig, "Åse");
        DomainConfiguration dc7 = cloneConfigWithNewName(defaultConfig, "abe");
        DomainConfiguration dc8 = cloneConfigWithNewName(defaultConfig, "æble");

        d.addConfiguration(dc1);
        d.addConfiguration(dc2);
        d.addConfiguration(dc3);
        d.addConfiguration(dc4);
        d.addConfiguration(dc5);
        d.addConfiguration(dc6);
        d.addConfiguration(dc7);
        d.addConfiguration(dc8);

        DomainConfiguration dcDefault = d.getConfiguration("defaultconfig");

        List<DomainConfiguration> configsSortedbyDkLocale = d.getAllConfigurationsAsSortedList(dkLocale);
        names = extractNamesFromItems(dc7, dc3, dcDefault, dc2, dc1, dc8, dc5, dc6, dc4);

        assertEquals(configsSortedbyDkLocale.size(), names.size(), "Mismatch");

        for (int i = 0; i < configsSortedbyDkLocale.size(); i++) {
            assertEquals(configsSortedbyDkLocale.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }

        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 4. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        // Now we check UK sorting, that sequence is "abe", "æble", "åse",
        // "Åse", "cirkus", "defaultconfig", "gurli", "SvendBent", "ø"

        List<DomainConfiguration> configsSortedbyUkLocale = d.getAllConfigurationsAsSortedList(ukLocale);

        names = extractNamesFromItems(dc7, dc8, dc4, dc6, dc3, dcDefault, dc2, dc1, dc5);

        for (int i = 0; i < configsSortedbyUkLocale.size(); i++) {
            assertEquals(configsSortedbyUkLocale.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }

        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 5. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        // Testing getAllPasswordsAsSortedList
        Password p1 = createDefaultPassword("defaultpassword");
        Password p2 = clonePasswordWithNewName(p1, "mitPassword");
        Password p3 = clonePasswordWithNewName(p1, "ditPassword");
        Password p4 = clonePasswordWithNewName(p1, "HansPassword");
        Password p5 = clonePasswordWithNewName(p1, "AAseassword");
        Password p6 = clonePasswordWithNewName(p1, "øPassword");
        Password p7 = clonePasswordWithNewName(p1, "ÅsePassword");
        Password p8 = clonePasswordWithNewName(p1, "abePassword");
        Password p9 = clonePasswordWithNewName(p1, "æblePassword");
        Password p10 = clonePasswordWithNewName(p1, "åsePassword");
        d.addPassword(p1);
        d.addPassword(p2);
        d.addPassword(p3);
        d.addPassword(p4);
        d.addPassword(p5);
        d.addPassword(p6);
        d.addPassword(p7);
        d.addPassword(p8);
        d.addPassword(p9);
        d.addPassword(p10);

        // With java 5:
        // Correct sequence in DK: "abePassword" "defaultpassword",
        // "ditPassword", "HansPassword", "mitPassword", "æblePassword",
        // "øPassword"
        // "AAseassword", "åsePassword", "ÅsePassword"

        // With java 6:
        // Correct sequence in DK: "abePassword" "defaultpassword",
        // "ditPassword", "HansPassword", "mitPassword", "æblePassword",
        // "øPassword"
        // "AAseassword", "ÅsePassword", "åsePassword"

        List<Password> passswordsSortedByDkLocale = d.getAllPasswordsAsSortedList(dkLocale);

        names = extractNamesFromItems(p8, p1, p3, p4, p2, p9, p6, p5, p7, p10);

        for (int i = 0; i < passswordsSortedByDkLocale.size(); i++) {
            assertEquals(passswordsSortedByDkLocale.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }
        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 6. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());

        // Correct sequence in UK: "AAseassword", "abePassword", "æblePassword",
        // "åsePassword", "ÅsePassword", "defaultpassword",
        // "ditPassword", "HansPassword", "mitPassword", "øPassword"

        List<Password> passswordsSortedByUkLocale = d.getAllPasswordsAsSortedList(ukLocale);
        names = extractNamesFromItems(p5, p8, p9, p10, p7, p1, p3, p4, p2, p6);

        for (int i = 0; i < passswordsSortedByUkLocale.size(); i++) {
            assertEquals(passswordsSortedByUkLocale.get(i).getName(), names.get(i), "Wrong entry at position " + i);
        }

        // check default locale value
        assertTrue(Locale.getDefault().getLanguage() == origDefault.getLanguage(), "At 7. check Locale default value has change from " + origDefault.getLanguage() + " to "
                + Locale.getDefault().getLanguage());
    }

    private List<String> extractNamesFromItems(Named... items) {
        List<String> names = new LinkedList<String>();
        for (Named name : items) {
            names.add(name.getName());
        }
        return names;
    }

    /**
     * Make a clone of param config and let its name be nameOfClone.
     *
     * @param config      a given domainconfig
     * @param nameOfClone The name of the cloned config
     * @return a clone of config
     */
    private DomainConfiguration cloneConfigWithNewName(DomainConfiguration config, String nameOfClone) {
        Iterator<SeedList> seedIterator = config.getSeedLists();
        Iterator<Password> passwordIterator = config.getPasswords();
        List<Password> passwordList = new ArrayList<Password>();
        List<SeedList> seedListList = new ArrayList<SeedList>();
        while (seedIterator.hasNext()) {
            seedListList.add(seedIterator.next());
        }
        while (passwordIterator.hasNext()) {
            passwordList.add(passwordIterator.next());
        }
        return new DomainConfiguration(nameOfClone, config.getDomainName(), config.getDomainhistory(),
                config.getCrawlertraps(), seedListList, passwordList);
    }

    private Password createDefaultPassword(String name) {
        return new Password(name, "no comments", "Domain is KB; SB", "Realm", "svc", "ThePassword");
    }

    /**
     * Make a clone of the given password with a new name.
     *
     * @param thePassword a given Password
     * @param nameOfClone the name of the cloned password
     * @return a clone of thePassword
     */
    private Password clonePasswordWithNewName(Password thePassword, String nameOfClone) {
        return new Password(nameOfClone, thePassword.getComments(), thePassword.getPasswordDomain(),
                thePassword.getRealm(), thePassword.getUsername(), thePassword.getPassword());
    }
}
