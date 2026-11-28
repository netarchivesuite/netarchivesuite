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

import dk.netarkivet.harvester.harvesting.monitor.StartedJobInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Set;

@SuppressWarnings({"unused"})
public class RunningJobsInfoDAOTester extends DataModelTestCase {

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    @Tag("SlowTest")
    @Test
    public void testGetInstance() {
        StartedJobInfo sji = new StartedJobInfo("harvest", 42L);
        RunningJobsInfoDAO dao = RunningJobsInfoDAO.getInstance();
        String[] types = dao.getFrontierReportFilterTypes();
        dao.deleteFrontierReports(42L);
        Set<Long> records = dao.getHistoryRecordIds();
        dao.getMostRecentByHarvestName();
        dao.store(sji);
        dao.getFullJobHistory(42l);
        dao.getMostRecentByJobId(42L);
        dao.removeInfoForJob(42L);
        // jobDAO.storeFrontierReport(filterId, report);
    }
}
