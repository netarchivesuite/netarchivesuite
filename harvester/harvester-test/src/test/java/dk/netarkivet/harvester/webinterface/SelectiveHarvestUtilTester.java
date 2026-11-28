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

import dk.netarkivet.common.utils.I18n;
import dk.netarkivet.common.utils.IteratorUtils;
import dk.netarkivet.harvester.datamodel.DataModelTestCase;
import dk.netarkivet.harvester.datamodel.DomainConfiguration;
import dk.netarkivet.harvester.datamodel.HarvestDefinitionDAO;
import dk.netarkivet.harvester.datamodel.PartialHarvest;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.ReflectUtils;

import javax.servlet.ServletRequest;
import javax.servlet.jsp.PageContext;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@SuppressWarnings({"unchecked", "rawtypes"})
public class SelectiveHarvestUtilTester extends DataModelTestCase {

    /**
     * Verify that the correct domain configurations are created. This test handles the normal usage.
     * <p>
     * DISABLED 20140528 as it fails intermittently /tra FIXME: https://sbforge.org/jira/browse/NAS-2320
     */
    public void DISABLED_20140528_testgetDomainConfigurations() throws NoSuchMethodException, IllegalAccessException,
            InvocationTargetException {
        // Construct map corresponding to
        // netarkivet.dk -> Engelsk_netarkiv_et_niveau
        // statsbiblioteket.dk -> fuld_dybde
        Map<String, String[]> confs = new HashMap<String, String[]>();
        String[] val = new String[1];
        val[0] = "Engelsk_netarkiv_et_niveau";
        confs.put(Constants.DOMAIN_IDENTIFIER + "netarkivet.dk", val);

        val = new String[1];
        val[0] = "fuld_dybde";
        confs.put(Constants.DOMAIN_IDENTIFIER + "statsbiblioteket.dk", val);

        // verify correct configurations are created
        Method getDomainConfigurations = ReflectUtils.getPrivateMethod(SelectiveHarvestUtil.class,
                "getDomainConfigurations", Map.class);
        List<DomainConfiguration> dc = (List<DomainConfiguration>) getDomainConfigurations.invoke(null, confs);
        assertEquals(2, dc.size(), "2 configurations expected");

        DomainConfiguration d1 = dc.get(0);
        DomainConfiguration d2 = dc.get(1);

        assertEquals("Netarkiv - engelsk forventet", "Engelsk_netarkiv_et_niveau", d1.getName());
        assertEquals("statsbiblioteket - fuld_dybde forventet", "fuld_dybde", d2.getName());
    }

    /**
     * Tests the private static method SelectiveHarvest.addDomainsToConfigurations. This verifies that the correct
     * domain configurations are added This test handles the normal usage
     */
    public void testaddDomainConfigurations() throws NoSuchMethodException, IllegalAccessException,
            InvocationTargetException {

        // Create empty list and add one configuration
        List<DomainConfiguration> dc = new ArrayList<DomainConfiguration>();
        List<String> unknowns = new ArrayList<String>();
        List<String> illegals = new ArrayList<String>();
        Method addDomainsToConfigurations = ReflectUtils.getPrivateMethod(SelectiveHarvestUtil.class,
                "addDomainsToConfigurations", List.class, String.class, List.class, List.class);
        addDomainsToConfigurations.invoke(null, dc, "netarkivet.dk\nstatsbiblioteket.dk", unknowns, illegals);

        assertEquals(2, dc.size(), "2 configurations expected");
        assertEquals(0, unknowns.size(), "No unknown domains expected");
        assertEquals(0, illegals.size(), "No illegal domains expected");

        DomainConfiguration d1 = dc.get(0);
        DomainConfiguration d2 = dc.get(1);

        assertEquals("Dansk_netarkiv_fuld_dybde", d1.getName(), "Netarkiv - engelsk forventet");
        assertEquals("fuld_dybde", d2.getName(), "Statsbiblioteket - fuld_dybde forventet");
    }

    /**
     * Verify that Unknown domain names are reported
     */
    public void testaddInvalidDomainConfigurations() throws NoSuchMethodException, IllegalAccessException,
            InvocationTargetException {

        // Create empty list and add two valid and two invalid domains
        List<DomainConfiguration> dc = new ArrayList<DomainConfiguration>();
        List<String> unknowns = new ArrayList<String>();
        List<String> illegals = new ArrayList<String>();
        Method addDomainsToConfigurations = ReflectUtils.getPrivateMethod(SelectiveHarvestUtil.class,
                "addDomainsToConfigurations", List.class, String.class, List.class, List.class);
        addDomainsToConfigurations.invoke(null, dc,
                "netarkivet.dk\nunknowun1.dk\nstatsbiblioteket.dk\nunknown2.dj\nklaf-foo", unknowns, illegals);
        assertEquals(2, dc.size(), "2 configurations expected");
        CollectionAsserts.assertListEquals("Expected two unknown domains", unknowns, "unknowun1.dk", "unknown2.dj");
        CollectionAsserts.assertListEquals("Expected one illegal domain", illegals, "klaf-foo");
    }

