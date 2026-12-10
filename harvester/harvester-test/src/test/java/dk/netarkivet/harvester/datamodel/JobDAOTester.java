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
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.exceptions.IllegalState;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.harvester.test.utils.OrderXmlBuilder;
import dk.netarkivet.harvester.webinterface.DomainDefinition;
import dk.netarkivet.harvester.webinterface.HarvestStatusQuery;
import dk.netarkivet.harvester.webinterface.HarvestStatusTester;
import org.apache.commons.lang.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@Tag("SlowTest")
public class JobDAOTester extends DataModelTestCase {
    private static final HarvestChannel FOCUSED_CHANNEL = new HarvestChannel("FOCUSED", false, true, "");
    private static final HarvestChannel SNAPSHOT_CHANNEL = new HarvestChannel("SNAPSHOT", true, true, "");
    private JobDAO jobDAO;

    /**
     * Reset the job jobDAO.
     */
    public static void resetDAO() {
        JobDAO.reset();
    }

    public static void changeStatus(long jobID, JobStatus newStatus) {
        PreparedStatement s = null;
        Connection c = HarvestDBConnection.get();
        try {
            s = c.prepareStatement("update jobs set status=? where job_id=?");
            s.setLong(1, newStatus.ordinal());
            s.setLong(2, jobID);
            s.executeUpdate();
        } catch (SQLException e) {
            String message = "SQL error changing job state for job with id=" + jobID + " in database";
            throw new IOFailure(message, e);
        } finally {
            HarvestDBConnection.release(c);
        }
    }

    private static Job createDefaultJob(int harvestNum) {
        HeritrixTemplate ht = new H1HeritrixTemplate(OrderXmlBuilder.createDefault().getDoc());
        return new Job(
                TestInfo.HARVESTID, TestInfo.getDefaultConfig(DomainDAOTester.getDomain(TestInfo.DEFAULTDOMAINNAME)),
                ht, FOCUSED_CHANNEL, Constants.HERITRIX_MAXOBJECTS_INFINITY,
                Constants.HERITRIX_MAXBYTES_INFINITY, Constants.HERITRIX_MAXJOBRUNNINGTIME_INFINITY, harvestNum);
    }

    public static Job createDefaultJobInDB(int harvestNum) {
        return createJobInDB(createDefaultJob(harvestNum));
    }

