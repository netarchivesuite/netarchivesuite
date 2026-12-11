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
import dk.netarkivet.common.utils.DomainUtils;
import dk.netarkivet.common.utils.I18n;
import dk.netarkivet.harvester.datamodel.Domain;
import dk.netarkivet.harvester.datamodel.DomainConfiguration;
import dk.netarkivet.harvester.datamodel.DomainDAO;
import dk.netarkivet.harvester.datamodel.SeedList;
import dk.netarkivet.harvester.datamodel.extendedfield.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javax.servlet.jsp.PageContext;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for class DomainDefinition associated with JSP-page Definitions-edit-domain.jsp.
 */
@Tag("SlowTest")
public class DomainDefinitionTester extends HarvesterWebinterfaceTestCase {

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    /**
     * Test Extended Fields
     */
    @Test
    public void testExtendedFields() {
        ExtendedFieldDAO extDAO = ExtendedFieldDBDAO.getInstance();
        // id 1
        ExtendedField extField = new ExtendedField(null, (long) ExtendedFieldTypes.DOMAIN, "Test", "12345", 1, true, 1,
                "defaultvalue", "", ExtendedFieldConstants.MAXLEN_EXTF_BOOLEAN);
        extDAO.create(extField);

        // id 2
        extField = new ExtendedField(null, (long) ExtendedFieldTypes.DOMAIN, "Boolean", "", 1, true, 1, "true", "",
                ExtendedFieldConstants.MAXLEN_EXTF_BOOLEAN);
        extDAO.create(extField);

        DomainDAO ddao = DomainDAO.getInstance();
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        TestServletRequest request = new TestServletRequest();
        parameterMap.put(Constants.CONFIG_NAME_PARAM, new String[]{"new_config"});
        parameterMap.put(Constants.ORDER_XML_NAME_PARAM, new String[]{"OneLevel-order"});
        parameterMap.put(Constants.SEEDLIST_LIST_PARAM, new String[]{"seeds", "defaultseeds"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{""});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{""});

        parameterMap.put(ExtendedFieldConstants.EXTF_PREFIX + "1", new String[]{"test"});
        parameterMap.put(ExtendedFieldConstants.EXTF_PREFIX + "2", new String[]{"true"});

        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainDefinition.processRequest(pageContext, I18N);

        Domain domain = ddao.read("netarkivet.dk");

        ExtendedFieldValue efv = domain.getExtendedFieldValue(Long.valueOf(1));
        assertEquals(efv.getContent(), "defaultvalue");

        efv = domain.getExtendedFieldValue(Long.valueOf(2));
        assertTrue(efv.getBooleanValue());
    }

