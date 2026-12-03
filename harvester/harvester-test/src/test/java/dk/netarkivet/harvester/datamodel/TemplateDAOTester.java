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

import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.XmlUtils;
import dk.netarkivet.harvester.HarvesterSettings;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class TemplateDAO.
 */
public class TemplateDAOTester extends DataModelTestCase {
    /**
     * Reset the template DAO singleton. Only for use from tests!
     */
    public static void resetTemplateDAO() {
        TemplateDAO.resetSingleton();
    }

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
    public void testGetAll() throws Exception {
        TemplateDAO dao = TemplateDAO.getInstance();
        Iterator<String> i = dao.getAll();
        // File[] order_files = TestInfo.BASE_DIR_ORDER_XML_TEMPLATES.listFiles(FileUtils.getXmlFilesFilter());
        StringBuffer sb = new StringBuffer();
        String templateName = null;
        int total = 0;
        while (i.hasNext()) {
            templateName = i.next();
            sb.append(templateName + ",");
            total++;
        }
        assertEquals("FullSite-order,Max_20_2-order,OneLevel-order,default_orderxml,",
                sb.toString(), "More or less templates found ");
        HeritrixTemplate heritrixTemplate = dao.read(templateName);
        heritrixTemplate.setIsActive(!heritrixTemplate.isActive());
        dao.update(templateName, heritrixTemplate);
        assertEquals(1, getCount(dao, false), "Expect 1 inactive template now.");

        assertEquals(total - 1, getCount(dao, true), "Expect number of active templates to have decreased by 1.");
    }

    private int getCount(TemplateDAO dao, boolean isActive) {
        final Iterator<String> all = dao.getAll(isActive);
        int count = 0;
        while (all.hasNext()) {
            all.next();
            count++;
        }
        return count;
    }

    @Tag("SlowTest")
    @Test
    public void testGetAllWithArg() throws Exception {
        TemplateDAO dao = TemplateDAO.getInstance();
        Iterator<String> i = dao.getAll(true);
        // File[] order_files = TestInfo.BASE_DIR_ORDER_XML_TEMPLATES.listFiles(FileUtils.getXmlFilesFilter());
        StringBuffer sb = new StringBuffer();
        while (i.hasNext()) {
            String templateName = i.next();
            sb.append(templateName + ",");
        }
        assertEquals("FullSite-order,Max_20_2-order,OneLevel-order,default_orderxml,",
                sb.toString(), "More or less templates found ");
    }

    @Tag("SlowTest")
    @Test
    public void testCreate() throws DocumentException {
        TemplateDAO dao = TemplateDAO.getInstance();
        String defaultOrderXmlName = Settings.get(HarvesterSettings.DOMAIN_DEFAULT_ORDERXML);
        assertTrue(dao.exists(defaultOrderXmlName), "The default orderxml should exist");
        HeritrixTemplate doc = dao.read(defaultOrderXmlName);
        H1HeritrixTemplate docH1 = (H1HeritrixTemplate) doc;
        String doc1String = docH1.getTemplate().asXML();
        final String newOrderXmlName = "newTemplate";
        dao.create(newOrderXmlName, doc);
        assertTrue(dao.exists(newOrderXmlName), "The new orderxml should exist");
        HeritrixTemplate newDoc = dao.read(newOrderXmlName);
        H1HeritrixTemplate newDocH1 = (H1HeritrixTemplate) newDoc;
        assertEquals(doc1String,
                newDocH1.getTemplate().asXML(), "The XML for the new template should be the same");

        doc = dao.read(defaultOrderXmlName);
        File f = new File("tests/dk/netarkivet/harvester/datamodel/data/default_orderxml.xml");
        Document doc2 = XmlUtils.getXmlDoc(f);
        dao.update(defaultOrderXmlName, new H1HeritrixTemplate(doc2));
        // Check, that when you read again the DOMAIN_DEFAULT_ORDERXML
        // You get the same content as you saved to the DB.

        HeritrixTemplate doc3H = dao.read(defaultOrderXmlName);
        H1HeritrixTemplate doc3H1 = (H1HeritrixTemplate) doc3H;
        Document doc3 = doc3H1.getTemplate();

        doc2.normalize();
        doc3.normalize();
        assertEquals(doc2.asXML(), doc3.asXML(), "Text of doc2 and doc3 is equal");
    }

    @Tag("SlowTest")
    @Test
    public void testUpdate() throws Exception {
        TemplateDAO dao = TemplateDAO.getInstance();
        String defaultOrderXmlName = Settings.get(HarvesterSettings.DOMAIN_DEFAULT_ORDERXML);
        assertTrue(dao.exists(defaultOrderXmlName), "The default orderxml should exist");

        // FIXME H1 template test ONLY
        Document doc = ((H1HeritrixTemplate) dao.read(defaultOrderXmlName)).getTemplate();

        assertNull(doc.getRootElement().attribute("foo"), "Template should have no foo element");

        doc.getRootElement().addAttribute("foo", "bar");
        HeritrixTemplate temp = new H1HeritrixTemplate(doc);
        temp.setIsActive(false);
        dao.update(defaultOrderXmlName, temp);
        HeritrixTemplate readTemplate = dao.read(defaultOrderXmlName);
        Document doc2 = ((H1HeritrixTemplate) readTemplate).getTemplate();
        assertNotNull(doc2.getRootElement().attribute("foo"), "Template should now have foo element");
        assertEquals("bar", doc2.getRootElement().attribute("foo").getStringValue(), "Foo element should be bar");
        assertFalse(readTemplate.isActive(), "New version of template object should be inactive.");
    }

}
