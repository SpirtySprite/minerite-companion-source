package kiru.swing.web;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

public final class UltralightView implements AutoCloseable {
    private static final int[] STRAIGHT_ALPHA=straightAlpha();
    private static int[] straightAlpha(){var table=new int[65536];for(int alpha=1;alpha<256;alpha++)for(int channel=0;channel<256;channel++)table[(alpha<<8)|channel]=Math.min(255,channel*255/alpha);return table;}
    private static final ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private final Arena arena = Arena.ofConfined();
    private final Linker linker = Linker.nativeLinker();
    private final List<SymbolLookup> libraries = new ArrayList<>();
    private final Map<String,MethodHandle> functions = new HashMap<>();
    private static MemorySegment sharedRenderer=MemorySegment.NULL;
    private static int rendererUsers;
    private static Thread rendererThread;
    private boolean retained;
    private MemorySegment renderer = MemorySegment.NULL, view = MemorySegment.NULL, session = MemorySegment.NULL;
    private int width, height;
    private double scale;
    private final Thread owner = Thread.currentThread();
    private int[] pixels;
    private boolean closed;
    public long paints, renderNanos;
    public long copiedPixels,lastUpdateNanos,lastRasterNanos,lastTransferNanos;
    private java.nio.ByteBuffer uploadBuffer;
    private int[] transferRow;
    private MethodHandle dirtyBounds;
    public record Upload(int x,int y,int width,int height,java.nio.ByteBuffer bytes){}

