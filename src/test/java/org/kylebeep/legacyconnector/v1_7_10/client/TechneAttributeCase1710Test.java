package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.xml.parsers.DocumentBuilderFactory;
import legacyconnector.v1_7_10.net.minecraftforge.client.model.techne.TechneModel;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

/** Techne models that write their shape attributes in lower case load like the others. */
class TechneAttributeCase1710Test {
    @Test
    void attributeNamesAreReadInAnyCase() throws Exception {
        var xml = "<Shape type=\"cube\" NAME=\"body\"/>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Element shape = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new java.io.ByteArrayInputStream(xml)).getDocumentElement();
        assertEquals("cube", TechneModel.attribute(shape, "Type"));
        assertEquals("body", TechneModel.attribute(shape, "Name"));
        assertEquals("", TechneModel.attribute(shape, "Id"));
    }
}
