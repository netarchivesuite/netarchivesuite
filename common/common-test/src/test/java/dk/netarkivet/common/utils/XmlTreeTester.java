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
import dk.netarkivet.common.exceptions.IllegalState;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import org.dom4j.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class XmlTree.
 */
public class XmlTreeTester {
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.DATADIR, TestInfo.TEMPDIR);

    @BeforeEach
    public void setUp() throws Exception {
        mtf.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        mtf.tearDown();
    }

    @Test
    public void testGetStringTree() {
        StringTree<String> tree1 = getTree();
        assertNotNull(tree1, "Should get non-null tree");
        // <dk>
        // <netarkivet>
        // <test>
        // <list1>item1</list1>
        // <list1>item2</list1>
        // <list1>item3</list1>
        // <q> what is the question </q>
        // </test> ...
        assertEquals("what is the question",
                tree1.getSubTree("dk").getSubTrees("netarkivet").get(0).getSubTree("test").getSubTree("q").getValue(), "Should have node from backing XML");

        try {
            XmlTree.getStringTree(null);
            fail("Should die on null argument");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

    @Test
    public void testGetSubTree() {
        StringTree<String> tree1 = getTree();

        tree1 = tree1.getSubTree("dk");
        assertNotNull(tree1, "Should have non-null direct subtree");
        tree1 = tree1.getSubTrees("netarkivet").get(1).getSubTree("answer");
        assertNotNull(tree1, "Should have non-null direct subtree");

        tree1 = getTree();
        // Test dotted paths
        assertNotNull(tree1.getSubTree("dk.heroes.hero"), "Should have non-null dotted subtree");
        // Test it can find the right way to the subtree
        assertNotNull(tree1.getSubTree("dk.netarkivet.test"), "Should have non-null dotted subtree");

        tree1 = tree1.getSubTree("dk");
        try {
            tree1.getSubTree("netarkivet");
            fail("Should die on multiple subtrees");
        } catch (IllegalState e) {
            // expected
        }
        try {
            tree1.getSubTree("netarkvet");
            fail("Should die on no subtrees");
        } catch (IllegalState e) {
            // expected
        }
    }

    @Test
    public void testGetValue() {
        StringTree<String> tree1 = getTree();
        tree1 = tree1.getSubTree("dk").getSubTrees("netarkivet").get(0).getSubTree("answer");
        assertEquals("42", tree1.getValue(), "Should have value in leaf node");

        tree1 = getTree();
        try {
            tree1.getValue();
            fail("Should throw IllegalState when getValue()ing a root");
        } catch (IllegalState e) {
            // expected
        }
        tree1 = tree1.getSubTree("dk");
        try {
            tree1.getValue();
            fail("Should throw IllegalState when getValue()ing a node");
        } catch (IllegalState e) {
            // expected
        }

        tree1 = getTree();
        try {
            tree1.getValue("dk");
            fail("Should die when the named node is the root");
        } catch (IllegalState e) {
            // Expected
        }

        // Test dotted paths
        assertEquals("Batman", tree1.getValue("dk.heroes.hero"), "Should get value in unique leaf node");

        try {
            tree1.getValue("dk.netarkivet.answer");
            fail("Should fail due to multiple subtrees");
        } catch (IllegalState e) {
            // Expected
        }

        try {
            tree1.getValue("dk.heroes");
            fail("Should fail due to non-leafness");
        } catch (IllegalState e) {
            // Expected
        }

        try {
            tree1.getValue("dk.heroes.bystander");
            fail("Should fail due to missing leaf");
        } catch (IllegalState e) {
            // Expected
        }

        tree1 = tree1.getSubTree("dk");

        tree1 = tree1.getSubTrees("netarkivet").get(0);
        assertEquals("42", tree1.getValue("answer"),"Should be possible to get value of subnode");
        try {
            tree1.getValue("test");
            fail("Should die when the named node is not a leaf");
        } catch (IllegalState e) {
            // Expected
        }
        try {
            tree1.getValue("foobar");
            fail("Should die when the named node does not exist");
        } catch (IllegalState e) {
            // Expected
        }
        try {
            tree1.getSubTree("test").getValue("list1");
            fail("Should die when the named node has multiple candidates");
        } catch (IllegalState e) {
            // Expected
        }

    }

    /**
     * Get the default tree from the test.xml file
     */
    private StringTree<String> getTree() {
        Document doc = XmlUtils.getXmlDoc(TestInfo.TESTXML);
        StringTree<String> tree1 = XmlTree.getStringTree(doc);
        return tree1;
    }

    @Test
    public void testIsLeaf() {
        StringTree<String> tree1 = getTree();
        tree1 = tree1.getSubTree("dk").getSubTrees("netarkivet").get(0).getSubTree("answer");
        assertTrue(tree1.isLeaf(), "Should have true on leaf node");

        tree1 = getTree();
        assertFalse(tree1.isLeaf(), "Should have false on root node");
        assertFalse(tree1.getSubTree("dk").isLeaf(), "Should have false on non-leaf node");
    }

    @Test
    public void testGetSubTrees() {
        StringTree<String> tree1 = getTree();
        List<StringTree<String>> rootTrees = tree1.getSubTrees("dk");
        assertEquals(1, rootTrees.size(), "Should get subtrees on root");
        List<StringTree<String>> subTrees = rootTrees.get(0).getSubTrees("netarkivet");
        assertEquals(2, subTrees.size(), "Should have found two netarkivet subtrees");
        assertEquals("42", subTrees.get(0).getSubTree("answer").getValue(), "Tree one should have a 42 answer");
        assertEquals("43", subTrees.get(1).getSubTree("answer").getValue(), "Tree two should have a 43 answer");
        List<StringTree<String>> nonTrees = tree1.getSubTrees("fop");
        assertEquals(0, nonTrees.size(), "Should have found no fop subtrees");
        try {
            tree1.getSubTree("dk").getSubTrees("netarkivet").get(0).getSubTree("answer").getSubTrees("foo");
            fail("Should throw IllegalState on asking for subtree in leaf");
        } catch (IllegalState e) {
            // expected
        }

        assertEquals(2, tree1.getSubTrees("dk.netarkivet").size(), "Should find 2 netarkivet subtrees with dotted path");
        subTrees = tree1.getSubTrees("dk.netarkivet.answer");
        assertEquals(2, subTrees.size(), "Should find 2 answer subtrees with dotted path");
        assertEquals("42", subTrees.get(0).getValue(), "The first answer should be 42");
        assertEquals("43", subTrees.get(1).getValue(), "The second answer should be 43");

        // This one taken from HTMLUtils
        Document doc = XmlUtils.getXmlDoc(TestInfo.SETTINGS_FILE);
        tree1 = XmlTree.getStringTree(doc);
        StringTree<String> subTree = tree1.getSubTree("settings");
        assertNotNull(subTree, "Should find settings subtree");
        assertNotNull(subTree.getChildMap().get("common"), "Should find common subtree of settings in multimap");
        assertNotNull(subTree.getSubTree("common"), "Should find common subtree of settings");
        assertNotNull(
                subTree.getSubTree("common").getSubTrees("webinterface"), "Should find webinterface subtree of common");

        List<StringTree<String>> languages = tree1.getSubTree("settings.common.webinterface").getSubTrees("language");
        assertEquals(2, languages.size(), "Should have found two language objects");
    }

    @Test
    public void testGetChildMultimap() {
        StringTree<String> tree1 = getTree();
        final Map<String, List<StringTree<String>>> rootChildren = tree1.getChildMultimap();
        assertEquals(1, rootChildren.size(), "Should be able to get child map of the root element");
        tree1 = tree1.getSubTree("dk");
        Map<String, List<StringTree<String>>> children = tree1.getChildMultimap();
        assertEquals(2, children.size(), "Multimap should have one entry");
        assertEquals(2, children.get("netarkivet").size(), "Netarkivet child should have two entries");
        StringTree<String> tree2 = children.get("netarkivet").get(0);
        tree2 = tree2.getSubTree("test");
        children = tree2.getChildMultimap();
        assertEquals(2, children.size(), "Multimap should have two entries");
        assertTrue(children.containsKey("list1"), "Should have list1 key");
        assertTrue(children.containsKey("q"), "Should have q key");
        try {
            children.get("q").get(0).getChildMultimap();
            fail("Should have thrown error on leaf");
        } catch (IllegalState e) {
            // expected
        }
    }

    @Test
    public void testGetLeafMultimap() {
        StringTree<String> tree1 = getTree();
        try {
            tree1.getLeafMultimap();
            fail("Should get error when no children are leafs");
        } catch (IllegalState e) {
            // Expected
        }
        tree1 = tree1.getSubTree("dk").getSubTrees("netarkivet").get(0);
        try {
            tree1.getLeafMultimap();
            fail("Should get error when some children are not leafs");
        } catch (IllegalState e) {
            // Expected
        }
        tree1 = tree1.getSubTree("test");
        Map<String, List<String>> leaves = tree1.getLeafMultimap();
        assertEquals(2, leaves.size(), "Should have two leaves");
        assertTrue(leaves.containsKey("list1"), "Should have list1 key");
        assertTrue(leaves.containsKey("q"), "Should have q key");
        assertEquals(3, leaves.get("list1").size(), "list1 should have three elements");
        CollectionAsserts.assertListEquals("list1 should have right leaves", leaves.get("list1"), "item1", "item2",
                "item3");
        CollectionAsserts.assertListEquals("q should have right leaf", leaves.get("q"), "what is the question");
        tree1 = tree1.getSubTree("q");
        try {
            tree1.getLeafMultimap();
            fail("Should fail when there are no children");
        } catch (IllegalState e) {
            // Expected
        }
    }

    @Test
    public void testGetChildMap() {
        StringTree<String> tree1 = getTree();
        final Map<String, StringTree<String>> rootChildren = tree1.getChildMap();
        assertEquals(1, rootChildren.size(), "Should be able to get child map of the root element");
        tree1 = tree1.getSubTree("dk");
        try {
            tree1.getChildMap();
            fail("Should not be allowed to get childmap of node with " + "several of the same subnode.");
        } catch (IllegalState e) {
            // Expected
        }
        StringTree<String> tree2 = tree1.getSubTrees("netarkivet").get(0);
        Map<String, StringTree<String>> children = tree2.getChildMap();
        assertEquals(2, children.size(), "Map should have two entries");
        assertTrue(children.containsKey("test"), "Should have test key");
        assertTrue(children.containsKey("answer"), "Should have answer key");
        try {
            children.get("answer").getChildMap();
            fail("Should have thrown error on leaf");
        } catch (IllegalState e) {
            // expected
        }
    }

    @Test
    public void testGetLeafMap() {
        StringTree<String> tree1 = getTree();
        try {
            tree1.getLeafMap();
            fail("Should get error when no children are leafs");
        } catch (IllegalState e) {
            // Expected
        }
        tree1 = tree1.getSubTree("dk").getSubTrees("netarkivet").get(0);
        try {
            tree1.getLeafMap();
            fail("Should get error when some children are not leafs");
        } catch (IllegalState e) {
            // Expected
        }

        tree1 = getTree();
        tree1 = tree1.getSubTree("dk").getSubTrees("netarkivet").get(1);
        Map<String, String> leaves = tree1.getLeafMap();
        assertEquals(1, leaves.size(), "Should have one leaf");
        assertTrue(leaves.containsKey("answer"), "Should have answer key");
        assertEquals("43", leaves.get("answer"), "Should have right answer");
        tree1 = tree1.getSubTree("answer");
        try {
            tree1.getLeafMap();
            fail("Should fail when there are no children");
        } catch (IllegalState e) {
            // Expected
        }
        tree1 = getTree();
        tree1 = tree1.getSubTree("dk").getSubTree("heroes");
        leaves = tree1.getLeafMap();
        assertEquals(3, leaves.size(), "Should have three leaves");
        assertEquals( "Batman", leaves.get("hero"),"Should have right hero");
        assertEquals( "Robin", leaves.get("sidekick"),"Should have right sidekick");
        assertEquals( "Dr. Evil", leaves.get("villain"),"Should have right villain");

    }

    @Test
    public void testSelectSingleNode() throws Exception {
        Method selectSingleNode = ReflectUtils.getPrivateMethod(XmlTree.class, "selectSingleNode", String.class);
        StringTree<String> tree1 = getTree();
        assertNotNull(selectSingleNode.invoke(tree1, "dk"), "Should be able to get root node");
        assertNotNull(selectSingleNode.invoke(tree1, "dk.heroes"), "Should be able to get two levels of nodes");
        try {
            selectSingleNode.invoke(tree1, "dk/heroes");
            fail("Should fail on invalid syntax");
        } catch (InvocationTargetException e) {
            // Expected
        }
        try {
            selectSingleNode.invoke(tree1, "dk.netarkivet");
            fail("Should fail on multiple possibilities");
        } catch (InvocationTargetException e) {
            // Expected
        }
        try {
            selectSingleNode.invoke(tree1, "");
            fail("Should fail on empty parameter");
        } catch (InvocationTargetException e) {
            // Expected
        }
    }
}