    public UltralightView(Path sdk, int width, int height, double scale, String html) {
        this(sdk,width,height,scale,html,false);
    }
    public UltralightView(Path sdk, int width, int height, double scale, String html, boolean isolated) {
        this.width=width;this.height=height;this.scale=scale;
        try {
            checkExistingLibraries(sdk);
            for(String name:List.of("UltralightCore","WebCore","Ultralight","AppCore")) {
                Path file=sdk.resolve("bin/"+name+".dll").toAbsolutePath();
                System.load(file.toString());libraries.add(SymbolLookup.libraryLookup(file,arena));
            }
            if(sharedRenderer.address()==0){
            withString(sdk.getParent().resolve("renderer.log").toAbsolutePath().toString(),s->invoke("ulEnableDefaultLogger",null,s));
            invoke("ulEnablePlatformFontLoader",null);
            withString(sdk.toAbsolutePath().toString().replace('\\','/')+"/",s->invoke("ulEnablePlatformFileSystem",null,s));
            var config=pointer("ulCreateConfig");
            try {
                withString("resources/",s->invoke("ulConfigSetResourcePathPrefix",null,config,s));
                invoke("ulConfigSetAnimationTimerDelay",null,config,1.0/240.0);
                invoke("ulConfigSetScrollTimerDelay",null,config,1.0/240.0);
                renderer=pointer("ulCreateRenderer",config);
            } finally {invoke("ulDestroyConfig",null,config);}
            if(renderer.address()==0)throw new IllegalStateException("Ultralight renderer unavailable");
            sharedRenderer=renderer;rendererThread=Thread.currentThread();
            }else{if(rendererThread!=Thread.currentThread())throw new IllegalStateException("Renderer belongs to another thread");renderer=sharedRenderer;}
            rendererUsers++;retained=true;
            var settings=pointer("ulCreateViewConfig");
            try {
                invoke("ulViewConfigSetIsAccelerated",null,settings,false);
                invoke("ulViewConfigSetIsTransparent",null,settings,true);
                invoke("ulViewConfigSetInitialDeviceScale",null,settings,scale);
                if(isolated)withString("website-"+UUID.randomUUID(),name->session=pointer("ulCreateSession",renderer,false,name));
                view=pointer("ulCreateView",renderer,width,height,settings,session);
            } finally {invoke("ulDestroyViewConfig",null,settings);}
            if(view.address()==0)throw new IllegalStateException("Ultralight view unavailable");
            withString(html,s->invoke("ulViewLoadHTML",null,view,s));
        } catch(RuntimeException|Error failure) {close();throw failure;}
    }
    private void checkExistingLibraries(Path sdk){
        try{
            var kernel=SymbolLookup.libraryLookup(Path.of(System.getenv().getOrDefault("SystemRoot","C:/Windows"),"System32/kernel32.dll"),arena);
            var moduleHandle=linker.downcallHandle(kernel.find("GetModuleHandleW").orElseThrow(),FunctionDescriptor.of(ValueLayout.ADDRESS,ValueLayout.ADDRESS));
            var modulePath=linker.downcallHandle(kernel.find("GetModuleFileNameW").orElseThrow(),FunctionDescriptor.of(ValueLayout.JAVA_INT,ValueLayout.ADDRESS,ValueLayout.ADDRESS,ValueLayout.JAVA_INT));
            try(var temporary=Arena.ofConfined()){
                var buffer=temporary.allocate(32768*2L,2);
                for(String name:List.of("UltralightCore","WebCore","Ultralight","AppCore")){
                    var wide=temporary.allocateFrom(ValueLayout.JAVA_CHAR,(name+".dll\0").toCharArray());var handle=(MemorySegment)moduleHandle.invokeExact(wide);if(handle.address()==0)continue;
                    int length=(int)modulePath.invokeExact(handle,buffer,32768);if(length<1||length>=32768)throw new IllegalStateException("Cannot identify existing UI library");
                    char[] chars=new char[length];for(int i=0;i<length;i++)chars[i]=buffer.get(ValueLayout.JAVA_CHAR,i*2L);
                    if(!Path.of(new String(chars)).toRealPath().equals(sdk.resolve("bin/"+name+".dll").toRealPath()))throw new IllegalStateException("Another client already loaded a different UI runtime; retaining native menus");
                }
            }
        }catch(RuntimeException|Error failure){throw failure;}catch(Throwable failure){throw new IllegalStateException("Could not check native UI compatibility",failure);}
    }
    private Object invoke(String name,MemoryLayout result,Object...args) {
        if(closed||Thread.currentThread()!=owner)throw new IllegalStateException("Native view thread or lifecycle violation");
        try {
            var handle=functions.computeIfAbsent(name,key->{
                var layouts=Arrays.stream(args).map(value->(MemoryLayout)(value instanceof MemorySegment?ValueLayout.ADDRESS:value instanceof Integer?ValueLayout.JAVA_INT:value instanceof Long?ValueLayout.JAVA_LONG:value instanceof Double?ValueLayout.JAVA_DOUBLE:ValueLayout.JAVA_BOOLEAN)).toArray(MemoryLayout[]::new);
                var symbol=libraries.stream().map(lib->lib.find(key)).flatMap(Optional::stream).findFirst().orElseThrow(()->new IllegalStateException("Missing native symbol "+key));
                return linker.downcallHandle(symbol,result==null?FunctionDescriptor.ofVoid(layouts):FunctionDescriptor.of(result,layouts));
            });
            return handle.invokeWithArguments(args);
        } catch(RuntimeException|Error failure){throw failure;}catch(Throwable failure){throw new IllegalStateException("Native call failed: "+name,failure);}
    }
    private MemorySegment pointer(String name,Object...args){return (MemorySegment)invoke(name,ValueLayout.ADDRESS,args);}
    private int integer(String name,Object...args){return (int)invoke(name,ValueLayout.JAVA_INT,args);}
    private void withString(String text,java.util.function.Consumer<MemorySegment> action) {
        try(var temporary=Arena.ofConfined()) {
            byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
            var string=pointer("ulCreateStringUTF8",temporary.allocateFrom(text), (long)bytes.length);
            try{action.accept(string);}finally{invoke("ulDestroyString",null,string);}
        }
    }
    public String evaluate(String script) {
        String[] result={""};withString(script,s->{
            try(var temporary=Arena.ofConfined()) {
                var exception=temporary.allocate(ValueLayout.ADDRESS);exception.set(ValueLayout.ADDRESS,0,MemorySegment.NULL);
                var value=pointer("ulViewEvaluateScript",view,s,exception);
                var error=exception.get(ValueLayout.ADDRESS,0);
                String message=error.address()==0?"":string(error);
                if(!message.isEmpty())throw new IllegalStateException("Web script failed: "+message);
                result[0]=string(value);
            }
        });return result[0];
    }
    private String string(MemorySegment value) {
        if(value.address()==0)return "";long size=(long)invoke("ulStringGetLength",ValueLayout.JAVA_LONG,value);
        if(size>65536)throw new IllegalStateException("Web response too large");
        return new String(pointer("ulStringGetData",value).reinterpret(size).toArray(ValueLayout.JAVA_BYTE),StandardCharsets.UTF_8);
    }
    public int[] render() {
        long start=System.nanoTime();invoke("ulUpdate",null,renderer);invoke("ulRefreshDisplay",null,renderer,0);invoke("ulRender",null,renderer);
        var surface=pointer("ulViewGetSurface",view);if(surface.address()==0)throw new IllegalStateException("Software surface unavailable");
        var rectLayout=MemoryLayout.structLayout(ValueLayout.JAVA_INT,ValueLayout.JAVA_INT,ValueLayout.JAVA_INT,ValueLayout.JAVA_INT);
        boolean dirty;
        try(var temporary=Arena.ofConfined()) {
            var symbol=libraries.stream().map(lib->lib.find("ulSurfaceGetDirtyBounds")).flatMap(Optional::stream).findFirst().orElseThrow();
            var rect=(MemorySegment)linker.downcallHandle(symbol,FunctionDescriptor.of(rectLayout,ValueLayout.ADDRESS)).invokeWithArguments(temporary,surface);
            dirty=rect.get(INT,8)>rect.get(INT,0)&&rect.get(INT,12)>rect.get(INT,4);
        } catch(Throwable failure){throw new IllegalStateException("Surface bounds unavailable",failure);}
        if(!dirty)return null;
        int stride=integer("ulSurfaceGetRowBytes",surface);
        if(stride<width*4||integer("ulSurfaceGetWidth",surface)!=width||integer("ulSurfaceGetHeight",surface)!=height)throw new IllegalStateException("Unexpected surface dimensions");
        var data=pointer("ulSurfaceLockPixels",surface).reinterpret((long)stride*height);
        if(pixels==null)pixels=new int[width*height];
        try {
            for(int y=0;y<height;y++)for(int x=0;x<width;x++) {
                int color=data.get(INT,(long)y*stride+x*4L),alpha=color>>>24;
                if(alpha>0&&alpha<255)color=(alpha<<24)|(Math.min(255,((color>>>16)&255)*255/alpha)<<16)|(Math.min(255,((color>>>8)&255)*255/alpha)<<8)|Math.min(255,(color&255)*255/alpha);
                pixels[y*width+x]=color;
            }
        } finally {invoke("ulSurfaceUnlockPixels",null,surface);}
        invoke("ulSurfaceClearDirtyBounds",null,surface);paints++;renderNanos+=System.nanoTime()-start;return pixels;
    }
    public void focus(boolean focused){invoke(focused?"ulViewFocus":"ulViewUnfocus",null,view);}
    public void mouse(int type,double x,double y,int button) {
        var event=pointer("ulCreateMouseEvent",type,(int)Math.round(x),(int)Math.round(y),button);
        try{invoke("ulViewFireMouseEvent",null,view,event);}finally{invoke("ulDestroyMouseEvent",null,event);}
    }
    public void update(){long start=System.nanoTime();invoke("ulUpdate",null,renderer);invoke("ulRefreshDisplay",null,renderer,0);lastUpdateNanos=System.nanoTime()-start;}
    public Upload renderUpload(boolean force){return renderUpload(force,true);}
    public Upload renderUpload(boolean force,boolean update){return renderUpload(force,update,false);}
    public Upload renderPremultipliedUpload(boolean force,boolean update){return renderUpload(force,update,true);}
    private Upload renderUpload(boolean force,boolean update,boolean premultiplied){
        long start=System.nanoTime();if(update)update();long rasterStart=System.nanoTime();invoke("ulRender",null,renderer);lastRasterNanos=System.nanoTime()-rasterStart;lastTransferNanos=0;long transferStart=System.nanoTime();
        var surface=pointer("ulViewGetSurface",view);if(surface.address()==0)throw new IllegalStateException("Software surface unavailable");
        int left,top,right,bottom;
        try(var temporary=Arena.ofConfined()){
            if(dirtyBounds==null){var layout=MemoryLayout.structLayout(ValueLayout.JAVA_INT,ValueLayout.JAVA_INT,ValueLayout.JAVA_INT,ValueLayout.JAVA_INT);var symbol=libraries.stream().map(lib->lib.find("ulSurfaceGetDirtyBounds")).flatMap(Optional::stream).findFirst().orElseThrow();dirtyBounds=linker.downcallHandle(symbol,FunctionDescriptor.of(layout,ValueLayout.ADDRESS));}
            var bounds=(MemorySegment)dirtyBounds.invokeWithArguments(temporary,surface);left=Math.clamp(bounds.get(INT,0),0,width);top=Math.clamp(bounds.get(INT,4),0,height);right=Math.clamp(bounds.get(INT,8),left,width);bottom=Math.clamp(bounds.get(INT,12),top,height);
        }catch(Throwable failure){throw new IllegalStateException("Surface bounds unavailable",failure);}
        if(force){left=0;top=0;right=width;bottom=height;}if(right==left||bottom==top)return null;
        int stride=integer("ulSurfaceGetRowBytes",surface);if(stride<width*4||integer("ulSurfaceGetWidth",surface)!=width||integer("ulSurfaceGetHeight",surface)!=height)throw new IllegalStateException("Unexpected surface dimensions");
        int span=right-left,rows=bottom-top,length=Math.multiplyExact(Math.multiplyExact(span,rows),4);
        if(uploadBuffer==null||uploadBuffer.capacity()<length)uploadBuffer=java.nio.ByteBuffer.allocateDirect(length).order(ByteOrder.LITTLE_ENDIAN);
        uploadBuffer.clear().limit(length);var destination=MemorySegment.ofBuffer(uploadBuffer);if(transferRow==null||transferRow.length<span)transferRow=new int[span];
        var pointer=pointer("ulSurfaceLockPixels",surface);if(pointer.address()==0)throw new IllegalStateException("Surface lock unavailable");var source=pointer.reinterpret((long)stride*height);
        try{for(int y=0;y<rows;y++){
            MemorySegment.copy(source,INT,(long)(top+y)*stride+left*4L,transferRow,0,span);
            if(premultiplied){for(int x=0;x<span;x++){int color=transferRow[x];transferRow[x]=(color&0xFF00FF00)|(color&255)<<16|(color>>>16&255);}}else for(int x=0;x<span;x++){int color=transferRow[x],alpha=color>>>24;if(alpha==255)transferRow[x]=(color&0xFF00FF00)|(color&255)<<16|(color>>>16&255);else if(alpha==0)transferRow[x]=0;else{int base=alpha<<8;transferRow[x]=alpha<<24|STRAIGHT_ALPHA[base|(color&255)]<<16|STRAIGHT_ALPHA[base|(color>>>8&255)]<<8|STRAIGHT_ALPHA[base|(color>>>16&255)];}}
            MemorySegment.copy(transferRow,0,destination,INT,(long)y*span*4,span);
        }}finally{invoke("ulSurfaceUnlockPixels",null,surface);}
        invoke("ulSurfaceClearDirtyBounds",null,surface);lastTransferNanos=System.nanoTime()-transferStart;copiedPixels+=(long)span*rows;paints++;renderNanos+=System.nanoTime()-start;return new Upload(left,top,span,rows,uploadBuffer);
    }
    public void key(int type,int key,int modifiers) {
        withString("",empty->{var event=pointer("ulCreateKeyEvent",type,modifiers,key,key,empty,empty,false,false,false);try{invoke("ulViewFireKeyEvent",null,view,event);}finally{invoke("ulDestroyKeyEvent",null,event);}});
        if(type==2&&key==13)character("\n");
    }
    public void scroll(int x,int y){var event=pointer("ulCreateScrollEvent",0,x,y);try{invoke("ulViewFireScrollEvent",null,view,event);}finally{invoke("ulDestroyScrollEvent",null,event);}}
    public void character(String text) {
        withString(text,value->{var event=pointer("ulCreateKeyEvent",3,0,0,0,value,value,false,false,false);try{invoke("ulViewFireKeyEvent",null,view,event);}finally{invoke("ulDestroyKeyEvent",null,event);}});
    }
    public void loadUrl(String url){
        var address=java.net.URI.create(url);
        if(!"https".equalsIgnoreCase(address.getScheme())||address.getHost()==null||address.getRawUserInfo()!=null||url.length()>4096)throw new IllegalArgumentException("Invalid website address");
        withString(url,value->invoke("ulViewLoadURL",null,view,value));
    }
    public String url(){return string(pointer("ulViewGetURL",view));}
    public String title(){return string(pointer("ulViewGetTitle",view));}
    public boolean loading(){return (boolean)invoke("ulViewIsLoading",ValueLayout.JAVA_BOOLEAN,view);}
    public boolean canGoBack(){return (boolean)invoke("ulViewCanGoBack",ValueLayout.JAVA_BOOLEAN,view);}
    public boolean canGoForward(){return (boolean)invoke("ulViewCanGoForward",ValueLayout.JAVA_BOOLEAN,view);}
    public void goBack(){invoke("ulViewGoBack",null,view);}
    public void goForward(){invoke("ulViewGoForward",null,view);}
    public void reload(){invoke("ulViewReload",null,view);}
    public void stopLoading(){invoke("ulViewStop",null,view);}
    public int width(){return width;}public int height(){return height;}public double scale(){return scale;}
    public int[] pixels(){if(closed||Thread.currentThread()!=owner)throw new IllegalStateException("Native view unavailable");return pixels;}
    public void resize(int width,int height,double scale) {
        if(width<1||height<1||width>8192||height>8192||(long)width*height>16777216)throw new IllegalArgumentException("Surface dimensions");
        if(this.width==width&&this.height==height&&this.scale==scale)return;
        invoke("ulViewSetDeviceScale",null,view,scale);invoke("ulViewResize",null,view,width,height);
        this.width=width;this.height=height;this.scale=scale;pixels=null;
    }
    @Override public void close() {
        if(closed)return;
        try{if(view.address()!=0)invoke("ulDestroyView",null,view);if(session.address()!=0)invoke("ulDestroySession",null,session);}finally{try{if(retained&&--rendererUsers==0){try{invoke("ulDestroyRenderer",null,renderer);}finally{sharedRenderer=MemorySegment.NULL;rendererThread=null;}}}finally{closed=true;arena.close();}}
    }
}
