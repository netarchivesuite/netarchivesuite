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
import dk.netarkivet.testutils.LogbackRecorder;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class HarvestDefinitionDAO class.
 */
public class HarvestDefinitionDAOTester extends DataModelTestCase {
    /**
     * Reset the current instance of the DAO.
     */
    public static void resetDAO() {
        HarvestDefinitionDAO.reset();
    }

    public static void ensureHarvestDefinitionExists(long id) {
        if (!HarvestDefinitionDAO.getInstance().exists(id)) {
            try {
                DataModelTestCase.addHarvestDefinitionToDatabaseWithId(id);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Tag("SlowTest")
    @Test
    public void testCreateAndRead() {
        HarvestDefinitionDAO hdDAO = HarvestDefinitionDAO.getInstance();

        /* Test with PartialHarvest */
        PartialHarvest harvestDef = makePartialHarvestInstance();
        harvestDef.setSubmissionDate(new Date());
        harvestDef.setNextDate(new Date());
        harvestDef.setNumEvents(7);
        hdDAO.create(harvestDef);

        HarvestDefinitionDAO hdDAO2 = HarvestDefinitionDAO.getInstance();
        PartialHarvest harvestDef2 = (PartialHarvest) hdDAO2.read(harvestDef.getOid());

        /* Verify that saved and loaded data identical */
        assertEquals(harvestDef.getName(), harvestDef2.getName(), "Retrieved data must match stored data");
        assertEquals(harvestDef.getComments(), harvestDef2.getComments(), "Retrieved data must match stored data");
        assertEquals(harvestDef.getSubmissionDate(),
                harvestDef2.getSubmissionDate(), "Retrieved data must match stored data");
        CollectionAsserts.assertIteratorNamedEquals("Retrieved data must match stored data",
                harvestDef.getDomainConfigurations(), harvestDef2.getDomainConfigurations());

        assertEquals(harvestDef.getSchedule(), harvestDef2.getSchedule(), "Retrieved data must match stored data");
        assertEquals(harvestDef.getNextDate(), harvestDef2.getNextDate(), "Retrieved data must match stored data");
        assertEquals(harvestDef.getNumEvents(), harvestDef2.getNumEvents(), "Retrieved data must match stored data");

        /* Test with FullHarvest */
        FullHarvest fHD1 = HarvestDefinition.createFullHarvest("Full Harvest 1", "Test of full harvest", null, 2000,
                Constants.DEFAULT_MAX_BYTES, Constants.DEFAULT_MAX_JOB_RUNNING_TIME);
        fHD1.setSubmissionDate(new Date());
        fHD1.setNumEvents(7);
        hdDAO.create(fHD1);

        FullHarvest fHD2 = HarvestDefinition.createFullHarvest("Full Harvest 2", "Test of full harvest", fHD1.getOid(),
                2000, Constants.DEFAULT_MAX_BYTES, Constants.DEFAULT_MAX_JOB_RUNNING_TIME);
        fHD2.setSubmissionDate(new Date());
        fHD2.setNumEvents(7);
        hdDAO.create(fHD2);

        FullHarvest fHD2_2 = (FullHarvest) hdDAO2.read(fHD2.getOid());

        /* Verify that saved and loaded data identical */
        assertEquals(fHD2.getName(), fHD2_2.getName(), "Retrieved data must match stored data");
        assertEquals(fHD2.getComments(), fHD2_2.getComments(), "Retrieved data must match stored data");
        assertEquals(fHD2.getSubmissionDate(), fHD2_2.getSubmissionDate(), "Retrieved data must match stored data");
        CollectionAsserts.assertIteratorNamedEquals("Retrieved data must match stored data",
                fHD2.getDomainConfigurations(), fHD2_2.getDomainConfigurations());
        assertEquals(fHD2.getNumEvents(), fHD2_2.getNumEvents(), "Retrieved data must match stored data");
        assertEquals(fHD2.getPreviousHarvestDefinition(),
                fHD2_2.getPreviousHarvestDefinition(), "Retrieved data must match stored data");
    }

    /**
     * Verify that updating an already modified harvest definition throws an exception.
     */
    @Tag("SlowTest")
    @Test
    public void testOptimisticLocking() {
        HarvestDefinitionDAO hdDAO = HarvestDefinitionDAO.getInstance();

        // create the definition
        HarvestDefinition harvestDef = makePartialHarvestInstance();
        harvestDef.setSubmissionDate(new Date());
        hdDAO.create(harvestDef);

        // load 2 instances of the definition
        HarvestDefinitionDAO hdDAO2 = HarvestDefinitionDAO.getInstance();
        HarvestDefinition harvestDef2 = hdDAO2.read(harvestDef.getOid());
        HarvestDefinition harvestDef3 = hdDAO2.read(harvestDef.getOid());

        assertEquals(harvestDef2.getEdition(), harvestDef3.getEdition(), "The 2 instances should be identical editions");

        // the first update should succeed
        // Notice that the edition number is incremented even though no changes
        // were actually made to the object
        hdDAO2.update(harvestDef2);

        try {
            hdDAO2.update(harvestDef3);
            fail("The edition number of harvestDef3 has expired and the update should fail");
        } catch (PermissionDenied e) {
            // expected
        }
    }

    /**
     * Check updating of an existing entry.
     */
    @Tag("SlowTest")
    @Test
    public void testUpdate() {
        HarvestDefinitionDAO hdDAO = HarvestDefinitionDAO.getInstance();
        Long oid = Long.valueOf(42);
        HarvestDefinition hd = hdDAO.read(oid);
        assertEquals("Testhøstning", hd.getName(), "Name should be the original before changing");
        assertEquals("Test dette", hd.getComments(), "Comments should be the original before changing");
        assertTrue(hd.getActive(), "Expecting active definition (default)");

        hd.setComments("Nu ny og bedre");
        hd.setActive(false);

        // Set the date to one month later
        Calendar cal = GregorianCalendar.getInstance();
        cal.setTime(hd.getSubmissionDate());
        cal.add(Calendar.MONTH, 1);
        Date testDate = cal.getTime();
        int numEvents = -1;

        if (!hd.isSnapShot()) {
            // If not a snapshot harvest, it is a partial harvest:
            ((PartialHarvest) hd).setNextDate(testDate);
        }
        // Set the number of events to one more
        numEvents = hd.getNumEvents() + 1;
        hd.setNumEvents(numEvents);

        hdDAO.update(hd);

        HarvestDefinition hd2 = hdDAO.read(oid);
        assertEquals("Testhøstning", hd2.getName(), "Name should be the same after changing");
        assertEquals("Nu ny og bedre", hd2.getComments(), "Comments should be changed after changing");
        assertFalse(hd2.getActive(), "Changed to inactive");

        if (!hd.isSnapShot()) {
            // Check that date was changed
            assertEquals(testDate, ((PartialHarvest) hd2).getNextDate(), "nextDate should be changed after changing");
        }
        // Check that number of events were changed
        assertEquals(numEvents, hd2.getNumEvents(), "numEvents should be changed after changing");
    }

    /**
     * Test for bug #120: HD's seem to be missing after creating a new HD.
     */
    @Tag("SlowTest")
    @Test
    public void testMissingHarvestDefinitionAfterCreate() {
        HarvestDefinitionDAO hdDAO = HarvestDefinitionDAO.getInstance();

        HarvestDefinition harvestDef = makePartialHarvestInstance();
        harvestDef.setSubmissionDate(new Date());
        hdDAO.create(harvestDef);

        Iterator<HarvestDefinition> i = hdDAO.getAllHarvestDefinitions();
        List<HarvestDefinition> l = new ArrayList<HarvestDefinition>();
        while (i.hasNext()) {
            l.add(i.next());
        }
        assertEquals(3, l.size(), "Should find the harvest definitions available (2 old, 1 new) in " + l);
    }

    private PartialHarvest makePartialHarvestInstance() {
        Domain wd = TestInfo.getDefaultDomain();
        DomainConfiguration cfg1 = TestInfo.getDefaultConfig(wd);
        // cfg1.addSeedList(wd.getSeedList(TestInfo.SEEDLISTNAME));
        wd.addConfiguration(cfg1);
        cfg1.setOrderXmlName(TestInfo.ORDER_XML_NAME);

        List<DomainConfiguration> webDomainConfigs = new ArrayList<DomainConfiguration>();
        webDomainConfigs.add(cfg1);

        DomainDAO.getInstance().create(wd);

        ScheduleDAO scheduledao = ScheduleDAO.getInstance();
        Schedule schedule = scheduledao.read("DefaultSchedule");

        return HarvestDefinition.createPartialHarvest(webDomainConfigs, schedule, "Election 2005", "Event harvest",
                "Everybody");
    }

    @Tag("SlowTest")
    @Test
    public void testGetHarvestDefinition() throws Exception {
        HarvestDefinitionDAO dao = HarvestDefinitionDAO.getInstance();
        try {
            dao.getHarvestDefinition(null);
            fail("Should throw exception on null");
        } catch (ArgumentNotValid e) {
            // expected
        }
        HarvestDefinition hd1 = dao.getHarvestDefinition("Testhøstning");
        HarvestDefinition hd2 = dao.read(Long.valueOf(42L));
        assertEquals(hd2, hd1, "Should read correct harvest definition");
        hd2 = dao.read(Long.valueOf(43L));
        hd1 = dao.getHarvestDefinition("Tværhøstning");
        assertEquals(hd2, hd1, "Should read correct harvest definition");
        hd1 = dao.getHarvestDefinition("Ukendt");
        assertNull(hd1, "Should get null on no known harvest definition");
    }

    /**
     * Test that we obey the editions and doesn't allow update of non-existing HDs. Tests bug #468 as well.
     */
    @Tag("SlowTest")
    @Test
    public void testUpdateEditions() {
        LogbackRecorder lr = LogbackRecorder.startRecorder();
        HarvestDefinitionDAO dao = HarvestDefinitionDAO.getInstance();

        HarvestDefinition hd1 = dao.read(42L);
        HarvestDefinition hd2 = dao.read(42L);

        // Test concurrent updates
        hd1.setNumEvents(hd1.getNumEvents() + 1);
        hd2.setNumEvents(hd2.getNumEvents() + 23);

        dao.update(hd1);

        HarvestDefinition hd3 = dao.read(42L);
        assertEquals(1, hd3.getNumEvents(), "HD should have updated numevents");

        try {
            dao.update(hd2);
            fail("Should have refused to update with old edition");
        } catch (PermissionDenied e) {
            // Expected
        }

        // Check that no rollback errors were logged
        lr.assertLogNotContains("Log contains file after storing.", "rollback");

        // Check that you cannot update a non-existing HD.
        HarvestDefinition newhd = new PartialHarvest(TestInfo.getAllDefaultConfigurations(),
                TestInfo.getDefaultSchedule(), "notfound", "", "Everybody");
        try {
            dao.update(newhd);
            fail("Should not allow update of non-existing HD");
        } catch (PermissionDenied e) {
            // Expected
        }
        lr.stopRecorder();
    }

    /**
     * Test that HDs with null next date can be read and updated. Test for bug #478.
     */
    @Tag("SlowTest")
    @Test
    public void testNullNextDate() {
        HarvestDefinitionDAO dao = HarvestDefinitionDAO.getInstance();

        PartialHarvest hd1 = (PartialHarvest) dao.read(42L);
        hd1.setNextDate(null);
        dao.update(hd1);
        PartialHarvest hd2 = (PartialHarvest) dao.read(42L);
        assertEquals(hd1, hd2, "Should be the same HD before and after saving");
    }

    @Tag("SlowTest")
    @Test
    public void testGetHarvestRunInfo() throws Exception {
        // Migrate
        TemplateDAO tdao = TemplateDAO.getInstance();
        assertNotNull(tdao, "TemplateDAO should never be null");
        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();

        ensureHarvestDefinitionExists(TestInfo.HARVESTID);
        HarvestDefinition newHd = hddao.read(TestInfo.HARVESTID);

        JobDAO jdao = JobDAO.getInstance();
        Job j1 = addRunInfo(newHd, 2, "netarkivet.dk", 10, 100, JobStatus.DONE);
        Job j2 = addRunInfo(newHd, 2, "dr.dk", 11, 100, JobStatus.DONE);
        j1.setActualStart(getDate(2005, 2, 13));
        j1.setActualStop(getDate(2005, 2, 18));
        jdao.update(j1);
        j2.setActualStart(getDate(2005, 2, 11));
        j2.setActualStop(getDate(2005, 2, 17));
        jdao.update(j2);
        addRunInfo(newHd, 3, "netarkivet.dk", 12, 100, JobStatus.DONE);
        addRunInfo(newHd, 3, "statsbiblioteket.dk", 13, 100, JobStatus.FAILED);

        // This run only has unfinished jobs
        Job j3 = JobDAOTester.createDefaultJobInDB(4);
        j3.setStatus(JobStatus.SUBMITTED);
        jdao.update(j3);

        // This run has a mix of finished and unfinished
        DomainDAOTester.getDomain("kb.dk");
        j2 = addRunInfo(newHd, 5, "kb.dk", 17, 100, JobStatus.DONE);
        j2.setActualStart(getDate(2005, 2, 11));
        j2.setActualStop(getDate(2005, 2, 17));
        jdao.update(j2);

        // An unfinished job
        j3 = JobDAOTester.createDefaultJobInDB(5);
        j3.setStatus(JobStatus.STARTED);
        jdao.update(j3);

        // Should have no info for unharvested HD
        List<HarvestRunInfo> runInfos = hddao.getHarvestRunInfo(43L);
        assertEquals(0, runInfos.size(), "Should have no runinfos on unrun hd, not " + runInfos);

        runInfos = hddao.getHarvestRunInfo(newHd.getOid());
        assertEquals(4, runInfos.size(), "Should have info on 4 runs");

        // Sanity checks

        for (HarvestRunInfo runInfo : runInfos) {
            assertEquals((Long) newHd.getOid(), (Long) runInfo.getHarvestID(), "Should be for hd " + newHd);
            assertEquals(newHd.getName(), runInfo.getHarvestName(), "Should have right HD name ");
            assertEquals(
                    runInfo.getJobCount(),
                    runInfo.getJobCount(JobStatus.NEW) + runInfo.getJobCount(JobStatus.SUBMITTED)
                            + runInfo.getJobCount(JobStatus.STARTED) + runInfo.getJobCount(JobStatus.DONE)
                            + runInfo.getJobCount(JobStatus.FAILED) + runInfo.getJobCount(JobStatus.RESUBMITTED), "Job states should sum up");
            assertFalse(runInfo.getStartDate() == null && runInfo.getEndDate() != null,
                    "Should not have end date without start date");
            assertTrue(runInfo.getEndDate() == null
                    || runInfo.getStartDate().before(runInfo.getEndDate()), "If done, stop should be after start");
        }

        HarvestRunInfo i2 = runInfos.get(3);
        assertEquals(21, i2.getDocsHarvested(), "Should have 21 docs");
        assertEquals(200, i2.getBytesHarvested(), "Should have 200 bytes");
        assertEquals(2, i2.getJobCount(JobStatus.DONE), "Should have 2 done jobs");
        assertEquals(0, i2.getJobCount(JobStatus.FAILED), "Should have no failed jobs");
        assertEquals(2, i2.getJobCount(), "Should have 2 jobs total");
        assertEquals(getDate(2005, 2, 11), i2.getStartDate(), "Should start at minimum date");
        assertEquals(getDate(2005, 2, 18), i2.getEndDate(), "Should end at maximum date");

        HarvestRunInfo i4 = runInfos.get(1);
        assertEquals(1, i4.getJobCount(), "Should have 1 jobs total");
        assertEquals(1, i4.getJobCount(JobStatus.SUBMITTED), "One job should be submitted");
        assertNull(i4.getStartDate(), "Should not be marked as started");
        assertNull(i4.getEndDate(), "Should not be marked as ended");

        HarvestRunInfo i5 = runInfos.get(0);
        assertEquals(2, i5.getJobCount(), "Should have 2 jobs total");
        assertEquals(1, i5.getJobCount(JobStatus.STARTED), "One job should be started");
        assertEquals(getDate(2005, 2, 11), i5.getStartDate(), "Should start at minimum date");
        assertNull(i5.getEndDate(), "Should not be marked as ended");
    }

    /**
     * Add some hokey harvest info for a new job.
     */
    private Job addRunInfo(HarvestDefinition hd, int run, String domain, int docs, int bytes, JobStatus status) {
        final DomainDAO ddao = DomainDAO.getInstance();
        Domain d = ddao.read(domain);
        final DomainConfiguration dc = d.getDefaultConfiguration();
        Job j = JobDAOTester.createDefaultJobInDB(run);

        j.setStatus(status);
        JobDAO.getInstance().update(j);

        d.getHistory().addHarvestInfo(
                (new HarvestInfo(hd.getOid(), j.getJobID(), domain, dc.getName(), new Date(), bytes, docs,
                        StopReason.DOWNLOAD_COMPLETE)));

        d.updateConfiguration(dc);
        ddao.update(d);
        HarvestDefinitionDAO.getInstance().update(hd);
        return j;
    }

    @Tag("SlowTest")
    @Test
    public void testGetSparseDomainConfigurations() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        try {
            hddao.getSparseDomainConfigurations(null);
            fail("should throw ArgumentNotValid on null");
        } catch (ArgumentNotValid e) {
            // expected
        }

        Iterator<SparseDomainConfiguration> it = hddao.getSparseDomainConfigurations(12345L).iterator();
        assertFalse(it.hasNext(), "Should return empty iterator on unknown HD");
        it = hddao.getSparseDomainConfigurations(42L).iterator();
        assertTrue(it.hasNext(), "Should return the config from known HD");
        SparseDomainConfiguration sdc = it.next();
        assertEquals("netarkivet.dk", sdc.getDomainName(), "Should be the right domain");
        assertEquals("Dansk_netarkiv_fuld_dybde", sdc.getConfigurationName(), "Should be the right config");
        assertFalse(it.hasNext(), "Should return no more configs");
    }

    @Tag("SlowTest")
    @Test
    public void testGetSparsePartialHarvest() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        SparsePartialHarvest sph = hddao.getSparsePartialHarvest("Testhøstning");
        assertTrue(sph != null, "Should find a SparsePartialHarvest for harvestname: " + "Tværhøstning");
        assertEquals(Long.valueOf(42L), sph.getOid(), "Should be the right partial harvest");
        assertEquals("Testhøstning", sph.getName(), "Should be the right partial harvest");
        assertEquals(true, sph.isActive(), "Should be the right partial harvest");
        assertEquals(1, sph.getEdition(), "Should be the right partial harvest");
        assertEquals(null, sph.getNextDate(), "Should be the right partial harvest");
        assertEquals(0, sph.getNumEvents(), "Should be the right partial harvest");
        assertEquals("DefaultSchedule", sph.getScheduleName(), "Should be the right partial harvest");
        assertEquals(1129043502426L, sph.getSubmissionDate().getTime(), "Should be the right partial harvest");
        assertNull(hddao.getSparsePartialHarvest("Fnord"), "Should be null on unknown");
    }

    @Tag("SlowTest")
    @Test
    public void testGetSparsePartialHarvestDefinitions() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        boolean excludeInactive = true;
        Iterator<SparsePartialHarvest> it = hddao.getSparsePartialHarvestDefinitions(excludeInactive).iterator();
        assertTrue(it.hasNext(), "Should return iterator of known partial HDs");
        SparsePartialHarvest sph = it.next();
        assertEquals(Long.valueOf(42L), sph.getOid(), "Should be the right partial harvest");
        assertEquals("Testhøstning", sph.getName(), "Should be the right partial harvest");
        assertEquals(true, sph.isActive(), "Should be the right partial harvest");
        assertEquals(1, sph.getEdition(), "Should be the right partial harvest");
        assertEquals(null, sph.getNextDate(), "Should be the right partial harvest");
        assertEquals(0, sph.getNumEvents(), "Should be the right partial harvest");
        assertEquals("DefaultSchedule", sph.getScheduleName(), "Should be the right partial harvest");
        assertEquals(1129043502426L, sph.getSubmissionDate().getTime(), "Should be the right partial harvest");
        assertFalse(it.hasNext(), "Should return no more hds");

        // Deactivate the harvest and verify the HD isn't listed with inactive
        // filter enabled
        hddao.flipActive(sph);
        excludeInactive = false;
        assertEquals(Long.valueOf(42L), hddao
                .getSparsePartialHarvestDefinitions(excludeInactive).iterator().next().getOid(), "Should have returned the inactive HD 42L");
        it = hddao.getSparsePartialHarvestDefinitions(true).iterator();
        if (it.hasNext()) {
            assertEquals(Long.valueOf(42L), it.next().getOid(), "Should not have returned the inactive HD 42L");
        }
    }

