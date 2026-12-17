package kiru.swing.modules;

import java.nio.file.*;
import java.time.*;
import java.util.*;

final class AtlasArchiveChecks {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void run(){
        try{
            for(String s:List.of("2026-03-29","2026-10-25","2026-12-15")){
                var date=LocalDate.parse(s);
                Instant boundary=date.atTime(6,0).atZone(AtlasArchive.ZONE).toInstant();
                check(AtlasArchive.day(boundary.minusMillis(1)).equals(date.minusDays(1)),"pre-reset");
                check(AtlasArchive.day(boundary).equals(date),"06:00");
                check(AtlasArchive.nextReset(date.minusDays(1))==boundary.toEpochMilli(),"DST");
            }
            var area=new AtlasOverview.Area(-3536,400,-3520,416).include(-3536,912);
            check(area.span(800,400)>=1056 && area.include(5000,0).span(800,400)==4096,"fit and max zoom");
            Path root=Files.createTempDirectory("vector-atlas-check");
            Instant before=Instant.parse("2026-12-15T04:59:59Z");
            var first=new AtlasArchive(root,"player|server|overworld",before);
            var key=new AtlasArchive.Key(-221,25,false);
            var sky=new AtlasArchive.Key(-221,25,true);
            byte[] expected=new byte[65536],other=new byte[65536];
            new Random(7).nextBytes(expected);
            first.save(key,other);
            first.save(key,expected);
            first.save(sky,other);
            var book=new RadarBook();
            book.onScan=first::saveReport;
            book.receive("[Radar] Chunk -221, 25 : 1 type(s) de bloc détecté(s)\n - Ancient débris ▸ ꖒ x2",before.toEpochMilli());
            AtlasArchive.flush();
            check(!first.failed && Files.exists(first.dir.resolve(key.name())),"write");
            first.close();
            var isolated=new AtlasArchive(root,"player|server|nether",before);
            var second=new AtlasArchive(root,"player|server|overworld",before);
            AtlasArchive.flush();
            check(isolated.previews.isEmpty() && isolated.reports.isEmpty(),"world isolation");
            check(second.previews.size()==2 && second.reports.size()==1,"reload");
            check(second.reports.peek().items().getFirst().raw().endsWith("ꖒ x2"),"radar glyph");
            second.request(key);
            second.request(sky);
            AtlasArchive.flush();
            check(Arrays.equals(second.poll().pixels(),expected),"negative coordinates and overwrite");
            check(Arrays.equals(second.poll().pixels(),other),"layer");
            second.saveReport(null);
            second.close();isolated.close();
            var cleared=new AtlasArchive(root,"player|server|overworld",before);
            AtlasArchive.flush();
            check(cleared.reports.isEmpty() && cleared.previews.size()==2,"radar reset preserves tiles");
            cleared.close();
            Path sentinel=Files.createFile(first.dir.resolve("keep.txt"));
            var after=new AtlasArchive(root,"player|server|overworld",before.plusSeconds(5));
            AtlasArchive.flush();
            check(!after.failed && after.previews.isEmpty() && after.reports.isEmpty(),"login after 6");
            check(!Files.exists(first.dir.resolve(key.name())) && Files.exists(sentinel),"managed cleanup");
            after.close();
            Files.delete(sentinel);Files.delete(first.dir);Files.delete(first.dir.getParent());
            Files.delete(after.dir);Files.delete(after.dir.getParent());Files.delete(root);
            System.out.println("ATLAS_ARCHIVE_PASSED two layers, server scope, reload, glyphs, daily reset, DST");
        }catch(Exception e){throw new AssertionError(e);}
    }
}
