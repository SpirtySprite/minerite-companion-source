package kiru.swing.clicker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public final class ClickerStoreChecks {
    public static void main(String[] arguments)throws Exception{
        Path folder=Files.createTempDirectory("clicker-store-checks-");
        try{
            roundTrip(folder.resolve("round/progress.json"));
            recovery(folder.resolve("recovery.json"));
            future(folder.resolve("future.json"));
            limits(folder.resolve("limits.json"));
            archives(folder.resolve("archive/progress.json"));
            System.out.println("KIRU_CLICKER_STORE_CHECKS_PASSED round trip, purity, backup recovery, damaged preservation, future protection, byte limits and unique restorable archives");
        }finally{
            try(var paths=Files.walk(folder)){
                for(Path path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
            }
        }
    }

    private static void roundTrip(Path file)throws Exception{
        var store=new ClickerStore(file);
        require(store.load().warning().isEmpty(),"Fresh save reported corruption");
        var state=new ClickerState();
        state.coins=321;state.totalCoins=321;state.gameSeconds=90;state.nodeHealth=7;state.seed=1234;
        state.machines.put("pickaxe",2);state.adventure.shards=47;state.adventure.contract="clicks";state.adventure.contractGoal=60;state.adventure.artifacts.put("hammer",2);state.adventure.equipped.add("hammer");state.adventure.singularities=1;
        String first=ClickerStore.snapshot(state,123456,true);
        require(state.lastSavedMillis==0&&state.coins==321&&state.gameSeconds==90,"Snapshot mutated caller");
        state.coins=9;
        store.write(first);
        var loaded=store.load();
        require(loaded.state().coins==321&&loaded.savedAt()==123456&&loaded.earning(),"Round trip lost values");
        require(loaded.state().gameSeconds==90&&loaded.state().nodeHealth==7&&loaded.state().seed==1234,"Load simulated gameplay");
        require(Files.readString(file).equals(first),"Load rewrote save");
        Path old=file.resolveSibling("legacy.json");Files.writeString(old,"{\"schema\":1,\"state\":{\"schema\":1,\"coins\":17},\"savedAt\":789,\"earning\":false}");
        var migrated=new ClickerGame(new ClickerStore(old).load().state());require(migrated.state().coins==17&&migrated.state().schema==ClickerState.SCHEMA,"Old save migration lost progress");
        require(loaded.state().adventure.shards==47&&loaded.state().adventure.equipped.contains("hammer")&&loaded.state().adventure.singularities==1&&loaded.state().adventure.contract.equals("clicks"),"Camp state lost on reload");
        loaded.state().coins=111;
        require(store.load().state().coins==321,"Loads share mutable state");
        store.write(ClickerStore.snapshot(state,234567,false));
        require(Files.readString(backup(file)).equals(first),"Backup did not retain last valid save");
        try(var paths=Files.list(file.getParent())){require(paths.noneMatch(path->path.toString().endsWith(".tmp")),"Temporary save leaked");}
    }

    private static void recovery(Path file)throws Exception{
        var store=new ClickerStore(file);
        var state=new ClickerState();state.coins=77;state.totalCoins=77;
        String valid=ClickerStore.snapshot(state,50,true);
        Files.writeString(backup(file),valid);
        require(store.load().state().coins==77,"Missing primary did not use backup");
        Files.writeString(file,"{broken");
        require(store.load().state().coins==77&&!store.load().warning().isEmpty(),"Corrupt primary did not use backup");
        require(Files.readString(file).equals("{broken"),"Recovery modified primary");
        store.write(valid);
        require(Files.readString(file.resolveSibling(file.getFileName()+".damaged")).equals("{broken"),"Damaged original not preserved");
        require(Files.readString(backup(file)).equals(valid),"Recovery destroyed valid backup");
        Files.writeString(file,"second corruption");store.write(valid);
        try(var paths=Files.list(file.getParent())){
            require(paths.filter(path->path.getFileName().toString().startsWith(file.getFileName()+".damaged")).count()==2,"Second damaged original lost");
        }
        Files.writeString(file,"null");Files.writeString(backup(file),"[]");
        require(store.load().state().coins==0&&!store.load().warning().isEmpty(),"Invalid pair did not reset safely");
    }

    private static void future(Path file)throws Exception{
        String valid=ClickerStore.snapshot(new ClickerState(),1,false);
        String newer="{\"schema\":3,\"state\":{}}";
        Files.writeString(file,newer);Files.writeString(backup(file),valid);
        var store=new ClickerStore(file);
        require(store.load().readOnly(),"Future primary is writable");
        rejected(store,valid);
        require(Files.readString(file).equals(newer),"Future primary was overwritten");
        Files.writeString(file,"broken");Files.writeString(backup(file),newer);
        store=new ClickerStore(file);
        require(store.load().readOnly(),"Future backup is writable");rejected(store,valid);
        require(Files.readString(backup(file)).equals(newer),"Future backup was overwritten");
        store=new ClickerStore(file);rejected(store,valid);
        Files.writeString(file,"{\"schema\":1,\"state\":{\"schema\":3}}");
        require(new ClickerStore(file).load().readOnly(),"Future state schema was downgraded");
    }

    private static void limits(Path file)throws Exception{
        String valid=ClickerStore.snapshot(new ClickerState(),1,false);
        var store=new ClickerStore(file);store.write(valid);
        rejected(store,"{bad");rejected(store,"{\"schema\":1.5,\"state\":{}}");
        rejected(store,"{\"schema\":1,\"earning\":\"true\",\"state\":{}}");
        rejected(store," ".repeat(262145));
        String unicode="{\"schema\":1,\"state\":{},\"extra\":\""+"é".repeat(140000)+"\"}";
        rejected(store,unicode);
        require(Files.readString(file).equals(valid),"Rejected write changed original");
        Files.writeString(backup(file),valid);Files.writeString(file,"x".repeat(262145));
        require(store.load().savedAt()==1,"Oversized file bypassed backup recovery");
        Files.writeString(file,"{\"schema\":1,\"state\":{},}");
        require(!store.load().warning().isEmpty(),"Malformed JSON was accepted");
    }

    private static void archives(Path file)throws Exception{
        var store=new ClickerStore(file);var state=new ClickerState();
        state.coins=834;state.totalCoins=834;state.cards.put("ancient_debris",31);state.packs.put("prospection",2);
        String first=ClickerStore.snapshot(state,100,true);store.write(first);
        Path one=store.archive(first),two=store.archive(first);
        require(!one.equals(two),"Repeated archives reused a filename");
        require(one.getParent().equals(file.toAbsolutePath().getParent().resolve("archives")),"Archive left the save directory");
        require(Files.readString(one).equals(first)&&Files.readString(two).equals(first),"Archive did not preserve exact progress");
        require(Files.readString(file).equals(first),"Archiving changed current progress");
        store.write(ClickerStore.snapshot(new ClickerState(),200,true));
        require(store.load().state().coins==0,"Replacement save did not start fresh");
        var recovered=new ClickerStore(one).load();
        require(recovered.state().coins==834&&recovered.state().cards.get("ancient_debris")==31&&recovered.state().packs.get("prospection")==2,"Archive cannot restore currencies and collection");
        try{store.archive("{broken");throw new AssertionError("Malformed archive accepted");}catch(IOException expected){}
        try{store.archive("é".repeat(140000));throw new AssertionError("Oversized UTF8 archive accepted");}catch(IOException expected){}
        try(var paths=Files.list(one.getParent())){require(paths.count()==2,"Rejected archive leaked a file");}
        String future="{\"schema\":3,\"state\":{}}";Files.writeString(file,future);
        require(store.load().readOnly(),"Future primary was not protected");
        try{store.archive(first);throw new AssertionError("Read only archive accepted");}catch(IOException expected){}
        require(Files.readString(file).equals(future),"Rejected archive changed a future save");
    }

    private static Path backup(Path file){return file.resolveSibling(file.getFileName()+".bak");}
    private static void rejected(ClickerStore store,String snapshot)throws Exception{
        try{store.write(snapshot);throw new AssertionError("Invalid write was accepted");}catch(IOException expected){}
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