    /**
     * Test the normal update scenario where the definition does not already exist.
     */
    public void testUpdateNew() {
        final Map<String, String[]> confs = new HashMap<String, String[]>();
        confs.put(Constants.UPDATE_PARAM, new String[]{"1"});
        confs.put(Constants.CREATENEW_PARAM, new String[]{"1"});
        confs.put(Constants.HARVEST_PARAM, new String[]{"web-test1"});
        confs.put(Constants.COMMENTS_PARAM, new String[]{"kommentar"});
        confs.put(Constants.SCHEDULE_PARAM, new String[]{"Hver hele time"});
        confs.put(Constants.DOMAINLIST_PARAM, new String[]{"netarkivet.dk"});
        confs.put(Constants.AUDIENCE_PARAM, new String[]{"unittesters"});

        List<String> unknownDomains = new ArrayList<String>();
        List<String> illegalDomains = new ArrayList<String>();
        ServletRequest confRequest = dummyRequest(confs);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new HarvesterWebinterfaceTestCase.TestPageContext(confRequest);
        SelectiveHarvestUtil.processRequest(pageContext, I18N, unknownDomains, illegalDomains);
        PartialHarvest hdd = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition("web-test1");
        assertNotNull(hdd, "New HD should exist");
        assertEquals("kommentar", hdd.getComments(), "Check af felter");
        assertEquals("web-test1", hdd.getName(), "Check af felter");
        assertEquals("Hver hele time", hdd.getSchedule().getName(), "Check af felter");
        assertEquals(0, unknownDomains.size(), "Alle domainer er kendte");
        assertEquals(0, illegalDomains.size(), "Alle domainer er gyldige");
        Iterator<DomainConfiguration> itt = hdd.getDomainConfigurations();
        assertEquals("Dansk_netarkiv_fuld_dybde", itt.next().getName(), "Forventet default configuration");
        assertFalse(itt.hasNext(), "Forventet eksakt en konfiguration");

    }

    /**
     * Unit-test for Test the update scenario where we do not add any new domains. not already exist.
     */
    public void testUpdateNoadd() {
        final Map<String, String[]> confs = new HashMap<String, String[]>();
        confs.put(Constants.UPDATE_PARAM, new String[]{"1"});
        confs.put(Constants.HARVEST_PARAM, new String[]{"Testhøstning"});
        confs.put(Constants.COMMENTS_PARAM, new String[]{"kommentar"});
        confs.put(Constants.SCHEDULE_PARAM, new String[]{"Hver hele time"});
        confs.put(Constants.DOMAINLIST_PARAM, new String[]{""});
        confs.put(Constants.EDITION_PARAM, new String[]{"1"});
        confs.put(Constants.DOMAIN_IDENTIFIER + "netarkivet.dk", new String[]{"Dansk_netarkiv_fuld_dybde"});
        confs.put(Constants.AUDIENCE_PARAM, new String[]{"unittesters"});

        List<String> unknownDomains = new ArrayList<String>();
        List<String> illegalDomains = new ArrayList<String>();
        ServletRequest confRequest = dummyRequest(confs);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new HarvesterWebinterfaceTestCase.TestPageContext(confRequest);
        SelectiveHarvestUtil.processRequest(pageContext, I18N, unknownDomains, illegalDomains);
        PartialHarvest hdd = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition("Testhøstning");
        assertEquals("kommentar", hdd.getComments(), "Check af felter");
        assertEquals("Testhøstning", hdd.getName(), "Check af felter");
        assertEquals("Hver hele time", hdd.getSchedule().getName(), "Check af felter");
        assertEquals(0, unknownDomains.size(), "Alle domainer er kendte");
        assertEquals(0, illegalDomains.size(), "Alle domainer er gyldige");
        Iterator<DomainConfiguration> itt = hdd.getDomainConfigurations();
        assertEquals("Dansk_netarkiv_fuld_dybde", itt.next().getName(), "Forventet default configuration");
        assertFalse(itt.hasNext(), "Forventet eksakt en konfiguration");

    }

