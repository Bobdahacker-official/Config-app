package mc.bambu;

import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.CompletableFuture;

final class District {
    final World world;
    final BambuMC plugin;
    private final Set<Integer> building=new HashSet<>();
    static int x(int plot) {return 1040+32*(plot%16);}
    static int z(int plot) {return 1040+32*(plot/16);}
    static boolean contains(Location l) {
        int x=l.getBlockX(),z=l.getBlockZ();
        return (x>=1024 && x<1536 && z>=1024 && z<2048) ||
            (Math.abs(x)<=72 && z>=700 && z<=860);
    }
    District(BambuMC plugin,World world) {this.plugin=plugin;this.world=world;}
    void put(int x,int y,int z,Material m) {
        var b=world.getBlockAt(x,y,z);
        if(b.getType()!=m) b.setType(m,false);
    }
    void box(int x,int y,int z,int X,int Y,int Z,Material m) {
        for(int a=x;a<=X;a++) for(int b=y;b<=Y;b++) for(int c=z;c<=Z;c++) put(a,b,c,m);
    }
    void build(int plot,int level,int skin,Runnable done,Runnable fail) {
        if(!building.add(plot)){fail.run();return;}
        int x=x(plot),z=z(plot);
        List<CompletableFuture<Chunk>> parts=new ArrayList<>();
        for(int dx=-1;dx<=0;dx++) for(int dz=-1;dz<=0;dz++)
            parts.add(world.getChunkAtAsync((x>>4)+dx,(z>>4)+dz));
        CompletableFuture.allOf(parts.toArray(new CompletableFuture[0])).whenComplete((result,error)->
            Bukkit.getScheduler().runTask(plugin,()->{
                building.remove(plot);
                if(error!=null) {fail.run();plugin.getLogger().warning("Retry factory "+plot+" on next visit");return;}
                Material trim=Models.palette.get(Math.floorMod(level+skin,Models.palette.size()));
                int width=11+Math.min(level,4);
                box(x+12,224,z-14,x+14,227,z+15,Material.AIR);
                box(x-10,224,z-14,x+11,228,z-12,Material.AIR);
                box(x-15,223,z-15,x+15,223,z+15,Material.POLISHED_DEEPSLATE);
                box(x-width,223,z-14,x+width,223,z+14,Material.POLISHED_ANDESITE);
                box(x-10,224,z-10,x+10,224,z+13,Material.GRAY_CONCRETE);
                box(x-9,225,z-9,x+9,225,z+9,trim);
                box(x-8,225,z-8,x+8,225,z+8,Material.SMOOTH_STONE);
                for(int side:new int[]{-11,11}) {
                    for(int end:new int[]{-10,10}) {
                        box(x+side,224,z+end,x+side,246,z+end,Material.QUARTZ_PILLAR);
                        box(x+side,246,z-10,x+side,246,z+10,trim);
                    }
                    box(x-11,245,z+side,x+11,245,z+side,Material.SEA_LANTERN);
                    box(x-11,246,z+side,x+11,247,z+side,trim);
                }
                for(int i=0;i<=level;i++) {
                    int a=x-10+i*3;
                    box(a,224,z-14,a+1,227,z-12,Models.palette.get(i));
                    put(a,228,z-13,Material.SEA_LANTERN);
                }
                for(int i=-14;i<=14;i+=4) put(x+i,223,z+14,Material.SEA_LANTERN);
                done.run();
            }));
    }

    void mini(int index,int t){
        int x=x(index)+13,z=z(index)-13+t*3;
        Material colour=t==9?Material.GOLD_BLOCK:Models.palette.get(t);
        box(x-1,224,z-1,x+1,224,z+1,Material.SMOOTH_QUARTZ);
        box(x,225,z-1,x,227,z-1,colour);
        box(x,225,z+1,x,227,z+1,colour);
        put(x,227,z,Material.SEA_LANTERN);
        put(x,225,z,Material.IRON_BLOCK);
        put(x,226,z,Material.BLACK_STAINED_GLASS);
    }
    void arcade(long day) {
        // The covered mining floor sits below the laboratory.
        box(-25,223,733,25,223,824,Material.POLISHED_DEEPSLATE);
        box(-18,249,737,18,249,760,Material.TINTED_GLASS);
        for(int side:new int[]{-18,18}) {
            box(side,224,737,side,248,760,Material.CYAN_STAINED_GLASS);
            box(side,224,737,side,249,737,Material.IRON_BLOCK);
            box(side,224,760,side,249,760,Material.IRON_BLOCK);
            for(int z=739;z<758;z+=4) {
                box(side/2-1,224,z,side/2+1,225,z+1,Material.IRON_BLOCK);
                put(side/2,226,z,Material.SEA_LANTERN);
            }
        }
        box(-2,223,756,2,223,799,Material.BLACK_CONCRETE);
        for(int z=760;z<786;z+=4){
            put(-1,223,z,Material.YELLOW_CONCRETE);put(1,223,z,Material.YELLOW_CONCRETE);
            put(0,223,z+1,Material.SEA_LANTERN);
        }
        for(int x:new int[]{-3,3})box(x,224,757,x,231,759,Material.IRON_BLOCK);
        box(-3,232,757,3,233,759,Material.GRAY_CONCRETE);
        box(-1,229,757,1,231,759,Material.ORANGE_CONCRETE);
        put(0,228,758,Material.GOLD_BLOCK);
        put(0,224,758,Material.BLACK_CONCRETE);
        for(int i=0;i<4;i++) box(4+i*3,224,750,5+i*3,224,751,Models.palette.get(i));
        // A service crawlspace behind the lab's false wall.
        box(-8,224,736,8,230,736,Material.GRAY_CONCRETE);
        box(-8,223,728,8,223,735,Material.SMOOTH_QUARTZ);
        box(-8,230,728,8,230,736,Material.GRAY_CONCRETE);
        box(-7,224,736,-6,225,736,Material.AIR);
        put(5,224,731,Material.GOLD_BLOCK);
        box(-16,210,800,16,210,823,Material.DEEPSLATE);
        for(int i=0;i<13;i++) box(-2,223-i,787+i,2,223-i,787+i,Material.STONE_BRICKS);
        box(-2,224,787,2,224,787,Material.AIR);
        box(-2,212,788,2,223,799,Material.AIR);
        for(int i=0;i<13;i++) box(-2,223-i,787+i,2,223-i,787+i,Material.STONE_BRICKS);
        for(int x=-15;x<=15;x+=3) for(int z=802;z<=822;z+=4)
            put(x,211,z,((x+z)%3==0)?Material.COPPER_ORE:Material.AMETHYST_BLOCK);
        for(int x:new int[]{-16,16}) box(x,210,800,x,222,823,Material.DEEPSLATE_BRICKS);
        for(int i=0;i<5;i++) put(-13+i*6,222,815,Material.SEA_LANTERN);
        parkour(day);
    }
    void parkour(long day) {
        Random rng=new Random(day);
        box(28,223,740,42,223,800,Material.BLUE_CONCRETE);
        box(28,224,740,42,237,800,Material.AIR);
        int x=35;
        for(int i=0;i<=18;i++) {
            x+=i==0?0:rng.nextInt(3)-1;
            x=Math.max(30,Math.min(40,x));
            box(x-1,224+i/2,742+3*i,x+1,224+i/2,743+3*i,
                i==18?Material.GOLD_BLOCK:Models.palette.get(i%5));
        }
    }
    void visit(Player p,int x,int y,int z) {
        p.teleportAsync(new Location(world,x+.5,y,z+.5,x>=1024?180:0,0));
    }
}
