package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
public final class CameraLockScreen extends SettingsScreen {
 public CameraLockScreen(){super("Verrouillage de la caméra","Indépendant du minage automatique · raccourci "+CameraLock.binding());}
 @Override protected void describe(){var s=CameraLock.settings();
  group("Verrouillage");toggle("Activé","Fixer la direction de la vue sans bloquer le curseur dans les menus",()->s.enabled,()->CameraLock.enabled(!s.enabled));
  toggle("Direction horizontale","Empêcher la rotation vers la gauche ou la droite",()->s.horizontal,()->{s.horizontal=!s.horizontal;ModuleSettings.save();});
  toggle("Inclinaison verticale","Empêcher la rotation vers le haut ou le bas",()->s.vertical,()->{s.vertical=!s.vertical;ModuleSettings.save();});
  group("Direction de référence");toggle("Utiliser les angles enregistrés","Sinon, capturer votre direction actuelle à chaque activation",()->s.useSaved,()->{s.useSaved=!s.useSaved;CameraLock.reset();ModuleSettings.save();});
  action("Capturer la vue actuelle","Remplacer la direction de référence",()->"Capturer",CameraLock::capture);
  info("Raccourci","Modifiable dans Raccourcis",CameraLock::binding);
 }
}
