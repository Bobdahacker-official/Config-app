package mc.bambu;

import java.util.*;
import org.bukkit.Material;

final class Models {
    record Voxel(int x,int y,int z,Material material) {
        String encode() { return x+","+y+","+z+","+material.name(); }
        static Voxel decode(String value) {
            String[] parts=value.split(",");
            return new Voxel(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]),Material.valueOf(parts[3]));
        }
    }
    static final List<Material> palette=List.of(Material.LIME_CONCRETE,Material.CYAN_CONCRETE,
        Material.ORANGE_CONCRETE,Material.MAGENTA_CONCRETE,Material.YELLOW_CONCRETE,
        Material.WHITE_CONCRETE,Material.BLACK_CONCRETE,Material.RED_CONCRETE,Material.BLUE_CONCRETE);
    static boolean printable(int x,int y,int z) {
        return Math.abs(x)<=8 && Math.abs(z)<=8 && y>=0 && y<15;
    }
    private final Map<Integer,Voxel> cells=new TreeMap<>();
    private void set(int x,int y,int z,Material material) {
        if(!printable(x,y,z)) throw new IllegalArgumentException("Outside build volume");
        int key=y*289+(z+8)*17+((z&1)==0?x+8:8-x);
        cells.put(key,new Voxel(x,y,z,material));
    }
    private void box(int x,int y,int z,int endX,int endY,int endZ,Material material) {
        for(int i=x;i<=endX;i++) for(int j=y;j<=endY;j++) for(int k=z;k<=endZ;k++) set(i,j,k,material);
    }
    private void benchy() {
        Material white=Material.WHITE_CONCRETE;
        int[] width={3,4,4,4,4,4,4,4,4,4,4,3,3,2,2,1,0};
        for(int x=-8;x<=8;x++) for(int y=0;y<5;y++) {
            int w=width[x+8]-Math.max(0,2-y);
            if(w<0) continue;
            Material shade=y<2?Material.RED_CONCRETE:y==2?Material.WHITE_CONCRETE:Material.BLUE_CONCRETE;
            for(int z=-w;z<=w;z++) if(y<4 || Math.abs(z)==w || x==-8 || x>=6) set(x,y,z,shade);
        }
        box(-4,4,-3,2,5,3,white);
        for(int x:new int[]{-4,2}) for(int z:new int[]{-3,3}) box(x,6,z,x,9,z,white);
        for(int z:new int[]{-3,3}) box(-1,6,z,-1,9,z,white);
        box(-4,9,-3,2,9,3,white);
        box(-5,10,-4,3,10,4,Material.RED_CONCRETE);
        box(-3,11,-1,-1,13,1,Material.BLACK_CONCRETE);
        box(-3,13,-1,-1,13,1,Material.YELLOW_CONCRETE);
        box(5,5,0,5,7,0,white);
        box(-7,4,-1,-6,5,1,Material.ORANGE_CONCRETE);
    }
    private void vase() {
        for(int y=0;y<15;y++) {
            double radius=4.7+2*Math.sin(y*.43);
            for(int x=-8;x<=8;x++) for(int z=-8;z<=8;z++) {
                double edge=radius+.6*Math.cos(7*Math.atan2(z,x)+y*.65);
                double distance=Math.hypot(x,z);
                if(distance<=edge && (y==0||distance>edge-1.65)) set(x,y,z,palette.get(y/3));
            }
        }
    }
    private void gear() {
        for(int x=-8;x<=8;x++) for(int z=-8;z<=8;z++) {
            double d=Math.hypot(x,z);
            if(d>2 && d<7+Math.cos(10*Math.atan2(z,x)))
                box(x,0,z,x,d<4?5:2,z,d<4?Material.YELLOW_CONCRETE:Material.CYAN_CONCRETE);
        }
    }
    private void duck() {
        for(int x=-7;x<=7;x++) for(int z=-5;z<=5;z++) for(int y=0;y<13;y++) {
            if((x+1)*(x+1)/40.0+z*z/22.0+(y-3)*(y-3)/14.0<=1 ||
                    (x-3)*(x-3)+z*z+(y-9)*(y-9)<=14) set(x,y,z,Material.YELLOW_CONCRETE);
        }
        box(6,8,-2,8,9,2,Material.ORANGE_CONCRETE);
        for(int side:new int[]{-3,3}) set(5,10,side,Material.BLACK_CONCRETE);
    }
    static List<Voxel> make(String name) {
        Models model=new Models();
        switch(name) {
            case "benchy" -> model.benchy();
            case "vase" -> model.vase();
            case "gear" -> model.gear();
            case "duck" -> model.duck();
            default -> throw new IllegalArgumentException(name);
        }
        return List.copyOf(model.cells.values());
    }
}
