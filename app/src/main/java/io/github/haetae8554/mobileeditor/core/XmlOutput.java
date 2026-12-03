package io.github.haetae8554.mobileeditor.core;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/** Serializes the bounded, namespace-aware DOM without requiring a platform XSLT provider. */
final class XmlOutput {
    static void write(Node document, OutputStream out) throws IOException {
        Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        children(writer, document);
        writer.flush();
    }

    private static void children(Writer writer, Node parent) throws IOException {
        for (Node node=parent.getFirstChild(); node!=null; node=node.getNextSibling()) {
            switch (node.getNodeType()) {
                case Node.ELEMENT_NODE:
                    writer.write('<'); writer.write(node.getNodeName());
                    NamedNodeMap attrs=node.getAttributes();
                    for(int i=0; i<attrs.getLength(); i++) {
                        Node a=attrs.item(i);
                        writer.write(' '); writer.write(a.getNodeName()); writer.write("=\"");
                        escaped(writer,a.getNodeValue(),true); writer.write('"');
                    }
                    if (!node.hasChildNodes()) { writer.write("/>"); break; }
                    writer.write('>'); children(writer,node);
                    writer.write("</"); writer.write(node.getNodeName()); writer.write('>'); break;
                case Node.TEXT_NODE:
                case Node.CDATA_SECTION_NODE:
                    escaped(writer,node.getNodeValue(),false); break;
                case Node.COMMENT_NODE:
                    writer.write("<!--"); writer.write(node.getNodeValue()); writer.write("-->"); break;
                case Node.PROCESSING_INSTRUCTION_NODE:
                    writer.write("<?"); writer.write(node.getNodeName()); writer.write(' ');
                    writer.write(node.getNodeValue()); writer.write("?>"); break;
                default: throw new IOException("이 XML 요소는 복사본으로 저장할 수 없습니다.");
            }
        }
    }

    private static void escaped(Writer writer,String value,boolean attribute) throws IOException {
        int start=0;
        for(int i=0;i<value.length();i++) {
            String replacement;
            switch(value.charAt(i)) {
                case '&': replacement="&amp;"; break;
                case '<': replacement="&lt;"; break;
                case '>': replacement="&gt;"; break;
                case '\r': replacement="&#13;"; break;
                case '\n': if(!attribute)continue; replacement="&#10;"; break;
                case '\t': if(!attribute)continue; replacement="&#9;"; break;
                case '"': if(!attribute)continue; replacement="&quot;"; break;
                default: continue;
            }
            writer.write(value,start,i-start); writer.write(replacement); start=i+1;
        }
        writer.write(value,start,value.length()-start);
    }
    private XmlOutput() {}
}
