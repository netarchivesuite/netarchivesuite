package dk.netarkivet.harvester.scheduler.jobgen;

import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.harvester.HarvesterSettings;
import dk.netarkivet.harvester.datamodel.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

public abstract class AbstractJobGeneratorTest extends DataModelTestCase {


    @Test()
    public void testAddConfigurationMinCountObjects() {
        // Note: The configurations have these expectations:
        // 500, 1400, 2400, 4000
        DomainConfiguration dc1 = TestInfo.createConfig("kb.dk", "fuld_dybde", 112);
        DomainConfiguration dc2 = TestInfo.createConfig("netarkivet.dk", "fuld_dybde", 1112);
        DomainConfiguration dc3 = TestInfo.createConfig("statsbiblioteket.dk", "fuld_dybde", 2223);
        // System.out.println("generatorclass: " + Settings.get(HarvesterSettings.JOBGEN_CLASS));
        // This line is needed for this test to pass if this test is run as part of the whole suite
        // If the default JOBGEN_CLASS is changed, this will not work.
        dk.netarkivet.harvester.scheduler.jobgen.DefaultJobGenerator.reset();
        Settings.set(HarvesterSettings.JOBS_MAX_RELATIVE_SIZE_DIFFERENCE, "3");
        Settings.set(HarvesterSettings.JOBS_MIN_ABSOLUTE_SIZE_DIFFERENCE, "0");
        Job job = JobTest.createDefaultJob(dc1);
        // should be okay, relative size difference below 3
        job.addConfiguration(dc2);
        assertFalse(createJobGenerator().canAccept(job, dc3, null));
    }

    protected abstract AbstractJobGenerator createJobGenerator();
}
