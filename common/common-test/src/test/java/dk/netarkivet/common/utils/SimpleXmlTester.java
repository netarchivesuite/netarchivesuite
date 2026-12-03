/*
 * #%L
 * Netarchivesuite - common - test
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
package dk.netarkivet.common.utils;

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.TestFileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class SimpleXml.
 */

public class SimpleXmlTester {
    @BeforeEach
    public void setUp() {
        try {
            if (!dk.netarkivet.common.utils.TestInfo.TEMPDIR.exists()) {
                TestInfo.TEMPDIR.mkdir();
            }
            FileUtils.removeRecursively(TestInfo.TEMPDIR);
            TestFileUtils.copyDirectoryNonCVS(TestInfo.DATADIR, dk.netarkivet.common.utils.TestInfo.TEMPDIR);
        } catch (Exception e) {
            fail("Could not setup configuration");
        }
    }

    @AfterEach
    public void tearDown() {
        FileUtils.removeRecursively(TestInfo.TEMPDIR);
    }

    /**
     * Verify that it is possible to load a simple XML file author.
     */
    @Test
    public void testLoadAndSave() {
        SimpleXml xml = new SimpleXml(TestInfo.TESTXML);
        String value = xml.getString("dk.netarkivet.test.q");
        assertEquals( "what is the question", value,"Loaded value must exist");

        List<String> items = xml.getList("dk.netarkivet.test.list1");
        CollectionAsserts.assertListEquals("Must match stored items", items, "item1", "item2", "item3");

        xml.save(TestInfo.NEWXML);
        SimpleXml newxml = new SimpleXml(TestInfo.NEWXML);
        String newvalue = newxml.getString("dk.netarkivet.test.q");
        assertEquals( "what is the question", newvalue,"Reloaded value must exist");

        List<String> newitems = newxml.getList("dk.netarkivet.test.list1");
        CollectionAsserts.assertListEquals("Must match stored items", newitems, "item1", "item2", "item3");

        List<String> answers = xml.getList("dk.netarkivet.answer");
        CollectionAsserts.assertListEquals("Must have both answers", answers, "42", "43");
    }

    /**
     * Verify that it is possible to delete and set a key in a simple XML file.
     */
    @Test
    public void testDeleteAndSet() {
        SimpleXml xml = new SimpleXml(TestInfo.TESTXML);

        /** add a key and value */
        String value = "unknown";
        xml.add("dk.netarkivet.user", value);

        /** verify that the key exists */
        assertTrue(xml.hasKey("dk.netarkivet.user"), "Key must exist after adding");

        /** verify that the key and value exists */
        String retrievevalue = xml.getString("dk.netarkivet.user");
        assertEquals("unknown", retrievevalue, "Inserted key should be correct");
    }

    /**
     * Check loading of non xml file fails.
     */
    @Test
    public void testLoadNonXml() {
        try {
            new SimpleXml(TestInfo.INVALIDXML);
            fail("Loading invalid xml should throw exception");
        } catch (IOFailure e) {
            // Expected
        }

    }

    /**
     * Check loading of unknown file or null file.
     */
    @Test
    public void testLoadNonExistingFile() {
        try {
            new SimpleXml((File) null);
            fail("Loading null file should throw an exception");
        } catch (Exception e) {
            // ok
        }

        try {
            new SimpleXml(new File("./tests/dk/netarkivet/utils/data/invalid.xml"));
            fail("Loading unknown file should throw an exception");
        } catch (Exception e) {
            // ok
        }
    }

    @Test
    public void testAdd() {
        SimpleXml simpleXml = new SimpleXml(TestInfo.SETTINGS_FILE);
        String key = "settings.test.key";
        String value = "a value";
        assertFalse(simpleXml.hasKey(key), "Key should not exist before adding");
        try {
            simpleXml.add(null, value);
            fail("Should die on null key");
        } catch (ArgumentNotValid e) {
            // expected
        }
        try {
            simpleXml.add("", value);
            fail("Should die on empty key");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            simpleXml.add(key, (String[]) null);
            fail("Should die on null value");
        } catch (ArgumentNotValid e) {
            // expected
        }
        assertFalse(simpleXml.hasKey(key), "Key should not exist after errors");

        simpleXml.add(key, value);
        assertTrue(simpleXml.hasKey(key), "Key should exist after adding");
        assertEquals(value, simpleXml.getString(key), "Key's value should be the one set");

        String value2 = "another value";
        simpleXml.add(key, value2);
        simpleXml.add(key, value2);
        assertTrue(simpleXml.hasKey(key), "Key should exist after adding");
        assertEquals(value, simpleXml.getString(key), "Key's value should be the one set first");

        CollectionAsserts.assertListEquals("Should have values in order after second insert", simpleXml.getList(key),
                value, value2, value2);
    }

    @Test
    public void testUpdate() {
        SimpleXml simpleXml = new SimpleXml(TestInfo.SETTINGS_FILE);
        String key = "settings.test.reset";
        String value1 = "first value";
        simpleXml.add(key, value1);
        simpleXml.add(key, value1);

        String value2 = "second value";
        simpleXml.update(key, value2);
        CollectionAsserts.assertListEquals("Should have updated value only", simpleXml.getList(key), value2);

        try {
            simpleXml.update(key, (String[]) null);
            fail("Should die on null value");
        } catch (ArgumentNotValid e) {
            CollectionAsserts.assertListEquals("Should still have old value", simpleXml.getList(key), value2);
        }

        try {
            simpleXml.update(key, value1, null);
            fail("Should die on null value");
        } catch (ArgumentNotValid e) {
            CollectionAsserts.assertListEquals("Should still have old value", simpleXml.getList(key), value2);
        }

        simpleXml.update(key);
        assertFalse(simpleXml.hasKey(key), "Should not have key any more");
    }

    @Test
    public void testHasKey() {
        SimpleXml simpleXml = new SimpleXml(TestInfo.SETTINGS_FILE);
        assertTrue(simpleXml.hasKey("settings.common.tempDir"), "Should have known key");
        assertFalse(simpleXml.hasKey("an.unknown.key"), "Should not have unknown key");
        assertFalse(simpleXml.hasKey("settings.foo.bar"), "Should not have unknown key under root element");
        try {
            simpleXml.hasKey(null);
            fail("Should fail on null key");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            simpleXml.hasKey("");
            fail("Should fail on empty key");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    @Test
    public void testGetTree() {
        SimpleXml xml = new SimpleXml(TestInfo.TESTXML);
        StringTree<String> tree1 = xml.getTree("dk.netarkivet.test.q");
        assertNotNull(tree1, "Getting a tree should return non-null");
        assertEquals("what is the question", tree1.getValue(), "Single-leaf tree should just have contents");

        StringTree<String> tree2 = xml.getTree("dk.netarkivet.test");
        assertNotNull(tree2, "Getting a tree should return non-null");
        assertEquals("what is the question", tree2.getSubTree("q")
                .getValue(), "Complex tree should have simple sub-tree");
        CollectionAsserts.assertListEquals("Complex tree should have complex sub-tree",
                tree2.getLeafMultimap().get("list1"), "item1", "item2", "item3");

        try {
            xml.getTree("foo.bar");
            fail("Should get exception on non-existing path");
        } catch (UnknownID e) {
            // Expected
        }

        try {
            xml.getTree("dk.netarkivet");
            fail("Should get exception on ambiguous path");
        } catch (UnknownID e) {
            // Expected
        }
    }
}
