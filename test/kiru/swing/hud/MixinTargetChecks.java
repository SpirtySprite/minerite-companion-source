package kiru.swing.hud;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class MixinTargetChecks {
    private static final Map<String,ClassNode> classes=new HashMap<>();
    private static ClassNode read(String name)throws Exception{
        var cached=classes.get(name);if(cached!=null)return cached;
        try(var stream=MixinTargetChecks.class.getClassLoader().getResourceAsStream(name+".class")){
            if(stream==null)throw new AssertionError("Missing class "+name);
            var node=new ClassNode();new ClassReader(stream).accept(node,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);classes.put(name,node);return node;
        }
    }
    private static Object value(AnnotationNode annotation,String key){
        if(annotation.values!=null)for(int i=0;i<annotation.values.size();i+=2)if(annotation.values.get(i).equals(key))return annotation.values.get(i+1);
        return null;
    }
    private static List<AnnotationNode> annotations(MethodNode method){
        var result=new ArrayList<AnnotationNode>();if(method.visibleAnnotations!=null)result.addAll(method.visibleAnnotations);if(method.invisibleAnnotations!=null)result.addAll(method.invisibleAnnotations);return result;
    }
    private static List<MethodNode> methods(String target,String selector)throws Exception{
        var found=new ArrayList<MethodNode>();int descriptor=selector.indexOf('(');String name=descriptor<0?selector:selector.substring(0,descriptor);
        for(var method:read(target).methods)if(method.name.equals(name)&&(descriptor<0||method.desc.equals(selector.substring(descriptor))))found.add(method);
        return found;
    }
    public static void main(String[] args)throws Exception{
        com.google.gson.JsonObject json;try(var stream=MixinTargetChecks.class.getClassLoader().getResourceAsStream("minerite-companion.mixins.json")){if(stream==null)throw new AssertionError("Missing packaged mixin configuration");json=com.google.gson.JsonParser.parseString(new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();}
        int checked=0,invocations=0;var problems=new ArrayList<String>();
        for(var entry:json.getAsJsonArray("client")){
            String mixin=json.get("package").getAsString().replace('.','/')+"/"+entry.getAsString();var node=read(mixin);var targets=new ArrayList<String>();
            var metadata=new ArrayList<AnnotationNode>();if(node.visibleAnnotations!=null)metadata.addAll(node.visibleAnnotations);if(node.invisibleAnnotations!=null)metadata.addAll(node.invisibleAnnotations);
            for(var annotation:metadata)if(annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")){
                if(value(annotation,"value") instanceof List<?> values)for(var type:values)targets.add(((Type)type).getInternalName());
                if(value(annotation,"targets") instanceof List<?> values)for(var type:values)targets.add(type.toString().replace('.','/'));
            }
            // @Pseudo mixins explicitly target optional third-party classes outside Minecraft.
            if(metadata.stream().anyMatch(a->a.desc.equals("Lorg/spongepowered/asm/mixin/Pseudo;"))){
                targets.removeIf(t -> MixinTargetChecks.class.getClassLoader().getResource(t+".class")==null);
                if(targets.isEmpty())continue;
            }
            for(var handler:node.methods)for(var annotation:annotations(handler)){
                boolean injector=annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/")
                    || annotation.desc.startsWith("Lcom/llamalad7/mixinextras/injector/");
                if(!injector||!(value(annotation,"method") instanceof List<?> selectors))continue;
                var selected=new ArrayList<MethodNode>();
                for(var selector:selectors){int count=0;for(String target:targets){var matches=methods(target,selector.toString());selected.addAll(matches);count+=matches.size();}if(count==0)problems.add(mixin+"."+handler.name+": missing target "+selector);checked++;}
                if(annotation.desc.endsWith("/Inject;")){
                    var handlerArgs=Type.getArgumentTypes(handler.desc);int callback=0;
                    while(callback<handlerArgs.length&&!handlerArgs[callback].getDescriptor().contains("/callback/CallbackInfo"))callback++;
                    if(callback>0)for(var method:selected){var expected=Type.getArgumentTypes(method.desc);if(callback!=expected.length||!java.util.Arrays.equals(java.util.Arrays.copyOf(handlerArgs,callback),expected))problems.add(mixin+"."+handler.name+": handler arguments mismatch "+method.name+method.desc);}
                }
                Object locations=value(annotation,"at");var at=locations instanceof List<?> list?list:locations==null?List.of():List.of(locations);
                for(var location:at)if(location instanceof AnnotationNode point){
                    String target=String.valueOf(value(point,"target"));
                    if("NEW".equals(value(point,"value")) && target.startsWith("(")){
                        var constructor=Type.getMethodType(target);
                        target=constructor.getReturnType().getDescriptor()+"<init>"+Type.getMethodDescriptor(Type.VOID_TYPE,constructor.getArgumentTypes());
                    }else if(!"INVOKE".equals(value(point,"value")))continue;
                    int count=0;
                    for(var method:selected)for(var instruction:method.instructions)if(instruction instanceof MethodInsnNode call&&target.equals("L"+call.owner+";"+call.name+call.desc))count++;
                    int ordinal=value(point,"ordinal") instanceof Integer number?number:0;
                    if(count<=ordinal)problems.add(mixin+"."+handler.name+": missing invocation "+target+" ordinal "+ordinal+" (found "+count+")");invocations++;
                }
            }
        }
        if(!problems.isEmpty())throw new AssertionError(String.join("\n",problems));
        System.out.println("MIXIN_TARGET_CHECKS_PASSED "+checked+" injection selectors and "+invocations+" exact invocation targets against Minecraft bytecode");
    }
}