    /**
     * Test that we can change the default configuration of a domain.
     */
    @Test
    public void testChangeDefaultConfiguration() {
        DomainDAO ddao = DomainDAO.getInstance();
        Domain domain = ddao.read("netarkivet.dk");
        long edition = domain.getEdition();
        String defaultConfig = domain.getDefaultConfiguration().getName();
        assertEquals("defaultconfig", defaultConfig, "Default configuration should be the default");
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        TestServletRequest request = new TestServletRequest();
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{edition + ""});
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{""});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainDefinition.processRequest(pageContext, I18N);
        defaultConfig = ddao.read("netarkivet.dk").getDefaultConfiguration().getName();
        assertEquals( "conf2", defaultConfig,"Default configuration should have been changed");
    }

    /**
     * Test that we can add a new domain configuration.
     */
    @Test
    public void testAddDomainConfiguration() {
        DomainDAO ddao = DomainDAO.getInstance();
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        TestServletRequest request = new TestServletRequest();
        parameterMap.put("configName", new String[]{"new_config"});
        parameterMap.put("order_xml", new String[]{"OneLevel-order"});
        parameterMap.put("seedListList", new String[]{"seeds", "defaultseeds"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{""});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainConfigurationDefinition.processRequest(pageContext, I18N);
        //
        // Check that the new configuration is created with all the right properties
        //
        DomainConfiguration newConf = ddao.read("netarkivet.dk").getConfiguration("new_config");
        assertEquals("new_config", newConf.getName(), "Name of configuration should be new_config");
        assertEquals("OneLevel-order", newConf.getOrderXmlName(), "Order template should be one-level");
        assertEquals(60, newConf.getMaxRequestRate(), "Load should be 60");
        assertEquals(-1, newConf.getMaxObjects(), "Max objects should be -1");
        Iterator<SeedList> slIt = newConf.getSeedLists();
        // Iterator should return exactly two seedlists with names "seeds" and "defaultseeds"
        int slCount = 0;
        while (slIt.hasNext()) {
            String slName = slIt.next().getName();
            assertTrue(slName.equals("defaultseeds") || slName.equals("seeds"),
                    "Seedlist should be in given list, not " + slName);
            slCount++;
        }
        assertEquals(2, slCount, "Should be exactly two seedlists");
    }

    /**
     * Test that we can change properties of a configuration.
     */
    @Test
    public void testUpdateConfiguration() {
        DomainDAO ddao = DomainDAO.getInstance();
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        TestServletRequest request = new TestServletRequest();
        DomainConfiguration conf = ddao.read("netarkivet.dk").getConfiguration("conf2");
        parameterMap.put("configName", new String[]{conf.getName()});
        parameterMap.put("order_xml", new String[]{conf.getOrderXmlName()});
        parameterMap.put("maxRate", new String[]{"20"});
        parameterMap.put("maxObjects", new String[]{"10"});
        parameterMap.put("seedListList", new String[]{"seeds"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainConfigurationDefinition.processRequest(pageContext, I18N);
        //
        // and check that values have been updated
        //
        DomainConfiguration newConf = ddao.read("netarkivet.dk").getConfiguration("conf2");
        assertEquals("conf2", newConf.getName(), "Name of configuration should be conf2");
        assertEquals("FullSite-order", newConf.getOrderXmlName(), "Order template should be FullSite");
        assertEquals(20, newConf.getMaxRequestRate(), "Load should be 20");
        assertEquals(10, newConf.getMaxObjects(), "Max objects should be 10");
        Iterator<SeedList> slIt = newConf.getSeedLists();
        // Iterator should return exactly one seedlists with names "seeds"
        int slCount = 0;
        while (slIt.hasNext()) {
            String slName = slIt.next().getName();
            assertEquals("seeds", slName, "Seedlist should be in given list, not " + slName);
            slCount++;
        }
        assertEquals(1, slCount, "Should be exactly one seedlist");
    }

    /**
     * Test that we can update the seeds associated with a given domain.
     */
    @Test
    public void testUpdateUrlList() {
        DomainDAO ddao = DomainDAO.getInstance();
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        TestServletRequest request = new TestServletRequest();
        parameterMap.put(Constants.SEEDLIST_NAME_PARAM, new String[]{"seeds"});
        parameterMap.put(Constants.SEED_LIST_PARAMETER, new String[]{"www.netarkivet.dk\nwww.netarchive.dk"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainSeedsDefinition.processRequest(pageContext, I18N);
        //
        // and check that values have been updated
        //
        SeedList sl = ddao.read("netarkivet.dk").getSeedList("seeds");
        List<String> seedList = sl.getSeeds();
        assertTrue(seedList.contains("www.netarkivet.dk"), "Seedlist should contain www.netarkivet.dk");
        assertTrue(seedList.contains("www.netarchive.dk"), "Seedlist should contain www.netarchive.dk");
        assertEquals(2, seedList.size(), "Seedlist should have two elements");
    }

    /**
     * Test that we can update the crawlertraps associated with a domain.
     */
    @Test
    public void testSetCrawlertraps() {
        DomainDAO ddao = DomainDAO.getInstance();
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        TestServletRequest request = new TestServletRequest();
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{".*/cgi-bin/.*\n.*/ignore/.*"});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{""});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainDefinition.processRequest(pageContext, I18N);
        //
        // and check that values have been updated
        //
        List<String> traps = ddao.read("netarkivet.dk").getCrawlerTraps();
        assertTrue(traps.contains(".*/cgi-bin/.*"), "Did not find " + ".*/cgi-bin/.*");
        assertTrue(traps.contains(".*/ignore/.*"), "Did not find " + ".*/ignore/.*");
    }

    /**
     * Test for impl. Traffic Reduction Task 4.1.2 - Add alias definition input to interfaces.
     */
    @Test
    public void testSetAlias() {
        DomainDAO ddao = DomainDAO.getInstance();
        String testAlias = "kb.dk";
        if (DomainUtils.isValidDomainName(testAlias) && !ddao.exists(testAlias)) {
            Domain dd = Domain.getDefaultDomain(testAlias);
            ddao.create(dd);
        }
        Map<String, String[]> parameterMap = new HashMap<String, String[]>();
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{"kb.dk"});
        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{1l + ""});
        TestServletRequest request = new TestServletRequest();
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{""});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        request.setParameterMap(parameterMap);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new TestPageContext(request);
        DomainDefinition.processRequest(pageContext, I18N);
        assertEquals("kb.dk", ddao.read("netarkivet.dk").getAliasInfo()
                .getAliasOf(), "Netarkivet should be an alias of kb.dk now");
        parameterMap.put(Constants.ALIAS_PARAM, new String[]{""}); // This means that the domain is no longer an alias.
        parameterMap.put(Constants.UPDATE_PARAM, new String[]{"1"});
        parameterMap.put(Constants.DOMAIN_PARAM, new String[]{"netarkivet.dk"});

        parameterMap.put(Constants.DEFAULT_PARAM, new String[]{"conf2"});
        parameterMap.put(Constants.EDITION_PARAM, new String[]{2l + ""});
        parameterMap.put(Constants.CRAWLERTRAPS_PARAM, new String[]{""});
        parameterMap.put(Constants.COMMENTS_PARAM, new String[]{""});
        request = new TestServletRequest();
        request.setParameterMap(parameterMap);
        DomainDefinition.processRequest(pageContext, I18N);
        assertEquals(null, ddao.read("netarkivet.dk").getAliasInfo(), "Netarkivet should no longer be an alias");
    }

    /**
     * Test the makeDomainLink() method.
     */
    @Test
    public void testMakeDomainLink() {
        String domainName = "foo.dk";
        assertEquals("<a href=\"/HarvestDefinition/Definitions-edit-domain.jsp?name="
                + domainName + "\">" + domainName + "</a>", DomainDefinition.makeDomainLink(domainName), "Should have full HTML link");

        try {
            DomainDefinition.makeDomainLink((String) null);
            fail("Should die on null domain Name");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    /**
     * Tests for https://sbforge.org/jira/browse/NAS-2790
     */
    @Test
    public void test_NAS2790() {
        DomainDAO ddao = DomainDAO.getInstance();
        boolean exists;
        String[] domainsList;
        String domains;

        domains = "test.com";
        domainsList = domains.split("\\s+");
        DomainDefinition.createDomains(domainsList);
        exists = ddao.exists("test.com");
        assertTrue(exists);

        domains = "test.com test.com";
        domainsList = domains.split("\\s+");
        DomainDefinition.createDomains(domainsList);
        exists = ddao.exists("test.com");
        assertTrue(exists);

        domains = "test2.com test2.com";
        domainsList = domains.split("\\s+");
        DomainDefinition.createDomains(domainsList);
        exists = ddao.exists("test2.com");
        assertTrue(exists);
    }
}