    /**
     * Test the normal update scenario where the definition does already exist.
     */
    public void testUpdateExists() {

        // To an existing partialharvestden named "Testhøstning"
        // a new konfiguration is added, and the configurationen
        // for the existing domain (netarkivet.dk) is modified,
        // and the schedule changed

        Map<String, String[]> confs = new HashMap<String, String[]>();
        confs.put(Constants.UPDATE_PARAM, new String[]{"1"});
        confs.put(Constants.HARVEST_PARAM, new String[]{"Testhøstning"});
        confs.put(Constants.COMMENTS_PARAM, new String[]{"kommentar"});
        confs.put(Constants.SCHEDULE_PARAM, new String[]{"Hver hele time"});
        confs.put(Constants.DOMAINLIST_PARAM, new String[]{"statsbiblioteket.dk"});
        confs.put(Constants.EDITION_PARAM, new String[]{"1"});
        confs.put(Constants.DOMAIN_IDENTIFIER + "netarkivet.dk", new String[]{"Engelsk_netarkiv_et_niveau"});
        confs.put(Constants.AUDIENCE_PARAM, new String[]{"unittesters"});

        List<String> unknownDomains = new ArrayList<String>();
        List<String> illegalDomains = new ArrayList<String>();

        ServletRequest confRequest = dummyRequest(confs);
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new HarvesterWebinterfaceTestCase.TestPageContext(confRequest);
        SelectiveHarvestUtil.processRequest(pageContext, I18N, unknownDomains, illegalDomains);
        PartialHarvest hdd = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition("Testhøstning");
        assertEquals("kommentar", hdd.getComments(), "Check fields");
        assertEquals("Testhøstning", hdd.getName(), "Check fields");
        assertEquals("Hver hele time", hdd.getSchedule().getName(), "Check fields");
        assertEquals(0, unknownDomains.size(), "There should be no unknown domains");
        assertEquals(0, illegalDomains.size(), "There should be no illegal domains");

        Map<String, DomainConfiguration> dcMap = new HashMap<String, DomainConfiguration>();
        List<DomainConfiguration> dcs = IteratorUtils.toList(hdd.getDomainConfigurations());
        List<String> nameList = new ArrayList<String>();

        for (DomainConfiguration dc : dcs) {
            nameList.add(dc.getName());
            dcMap.put(dc.getName(), dc);
        }
        Collections.sort(nameList);
        assertEquals(2, nameList.size(), "Should be precisely 2 configurations, but there are " + nameList.size());
        assertEquals("Engelsk_netarkiv_et_niveau", nameList.get(0), "New configuration expected");
        assertEquals("fuld_dybde", nameList.get(1), "New default configuration expected");
    }

    public void testSetNewDate() {

        // Make parameters for an update to existing templates.
        // Be sure to include next date field.
        Map<String, String[]> confs = new HashMap<String, String[]>();
        confs.put(Constants.UPDATE_PARAM, new String[]{"1"});
        confs.put(Constants.HARVEST_PARAM, new String[]{"Testhøstning"});
        confs.put(Constants.COMMENTS_PARAM, new String[]{"kommentar"});
        confs.put(Constants.SCHEDULE_PARAM, new String[]{"Hver hele time"});
        confs.put(Constants.EDITION_PARAM, new String[]{"1"});
        confs.put(Constants.DOMAINLIST_PARAM, new String[]{""});
        confs.put(Constants.DOMAIN_IDENTIFIER + "netarkivet.dk", new String[]{"Engelsk_netarkiv_et_niveau"});
        confs.put(Constants.AUDIENCE_PARAM, new String[]{"unittesters"});

        confs.put(Constants.NEXTDATE_PARAM, new String[]{"7/10 2007 12:00"});
        ServletRequest confRequest = dummyRequest(confs);

        // Do the call
        List<String> unknownDomains = new ArrayList<String>();
        List<String> illegalDomains = new ArrayList<String>();
        I18n I18N = new I18n(dk.netarkivet.harvester.Constants.TRANSLATIONS_BUNDLE);
        PageContext pageContext = new HarvesterWebinterfaceTestCase.TestPageContext(confRequest);
        SelectiveHarvestUtil.processRequest(pageContext, I18N, unknownDomains, illegalDomains);

        // Check result
        PartialHarvest hdd = (PartialHarvest) HarvestDefinitionDAO.getInstance().getHarvestDefinition("Testhøstning");
        assertEquals("kommentar", hdd.getComments(), "Check fields");
        assertEquals("Testhøstning", hdd.getName(), "Check fields");
        assertEquals("Hver hele time", hdd.getSchedule().getName(), "Check fields");
        assertEquals(0, unknownDomains.size(), "All domains should be known");
        assertEquals(0, illegalDomains.size(), "All domains should be legal");

        Map<String, DomainConfiguration> dcMap = new HashMap<String, DomainConfiguration>();
        List<String> nameList = new ArrayList<String>();
        Iterator<DomainConfiguration> itt = hdd.getDomainConfigurations();
        while (itt.hasNext()) {
            DomainConfiguration dc = itt.next();
            nameList.add(dc.getName());
            dcMap.put(dc.getName(), dc);
        }

        Collections.sort(nameList);
        assertEquals(1, nameList.size(), "Expected exactly one configuration, but there was " + nameList.size());
        assertEquals("Engelsk_netarkiv_et_niveau", nameList.get(0), "Expected original configuration");

        // This checks next date to be correct
        assertEquals(
                new GregorianCalendar(2007, Calendar.OCTOBER, 7, 12, 00, 00).getTime(), hdd.getNextDate(), "Should have the new next-date");
    }

    private ServletRequest dummyRequest(final Map<String, String[]> confs) {
        return mock(ServletRequest.class);
    }
}
