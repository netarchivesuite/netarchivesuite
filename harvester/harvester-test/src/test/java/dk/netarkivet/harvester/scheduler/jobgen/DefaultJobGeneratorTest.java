package dk.netarkivet.harvester.scheduler.jobgen;

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.harvester.datamodel.*;
import dk.netarkivet.harvester.datamodel.eav.EAV;
import dk.netarkivet.harvester.test.utils.OrderXmlBuilder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DefaultJobGeneratorTest extends AbstractJobGeneratorTest {
    private static final HarvestChannel FOCUSED_CHANNEL = new HarvestChannel("FOCUSED", false, true, "");
    private static final HarvestChannel SNAPSHOT_CHANNEL = new HarvestChannel("SNAPSHOT", true, true, "");

    public static DomainConfiguration getDomainConfiguration(String name, Long maxBytes, int maxHops,
                                                             boolean obeyRobots, boolean extractJS) {
        DomainConfiguration dc1 = DomainConfigurationTest.createDefaultDomainConfiguration(name);
        dc1.setMaxBytes(maxBytes);
        dc1.setAttributesAndTypes(DomainConfigurationTest.getAttributes(maxHops, obeyRobots, extractJS));
        return dc1;
    }

    @Override
    protected AbstractJobGenerator createJobGenerator() {
        return new DefaultJobGenerator();
    }

    /**
     * Test if a configuration is checked with respect to expected number of objects, and that the domain the domain in
     * this configuration is not already in job.
     */
    @Test
    public void testCanAcceptByteLimit() {
        DomainConfiguration domainConfiguration = DomainConfigurationTest.createDefaultDomainConfiguration();
        DomainConfiguration anotherConfig = DomainConfigurationTest.createDefaultDomainConfiguration("nondefault.org");
        Job job = JobTest.createDefaultJob();
        DefaultJobGenerator jobGen = new DefaultJobGenerator();
        assertFalse(jobGen.canAccept(job, domainConfiguration, null),
                "Job should not accept configuration associated with domain " +
                        domainConfiguration.getDomainName());

        // Test with a config associated with another domain:
        assertTrue(jobGen.canAccept(job, anotherConfig, null),
                "Job should accept configuration associated with domain " + anotherConfig.getDomainName());

        // Test split according to byte limits

        // Make a job with limit of 2000000 defined by harvest definition
        domainConfiguration.setMaxBytes(5000000);
        HeritrixTemplate ht = new H1HeritrixTemplate(OrderXmlBuilder.createDefault().getDoc());

        job = new Job(TestInfo.HARVESTID, domainConfiguration, ht, FOCUSED_CHANNEL, -1L, 2000000, Constants.DEFAULT_MAX_JOB_RUNNING_TIME, 0);

        anotherConfig.setMaxBytes(2000000);
        assertTrue(jobGen.canAccept(job, anotherConfig, null), "Should accept config with same limit");

        anotherConfig.setMaxBytes(1000000);
        assertFalse(jobGen.canAccept(job, anotherConfig, null), "Should NOT accept config with lower limit");

        anotherConfig.setMaxBytes(3000000);
        assertTrue(jobGen.canAccept(job, anotherConfig, null), "Should accept config with higher limit");

        // Make a job with limit of 2000000 defined by harvest definition
        domainConfiguration.setMaxBytes(2000000);
        job = new Job(TestInfo.HARVESTID, domainConfiguration, ht,
                SNAPSHOT_CHANNEL, -1L, 5000000, Constants.DEFAULT_MAX_JOB_RUNNING_TIME, 0);

        anotherConfig.setMaxBytes(2000000);
        assertTrue(jobGen.canAccept(job, anotherConfig, null), "Should accept config with same limit");

        anotherConfig.setMaxBytes(1000000);
        assertFalse(jobGen.canAccept(job, anotherConfig, null), "Should NOT accept config with lower limit");

        anotherConfig.setMaxBytes(3000000);
        assertFalse(jobGen.canAccept(job, anotherConfig, null), "Should NOT accept config with higher limit");

        // TODO: Should also be tested that expected size associated with this configuration
        // is with limits (minCountObjects, maxCountObjects). This should be a separate
        // test case and should have been done in Iteration 4.
    }

    @Test
    public void testCanAcceptNullConfiguration() {
        Job job = JobTest.createDefaultJob();

        assertThrows(ArgumentNotValid.class,
                () -> createJobGenerator().canAccept(job, null, null));
    }

    @Test
    public void testDefaultAttributes() {
        DomainConfiguration dc1 = DomainConfigurationTest.createDefaultDomainConfiguration("1.dk");
        DomainConfiguration dc2 = DomainConfigurationTest.createDefaultDomainConfiguration("2.dk");
        dc1.setAttributesAndTypes(DomainConfigurationTest.getAttributes(20, false, true));
        dc2.setAttributesAndTypes(new ArrayList<EAV.AttributeAndType>());
        assertEquals(0, EAV.compare(dc1.getAttributesAndTypes(), dc2.getAttributesAndTypes()));
    }

    @Test
    public void testSorting() {
        List<DomainConfiguration> dcs = new ArrayList<>();
        dcs.add(getDomainConfiguration("1.dk", 4000000L, 10, false, true));
        dcs.add(getDomainConfiguration("2.dk", 2000000L, 20, false, true));
        dcs.add(getDomainConfiguration("3.dk", 4000000L, 10, false, true));
        dcs.add(getDomainConfiguration("4.dk", 2000000L, 20, false, false));
        dcs.add(getDomainConfiguration("5.dk", 2000000L, 20, false, true));
        DomainConfiguration dc6 = DomainConfigurationTest.createDefaultDomainConfiguration("6.dk");
        dc6.setMaxBytes(2000000L);
        dcs.add(dc6); //default domain, should get values (20, false, true)
        Comparator<DomainConfiguration> comparator = new DefaultJobGenerator.CompareConfigsDesc(-1, 10000000L);
        Collections.sort(dcs, comparator);
        List<String> sortedNames = new ArrayList<>();
        for (DomainConfiguration dc : dcs) {
            sortedNames.add(dc.getDomainName());
        }
        List<String> expected1 = new ArrayList<>();
        expected1.add("2.dk");
        expected1.add("5.dk");
        expected1.add("6.dk");
        assertFalse(Collections.indexOfSubList(sortedNames, expected1) == -1);
        List<String> expected2 = new ArrayList<>();
        expected2.add("1.dk");
        expected2.add("3.dk");
        assertFalse(Collections.indexOfSubList(sortedNames, expected2) == -1);
    }

}