    @Tag("SlowTest")
    @Test
    public void testGetSparseFullHarvest() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        final String harvestName = "Tværhøstning";
        SparseFullHarvest sph = hddao.getSparseFullHarvest(harvestName);
        assertNotNull(sph, "Should find a SparseFullHarvest for harvestname: " + harvestName);
        assertEquals(Long.valueOf(43L), sph.getOid(), "Should be the right full harvest");
        assertEquals(harvestName, sph.getName(), "Should be the right full harvest");
        assertTrue(sph.isActive(), "Should be the right full harvest");
        assertEquals(1, sph.getEdition(), "Should be the right full harvest");
        assertEquals(0, sph.getNumEvents(), "Should be the right full harvest");
        assertEquals(2000L, sph.getMaxCountObjects(), "Should be the right object limit");
        assertEquals(500000000, sph.getMaxBytes(), "Should be the right byte limit");
        assertNull(sph.getPreviousHarvestDefinitionOid(), "Should be the right previous harvest");
        assertEquals("Test dette", sph.getComments(), "Should be the right full harvest");

        assertNull(hddao.getSparseFullHarvest("Fnord"), "Should be null on unknown harvestdefinition");
    }

    @Tag("SlowTest")
    @Test
    public void testGetAllSparseFullHarvestDefinitions() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        Iterator<SparseFullHarvest> it = hddao.getAllSparseFullHarvestDefinitions().iterator();
        assertTrue(it.hasNext(), "Should return iterator of known full HDs");
        SparseFullHarvest sph = it.next();
        assertEquals(Long.valueOf(43L), sph.getOid(), "Should be the right partial harvest");
        assertEquals("Tværhøstning", sph.getName(), "Should be the right partial harvest");
        assertTrue(sph.isActive(), "Should be the right partial harvest");
        assertEquals(1, sph.getEdition(), "Should be the right partial harvest");
        assertEquals(0, sph.getNumEvents(), "Should be the right partial harvest");
        assertEquals(2000L, sph.getMaxCountObjects(), "Should be the right object limit");
        assertEquals(500000000, sph.getMaxBytes(), "Should be the right byte limit");
        assertNull(sph.getPreviousHarvestDefinitionOid(), "Should be the right previous harvest");
        assertFalse(it.hasNext(), "Should return no more hds");
    }

    /**
     * Get a Date(year, month, year). replaces deprecated Date constructor by this private method.
     */
    private Date getDate(int year, int month, int day) {
        Calendar cal = new GregorianCalendar(year, month, day);
        return cal.getTime();
    }

    @Tag("SlowTest")
    @Test
    public void testGetHarvestName() throws Exception {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        assertEquals(hddao.read(42L).getName(), hddao.getHarvestName(42L), "Should find Tværhøstning for ID 42");
        assertEquals(hddao.read(43L).getName(), hddao.getHarvestName(43L), "Should find Tværhøstning for ID 43");
    }

    @Tag("SlowTest")
    @Test
    public void testGetHarvestNameNullHD() {
        assertThrows(ArgumentNotValid.class,
                () -> HarvestDefinitionDAO.getInstance().getHarvestName(null));
    }

    @Tag("SlowTest")
    @Test
    public void testGetHarvestNameUnknownHD() {
        assertThrows(UnknownID.class,
                () -> HarvestDefinitionDAO.getInstance().getHarvestName(44L));
    }

    @Tag("SlowTest")
    @Test
    public void testIsSnapshot() {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        assertFalse(hddao.isSnapshot(42L), "Should find selective harvest for ID 42");
        assertTrue(hddao.isSnapshot(43L), "Should find snapshot harvest for ID 43");
    }

    @Tag("SlowTest")
    @Test
    public void testIsSnapshotNullHD() {
        assertThrows(ArgumentNotValid.class,
                () -> HarvestDefinitionDAO.getInstance().isSnapshot(null));
    }

    @Tag("SlowTest")
    @Test
    public void testIsSnapshotUnknownHD() {
        assertThrows(UnknownID.class,
                () -> HarvestDefinitionDAO.getInstance().isSnapshot(44L));
    }

    @Tag("SlowTest")
    @Test
    public void testGetDomains() {
        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        List<String> domains = hddao.getListOfDomainsOfHarvestDefinition(TestInfo.DEFAULT_HARVEST_NAME);
        assertTrue(domains != null,
                "List of domains in harvestdefinition '" + TestInfo.DEFAULT_HARVEST_NAME + "' shouldn't be null");
        assertTrue(domains.size() == 0, "List of domains in harvestdefinition '" + TestInfo.DEFAULT_HARVEST_NAME + "' should be 0 but was "
                + domains.size());
    }

    @Tag("SlowTest")
    @Test
    public void testExists() {
        final HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        long harvestexistsid = 43L;
        long harvestexistsnotid = 44L;
        String nameShouldExist = hddao.getHarvestName(harvestexistsid);
        String nameShouldNotExist = "Ciceros collected works";
        assertTrue(hddao.exists(nameShouldExist), "Should exist harvest w/ name " + nameShouldExist);
        assertFalse(hddao.exists(nameShouldNotExist), "Should not exist harvest w/ name " + nameShouldNotExist);
        assertTrue(hddao.exists(harvestexistsid), "Should exist harvest w/ id " + harvestexistsid);
        assertFalse(hddao.exists(harvestexistsnotid), "Should not exist harvest w/ id " + harvestexistsnotid);

    }

    @Tag("SlowTest")
    @Test
    public void testExistsWithNullName() {
        assertThrows(ArgumentNotValid.class,
                () -> HarvestDefinitionDAO.getInstance().exists((String) null));
    }

    @Tag("SlowTest")
    @Test
    public void testExistsWithEmptyName() {
        assertThrows(ArgumentNotValid.class,
                () -> HarvestDefinitionDAO.getInstance().exists(""));
    }

    @Tag("SlowTest")
    @Test
    public void testRemoveDomainConfiguration() {
        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        long partialharvestId = 42L;
        HarvestDefinition hd = hddao.read(partialharvestId);
        if (!(hd instanceof PartialHarvest)) {
            fail("harvest w/ id=" + partialharvestId + " is not partialHarvest");
        }
        PartialHarvest ph = (PartialHarvest) hd;
        List<DomainConfiguration> configList = IteratorUtils.toList(ph.getDomainConfigurations());
        assertTrue(configList.size() > 0, "Should exist domainfigurations, but doesn't");
        int configsize = configList.size();
        DomainConfiguration dc = configList.get(0);
        hddao.removeDomainConfiguration(ph.getOid(), new SparseDomainConfiguration(dc));
        PartialHarvest ph1 = (PartialHarvest) hddao.read(partialharvestId);
        configList = IteratorUtils.toList(ph1.getDomainConfigurations());
        assertTrue(configList.size() == configsize - 1, "DC should have been removed");
    }

    @Tag("SlowTest")
    @Test
    public void testUpdateNextDate() {
        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        long partialharvestId = 42L;
        HarvestDefinition hd = hddao.read(partialharvestId);
        if (!(hd instanceof PartialHarvest)) {
            fail("harvest w/ id=" + partialharvestId + " is not partialHarvest");
        }
        PartialHarvest ph = (PartialHarvest) hd;
        Date now = new Date();
        hddao.updateNextdate(ph.getOid(), now);
        PartialHarvest ph1 = (PartialHarvest) hddao.read(partialharvestId);
        assertTrue(ph1.getNextDate().equals(now), "The date should have been updated in the database");
    }
}
