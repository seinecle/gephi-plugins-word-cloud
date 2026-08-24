package org.gephi.plugins.aiassistant.tool.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import org.gephi.filters.api.Range;
import org.junit.jupiter.api.Test;

class FilterSelectionToolsTest {
    @Test void openEndedIntegerRangeHasNonNullUiBounds() {
        JsonArray requested=new JsonArray();
        requested.add(2);
        requested.add(JsonNull.INSTANCE);

        Range range=FilterSelectionTools.buildRange(requested,new Number[]{0,1,2,4,4});

        assertNotNull(range);
        assertEquals(2,range.getLowerInteger());
        assertEquals(4,range.getUpperInteger());
        assertEquals(0,range.getMinimum());
        assertEquals(4,range.getMaximum());
        assertEquals(Integer.class,range.getRangeType());
    }

    @Test void thresholdAboveGraphMaximumProducesAnEmptyButValidRange() {
        JsonArray requested=new JsonArray();
        requested.add(3);
        requested.add(JsonNull.INSTANCE);

        Range range=FilterSelectionTools.buildRange(requested,new Number[]{0,1});

        assertNotNull(range);
        assertEquals(3,range.getLowerInteger());
        assertEquals(3,range.getUpperInteger());
        assertEquals(0,range.getMinimum());
        assertEquals(3,range.getMaximum());
    }

    @Test void rejectsReversedExplicitRange() {
        JsonArray requested=new JsonArray();
        requested.add(4);
        requested.add(2);
        assertNull(FilterSelectionTools.buildRange(requested,new Number[]{0,1,2,3,4}));
    }
}
