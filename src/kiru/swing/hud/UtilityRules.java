package kiru.swing.hud;
public final class UtilityRules {
    public static String position(double value,boolean decimals){return decimals?String.format(java.util.Locale.ROOT,"%.1f",value):Long.toString((long)Math.floor(value));}
    public static int inventorySlot(int row,int col){if(row<0||row>3||col<0||col>8)throw new IllegalArgumentException("Invalid inventory cell");return row==3?col:9+row*9+col;}
}
