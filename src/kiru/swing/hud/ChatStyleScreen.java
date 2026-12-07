package kiru.swing.hud;

import kiru.swing.ui.ClientBrand;
import kiru.swing.modules.ModuleSettings;
public final class ChatStyleScreen extends SettingsScreen {
 public ChatStyleScreen(){super("Chat","Reading comfort and command suggestions");}
 private ModuleSettings.ChatStyle settings(){return ModuleSettings.data.chatStyle;}
 @Override protected void describe(){
  group("Reading");toggle("Tchat · "+ClientBrand.name(),"Use the custom chat panel and composer",()->settings().enabled,()->{settings().enabled=!settings().enabled;save();});
  toggle("Chat header","Show the header above the conversation",()->settings().header,()->{settings().header=!settings().header;save();});
  sliderDefault("Line spacing",12);slider("Line spacing","Space between messages",()->settings().lineHeight,9,16," px",v->{settings().lineHeight=(int)Math.round(v);save();});
  sliderDefault("Background opacity",85);slider("Background opacity","Keep chat readable over the world",()->settings().opacity*100,0,100,"%",v->{settings().opacity=v/100;save();});
  group("Appearance");toggle("Message cards","Group wrapped lines into soft message backgrounds",()->settings().messageCards,()->{settings().messageCards=!settings().messageCards;save();});
  toggle("Compact when closed","Fit passive message cards to their content",()->settings().compactClosed,()->{settings().compactClosed=!settings().compactClosed;save();});
  toggle("Highlight hovered message","Subtle feedback while browsing chat",()->settings().hoverHighlight,()->{settings().hoverHighlight=!settings().hoverHighlight;save();});
  group("Commands");toggle("Custom command suggestions","Style the suggestions while retaining completion",()->settings().commandSuggestions,()->{settings().commandSuggestions=!settings().commandSuggestions;save();});
  group("Animations");toggle("Apparition des messages","Fondu discret des nouveaux messages lorsque le chat est fermé",()->settings().fadeMessages,()->{settings().fadeMessages=!settings().fadeMessages;save();});
  toggle("Apparition des commandes","Révéler progressivement l’en-tête et la barre de saisie",()->settings().fadeControls,()->{settings().fadeControls=!settings().fadeControls;save();});
  sliderDefault("Durée du fondu",180);slider("Durée du fondu","Les messages restent immobiles pendant la lecture",()->settings().fadeMillis,60,400," ms",v->{settings().fadeMillis=(int)Math.round(v);save();});
 }
 private void save(){ModuleSettings.save();if(minecraft!=null&&minecraft.gui!=null)minecraft.gui.hud.getChat().rescaleChat();}
}
