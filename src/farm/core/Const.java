package farm.core;

public final class Const {
    private Const() {}

    public static final int TILE = 16;               
    public static final int VIEW_W = 400;             
    public static final int VIEW_H = 225;
    public static final int UI_SCALE = 3;  
    public static final int UI_W = VIEW_W * UI_SCALE;  
    public static final int UI_H = VIEW_H * UI_SCALE;

    public static final int MAP_W = 48;            
    public static final int MAP_H = 42;

    public static final double SECONDS_PER_HOUR = 18.0; 
    public static final double DAY_START = 6.0;        
    public static final double DAY_END = 26.0;      

    public static final int MAX_LEVEL = 25;
}
