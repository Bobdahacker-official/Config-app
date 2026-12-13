package mc.bambu;

import java.io.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;

final class Guides {
    private final List<List<Location>> paths=new ArrayList<>();
    private final Map<UUID,Integer> selected=new HashMap<>();
    private final String[] labels={"Orange light","Purple light","Colour spiral","Fan","Lookout"};
    Guides(BambuMC plugin,World world) {
        try(var reader=new BufferedReader(new InputStreamReader(plugin.getResource("routes.txt")))) {
            for(String line:reader.lines().toList()) {
                List<Location> route=new ArrayList<>();
                for(String entry:line.split(" ")) {
                    String[] v=entry.split(",");
                    route.add(new Location(world,Integer.parseInt(v[0])+.5,Integer.parseInt(v[1]),Integer.parseInt(v[2])+.5));
                }
                paths.add(route);
            }
        } catch(IOException e) {throw new IllegalStateException(e);}
        var key=new NamespacedKey(plugin,"walkways_v5");
        if(!world.getPersistentDataContainer().has(key,PersistentDataType.BYTE)) {
            for(List<Location> path:paths) for(int i=0;i<path.size();i++) {
                Location at=path.get(i);
                var floor=at.getBlock().getRelative(0,-1,0);
                if(i%4==0 || i==path.size()-1 || !floor.getType().isSolid()) floor.setType(Material.SEA_LANTERN,false);
                if(i+1<path.size() && path.get(i+1).getY()>at.getY()) {
                    at.getBlock().setType(Material.SMOOTH_QUARTZ_SLAB,false);
                }
            }
            world.getPersistentDataContainer().set(key,PersistentDataType.BYTE,(byte)1);
        }
    }
    void start(Player p,int index,Location destination) {
        int route=index==6?4:index;
        selected.remove(p.getUniqueId());
        if(index>3 && index!=6) return;
        selected.put(p.getUniqueId(),route);
        var path=paths.get(route);
        destination.setDirection(path.get(1).toVector().subtract(path.get(0).toVector()).setY(0));
        p.sendMessage("§bFollow the gold sparks and floor lights. Walk up the white steps.");
    }
    void forget(Player p){selected.remove(p.getUniqueId());}
    void guide(Player p) {
        Integer route=selected.get(p.getUniqueId());
        if(route==null) return;
        List<Location> path=paths.get(route);
        int nearest=0;
        double distance=256;
        Location here=p.getLocation();
        for(int i=0;i<path.size();i++) {
            double d=here.distanceSquared(path.get(i));
            if(d<distance) {nearest=i;distance=d;}
        }
        if(distance==256) return;
        if(nearest>=path.size()-2) {selected.remove(p.getUniqueId());return;}
        for(int i=nearest+1;i<Math.min(nearest+9,path.size());i++) {
            Location point=path.get(i).clone().add(0,.7,0);
            p.spawnParticle(Particle.DUST,point,3,.08,.04,.08,0,new Particle.DustOptions(Color.fromRGB(255,187,12),1.25f));
        }
        p.sendActionBar(Component.text(labels[route]+" • "+(path.size()-1-nearest)+" blocks along the trail"));
    }
}
