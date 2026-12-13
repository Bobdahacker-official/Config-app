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
    private void panda(){
        Material dark=Material.BLACK_CONCRETE,white=Material.WHITE_CONCRETE;
        box(-4,0,-3,4,6,3,white);
        for(int d:new int[]{-1,1}){
            box(3*d-1,0,2,3*d+1,2,5,dark);
            box(5*d-1,4,-2,5*d+1,6,3,dark);
            box(4*d-1,11,-1,4*d+1,13,1,dark);
        }
        box(-4,6,-4,4,11,4,white);
        box(-3,12,-3,3,12,3,white);
        for(int d:new int[]{-1,1}){
            box(2*d-1,8,4,2*d+1,9,4,dark);
            set(2*d,9,4,white);
        }
        box(-1,7,5,1,8,5,white);set(0,8,5,dark);
        box(5,0,4,5,10,4,Material.LIME_CONCRETE);
        for(int y:new int[]{3,7,10})box(6,y,4,7,y,4,Material.LIME_CONCRETE);
    }
    private void lighthouse(){
        for(int h=0;h<=14;h++){
            int r=h==0?6:h<5?4:h<9?3:h==9?5:h<13?2:h==13?4:1;
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                int d=x*x+z*z;
                if(d>r*r)continue;
                Material m=h==0||h==9?Material.BLACK_CONCRETE:
                    h>=13?Material.RED_CONCRETE:h>=10?Material.YELLOW_CONCRETE:
                    h%4<2?Material.WHITE_CONCRETE:Material.RED_CONCRETE;
                if(h>=10 && h<13 && (x==0||z==0) && d==4)m=Material.BLACK_CONCRETE;
                if(h==3 && z>0 && Math.abs(x)<2)m=Material.BLUE_CONCRETE;
                set(x,h,z,m);
            }
        }
    }
    private void spool(){
        for(int x=-5;x<=5;x++)for(int y=-6;y<=6;y++)for(int z=-6;z<=6;z++){
            int radius=y*y+z*z;
            if(radius<4 || radius>(Math.abs(x)==5?36:23))continue;
            Material m=Math.abs(x)==5?Material.BLACK_CONCRETE:palette.get(x+4);
            if(Math.abs(x)==5 && radius<=8)m=Material.WHITE_CONCRETE;
            if(Math.abs(x)==5 && radius>=13 && radius<=23 && (y==0||z==0))continue;
            set(x,y+6,z,m);
        }
        box(-5,0,-3,5,0,-2,Material.BLACK_CONCRETE);
        box(-5,0,2,5,0,3,Material.BLACK_CONCRETE);
    }
    private void cactus(){
        box(-3,0,-3,3,3,3,Material.ORANGE_CONCRETE);
        box(-4,4,-4,4,4,4,Material.ORANGE_CONCRETE);
        box(-3,4,-3,3,4,3,Material.BLACK_CONCRETE);
        box(-1,5,-1,1,12,1,Material.LIME_CONCRETE);
        for(int d:new int[]{-1,1}){
            int y=d<0?7:9;
            box(Math.min(0,4*d),y,-1,Math.max(0,4*d),y+1,1,Material.LIME_CONCRETE);
            box(4*d-1,y,-1,4*d+1,y+3,1,Material.LIME_CONCRETE);
        }
        box(-1,13,0,1,13,0,Material.MAGENTA_CONCRETE);
        box(0,13,-1,0,13,1,Material.MAGENTA_CONCRETE);
        set(0,14,0,Material.YELLOW_CONCRETE);
    }
    private void camera(){
        box(-6,0,-3,6,7,2,Material.BLACK_CONCRETE);
        box(-6,6,-3,6,7,2,Material.WHITE_CONCRETE);
        box(-2,8,-2,2,9,1,Material.BLACK_CONCRETE);
        box(-1,8,1,1,8,1,Material.YELLOW_CONCRETE);
        box(4,8,-1,5,8,0,Material.RED_CONCRETE);
        box(-4,1,-3,3,5,-3,Material.CYAN_CONCRETE);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++){
            int d=x*x+y*y;
            if(d>10)continue;
            box(x,y+3,3,x,y+3,6,d>6?Material.BLACK_CONCRETE:d>3?Material.WHITE_CONCRETE:Material.BLUE_CONCRETE);
        }
        set(-1,4,6,Material.CYAN_CONCRETE);
    }
    static List<Voxel> make(String name) {
        Models model=new Models();
        switch(name) {
            case "benchy" -> model.benchy();
            case "vase" -> model.vase();
            case "gear" -> model.gear();
            case "duck" -> model.duck();
            case "panda" -> model.panda();
            case "lighthouse" -> model.lighthouse();
            case "spool" -> model.spool();
            case "camera" -> model.camera();
            case "cactus" -> model.cactus();
            default -> throw new IllegalArgumentException(name);
        }
        return List.copyOf(model.cells.values());
    }
}
