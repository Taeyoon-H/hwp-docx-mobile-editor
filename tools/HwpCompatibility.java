import io.github.haetae8554.mobileeditor.core.DocumentFile;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Runs against explicitly supplied local fixtures; never writes to an input file. */
public final class HwpCompatibility {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("usage: input format expectedBlocks");
        byte[] original=Files.readAllBytes(Path.of(args[0]));
        if ("HWP3".equals(args[1])) {
            try { DocumentFile.open(new ByteArrayInputStream(original)); }
            catch (IOException e) {
                if (!e.getMessage().contains("HWP 3.x")) throw e;
                System.out.println("HWP 3.x identified with conversion guidance");
                return;
            }
            throw new AssertionError("Legacy format unexpectedly accepted");
        }
        DocumentFile doc=DocumentFile.open(new ByteArrayInputStream(original));
        if (!doc.format.equals(args[1]) || doc.size()!=Integer.parseInt(args[2])) throw new AssertionError("Unexpected document structure");
        int block=0;
        while(block+1<doc.size() && doc.text(block).length()<2)block++;
        doc.edit(block,"호환성 검사 "+doc.text(block));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        doc.write(bytes);
        DocumentFile copy=DocumentFile.open(new ByteArrayInputStream(bytes.toByteArray()));
        if(copy.size()!=doc.size())throw new AssertionError("Paragraph count changed");
        for(int i=0;i<copy.size();i++)if(!copy.text(i).equals(doc.text(i)))throw new AssertionError("Changed paragraph "+i);
        System.out.println(doc.format+" "+doc.size()+" blocks verified");
    }
}
