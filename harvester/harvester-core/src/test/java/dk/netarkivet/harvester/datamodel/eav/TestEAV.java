package dk.netarkivet.harvester.datamodel.eav;

import com.antiaction.raptor.dao.AttributeTypeBase;
import dk.netarkivet.harvester.datamodel.eav.EAV.AttributeAndType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public class TestEAV {

    @Test
    public void testEAV() {
        AttributeAndType aat;
        AttributeTypeBase at;

        List<AttributeAndType> antList1 = new ArrayList<AttributeAndType>();
        List<AttributeAndType> antList2 = new ArrayList<AttributeAndType>();

        assertEquals(0, EAV.compare(antList1, antList2));

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 1;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList2.add(aat);


        assertEquals(1, EAV.compare(antList1, antList2));

        assertEquals(-1, EAV.compare(antList2, antList1));


        antList1.add(aat);


        assertEquals(0, EAV.compare(antList1, antList2));
        assertEquals(0, EAV.compare(antList2, antList1));

        antList1.clear();
        antList2.clear();

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 1;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList1.add(aat);

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 2;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList2.add(aat);


        assertNotEquals(0, EAV.compare(antList1, antList2));
        assertEquals(-1 * EAV.compare(antList1, antList2), EAV.compare(antList2, antList1));

        antList1.clear();
        antList2.clear();

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 1;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList1.add(aat);
        antList2.add(aat);

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 2;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList1.add(aat);
        //Insert the attributes in antList2 in a different order - should still be identical
        antList2.add(0, aat);


        assertEquals(0, EAV.compare(antList1, antList2));
        assertEquals(0, EAV.compare(antList2, antList1));

        antList1.clear();
        antList2.clear();

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 1;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(1);
        antList1.add(aat);

        at = new ContentAttrType_Generic();
        at.tree_id = 1;
        at.id = 1;
        at.datatype = 1;
        aat = new AttributeAndType(at, new ContentAttribute_Generic(at));
        aat.attribute.setInteger(2);
        antList2.add(aat);

        assertEquals(1, EAV.compare(antList1, antList2));
        assertEquals(-1, EAV.compare(antList2, antList1));
    }

}
