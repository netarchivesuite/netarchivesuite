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

package dk.netarkivet.harvester.webinterface;

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.ForwardedToErrorPage;
import dk.netarkivet.common.utils.I18n;
import dk.netarkivet.harvester.datamodel.*;
import dk.netarkivet.harvester.datamodel.TestInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javax.servlet.jsp.PageContext;
import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test of Harvest Status utility method for resubmitting jobs.
 */
@Tag("SlowTest")
public class HarvestStatusTester extends HarvesterWebinterfaceTestCase {
    private static final I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);

    private HarvestChannel testChan;

    public static HarvestStatusQuery getTestQuery(Map<String, String[]> params) {
        TestServletRequest req = new TestServletRequest();
        req.setParameterMap(params);
        return new HarvestStatusQuery(req);
    }

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        testChan = new HarvestChannel("test", false, true, "");
        try {
            DataModelTestCase.addHarvestDefinitionToDatabaseWithId(dk.netarkivet.harvester.datamodel.TestInfo.HARVESTID);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Simple unittest for the HarvestStatus constructor and associated getters.
     */
    @Test
    public void testHarvestStatusConstructor() {
        List<JobStatusInfo> jsiList = new ArrayList<JobStatusInfo>();
        HarvestStatus hs = new HarvestStatus(420L, jsiList);

        assertEquals(420L, hs.getFullResultsCount(), "Should have returned the correct fullresultsCount");
        assertEquals(jsiList,
                hs.getJobStatusInfo(), "Should have returned the same empty list " + "of JobstatusInfo objects");
    }

    @Test
    public void testRejectFailedJob() throws SQLException {
        JobDAO jobDAO = JobDBDAO.getInstance();
        Job job = JobDAOTester.createDefaultJobInDB(0);
        job.setStatus(JobStatus.FAILED);
        JobDAO.getInstance().update(job);
        HarvestStatus.rejectFailedJob(null, null, job.getJobID());
        assertEquals(jobDAO.read(job.getJobID()).getStatus(),
                JobStatus.FAILED_REJECTED, "Job should now be in status FAILED_REJECTED");
        try {
            HarvestStatus.rejectFailedJob(null, null, job.getJobID());
            fail("Expect to throw exception in rejecting an already rejected job");
        } catch (Exception e) {
            // expected
        }

    }

    @Test
    public void testUnrejectRejectedJob() throws SQLException {
        JobDAO jobDAO = JobDBDAO.getInstance();
        Job job = JobDAOTester.createDefaultJobInDB(0);
        job.setStatus(JobStatus.FAILED_REJECTED);
        jobDAO.update(job);
        HarvestStatus.unrejectRejectedJob(null, null, job.getJobID());
        assertEquals(jobDAO.read(job.getJobID()).getStatus(), JobStatus.FAILED, "Job should now be in status FAILED");
        try {
            HarvestStatus.unrejectRejectedJob(null, null, job.getJobID());
            fail("Expect to throw exception in unrejecting a failed job");
        } catch (Exception e) {
            // expected
        }
    }

    @Test
    public void testProcessRequest() throws Exception {
        JobDAO jobDAO = JobDBDAO.getInstance();
        Job job = JobDAOTester.createDefaultJobInDB(0);

        int origJobs = jobDAO.getCountJobs();

        // null context
        try {
            HarvestStatus.processRequest((PageContext) null, I18N);
            fail("Should have thrown ANV on null parameter.");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // null i18n
        TestServletRequest servletRequest = new TestServletRequest();
        try {
            HarvestStatus.processRequest(new TestPageContext(servletRequest), (I18n) null);
            fail("Should have thrown ANV on null parameter.");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // no resubmit parameter
        HarvestStatus.processRequest(new TestPageContext(servletRequest), I18N);
        assertEquals(origJobs, jobDAO.getCountJobs(), "Should not have generated any new jobs");

        // non-integer resubmit parameter
        Map<String, String[]> parms = new HashMap<String, String[]>();
        parms.put(Constants.JOB_RESUBMIT_PARAM, new String[]{"x"});
        servletRequest.setParameterMap(parms);
        try {
            HarvestStatus.processRequest(new TestPageContext(servletRequest), I18N);
            fail("Should have forwarded me to an error page on non integer.");
        } catch (ForwardedToErrorPage e) {
            // Expected
        }
        assertEquals(origJobs, jobDAO.getCountJobs(), "Should not have generated any new jobs");

        // unknown resubmit parameter
        parms.put(Constants.JOB_RESUBMIT_PARAM, new String[]{"999999"});
        try {
            HarvestStatus.processRequest(new TestPageContext(servletRequest), I18N);
            fail("Should have forwarded me to an error page on unknown job.");
        } catch (ForwardedToErrorPage e) {
            // Expected
        }
        assertEquals(origJobs, jobDAO.getCountJobs(), "Should not have generated any new jobs");

        // correct parameter, check resubmit
        JobDAOTester.changeStatus(job.getJobID(), JobStatus.FAILED);
        parms.put(Constants.JOB_RESUBMIT_PARAM, new String[]{"1"});
        HarvestStatus.processRequest(new TestPageContext(servletRequest), I18N);
        assertEquals(origJobs + 1, jobDAO.getCountJobs(), "Should have generated one new job");
        assertEquals(JobStatus.RESUBMITTED, jobDAO.read(1L).getStatus(), "Old job should have status resubmitted");
        assertEquals(JobStatus.NEW, jobDAO.read(2L).getStatus(), "New job should have status new");

    }

    @Test
    public void testGetjobStatusList() throws Exception {

        Map<String, String[]> params = new HashMap<String, String[]>();
        params.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(), new String[]{"ASC"});
        List<JobStatusInfo> list = HarvestStatus.getjobStatusList(getTestQuery(params)).getJobStatusInfo();
        assertEquals(0, list.size(), "Number of jobs should be 0");

        Set<Integer> testStatuscodeSet = new HashSet<Integer>();
        testStatuscodeSet.add(0);

        try {
            params.clear();
            params.put(HarvestStatusQuery.UI_FIELD.JOB_STATUS.name(), new String[]{"bogus"});
            HarvestStatus.getjobStatusList(getTestQuery(params)).getJobStatusInfo();
            fail("Should have forwarded me to ArgumentNotValid for wrong job status.");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        try {
            params.clear();
            params.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(), new String[]{"XX"});
            HarvestStatus.getjobStatusList(getTestQuery(params)).getJobStatusInfo();
            fail("Should have forwarded me to ArgumentNotValid for unknown sort order.");
        } catch (ArgumentNotValid e) {
            // Expected
        }
        // Test non failing result
        // add default job to test-database
        Job job = JobDAOTester.createDefaultJobInDB(0); // added job with harvestid=TestInfo.HARVESTID (5678L);
        //System.out.println(job);

        HarvestStatusQuery hsq = new HarvestStatusQuery(TestInfo.HARVESTID, 0);
        HarvestStatus hs = JobDAO.getInstance().getStatusInfo(hsq);
        List<JobStatusInfo> jobs = hs.getJobStatusInfo();
        assertTrue(job.getHarvestNum() == 0);
        assertTrue(job.getOrigHarvestDefinitionID() == TestInfo.HARVESTID);
        assertTrue(jobs.size() == 1, "Number of jobs matching harvest #" + TestInfo.HARVESTID + " should be 1, but was " + jobs.size());
    }

    @Test
    public void testGetSelectedSortOrder() throws Exception {
        TestServletRequest servletRequest = new TestServletRequest();

        HarvestStatusQuery query = new HarvestStatusQuery(servletRequest);

        // check default sorting, which from NAS 5.2 is Descending.
        assertFalse(query.isSortAscending(), "Expected other default sort order");

        // check error on faulty parameter
        Map<String, String[]> parms = new HashMap<String, String[]>();
        parms.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(), new String[]{"XX"});
        servletRequest.setParameterMap(parms);

        try {
            new HarvestStatusQuery(servletRequest);
            fail("Should have forwarded me to an error page on wrong order parameter.");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        // check set order parameter
        parms = new HashMap<String, String[]>();
        parms.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(),
                new String[]{HarvestStatusQuery.SORT_ORDER.ASC.name()});
        servletRequest.setParameterMap(parms);
        query = new HarvestStatusQuery(servletRequest);
        assertTrue(query.isSortAscending(), "Expected ascending sort order");
    }

    @Test
    public void testGetSelectedJobStatusCode() throws Exception {
        TestServletRequest servletRequest = new TestServletRequest();

        HarvestStatusQuery query = new HarvestStatusQuery(servletRequest);

        // check default
        JobStatus[] selectedStatuses = query.getSelectedJobStatuses();
        assertTrue(selectedStatuses.length == 0, "No statuscode (same as ALL) should have selected.");

        //assertTrue("Expected other default sort order", query.isSortAscending());

        // check error on faulty parameter
        Map<String, String[]> parms = new HashMap<String, String[]>();
        parms.put(HarvestStatusQuery.UI_FIELD.JOB_ID_ORDER.name(), new String[]{"XX"});
        servletRequest.setParameterMap(parms);

        // FIXME this says that it should forward to error page on wrong order parameters
        // But it does not!
        try {
            new HarvestStatusQuery(servletRequest);
            fail("Should have forwarded me to an error page on wrong order parameter.");
            // } catch (IllegalArgumentException e) {
            // //Expected
        } catch (ArgumentNotValid e) {
            // Expected
        }
        // check set order parameter
        parms = new HashMap<String, String[]>();
        parms.put(HarvestStatusQuery.UI_FIELD.JOB_STATUS.name(), new String[]{JobStatus.FAILED.name()});
        servletRequest.setParameterMap(parms);
        query = new HarvestStatusQuery(servletRequest);
        assertEquals(1, query.getSelectedJobStatuses().length, "Only one statuscode should have selected");
        assertEquals(JobStatus.FAILED.name(),
                query.getSelectedJobStatuses()[0].name(), "Expected failed job status for selection");

    }

}
