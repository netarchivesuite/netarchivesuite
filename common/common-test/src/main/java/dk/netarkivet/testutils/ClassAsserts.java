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

package dk.netarkivet.testutils;

import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.utils.CleanupIF;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Utility class containing various method for making assertions on Class objects.
 */
@SuppressWarnings({"unchecked"})
public class ClassAsserts {

    /**
     * Tests the class has a static factory method getInstance()
     *
     * @param c the class to test
     */
    @SuppressWarnings({"rawtypes"})
    @Test
    public static void assertHasFactoryMethod(Class c) {
        Method m = null;
        try {
            m = c.getDeclaredMethod("getInstance", (Class[]) null);
        } catch (NoSuchMethodException e) {
            fail("Expect to find getInstance() method in class " + c.getName());
        }
        assertEquals(c,
                m.getReturnType(), "getInstance() method should return " + "an object of the same class: ");
        assertTrue(Modifier.isStatic(m.getModifiers()), "getInstance() method should be static:");
    }

    /**
     * Tests that a class has a static factory method getInstance() and that it acts as a singleton. NB This method will
     * create an instance of the class. It is your responsibility to clean up after yourself.
     *
     * @param c the class to test
     * @return the singleton
     */
    @Test
    public static <T> T assertSingleton(Class<T> c) {
        assertHasFactoryMethod(c);
        assertPrivateConstructor(c);
        T o1 = null;
        T o2 = null;
        try {
            Method m = c.getDeclaredMethod("getInstance");
            o1 = (T) m.invoke(null);
            o2 = (T) m.invoke(null);
        } catch (Exception e) {
            throw new PermissionDenied("Unexpected error in unit test ", e);
        }
        assertSame(o1, o2, "Expect to find only one distinct instance of " + "class " + c.getName());
        if (o1 instanceof CleanupIF) {
            ((CleanupIF) o1).cleanup();
        }
        return o1;
    }

    /**
     * Tests if there are any public constructors. Will fail on any public constructor, and simply return otherwise.
     *
     * @param c A class to test.
     */
    @Test
    public static <T> void assertPrivateConstructor(Class<T> c) {
        assertEquals(0,
                c.getConstructors().length, "Expect to find no public constructors for " + "class " + c.getName());
    }

}
