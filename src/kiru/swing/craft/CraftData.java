package kiru.swing.craft;
import java.util.*;
import kiru.swing.stats.SessionBook;
public final class CraftData {
    public Map<String,Profile> profiles=new LinkedHashMap<>();
    public static final class Profile {
        public String pinned="";public long target=1;
        public Map<String,Long> extra=new LinkedHashMap<>();
        public Map<String,Storage> storage=new LinkedHashMap<>();
        public Map<String,SessionBook.Drop> items=new LinkedHashMap<>();
    }
    public static final class Storage {
        public String name="",kind="",dimension="";public long position;public long updated;
        public boolean included=true;
        public Map<String,Long> counts=new LinkedHashMap<>();
        public Map<String,Long> direct=new LinkedHashMap<>();
        public String heldIdentity="";
        public Map<String,Long> unknownBoxes=new LinkedHashMap<>();
    }
}