    /**
     * Creates the job and any required secondary objects in the DB, like domains configurations etc.
     */
    public static Job createJobInDB(Job job) {
    	/* java 8 required
        job.getDomainConfigurationMap().keySet().forEach(domainName -> {
            TestInfo.getDefaultConfig(DomainDAOTester.getDomain(domainName));
        });
        */
        for (String domainName : job.getDomainConfigurationMap().keySet()) {
            TestInfo.getDefaultConfig(DomainDAOTester.getDomain(domainName));
        }
        HarvestDefinitionDAOTester.ensureHarvestDefinitionExists(job.getOrigHarvestDefinitionID());

        JobDAO.getInstance().create(job);
        return job;
    }

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        HarvestDAOUtils.resetDAOs();
        jobDAO = JobDAO.getInstance();
    }

    @Tag("SlowTest")
    @Test
    public void testGetCountJobs() throws Exception {
        createDefaultJobInDB(0);
        assertEquals(1, jobDAO.getCountJobs());
        createDefaultJobInDB(1);
        assertEquals(2, jobDAO.getCountJobs());
    }

    @Tag("SlowTest")
    @Test
    public void testGetJobStatusCounts() throws Exception {
        Map<JobStatus, Integer> counts = jobDAO.getJobStatusCounts();
        assertEquals(JobStatus.values().length, counts.size(), "Every job status should be present");
        for (Integer count : counts.values()) {
            assertEquals(0, count.intValue(), "No jobs should exist yet");
        }

        createDefaultJobInDB(0);
        Job doneJob = createDefaultJobInDB(1);
        doneJob.setStatus(JobStatus.DONE);
        jobDAO.update(doneJob);

        counts = jobDAO.getJobStatusCounts();
        assertEquals(1, counts.get(JobStatus.NEW).intValue());
        assertEquals(1, counts.get(JobStatus.DONE).intValue());
        assertEquals(0, counts.get(JobStatus.STARTED).intValue());
    }

    /**
     * This test creates (and stores) a new job and reads it back again.
     * Verifies that state of stored job equals state of original job
     */
    @Test
    public void testJobRead() {
        Job job = createDefaultJobInDB(0);
        Job readJob = jobDAO.read(job.getJobID());
        assertEquals(job.getJobID(), readJob.getJobID(), "Id of read Job should equal id of original Job");
        assertEquals(job.getStatus(), readJob.getStatus(), "Status of read Job should equal status of original Job");
        assertEquals(StringUtils.join(job.getSortedSeedList(), ","),
                StringUtils.join(readJob.getSortedSeedList(), ","), "Seedlist of read Job should equal seedlist of original Job");

        assertEquals(
                job.getOrderXMLName(), readJob.getOrderXMLName(), "Filename of order.xml of read Job should equal filename" + " of order.xml of original Job");
        assertEquals(
                job.getOrigHarvestDefinitionID(), readJob.getOrigHarvestDefinitionID(), "OrigHarvestDefinitionID of read Job should equal" + " OrigHarvestDefinitionID of original Job");

        assertEquals(
                job.getDomainConfigurationMap(), readJob.getDomainConfigurationMap(), "DomainConfigurationMap of read Job should equal" + " DomainConfigurationMap of original Job");

        assertEquals(
                job.getHarvestFilenamePrefix(), readJob.getHarvestFilenamePrefix(), "harvestnamePrefix of read Job should equal" + " harvestnamePrefix of original Job");

        String defaultNamePrefix = "1-5678";
        assertEquals(defaultNamePrefix,
                readJob.getHarvestFilenamePrefix(), "harvestnamePrefix of read Job should equal" + defaultNamePrefix);
        readJob = jobDAO.read(job.getJobID());

        final String harvestnamePrefix = "netarkivet-collection";
        readJob.setHarvestFilenamePrefix(harvestnamePrefix);
        jobDAO.update(readJob);
        readJob = jobDAO.read(job.getJobID());
        assertEquals(

                harvestnamePrefix, readJob.getHarvestFilenamePrefix(),"harvestname_prefix should be 'netarkivet-collection' but was' " + readJob.getHarvestFilenamePrefix());

        // Job.getSettingsXMLfiles() is probably obsolete
        // No decided if we need Job.getActualStart() and Job.getActualStop()
        // - but we probably do (at least nice to have)
    }

    @Test
    public void testJobReadUnknownID() {
        assertThrows(UnknownID.class,
                () -> jobDAO.read(42424242));
    }

    @Test
    public void testCreateJobWithUnknownHarvestId() {
        final Long UNKNOWN_HARVESTID = 5679L;
        HeritrixTemplate ht = new H1HeritrixTemplate(OrderXmlBuilder.createDefault().getDoc());
        Job job = new Job(UNKNOWN_HARVESTID,
                DomainConfigurationTest.createDefaultDomainConfiguration(),
                ht,
                FOCUSED_CHANNEL,
                Constants.HERITRIX_MAXOBJECTS_INFINITY,
                Constants.HERITRIX_MAXBYTES_INFINITY,
                Constants.HERITRIX_MAXJOBRUNNINGTIME_INFINITY, 0);

        assertThrows(UnknownID.class, () -> jobDAO.create(job));
    }

    @Test
    public void testJobUpdate() throws SQLException {
        DomainConfiguration domainConfiguration =
                TestInfo.getDefaultConfig(DomainDAOTester.getDomain(TestInfo.DEFAULTDOMAINNAME));
        ;
        Job job = createDefaultJobInDB(0);
        job.setStatus(JobStatus.DONE);
        DomainConfiguration anotherConfiguration =
                TestInfo.getDefaultConfig(DomainDAOTester.getDomain(TestInfo.DEFAULTNEWDOMAINNAME));
        job.addConfiguration(anotherConfiguration);
        jobDAO.update(job);

        Job jobUpdated = jobDAO.read(job.getJobID());
        assertTrue(
                jobUpdated.getStatus() == JobStatus.DONE,
                "The retrieved job should have status " + JobStatus.DONE + ", but has status " + jobUpdated.getStatus());

        Map<String, String> domainConfigurationMap = jobUpdated.getDomainConfigurationMap();

        assertTrue(domainConfigurationMap.containsKey(domainConfiguration.getDomainName()),
                "The DomainConfigurationMap of the retrieved job does not "
                        + "match that of the original job - domain name " + domainConfiguration.getDomainName() + " not found");
        assertTrue(
                domainConfigurationMap.containsKey(anotherConfiguration.getDomainName()), "The DomainConfigurationMap of the retrieved job does not "
                        + "match that of the original job - domain name " + anotherConfiguration.getDomainName()
                        + " not found");

        assertEquals(
                domainConfigurationMap.get(domainConfiguration.getDomainName()), domainConfiguration.getName(), "The DomainConfigurationMap of the retrieved job does not "
                        + "match that of the original job - domainConfiguration name " + domainConfiguration.getName()
                        + " not found");

        assertEquals(domainConfigurationMap.get(anotherConfiguration.getDomainName()),
                anotherConfiguration.getName(), "The DomainConfigurationMap of the retrieved job does not "
                        + "match that of the original job - domainConfiguration name " + anotherConfiguration.getName()
                        + " not found");
    }

    @Test
    public void testJobUpdateUnknownID() {
        Job jobUknownID = createDefaultJob(0);
        jobUknownID.setJobID(42424242L);

        assertThrows(UnknownID.class,
                () -> jobDAO.update(jobUknownID));
    }

    @Test
    public void testJobUpdateNullID() {
        assertThrows(ArgumentNotValid.class,
                () -> jobDAO.update(null));
    }

    /**
     * Test that the max objects per domain attribute can be updated in persistent storage.
     */
    @Test
    public void testJobUpdateForceMaxObjectsPerDomain() throws Exception {
        DomainConfiguration domainConfiguration =
                TestInfo.getDefaultConfig(DomainDAOTester.getDomain(TestInfo.DEFAULTDOMAINNAME));
        HeritrixTemplate ht = new H1HeritrixTemplate(OrderXmlBuilder.createDefault().getDoc());
        Job job = new Job(TestInfo.HARVESTID, domainConfiguration, ht,
                FOCUSED_CHANNEL, TestInfo.MAX_OBJECTS_PER_DOMAIN,
                Constants.HERITRIX_MAXBYTES_INFINITY, Constants.DEFAULT_MAX_JOB_RUNNING_TIME, 0);
        createJobInDB(job);

        // check that the modified job can be retrieved
        JobDAO jobDAO2 = JobDAO.getInstance();
        Job jobUpdated = jobDAO2.read(job.getJobID());

        long expectedCappedMaxObjects = domainConfiguration.getMaxObjects();
        assertEquals(expectedCappedMaxObjects,
                jobUpdated.getForceMaxObjectsPerDomain(), "The retrieved job should have max object per domain = " + expectedCappedMaxObjects
                        + ", but it is equal to " + jobUpdated.getForceMaxObjectsPerDomain());

        // check that the job-specific order.xml is modified accordingly:

        //FIXME? this test assumes, that the template is Dom4j.
        /*
        final Document orderXMLdoc = jobUpdated.getOrderXMLdoc();

        String xpath = "/crawl-order/controller/map[@name='pre-fetch-processors']"
                       + "/newObject[@name='QuotaEnforcer']" + "/long[@name='group-max-fetch-successes']";
        Node queueTotalBudgetNode = orderXMLdoc.selectSingleNode(xpath);
        assertEquals("OrderXML value should equals set value", expectedCappedMaxObjects,
                Integer.parseInt(queueTotalBudgetNode.getText()));
        */
    }

    /**
     * Test getting jobs with various statuses
     */
    @Test
    public void testGetAllWithStatus() {
        jobDAO = JobDAO.getInstance();
        Job job = createDefaultJobInDB(0);
        /* FIXME JAVA 8 lambda needed just now
        Arrays.asList(JobStatus.values()).forEach(jobStatus -> {
            job.setStatus(jobStatus);
            jobDAO.update(job);
            Arrays.asList(JobStatus.values()).forEach(queryStatus -> {
                assertThat("Jobstatus: " + jobStatus + ", Querystatus: " + queryStatus,
                        jobDAO.getAll(queryStatus).hasNext(), equalTo(jobStatus == queryStatus));
            });
        });
        */
    }

    @Test
    public void testPersistensOfHarvestChannel() throws SQLException {
        Job job0 = createDefaultJobInDB(0);
        assertEquals("FOCUSED", job0.getChannel(), "The channel should be named highpriority");
        Job job1 = createDefaultJobInDB(1);
        job1.setHarvestChannel(SNAPSHOT_CHANNEL);
        assertEquals(
                SNAPSHOT_CHANNEL.getName(), job1.getChannel(), "The channel should be named " + SNAPSHOT_CHANNEL.getName());
        jobDAO.update(job1);

        // read them again
        Job job2 = jobDAO.read(job0.getJobID());
        Job job3 = jobDAO.read(job1.getJobID());
        assertEquals(job0.getChannel(), job2.getChannel(), "Jobs should preserve channel");
        assertEquals(job1.getChannel(), job3.getChannel(), "Jobs should preserve channel");
    }

    /**
     * Verifies the functionality of the #getAllJobIds(JobStatus, HarvestChannel)
     */
    @Test
    public void testGetAllJobIdsForStatusAndChannel() throws SQLException {
        Iterator<Long> idsForFocusedJobs = jobDAO.getAllJobIds(JobStatus.NEW, FOCUSED_CHANNEL);
        assertTrue(!idsForFocusedJobs.hasNext(), "Initiel size of jobs with jobstatus " + JobStatus.NEW + " and channel FOCUSED_CHANNEL"
                + " larger than zero");

        Iterator<Long> idsForSnapshotJobs = jobDAO.getAllJobIds(JobStatus.NEW, SNAPSHOT_CHANNEL);
        assertTrue(!idsForSnapshotJobs.hasNext(), "Initiel size of jobs with jobstatus " + JobStatus.NEW + " and channel SNAPSHOT_CHANNEL"
                + " larger than zero");

        // Create a high and a low priority job
        Job focusedJobID = createDefaultJobInDB(0);
        Job snapshotJobID = createDefaultJobInDB(1);
        snapshotJobID.setHarvestChannel(SNAPSHOT_CHANNEL);
        jobDAO.update(snapshotJobID);

        idsForFocusedJobs = jobDAO.getAllJobIds(JobStatus.NEW, FOCUSED_CHANNEL);
        assertTrue(idsForFocusedJobs.hasNext(), "No job with jobstatus " + JobStatus.NEW + " and channel HIGHPRIORITY"
                + " returned after creating job");
        Job snapshotJob = jobDAO.read(idsForFocusedJobs.next());
        assertEquals(focusedJobID.getChannel(), snapshotJob.getChannel(), "Job should have high priority");

        idsForSnapshotJobs = jobDAO.getAllJobIds(JobStatus.NEW, SNAPSHOT_CHANNEL);
        assertTrue(jobDAO.getAllJobIds(JobStatus.NEW, SNAPSHOT_CHANNEL).hasNext(), "No job with jobstatus " + JobStatus.NEW + " and channel SNAPSHOT_CHANNEL"
                + " returned after creating job");
        Job jobLowPriority = jobDAO.read(idsForSnapshotJobs.next());
        assertEquals(snapshotJobID.getChannel(), jobLowPriority.getChannel(), "Job should have low priority");
    }

    /**
     * Test that the job error info is stored correctly.
     */
    @Test
    public void testPersistenceOfJobErrors() throws Exception {
        Job j = createDefaultJobInDB(1);
        Job j2 = jobDAO.read(j.getJobID());
        assertNull(j2.getHarvestErrors(), "Should have no harvest error by default");
        assertNull(j2.getHarvestErrorDetails(), "Should have no harvest error details by default");
        assertNull(j2.getUploadErrors(), "Should have no upload error by default");
        assertNull(j2.getUploadErrorDetails(), "Should have no upload error details by default");
        j2.appendHarvestErrors("str1");
        j2.appendHarvestErrorDetails("str2");
        j2.appendUploadErrors("str3");
        j2.appendUploadErrorDetails("str4");
        jobDAO.update(j2);
        Job j3 = jobDAO.read(j2.getJobID());
        assertEquals("str1", j3.getHarvestErrors(), "Should have new harvest error string");
        assertEquals("str2", j3.getHarvestErrorDetails(), "Should have new harvest error detail string");
        assertEquals("str3", j3.getUploadErrors(), "Should have new upload error string");
        assertEquals("str4", j3.getUploadErrorDetails(), "Should have new upload error detail string");
    }

    /**
     * Test that we can get reasonable status info about jobs.
     */
    @Test
    public void failingTestGetStatusInfo() throws Exception {
        Job job1 = createDefaultJob(0);
        job1.setStatus(JobStatus.DONE);
        createJobInDB(job1);
        List<JobStatusInfo> infos = jobDAO.getStatusInfo(new HarvestStatusQuery()).getJobStatusInfo();
        assertEquals(1, infos.size(), "Should get info for one job initially");
        checkInfoCorrect(job1, infos.get(0));

        Job job2 = createDefaultJobInDB(1);
        job2.appendUploadErrors("Bad stuff");
        job2.appendHarvestErrors("Good harvest");
        job2.setActualStart(new Date());
        jobDAO.update(job2);

        infos = jobDAO.getStatusInfo(new HarvestStatusQuery()).getJobStatusInfo();
        assertEquals(2, infos.size(), "Should get info on two jobs");
        Map<JobStatus, JobStatusInfo> jobStatusSet = new HashMap<>();
        for (JobStatusInfo info : infos) {
            jobStatusSet.put(info.getStatus(), info);
        }
        checkInfoCorrect(job1, jobStatusSet.get(JobStatus.DONE));
        checkInfoCorrect(job2, jobStatusSet.get(JobStatus.NEW));

        Map<String, String[]> params = new HashMap<>();
        params.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(),
                new String[]{HarvestStatusQuery.SORT_ORDER.DESC.name()});
        params.put(HarvestStatusQuery.UI_FIELD.JOB_STATUS.name(),
                new String[]{job2.getStatus().name()});
        HarvestStatusQuery query = HarvestStatusTester.getTestQuery(params);
        infos = jobDAO.getStatusInfo(query).getJobStatusInfo();
        assertEquals(1, infos.size(), "Query returned wrong number of jobs");
        assertThat("JobID of new Job", infos.get(0).getJobID(), equalTo(job2.getJobID()));
        checkInfoCorrect(job2, infos.get(0));
    }

    /**
     * Test that we can get reasonable status info about jobs from specific harvest runs.
     */
    @Test
    public void testGetStatusInfoForHarvest() throws Exception {
        Job job2 = createDefaultJobInDB(3);
        Job job3 = createDefaultJobInDB(4);
        Job job4 = createDefaultJobInDB(4);

        List<JobStatusInfo> infos = jobDAO.getStatusInfo(new HarvestStatusQuery(43L, 0)).getJobStatusInfo();
        assertEquals(0, infos.size(), "Should get info on no jobs");

        infos = jobDAO.getStatusInfo(new HarvestStatusQuery(117L, 23)).getJobStatusInfo();
        assertEquals(0, infos.size(), "Should get info on no jobs");

        infos = jobDAO.getStatusInfo(new HarvestStatusQuery(job2.getOrigHarvestDefinitionID(), 3)).getJobStatusInfo();
        assertEquals(1, infos.size(), "Should get info on one job");
        JobStatusInfo info = infos.get(0);
        checkInfoCorrect(job2, info);

        infos = jobDAO.getStatusInfo(new HarvestStatusQuery(job3.getOrigHarvestDefinitionID(), 4)).getJobStatusInfo();
        assertEquals(2, infos.size(), "Should get info on two jobs");
        info = infos.get(0);
        checkInfoCorrect(job3, info);
        info = infos.get(1);
        checkInfoCorrect(job4, info);
    }

    private void checkInfoCorrect(Job j, JobStatusInfo info) {
        HarvestDefinitionDAO hddao = HarvestDefinitionDAO.getInstance();
        assertEquals(j.getJobID(), j.getJobID(), "Info should be for job " + j.getJobID());
        assertEquals(j.getStatus(), info.getStatus(), "Status for job " + j.getJobID());
        assertEquals((long) j.getOrigHarvestDefinitionID(),
                info.getHarvestDefinitionID(), "HarvestID for job " + j.getJobID());
        assertEquals(j.getHarvestNum(), info.getHarvestNum(), "HarvestNum for job " + j.getJobID());
        assertEquals(hddao.read(j.getOrigHarvestDefinitionID()).getName(),
                info.getHarvestDefinition(), "HarvestName for job " + j.getJobID());
        assertEquals(j.getHarvestErrors(), info.getHarvestErrors(), "HarvestError for job " + j.getJobID());
        assertEquals(j.getUploadErrors(), info.getUploadErrors(), "UploadError for job " + j.getJobID());
        assertEquals(j.getOrderXMLName(), info.getOrderXMLname(), "OrderXML name for job  " + j.getJobID());
        assertEquals(j.getDomainConfigurationMap().size(),
                info.getConfigCount(), "Domain count for job " + j.getJobID());
        assertEquals(j.getActualStart(), info.getStartDate(), "Start date for job " + j.getJobID());
        assertEquals(j.getActualStop(), info.getEndDate(), "End date for job " + j.getJobID());
    }

    /**
     * Check that start and end dates are created and stored correctly.
     */
    @Test
    public void testSetDates() {
        //DomainDAO ddao = DomainDAO.getInstance();
        Date startDate = new Date();
        Job newJob1 = createDefaultJobInDB(2);
        newJob1.setStatus(JobStatus.SUBMITTED);
        jobDAO.update(newJob1);
        assertNull(
                newJob1.getActualStart(), "Should have null start date at start, but was " + newJob1.getActualStart());
        assertNull(newJob1.getActualStop(), "Should have null stop date at start, but was " + newJob1.getActualStop());
        newJob1.setStatus(JobStatus.STARTED);
        assertNotNull(newJob1.getActualStart(), "Should have non-null start date after starting");
        assertFalse(startDate.after(newJob1.getActualStart()),
                "Should have updated start date after starting (>= before)");
        assertFalse(new Date().before(newJob1.getActualStart()),
                "Should have updated start date after starting (<= now)");
        assertNull(
                newJob1.getActualStop(), "Should have null stop date after starting, but was " + newJob1.getActualStop());
        jobDAO.update(newJob1);
        Job newJob2 = jobDAO.read(newJob1.getJobID());
        assertNotNull(newJob2.getActualStart(), "Should have non-null start date after rereading");
        assertEquals(newJob1.getActualStart(), newJob2.getActualStart(), "Should have same start date after rereading");
        assertNull(
                newJob2.getActualStop(), "Should have null stop date after rereading, but was " + newJob2.getActualStop());
        try {
            // Make sure new time is different
            Thread.sleep(1);
        } catch (InterruptedException e) {
            // Ignored
        }
        Date stopDate = new Date();
        newJob2.setStatus(JobStatus.DONE);
        assertNotNull(newJob2.getActualStart(), "Should have non-null start date after finishing");
        assertEquals(newJob1.getActualStart(), newJob2.getActualStart(), "Should have same start date after rereading");
        assertNotNull(newJob2.getActualStop(), "Should have non-null stop date after finishing");
        assertFalse(stopDate.after(newJob2.getActualStop()),
                "Should have updated stop date after finishing (>= before)");
        assertFalse(new Date().before(newJob2.getActualStop()),
                "Should have updated stop date after finishing (<= now)");
        jobDAO.update(newJob2);
        Job newJob3 = jobDAO.read(newJob2.getJobID());
        assertNotNull(newJob3.getActualStart(), "Should have non-null start date after rerereading");
        assertEquals(newJob2.getActualStart(), newJob3.getActualStart(), "Should have same start date after rereading");
        assertNotNull(newJob3.getActualStop(), "Should have non-null stop date after rerereading");
        assertEquals(newJob2.getActualStop(), newJob3.getActualStop(), "Should have same stop date after rereading");
    }

    /**
     * Tests the retrieval of jobs to use for duplicate reduction.
     * <p>
     * The following cases are tested:
     * <p>
     * Unknown job ID. Partial harvests with no previous harvest is present should return empty list. Partial harvests
     * with two previous harvests should return jobs from first harvest. Full harvest with no previous full harvests
     * should return empty list. Full harvest not based on anything but with previous chain should return that. Full
     * harvest based on something but with no previous chain should return that. Full harvest based on something AND
     * with previous chains should return that.
     */
    @Test
    public void testGetJobIDsForDuplicateReduction() throws Exception {
        // Assume 1st job has id=2, and Last job has id 15
        createTestJobs(1L, 14L);

        try {
            jobDAO.getJobIDsForDuplicateReduction(9999L);
            fail("Expected UnknownID on job ID not in database");
        } catch (UnknownID e) {
        }

        List<Long> result;
        List<Long> expected;

        result = jobDAO.getJobIDsForDuplicateReduction(2L);
        assertEquals(0, result.size(), "Should get empty list on no previous harvest");

        result = jobDAO.getJobIDsForDuplicateReduction(7L);
        expected = Arrays.asList(new Long[]{4L, 5L});
        Collections.sort(result);
        Collections.sort(expected);

        result = jobDAO.getJobIDsForDuplicateReduction(8L);
        assertEquals(0, result.size(), "Should get empty list on no previous harvest");

        result = jobDAO.getJobIDsForDuplicateReduction(10L);
        expected = Arrays.asList(new Long[]{7L, 8L});
        Collections.sort(result);
        Collections.sort(expected);
        assertEquals(expected, result, "Should get originating harvests' job ids in list");

        result = jobDAO.getJobIDsForDuplicateReduction(12L);
        expected = Arrays.asList(new Long[]{7L, 8L, 9L, 10L});
        Collections.sort(result);
        Collections.sort(expected);
        assertEquals(expected, result, "Should get previous full harvests' job ids in list");

        result = jobDAO.getJobIDsForDuplicateReduction(14L);
        expected = Arrays.asList(new Long[]{7L, 8L, 9L, 10L, 11L, 12L});
        Collections.sort(result);
        Collections.sort(expected);
        assertEquals(expected, result, "Should get previous full harvests' job ids in list");
    }

    private void compareCopiedJob(Job oldJob1, Job newJob1, Long newID) {
        assertEquals(oldJob1.getCountDomains(), newJob1.getCountDomains(), "Should have same domain count");
        assertEquals(oldJob1.getDomainConfigurationMap(),
                newJob1.getDomainConfigurationMap(), "Should have same domain config map");
        assertEquals(oldJob1.getForceMaxObjectsPerDomain(),
                newJob1.getForceMaxObjectsPerDomain(), "Should have same forceMaxObjects");
        assertEquals(oldJob1.getMaxBytesPerDomain(), newJob1.getMaxBytesPerDomain(), "Should have same max bytes");
        assertEquals(oldJob1.getMaxObjectsPerDomain(), newJob1.getMaxObjectsPerDomain(), "Should have same max objects");
        //FIXME
        //assertEquals("Should have same order.xml", oldJob1.getOrderXMLdoc().asXML(), newJob1.getOrderXMLdoc().asXML());
        assertEquals(oldJob1.getOrderXMLName(), newJob1.getOrderXMLName(), "Should have same order xml name");
        assertEquals(oldJob1.getOrigHarvestDefinitionID(),
                newJob1.getOrigHarvestDefinitionID(), "Should have same original harvest id");
        assertEquals(oldJob1.getChannel(), newJob1.getChannel(), "Should have same channel");
        assertEquals(oldJob1.getSeedListAsString(), newJob1.getSeedListAsString(), "Should have same seedlist");
       /*
        assertArrayEquals("Should have same settingsxml docs", oldJob1.getSettingsXMLdocs(),
                newJob1.getSettingsXMLdocs());
                */
        assertArrayEquals(oldJob1.getSettingsXMLfiles(),
                newJob1.getSettingsXMLfiles(), "Should have same settingsxml files");
        assertEquals(JobStatus.NEW, newJob1.getStatus(), "Should have new status");
        assertEquals(1L, newJob1.getEdition(), "Should have new edition");
        assertEquals(newID, newJob1.getJobID(), "Should have new ID");
        /*
         * assertNotSame("The harvestnamePrefixes should not be the same", oldJob1.getHarvestFilenamePrefix(),
         * newJob1.getHarvestFilenamePrefix());
         */
    }

    /**
     * Tests method in JobDBDAO.rescheduleJob Now verifies, that the new job has startdate and enddate set to null.
     */
    @Test
    public void testRescheduleJob() {
        // Assume 1st job has id=2, and Last job has id 15
        createTestJobs(1L, 14L);

        for (long i = 1; i < 15; i++) {
            Job oldJob = jobDAO.read(i);
            if (oldJob.getStatus() != JobStatus.SUBMITTED && oldJob.getStatus() != JobStatus.FAILED) {
                try {
                    jobDAO.rescheduleJob(i);
                    fail("Should not have been able to resubmit job " + oldJob);
                } catch (IllegalState e) {
                    // expected;
                }
            }
        }

        for (long i = 1; i < 15; i++) {
            changeStatus(i, i % 2 == 0 ? JobStatus.SUBMITTED : JobStatus.FAILED);
            long newJobID = jobDAO.rescheduleJob(i);
            Job oldJob = jobDAO.read(i);
            Job newJob = jobDAO.read(newJobID);
            long newID = i + 14;
            compareCopiedJob(oldJob, newJob, newID);
            assertEquals(JobStatus.RESUBMITTED, oldJob.getStatus(), "Old job should have resubmitted status");
            assertTrue(newJob.getActualStart() == null, "New job must have null startdate");
            assertTrue(newJob.getActualStop() == null, "New job must have null enddate");
        }

        try {
            jobDAO.rescheduleJob(42L);
            fail("Should not have been able to resubmit non-existing job");
        } catch (UnknownID e) {
            // expected
        }
    }

    @Test
    public void testgetJobAliasInfo() {
        Job job = createDefaultJob(0);
        DomainConfiguration anotherConfig = TestInfo.getConfigurationNotDefault(TestInfo.getDomainNotDefault());
        job.addConfiguration(anotherConfig);
        // domains in job: job.getDomainConfigurationMap().keySet();
        DomainDAO ddao = DomainDAO.getInstance();
        List<AliasInfo> aliases = jobDAO.getJobAliasInfo(job);
        // aliases equals #domains being skipped because a domain in job.getDomainConfigurationMap().keySet()
        // is the aliasFather for that domain
        assertTrue(aliases.isEmpty(), "No domains are skipped, as no aliases are defined");
        DomainDefinition.createDomains("alias1.dk", "alias2.dk", "alias3.dk");
        Domain d = ddao.read("kb.dk");
        DomainConfiguration dc1 = TestInfo.getConfig(d, "aliasKonfig");
        d = ddao.read("dr.dk");
        DomainConfiguration dc2 = TestInfo.getConfig(d, "aliasKonfig2");
        d = ddao.read("alias1.dk");
        d.updateAlias("kb.dk");
        ddao.update(d);
        d = ddao.read("alias2.dk");
        d.updateAlias("kb.dk");
        ddao.update(d);
        d = ddao.read("alias3.dk");
        d.updateAlias("dr.dk");
        ddao.update(d);
        job = createDefaultJob(1);
        job.addConfiguration(dc1);
        job.addConfiguration(dc2);
        // this should give us a List of size 3:
        aliases = jobDAO.getJobAliasInfo(job);
        assertEquals(3, aliases.size(), "There should be 3 AliasInfo objects in the List returned");
    }

    @Test
    public void testMaxBytesBug652() throws Exception {
        DomainConfiguration defaultConfig = DomainConfigurationTest.createDefaultDomainConfiguration();
        defaultConfig.setMaxBytes(-1);
        HeritrixTemplate ht = new H1HeritrixTemplate(OrderXmlBuilder.createDefault().getDoc());
        Job job = new Job(TestInfo.HARVESTID, defaultConfig, ht,
                FOCUSED_CHANNEL, Constants.HERITRIX_MAXOBJECTS_INFINITY,
                Constants.HERITRIX_MAXBYTES_INFINITY, Constants.HERITRIX_MAXJOBRUNNINGTIME_INFINITY, 0);
        ;
        // test default value of forceMaxObjectsPerDomain:
        assertEquals(-1, job.getMaxBytesPerDomain(), "No limit of value of forceMaxObjectsPerDomain expected");
        JobDAO jDao = JobDAO.getInstance();
        createJobInDB(job);
        Iterator<Job> jobIterator = jDao.getAll();
        while (jobIterator.hasNext()) {
            Job j1 = jobIterator.next();
            if (j1.getMaxBytesPerDomain() == 1) {
                fail("Maxbytes (-1) stored as (1)");
            }
        }
    }

}
