package kiru.swing.web;
import com.google.gson.*;
public final class WebCollection {
    public static JsonObject page(String title,String subtitle,String query){var m=WebUi.page("collection",title,subtitle);if(query!=null)m.addProperty("query",query);m.add("entries",new JsonArray());m.add("navigation",new JsonArray());m.add("footer",new JsonArray());return m;}
    public static JsonObject entry(String id,String label,String help,String value,String icon,boolean selected){var e=WebUi.object("id",id,"label",kiru.swing.i18n.FrenchUI.text(label),"help",kiru.swing.i18n.FrenchUI.text(help),"value",value,"icon",icon,"selected",selected);e.addProperty("labelHtml",WebUi.labelMarkup(kiru.swing.i18n.FrenchUI.text(label)));e.add("actions",new JsonArray());return e;}
    public static void action(JsonObject entry,String id,String label){entry.getAsJsonArray("actions").add(WebUi.object("id",id,"label",label));}
    public static void nav(JsonObject m,String id,String label,boolean selected){m.getAsJsonArray("navigation").add(WebUi.object("id",id,"label",label,"selected",selected));}
    public static void footer(JsonObject m,String id,String label){m.getAsJsonArray("footer").add(WebUi.object("id",id,"label",label));}
    private WebCollection(){}
}
