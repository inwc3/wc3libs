package net.moonlightflower.wc3libs.port.mac;

import net.moonlightflower.wc3libs.port.GameVersion;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import javax.annotation.Nonnull;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;

public class PListGameVersionParser {
    public static File PLIST_FILE = new File("/Applications/Warcraft III/_retail_/x86_64/Warcraft III.app/Contents/Info.plist");

    public static GameVersion get(@Nonnull File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        Document doc = factory.newDocumentBuilder().parse(file);

        Node dict = nextElement(doc.getDocumentElement().getFirstChild());
        if (dict == null || !dict.getNodeName().equals("dict")) throw new Exception("plist dictionary not found");

        String fallback = null;
        for (Node key = nextElement(dict.getFirstChild()); key != null; ) {
            Node value = nextElement(key.getNextSibling());
            if (value == null) break;
            if (key.getNodeName().equals("key")) {
                if (key.getTextContent().equals("CFBundleVersion")) return new GameVersion(value.getTextContent());
                if (key.getTextContent().equals("BlizzardFileVersion")) fallback = value.getTextContent();
            }
            key = nextElement(value.getNextSibling());
        }

        if (fallback != null) return new GameVersion(fallback);
        throw new Exception("key CFBundleVersion not found");
    }

    private static Node nextElement(Node node) {
        while (node != null && node.getNodeType() != Node.ELEMENT_NODE) node = node.getNextSibling();
        return node;
    }

    public static GameVersion get() throws Exception {
        return get(PLIST_FILE);
    }
}
